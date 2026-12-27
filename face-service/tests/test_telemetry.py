import subprocess
import sys


def test_tat_gui_du_lieu_cua_onnxruntime_truoc_khi_nap():
    """Chạy tiến trình riêng, không có biến môi trường đặt sẵn, để thấy đúng thứ tự nạp."""
    code = (
        "import sys, os, app.engine;"
        "assert 'onnxruntime' not in sys.modules;"
        "assert os.environ['ORT_DISABLE_TELEMETRY'] == '1'"
    )
    subprocess.run([sys.executable, "-c", code], check=True, env=_environment_without_flag())


def _environment_without_flag() -> dict[str, str]:
    import os

    return {name: value for name, value in os.environ.items() if name != "ORT_DISABLE_TELEMETRY"}
