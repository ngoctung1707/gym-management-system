"""Chạy mô hình thật trên ảnh mẫu có sẵn trong gói InsightFace, không cần tải thêm ảnh."""

from itertools import combinations

import cv2
import numpy as np
import pytest

from app import quality
from app.engine import FaceEngine

pytestmark = pytest.mark.model


@pytest.fixture(scope="module")
def engine():
    return FaceEngine()


@pytest.fixture(scope="module")
def group():
    from insightface.data import get_image

    return get_image("t1")


@pytest.fixture(scope="module")
def people(engine, group):
    """Cắt riêng từng người trong ảnh nhóm."""
    boxes, _ = engine._detector.detect(group)
    crops = []
    for left, top, right, bottom in boxes[:, :4].astype(int):
        margin = (right - left) // 3
        crop = group[max(0, top - margin) : bottom + margin, max(0, left - margin) : right + margin]
        crops.append(cv2.resize(crop, None, fx=2, fy=2, interpolation=cv2.INTER_CUBIC))
    return crops


def test_anh_nhom_nhieu_khuon_mat(engine, group):
    result = engine.analyze(group)
    assert result.face_count > 1
    assert result.embedding is None


def test_anh_khong_co_mat(engine):
    assert engine.analyze(np.full((480, 640, 3), 127, dtype=np.uint8)).face_count == 0


@pytest.mark.parametrize("size", [(1, 100), (100, 1), (50, 5000), (5000, 50)])
def test_anh_det_nhat_duoc_nhan_khong_lam_bo_do_mat_loi(engine, size):
    data = cv2.imencode(".png", np.zeros(size, dtype=np.uint8))[1].tobytes()
    assert engine.analyze_bytes(data).face_count == 0


def test_cung_nguoi_giong_hon_khac_nguoi(engine, people):
    originals = [engine.analyze(image) for image in people]
    changed = [engine.analyze(cv2.convertScaleAbs(cv2.flip(image, 1), alpha=0.8, beta=10)) for image in people]
    assert all(result.face_count == 1 for result in originals + changed)
    for result in originals:
        assert result.embedding.shape == (512,)
        assert np.linalg.norm(result.embedding) == pytest.approx(1, abs=1e-5)

    same = [float(a.embedding @ b.embedding) for a, b in zip(originals, changed)]
    different = [float(a.embedding @ b.embedding) for a, b in combinations(originals, 2)]
    assert min(same) > max(different)


def test_lam_mo_lam_toi_thi_chat_luong_kem(engine, people):
    for image in people:
        blurred = engine.analyze(cv2.GaussianBlur(image, (0, 0), image.shape[1] / 25))
        dark = engine.analyze(cv2.convertScaleAbs(image, alpha=0.2))
        assert blurred.face_count == 0 or blurred.quality < quality.MIN_QUALITY
        assert dark.face_count == 0 or dark.quality < quality.MIN_QUALITY
