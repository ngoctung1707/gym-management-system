"""Đo độ tương đồng khuôn mặt và thời gian xử lý trên một thư mục ảnh thử.

Mỗi người một thư mục con, mỗi thư mục từ hai ảnh JPEG hoặc PNG:
    anh-thu/nguoi-1/1.jpg, anh-thu/nguoi-1/2.jpg, anh-thu/nguoi-2/1.jpg, ...

Chạy: python -m tools.measure <thư mục ảnh>
Chỉ in số tổng hợp, không in tên người, tên tệp hay vector. Không ghi tệp nào.
"""

import argparse
import sys
import time
from dataclasses import dataclass
from pathlib import Path

import numpy as np

from app.engine import FaceEngine
from app.images import InvalidImageError
from app.quality import MIN_QUALITY

EXTENSIONS = {".jpg", ".jpeg", ".png"}
FALSE_ACCEPT_RATES = (0.01, 0.001, 0.0001)


@dataclass(frozen=True)
class Similarities:
    same: np.ndarray
    different: np.ndarray


def similarities(vectors: np.ndarray, people: np.ndarray) -> Similarities:
    """Mọi cặp ảnh, mỗi cặp tính một lần."""
    matrix = vectors @ vectors.T
    first, second = np.triu_indices(len(vectors), k=1)
    scores = matrix[first, second]
    same = people[first] == people[second]
    return Similarities(same=scores[same], different=scores[~same])


def threshold_for(different: np.ndarray, rate: float) -> float | None:
    """Ngưỡng nhỏ nhất để tỉ lệ cặp khác người đạt ngưỡng (>=) không quá rate. None khi quá ít cặp để kết luận."""
    allowed = int(len(different) * rate)
    if allowed == 0:
        return None
    return float(np.nextafter(np.sort(different)[-allowed - 1], np.inf, dtype=different.dtype))


def main(arguments: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Đo ngưỡng nhận diện khuôn mặt")
    parser.add_argument("folder", type=Path, help="thư mục ảnh, mỗi người một thư mục con")
    parser.add_argument("--threshold", type=float, default=0.45, help="ngưỡng đang dùng, để báo tỉ lệ nhầm")
    options = parser.parse_args(arguments)
    if not options.folder.is_dir():
        parser.error("không có thư mục ảnh này")

    engine = FaceEngine()
    vectors, people, times, qualities = [], [], [], []
    skipped = {"ảnh hỏng": 0, "không có mặt": 0, "nhiều hơn một mặt": 0}
    folders = sorted(path for path in options.folder.iterdir() if path.is_dir())
    for person, folder in enumerate(folders):
        for path in sorted(folder.iterdir()):
            if path.suffix.lower() not in EXTENSIONS:
                continue
            data = path.read_bytes()
            started = time.perf_counter()
            try:
                analysis = engine.analyze_bytes(data)
            except InvalidImageError:
                skipped["ảnh hỏng"] += 1
                continue
            times.append((time.perf_counter() - started) * 1000)
            if analysis.face_count != 1:
                skipped["không có mặt" if analysis.face_count == 0 else "nhiều hơn một mặt"] += 1
                continue
            vectors.append(analysis.embedding)
            people.append(person)
            qualities.append(analysis.quality)

    print(f"Mô hình: {engine.model_name}")
    print(f"Người: {len(set(people))}, ảnh dùng được: {len(vectors)}")
    print("Bỏ qua: " + ", ".join(f"{reason} {count}" for reason, count in skipped.items()))
    if times:
        print(f"Thời gian mỗi ảnh: trung bình {np.mean(times):.0f} ms, lớn nhất {np.max(times):.0f} ms")
    if not vectors:
        print("Không có ảnh nào dùng được.")
        return 1
    low = sum(value < MIN_QUALITY for value in qualities)
    print(f"Chất lượng: trung vị {np.median(qualities):.2f}, bị coi là kém {low}/{len(qualities)}")

    result = similarities(np.array(vectors), np.array(people))
    _print_group("Cùng người", result.same)
    _print_group("Khác người", result.different)
    if not len(result.same) or not len(result.different):
        print("Cần ít nhất hai người và một người có hai ảnh để so sánh.")
        return 1

    print(f"Trung bình cùng người cao hơn khác người: {'có' if result.same.mean() > result.different.mean() else 'KHÔNG'}")
    print(f"Cặp cùng người thấp nhất cao hơn cặp khác người cao nhất: "
          f"{'có' if result.same.min() > result.different.max() else 'không'}")
    _print_rates("Ngưỡng đang dùng", options.threshold, result)
    for rate in FALSE_ACCEPT_RATES:
        threshold = threshold_for(result.different, rate)
        if threshold is None:
            print(f"Nhận nhầm tối đa {rate:.2%}: cần ít nhất {round(1 / rate)} cặp khác người")
        else:
            _print_rates(f"Nhận nhầm tối đa {rate:.2%}", threshold, result)
    return 0


def _print_group(name: str, scores: np.ndarray) -> None:
    if len(scores):
        print(f"{name}: {len(scores)} cặp, thấp nhất {scores.min():.3f}, trung bình {scores.mean():.3f}, "
              f"cao nhất {scores.max():.3f}")
    else:
        print(f"{name}: 0 cặp")


def _print_rates(name: str, threshold: float, result: Similarities) -> None:
    print(f"{name} {threshold:.3f}: nhận nhầm người khác {np.mean(result.different >= threshold):.3%}, "
          f"từ chối nhầm đúng người {np.mean(result.same < threshold):.3%}")


if __name__ == "__main__":
    # Cửa sổ lệnh của Windows thường không dùng UTF-8, in tiếng Việt sẽ lỗi.
    sys.stdout.reconfigure(encoding="utf-8")
    sys.exit(main())
