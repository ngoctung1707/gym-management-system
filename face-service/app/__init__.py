import os

# onnxruntime mặc định gửi dữ liệu sử dụng về Microsoft. Phải tắt trước khi thư viện được nạp.
os.environ["ORT_DISABLE_TELEMETRY"] = "1"
