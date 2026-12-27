"""Phát hiện khuôn mặt và tính vector bằng InsightFace, chạy trên CPU."""

import os
import threading
from dataclasses import dataclass

import numpy as np

from app import images, quality

MODEL_NAME = "insightface/buffalo_l/w600k_r50"
MODEL_DIR = os.environ.get("FACE_MODEL_DIR", "models/buffalo_l")


@dataclass(frozen=True)
class Analysis:
    face_count: int
    embedding: np.ndarray | None = None
    quality: float | None = None


class FaceEngine:
    model_name = MODEL_NAME

    def __init__(self, model_dir: str = MODEL_DIR) -> None:
        # Kiểm tra trước, nếu không InsightFace tự tải mô hình về khi thiếu thư mục.
        if not os.path.isdir(model_dir):
            raise FileNotFoundError(f"Chưa có mô hình ở {model_dir}, chạy: python -m tools.download_models")
        import onnxruntime
        from insightface.app import FaceAnalysis

        # Hai mô hình có hai nhóm luồng riêng. Để mặc định thì nhóm rảnh vẫn chiếm CPU, chậm hơn gấp đôi.
        session_options = onnxruntime.SessionOptions()
        session_options.add_session_config_entry("session.intra_op.allow_spinning", "0")
        analysis = FaceAnalysis(
            name=model_dir,
            allowed_modules=["detection", "recognition"],
            providers=["CPUExecutionProvider"],
            sess_options=session_options,
        )
        analysis.prepare(ctx_id=-1)
        self._detector = analysis.models["detection"]
        self._recognizer = analysis.models["recognition"]
        # Mỗi lần suy luận đã dùng nhiều nhân CPU, chạy chồng nhau chỉ làm chậm cả hai.
        self._lock = threading.Lock()
        self._warm_up()

    def analyze(self, image: np.ndarray) -> Analysis:
        from insightface.utils import face_align

        with self._lock:
            boxes, landmarks = self._detector.detect(image)
            if len(boxes) != 1:
                return Analysis(face_count=len(boxes))
            aligned = face_align.norm_crop(image, landmark=landmarks[0], image_size=112)
            vector = self._recognizer.get_feat(aligned).flatten()
        left, top, right, bottom = boxes[0][:4]
        return Analysis(
            face_count=1,
            embedding=vector / np.linalg.norm(vector),
            quality=quality.score(aligned, float(min(right - left, bottom - top))),
        )

    def analyze_bytes(self, data: bytes) -> Analysis:
        return self.analyze(images.decode(data))

    def _warm_up(self) -> None:
        """Lần suy luận đầu chậm hơn hẳn: chạy trước để người check-in đầu tiên không phải chờ."""
        self._detector.detect(np.zeros((640, 640, 3), dtype=np.uint8))
        self._recognizer.get_feat(np.zeros((112, 112, 3), dtype=np.uint8))
