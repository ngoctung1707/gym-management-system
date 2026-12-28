"""Tải hai mô hình cần dùng của buffalo_l lúc build ảnh Docker. Sai mã SHA-256 thì dừng.

Chạy: python -m tools.download_models [thư mục đích]
Mô hình chỉ được dùng cho nghiên cứu phi thương mại.
"""

import hashlib
import sys
import tempfile
import urllib.request
import zipfile
from pathlib import Path

URL = "https://github.com/deepinsight/insightface/releases/download/model-zoo/buffalo_l.zip"
# Ba tệp còn lại trong gói (tuổi, giới tính, điểm mốc chi tiết) không dùng.
FILES = {
    "det_10g.onnx": "5838f7fe053675b1c7a08b633df49e7af5495cee0493c7dcf6697200b85b5b91",
    "w600k_r50.onnx": "4c06341c33c2ca1f86781dab0e829f88ad5b64be9fba56e56bc9ebdefc619e43",
}


def main(target: Path) -> None:
    if all(_matches(target / name, digest) for name, digest in FILES.items()):
        print("Đã có đủ mô hình")
        return
    target.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryFile() as archive:
        print("Đang tải", URL, flush=True)
        with urllib.request.urlopen(URL, timeout=60) as response:
            while chunk := response.read(1024 * 1024):
                archive.write(chunk)
        with zipfile.ZipFile(archive) as package:
            for name, digest in FILES.items():
                content = package.read(name)
                if hashlib.sha256(content).hexdigest() != digest:
                    raise SystemExit(f"{name} sai mã SHA-256, không dùng")
                (target / name).write_bytes(content)
    print("Đã lưu", ", ".join(FILES), "vào", target)


def _matches(path: Path, digest: str) -> bool:
    return path.is_file() and hashlib.sha256(path.read_bytes()).hexdigest() == digest


if __name__ == "__main__":
    # Cửa sổ lệnh của Windows thường không dùng UTF-8, in tiếng Việt sẽ lỗi.
    sys.stdout.reconfigure(encoding="utf-8")
    main(Path(sys.argv[1] if len(sys.argv) > 1 else "models/buffalo_l"))
