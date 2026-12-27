import subprocess
import sys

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


def black(extension: str, height: int, width: int) -> bytes:
    return cv2.imencode(extension, np.zeros((height, width), dtype=np.uint8))[1].tobytes()


def sof_position(jpeg: bytes) -> int:
    return jpeg.index(b"\xff\xc0")


def before_size(jpeg: bytes, extra: bytes) -> bytes:
    position = sof_position(jpeg)
    return jpeg[:position] + extra + jpeg[position:]


# Đoạn SOF giả ghi 1x1: đọc FF 01 như đoạn có độ dài thì nhảy tới đây thay vì kích thước thật.
FAKE_SIZE = b"\xff\xc0\x00\x0b\x08\x00\x01\x00\x01\x01\x01\x11\x00"
FF01_THEN_FAKE_SIZE = b"\xff\x01" + b"\xff\xfe" + (len(FAKE_SIZE) + 2).to_bytes(2) + FAKE_SIZE


@pytest.fixture
def no_decoding(monkeypatch):
    def fail(*arguments):
        pytest.fail("Ảnh phải bị từ chối trước khi giải mã")

    monkeypatch.setattr(images.cv2, "imdecode", fail)


@pytest.fixture(scope="module")
def bombs() -> dict[str, bytes]:
    """Dưới 2 MB nhưng bung ra 81 triệu điểm ảnh."""
    bombs = {extension: black(extension, 9000, 9000) for extension in (".jpg", ".png")}
    assert all(len(bomb) < 2 * 1024 * 1024 for bomb in bombs.values())
    return bombs


@pytest.mark.parametrize("extension", [".png", ".jpg"])
def test_chan_anh_bung_ra_qua_lon(extension, bombs, no_decoding):
    with pytest.raises(images.InvalidImageError):
        images.decode(bombs[extension])


@pytest.mark.parametrize(
    "extra",
    [b"\x00", b"thua", b"\xff\x00", b"\xff\x01", FF01_THEN_FAKE_SIZE, b"\xff\xd0", b"\xff\xfe\x00\x00"],
    ids=["mot-byte", "nhieu-byte", "ff00", "ff01", "ff01-kich-thuoc-gia", "rst0", "do-dai-0"],
)
def test_khong_doc_duoc_kich_thuoc_jpeg_thi_khong_giai_ma(extra, bombs, no_decoding):
    with pytest.raises(images.InvalidImageError):
        images.decode(before_size(bombs[".jpg"], extra))


@pytest.mark.parametrize("offset", [5, 7], ids=["cao-0", "rong-0"])
def test_kich_thuoc_jpeg_bang_0_thi_khong_giai_ma(offset, no_decoding):
    data = bytearray(photo())
    start = sof_position(data) + offset
    data[start : start + 2] = bytes(2)
    with pytest.raises(images.InvalidImageError):
        images.decode(bytes(data))


@pytest.mark.parametrize("start", [16, 20], ids=["rong-0", "cao-0"])
def test_kich_thuoc_png_bang_0_thi_khong_giai_ma(start, no_decoding):
    data = photo(".png")
    with pytest.raises(images.InvalidImageError):
        images.decode(data[:start] + bytes(4) + data[start + 4 :])


def test_png_khong_bat_dau_bang_ihdr_hoac_qua_ngan_thi_khong_giai_ma(bombs, no_decoding):
    extra_chunk = b"\x00\x00\x00\x08tEXt" + b"\x00\x00\x00\x01" * 2 + bytes(4)
    for data in (bombs[".png"][:8] + extra_chunk + bombs[".png"][8:], photo(".png")[:23]):
        with pytest.raises(images.InvalidImageError):
            images.decode(data)


def test_jpeg_hop_le_co_byte_dem_va_doan_phu_van_qua():
    """Chuẩn JPEG cho phép lặp FF trước mã đoạn; đoạn chú thích có thể chứa chuỗi giống SOF."""
    comment = b"\xff\xfe" + (len(FAKE_SIZE) + 2).to_bytes(2) + FAKE_SIZE
    assert images.decode(before_size(photo(), b"\xff\xff" + comment)).shape == (48, 64, 3)


def test_jpeg_luy_tien_van_qua():
    pixels = np.full((48, 64, 3), 90, dtype=np.uint8)
    data = cv2.imencode(".jpg", pixels, [cv2.IMWRITE_JPEG_PROGRESSIVE, 1])[1].tobytes()
    assert b"\xff\xc2" in data
    assert images.decode(data).shape == (48, 64, 3)


@pytest.mark.parametrize("extension", [".png", ".jpg"])
def test_opencv_chan_dung_gioi_han_khi_bo_qua_lop_thu_nhat(extension, monkeypatch):
    monkeypatch.setattr(images, "_pixels", lambda data: 1)
    assert 11_000 * 5_000 == images.MAX_PIXELS
    assert images.decode(black(extension, 5_000, 11_000)).shape == (582, 1280, 3)
    with pytest.raises(images.InvalidImageError):
        images.decode(black(extension, 5_001, 11_000))


@pytest.mark.parametrize(
    "modules", ["app.main", "app.engine", "tools.measure", "app, insightface.app"], ids=lambda modules: modules
)
def test_dat_gioi_han_opencv_truoc_lan_nap_dau_tien(modules, bombs):
    """Chạy tiến trình riêng: OpenCV chỉ đọc giới hạn một lần lúc nạp, đặt muộn thì không có tác dụng."""
    code = (
        f"import {modules}\n"
        "import sys, cv2, numpy as np\n"
        "data = np.frombuffer(sys.stdin.buffer.read(), dtype=np.uint8)\n"
        "try:\n"
        "    image = cv2.imdecode(data, cv2.IMREAD_COLOR)\n"
        "except cv2.error:\n"
        "    image = None\n"
        "print('CHAN' if image is None else 'DA GIAI MA')\n"
    )
    result = subprocess.run([sys.executable, "-c", code], input=bombs[".jpg"], capture_output=True)
    assert result.stdout.split() == [b"CHAN"], result.stderr.decode(errors="replace")


@pytest.mark.parametrize("failure", ["tra None", "nem cv2.error"])
def test_opencv_khong_giai_ma_duoc(failure, monkeypatch):
    def imdecode(*arguments):
        if failure == "nem cv2.error":
            raise cv2.error("loi")

    monkeypatch.setattr(images.cv2, "imdecode", imdecode)
    with pytest.raises(images.InvalidImageError):
        images.decode(photo())


@pytest.mark.parametrize("size", [(4, 20_000), (20_000, 4), (1, 640), (10, 1001)])
def test_anh_qua_det(size):
    """Cạnh ngắn thu về 0 điểm ảnh thì cv2.resize ném cv2.error, ở đây hoặc trong bộ dò mặt."""
    with pytest.raises(images.InvalidImageError):
        images.decode(black(".png", *size))


def test_cv2_error_khi_thu_nho(monkeypatch):
    def resize(*arguments, **options):
        raise cv2.error("loi")

    monkeypatch.setattr(images.cv2, "resize", resize)
    with pytest.raises(images.InvalidImageError):
        images.decode(photo(width=2560, height=1000))
