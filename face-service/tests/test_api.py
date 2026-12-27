import logging

import cv2
import numpy as np
import pytest
from conftest import encode, one_face, photo
from fastapi.testclient import TestClient

from app import images, main
from app.engine import Analysis


def embed(client, data: bytes):
    return client.post("/embed", json={"image": encode(data)})


def enroll(client, *photos: bytes):
    return client.post("/enroll-check", json={"images": [encode(data) for data in photos]})


def test_health_bao_up_va_ten_mo_hinh(client):
    response = client.get("/health")

    assert response.status_code == 200
    assert response.json() == {"status": "UP", "modelName": "mo-hinh-gia"}


def test_khong_nap_duoc_mo_hinh_thi_khong_khoi_dong(tmp_path):
    from app.engine import FaceEngine

    with pytest.raises(FileNotFoundError):
        with TestClient(main.create_app(lambda: FaceEngine(str(tmp_path / "khong-co")))):
            pass


@pytest.mark.parametrize("extension", [".jpg", ".png"])
def test_embed_mot_khuon_mat(client, engine, extension):
    engine.results = [one_face(3, 4, quality=0.8)]

    response = embed(client, photo(extension))

    assert response.status_code == 200
    body = response.json()
    assert body.pop("embedding") == pytest.approx([0.6, 0.8] + [0] * 510)
    assert body == {
        "status": "OK",
        "faceCount": 1,
        "quality": 0.8,
        "lowQuality": False,
        "spoofScore": None,
        "modelName": "mo-hinh-gia",
    }


@pytest.mark.parametrize(("count", "status"), [(0, "NO_FACE"), (2, "MULTIPLE_FACES"), (5, "MULTIPLE_FACES")])
def test_embed_khong_dung_mot_khuon_mat(client, engine, count, status):
    engine.results = [Analysis(face_count=count)]

    response = embed(client, photo())

    assert response.status_code == 200
    assert response.json() == {
        "status": status,
        "faceCount": count,
        "embedding": None,
        "quality": None,
        "lowQuality": None,
        "spoofScore": None,
        "modelName": "mo-hinh-gia",
    }


@pytest.mark.parametrize(
    "data",
    [b"khong phai anh", photo()[: len(photo()) // 2], photo(".png")[:-40], b"\xff\xd8\xff", b"GIF89a" + bytes(50)],
    ids=["chu", "jpeg-cut", "png-cut", "chi-co-dau-tep", "gif"],
)
def test_embed_anh_hong(client, data):
    response = embed(client, data)

    assert response.status_code == 200
    assert response.json()["status"] == "IMAGE_INVALID"
    assert response.json()["embedding"] is None


@pytest.mark.parametrize("path", ["/embed", "/enroll-check"])
@pytest.mark.parametrize("failure", ["tra None", "nem cv2.error"])
def test_opencv_loi_thi_bao_anh_hong_khong_phai_loi_500(client, monkeypatch, path, failure):
    def imdecode(*arguments):
        if failure == "nem cv2.error":
            raise cv2.error("loi")

    monkeypatch.setattr(images.cv2, "imdecode", imdecode)
    response = embed(client, photo()) if path == "/embed" else enroll(client, *[photo()] * 3)

    assert response.status_code == 200
    body = response.json()
    assert {result["status"] for result in body.get("images", [body])} == {"IMAGE_INVALID"}


@pytest.mark.parametrize("score", [0.49, 0.5])
def test_danh_dau_anh_chat_luong_kem(client, engine, score):
    engine.results = [one_face(1, quality=score)]

    assert embed(client, photo()).json()["lowQuality"] is (score < 0.5)


def test_enroll_check_tra_cap_kem_giong_nhat(client, engine):
    engine.results = [one_face(1, 0), one_face(1, 0), one_face(0.6, 0.8)]

    body = enroll(client, photo(), photo(), photo()).json()

    assert [image["status"] for image in body["images"]] == ["OK", "OK", "OK"]
    assert [len(image["embedding"]) for image in body["images"]] == [512, 512, 512]
    assert body["minSimilarity"] == pytest.approx(0.6)
    assert body["modelName"] == "mo-hinh-gia"


def test_enroll_check_co_anh_khong_dung_thi_khong_so_sanh(client, engine):
    engine.results = [one_face(1), Analysis(face_count=2)]

    body = enroll(client, photo(), photo(), b"hong").json()

    assert [image["status"] for image in body["images"]] == ["OK", "MULTIPLE_FACES", "IMAGE_INVALID"]
    assert body["minSimilarity"] is None


@pytest.mark.parametrize("count", [0, 1, 2, 4])
def test_enroll_check_can_dung_ba_anh(client, count):
    response = enroll(client, *[photo()] * count)

    assert response.status_code == 400
    assert response.json() == {"code": "INVALID_REQUEST"}


@pytest.mark.parametrize("body", ["", "{", "[]", "{}", '{"image": ""}', '{"image": "@@@"}', '{"image": 5}'])
def test_yeu_cau_sai_mau(client, body):
    response = client.post("/embed", content=body)

    assert response.status_code == 400
    assert response.json() == {"code": "INVALID_REQUEST"}


def test_anh_qua_lon(client, monkeypatch):
    response = embed(client, bytes(main.MAX_IMAGE_BYTES + 1))
    assert (response.status_code, response.json()) == (413, {"code": "PAYLOAD_TOO_LARGE"})

    monkeypatch.setattr(main, "MAX_BODY_BYTES", 100)
    response = embed(client, photo())
    assert (response.status_code, response.json()) == (413, {"code": "PAYLOAD_TOO_LARGE"})


def test_loi_bat_ngo_khong_lo_anh_hay_vector(client, engine, caplog):
    data = photo()
    vector = np.linspace(0.1234, 0.9876, 512)
    engine.results = [ValueError(f"{data!r} {vector.tolist()}")]

    with caplog.at_level(logging.DEBUG):
        response = embed(client, data)

    assert (response.status_code, response.json()) == (500, {"code": "INTERNAL_ERROR"})
    assert "ValueError" in caplog.text
    assert "0.1234" not in caplog.text
    assert repr(data)[2:30] not in caplog.text


def test_log_khong_co_anh_hay_vector(client, engine, caplog, capfd):
    data = photo()
    engine.results = [one_face(0.123456, 0.654321)] * 4

    with caplog.at_level(logging.DEBUG):
        embed(client, data)
        enroll(client, data, data, data)
        client.post("/embed", json={"image": [encode(data)]})

    output = caplog.text + "".join(capfd.readouterr())
    assert encode(data)[:40] not in output
    assert "embedding" not in output
    assert "0.18" not in output


def test_khong_mo_trang_tai_lieu(client):
    assert [client.get(path).status_code for path in ("/docs", "/redoc", "/openapi.json")] == [404, 404, 404]
