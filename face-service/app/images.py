"""Đọc ảnh từ bộ nhớ. Không ghi tệp nào ra đĩa."""

import cv2
import numpy as np

from app import MAX_PIXELS

MAX_SIDE = 1280
# Ảnh dẹt hơn 128 lần làm bộ dò mặt lỗi: có bước nó thu cạnh dài về 128, cạnh ngắn thành 0.
MAX_RATIO = 100

_JPEG_START = b"\xff\xd8\xff"
# Các đoạn SOF, chứa kích thước ảnh.
_JPEG_SIZE_MARKERS = set(range(0xC0, 0xD0)) - {0xC4, 0xC8, 0xCC}
# 00 không phải mã đoạn; 01 và D0-D9 đứng một mình, không có độ dài theo sau.
_JPEG_MARKERS_WITHOUT_LENGTH = {0x00, 0x01, *range(0xD0, 0xDA)}
_PNG_START = b"\x89PNG\r\n\x1a\n"


class InvalidImageError(Exception):
    """Không phải JPEG, PNG; tệp hỏng, thiếu phần cuối; quá lớn, quá dẹt hoặc không đọc được kích thước."""


def decode(data: bytes) -> np.ndarray:
    """Ảnh BGR đã xoay theo EXIF, cạnh dài không quá MAX_SIDE."""
    if not 0 < _pixels(data) <= MAX_PIXELS:
        raise InvalidImageError
    try:
        image = cv2.imdecode(np.frombuffer(data, dtype=np.uint8), cv2.IMREAD_COLOR)
        if image is None or max(image.shape[:2]) > MAX_RATIO * min(image.shape[:2]):
            raise InvalidImageError
        scale = MAX_SIDE / max(image.shape[:2])
        if scale < 1:
            image = cv2.resize(image, None, fx=scale, fy=scale, interpolation=cv2.INTER_AREA)
    except cv2.error:
        raise InvalidImageError from None
    return image


def _pixels(data: bytes) -> int:
    """Số điểm ảnh ghi trong đầu tệp. 0 khi không phải JPEG, PNG hoặc không đọc được kích thước."""
    if data.startswith(_JPEG_START):
        return _jpeg_pixels(data)
    if data.startswith(_PNG_START) and data[12:16] == b"IHDR" and len(data) >= 24:
        return int.from_bytes(data[16:20]) * int.from_bytes(data[20:24])
    return 0


def _jpeg_pixels(data: bytes) -> int:
    """Đi qua từng đoạn đầu tệp để không nhầm với ảnh thu nhỏ trong EXIF.

    Gặp cấu trúc lạ thì dừng, không đoán: thư viện giải mã bỏ qua byte thừa nên có thể đọc ra kích thước khác.
    """
    position = 2
    while position + 9 <= len(data) and data[position] == 0xFF:
        marker = data[position + 1]
        if marker == 0xFF:
            position += 1
            continue
        length = int.from_bytes(data[position + 2 : position + 4])
        if marker in _JPEG_MARKERS_WITHOUT_LENGTH or length < 2:
            return 0
        if marker in _JPEG_SIZE_MARKERS:
            height = int.from_bytes(data[position + 5 : position + 7])
            width = int.from_bytes(data[position + 7 : position + 9])
            return height * width
        position += 2 + length
    return 0
