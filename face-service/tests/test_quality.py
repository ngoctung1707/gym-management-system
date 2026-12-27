import cv2
import numpy as np
import pytest

from app import quality


@pytest.fixture
def face() -> np.ndarray:
    """Hoa văn có độ nét, độ sáng ở mức ảnh khuôn mặt bình thường."""
    noise = np.random.default_rng(3).normal(125, 40, (56, 56, 3))
    return cv2.resize(np.clip(noise, 0, 255).astype(np.uint8), (112, 112), interpolation=cv2.INTER_CUBIC)


def test_anh_tot(face):
    assert quality.score(face, 150) > 0.9


def test_anh_mo(face):
    assert quality.score(cv2.GaussianBlur(face, (0, 0), 5), 150) < quality.MIN_QUALITY


def test_vien_den_khong_lam_anh_mo_thanh_net(face):
    blurred = cv2.GaussianBlur(face, (0, 0), 5)
    blurred[:12] = 0
    assert quality.score(blurred, 150) < quality.MIN_QUALITY


@pytest.mark.parametrize(("alpha", "beta"), [(0.2, 0), (0.1, 235)], ids=["toi", "chay-sang"])
def test_anh_sai_do_sang(face, alpha, beta):
    assert quality.score(cv2.convertScaleAbs(face, alpha=alpha, beta=beta), 150) < quality.MIN_QUALITY


def test_mat_qua_nho(face):
    assert quality.score(face, 49) < quality.MIN_QUALITY <= quality.score(face, 51)


def test_anh_mot_mau_khong_loi():
    assert quality.score(np.full((112, 112, 3), 120, dtype=np.uint8), 150) < quality.MIN_QUALITY
