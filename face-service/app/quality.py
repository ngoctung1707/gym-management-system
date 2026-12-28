"""Điểm chất lượng ảnh khuôn mặt, từ 0 đến 1. Dưới MIN_QUALITY là ảnh mờ, thiếu sáng hoặc mặt quá nhỏ."""

import cv2
import numpy as np

MIN_QUALITY = 0.5

# Mỗi cặp: giá trị cho điểm MIN_QUALITY và giá trị cho điểm 1. Cách hiệu chỉnh: docs/ket-qua-do-khuon-mat.md
_FACE_SIZE = (50.0, 112.0)
_SHARPNESS = (50.0, 140.0)
_DARKNESS = (40.0, 80.0)
_BRIGHTNESS = (225.0, 190.0)


def score(aligned_face: np.ndarray, face_size: float) -> float:
    """Lấy tiêu chí kém nhất, vì một lỗi đủ làm hỏng ảnh.

    aligned_face: khuôn mặt BGR đã căn thẳng 112x112. face_size: cạnh ngắn của khung mặt, tính bằng điểm ảnh.
    """
    # Bỏ phần rìa: mặt sát mép ảnh thì rìa bị tô đen, tạo cạnh sắc khiến ảnh mờ trông như nét.
    gray = cv2.cvtColor(aligned_face, cv2.COLOR_BGR2GRAY)[16:104, 16:96]
    brightness = float(gray.mean())
    # Chia cho độ tương phản để ảnh tối nhưng nét không bị tính là mờ. Có mức sàn để không khuếch đại nhiễu.
    contrast = max(float(gray.std()), 20.0)
    sharpness = float(cv2.Laplacian(gray, cv2.CV_64F).var()) * (50.0 / contrast) ** 2
    return min(
        _scale(face_size, *_FACE_SIZE),
        _scale(sharpness, *_SHARPNESS),
        _scale(brightness, *_DARKNESS),
        _scale(-brightness, -_BRIGHTNESS[0], -_BRIGHTNESS[1]),
    )


def _scale(value: float, limit: float, good: float) -> float:
    result = MIN_QUALITY + (1 - MIN_QUALITY) * (value - limit) / (good - limit)
    return min(1.0, max(0.0, result))
