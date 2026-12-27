import os
import subprocess
import sys

import numpy as np
import pytest
from conftest import FakeEngine, one_face, photo

from app.engine import Analysis
from tools import measure


def test_moi_cap_tinh_mot_lan():
    vectors = np.array([[1, 0], [0.6, 0.8], [0, 1]], dtype=np.float32)

    result = measure.similarities(vectors, np.array([0, 0, 1]))

    assert result.same == pytest.approx([0.6])
    assert sorted(result.different) == pytest.approx([0, 0.8])


def test_nguong_theo_ti_le_nhan_nham():
    different = np.arange(1000, dtype=np.float32) / 1000

    threshold = measure.threshold_for(different, 0.01)

    assert np.sum(different >= threshold) == 10
    assert measure.threshold_for(different, 0.0001) is None


def test_in_ket_qua_khong_lo_ten(tmp_path, monkeypatch, capsys):
    for person in ("Nguyen Van A", "Tran Thi B"):
        (tmp_path / person).mkdir()
        for name in ("mot.jpg", "hai.JPG"):
            (tmp_path / person / name).write_bytes(photo())
    (tmp_path / "Tran Thi B" / "hong.png").write_bytes(b"hong")
    (tmp_path / "Tran Thi B" / "ghi-chu.txt").write_text("bo qua")
    (tmp_path / "Tran Thi B" / "nhom.jpg").write_bytes(photo())
    engine = FakeEngine()
    # Thứ tự tên tệp: hai.JPG, mot.jpg của A; hai.JPG, mot.jpg, nhom.jpg của B.
    engine.results = [one_face(1, 0), one_face(1, 0.1), one_face(0, 1), one_face(0.1, 1), Analysis(face_count=3)]
    monkeypatch.setattr(measure, "FaceEngine", lambda: engine)

    assert measure.main([str(tmp_path)]) == 0

    output = capsys.readouterr().out
    assert "Người: 2, ảnh dùng được: 4" in output
    assert "ảnh hỏng 1, không có mặt 0, nhiều hơn một mặt 1" in output
    assert "Cùng người: 2 cặp" in output
    assert "Khác người: 4 cặp" in output
    assert "Thời gian mỗi ảnh: trung bình" in output and "lớn nhất" in output
    assert "Trung bình cùng người cao hơn khác người: có" in output
    for secret in ("Nguyen", "Tran", "mot.jpg", "nhom"):
        assert secret not in output


def test_thu_muc_khong_co_anh_dung_duoc(tmp_path, monkeypatch, capsys):
    monkeypatch.setattr(measure, "FaceEngine", FakeEngine)
    assert measure.main([str(tmp_path)]) == 1
    assert "Không có ảnh nào dùng được" in capsys.readouterr().out


@pytest.mark.parametrize("tool", ["measure", "download_models"])
def test_in_tieng_viet_khi_cua_so_lenh_khong_dung_utf8(tool, tmp_path):
    """Không có mô hình, không có mạng: chỉ cần dừng vì lý do khác chứ không phải vì bảng mã."""
    result = subprocess.run(
        [sys.executable, "-m", f"tools.{tool}", str(tmp_path / "thu")],
        capture_output=True,
        env={**os.environ, "PYTHONIOENCODING": "cp1252", "https_proxy": "http://127.0.0.1:1"},
    )
    assert result.returncode != 0
    assert b"UnicodeEncodeError" not in result.stderr
