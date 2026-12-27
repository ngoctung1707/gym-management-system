"""Đọc ảnh từ bộ nhớ. Không ghi tệp nào ra đĩa."""

import cv2
import numpy as np

MAX_SIDE = 1280
# Chặn ảnh nhỏ về dung lượng nhưng bung ra hàng trăm triệu điểm ảnh. Đủ cho ảnh 50 MP của điện thoại.
MAX_PIXELS = 55_000_000

_JPEG_START = b"\xff\xd8\xff"
# Các đoạn SOF, chứa kích thước ảnh.
_JPEG_SIZE_MARKERS = set(range(0xC0, 0xD0)) - {0xC4, 0xC8, 0xCC}
_PNG_START = b"\x89PNG\r\n\x1a\n"


class InvalidImageError(Exception):
    """Không phải JPEG, PNG; tệp hỏng, thiếu phần cuối; hoặc kích thước quá lớn."""


def decode(data: bytes) -> np.ndarray:
    """Ảnh BGR đã xoay theo EXIF, cạnh dài không quá MAX_SIDE."""
    if not _is_supported(data):
        raise InvalidImageError
    try:
        image = cv2.imdecode(np.frombuffer(data, dtype=np.uint8), cv2.IMREAD_COLOR)
    except cv2.error:
        raise InvalidImageError from None
    if image is None:
        raise InvalidImageError
    scale = MAX_SIDE / max(image.shape[:2])
    if scale < 1:
        image = cv2.resize(image, None, fx=scale, fy=scale, interpolation=cv2.INTER_AREA)
    return image


def _is_supported(data: bytes) -> bool:
    """Kiểm tra kích thước trước khi giải mã. Tệp hỏng hoặc bị cắt ngang do OpenCV phát hiện."""
    if data.startswith(_PNG_START):
        return int.from_bytes(data[16:20]) * int.from_bytes(data[20:24]) <= MAX_PIXELS
    return data.startswith(_JPEG_START) and _jpeg_pixels(data) <= MAX_PIXELS


def _jpeg_pixels(data: bytes) -> int:
    # Đi qua từng đoạn đầu tệp để không nhầm với ảnh thu nhỏ trong EXIF.
    position = 2
    while position + 9 <= len(data) and data[position] == 0xFF:
        marker = data[position + 1]
        if marker == 0xFF:
            position += 1
            continue
        if marker in _JPEG_SIZE_MARKERS:
            height = int.from_bytes(data[position + 5 : position + 7])
            width = int.from_bytes(data[position + 7 : position + 9])
            return height * width
        position += 2 + int.from_bytes(data[position + 2 : position + 4])
    return 0
