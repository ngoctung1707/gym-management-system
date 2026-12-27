import base64

import app  # noqa: F401, I001  Đặt giới hạn điểm ảnh của OpenCV, phải trước mọi lần nạp cv2.
import cv2
import numpy as np
import pytest
from fastapi.testclient import TestClient

from app import images
from app.engine import Analysis
from app.main import create_app


class FakeEngine:
    """Thay mô hình thật: trả lần lượt các kết quả đã đặt, ảnh vẫn được giải mã thật."""

    model_name = "mo-hinh-gia"

    def __init__(self) -> None:
        self.results: list[Analysis | Exception] = []

    def analyze_bytes(self, data: bytes) -> Analysis:
        images.decode(data)
        result = self.results.pop(0)
        if isinstance(result, Exception):
            raise result
        return result


def one_face(*values: float, quality: float = 0.9) -> Analysis:
    vector = np.zeros(512, dtype=np.float32)
    vector[: len(values)] = values
    return Analysis(face_count=1, embedding=vector / np.linalg.norm(vector), quality=quality)


def photo(extension: str = ".jpg", width: int = 64, height: int = 48) -> bytes:
    pixels = np.random.default_rng(7).integers(0, 255, (height, width, 3), dtype=np.uint8)
    return cv2.imencode(extension, pixels)[1].tobytes()


def encode(data: bytes) -> str:
    return base64.b64encode(data).decode()


@pytest.fixture
def engine() -> FakeEngine:
    return FakeEngine()


@pytest.fixture
def client(engine):
    with TestClient(create_app(lambda: engine), raise_server_exceptions=False) as client:
        yield client
