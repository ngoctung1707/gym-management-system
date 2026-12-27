import os

# onnxruntime mặc định gửi dữ liệu sử dụng về Microsoft. Phải tắt trước khi thư viện được nạp.
os.environ["ORT_DISABLE_TELEMETRY"] = "1"

# Chặn ảnh nhỏ về dung lượng nhưng bung ra hàng trăm triệu điểm ảnh. Đủ cho ảnh 50 MP của điện thoại.
MAX_PIXELS = 55_000_000
# Lớp chặn thứ hai, nằm trong OpenCV. Thư viện chỉ đọc biến này lúc được nạp, nên phải đặt trước mọi
# import cv2, kể cả import qua insightface.
os.environ["OPENCV_IO_MAX_IMAGE_PIXELS"] = str(MAX_PIXELS)
