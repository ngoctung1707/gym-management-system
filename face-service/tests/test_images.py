import cv2
import numpy as np
import pytest
from conftest import photo

from app import images


def with_exif_orientation(jpeg: bytes, orientation: int, thumbnail: bytes = b"") -> bytes:
    tiff = b"MM\x00\x2a\x00\x00\x00\x08\x00\x01\x01\x12\x00\x03\x00\x00\x00\x01\x00" + bytes([orientation])
    exif = b"Exif\x00\x00" + tiff + bytes(6) + thumbnail
    return jpeg[:2] + b"\xff\xe1" + (len(exif) + 2).to_bytes(2) + exif + jpeg[2:]


def test_thu_nho_anh_lon():
    assert images.decode(photo(width=2560, height=1000)).shape == (500, 1280, 3)


def test_giu_nguyen_anh_nho():
    assert images.decode(photo(width=640, height=480)).shape == (480, 640, 3)


def test_xoay_theo_exif():
    """Điện thoại chụp dọc lưu ảnh nằm ngang kèm hướng xoay."""
    assert images.decode(with_exif_orientation(photo(width=64, height=48), 6)).shape == (64, 48, 3)


def test_anh_den_trang_van_co_ba_kenh():
    gray = cv2.imencode(".jpg", np.full((40, 40), 90, dtype=np.uint8))[1].tobytes()
    assert images.decode(gray).shape == (40, 40, 3)


def test_du_lieu_thua_sau_anh_van_doc_duoc():
    assert images.decode(photo() + b"du lieu cua hang dien thoai").shape == (48, 64, 3)


def test_anh_cut_nhung_co_anh_thu_nho_trong_exif():
    whole = with_exif_orientation(photo(width=300, height=200), 1, thumbnail=photo(width=16, height=16))
    images.decode(whole)
    with pytest.raises(images.InvalidImageError):
        images.decode(whole[: len(whole) - 2000])


@pytest.mark.parametrize("extension", [".png", ".jpg"])
def test_chan_anh_bung_ra_qua_lon(extension):
    bomb = cv2.imencode(extension, np.zeros((9000, 9000), dtype=np.uint8))[1].tobytes()
    assert len(bomb) < 2 * 1024 * 1024
    with pytest.raises(images.InvalidImageError):
        images.decode(bomb)
