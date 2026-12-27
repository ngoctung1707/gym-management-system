# Kết quả đo nhận diện khuôn mặt (T0-07)

Đo ngày 27/12/2026 bằng `python -m tools.measure`. Mô hình `insightface/buffalo_l/w600k_r50`, chạy trên CPU (16 luồng).

**Giới hạn:** ảnh lấy từ LFW, bộ ảnh công khai dùng cho nghiên cứu, phần lớn là người nổi tiếng phương Tây trong ảnh báo chí. Kết quả **không** đại diện cho webcam ở quầy và hội viên Việt Nam. Chỉ chốt ngưỡng sau khi đo lại với 5–10 người đồng ý chụp.

## Độ tương đồng

150 người, mỗi người 3 ảnh. 350 ảnh dùng được; 100 ảnh bị bỏ vì có hơn một khuôn mặt.

| Nhóm | Số cặp | Thấp nhất | Trung bình | Cao nhất |
|---|---|---|---|---|
| Cùng người | 274 | 0,398 | 0,685 | 0,914 |
| Khác người | 60.801 | −0,248 | 0,005 | 0,302 |

| Ngưỡng | Nhận nhầm người khác | Từ chối nhầm đúng người |
|---|---|---|
| 0,450 (đang dùng trong CSDL) | 0,000% | 1,095% |
| 0,240 | 0,010% | 0,000% |
| 0,203 | 0,099% | 0,000% |

Giữ 0,45 cho tới khi có số đo thật. Nếu webcam hay từ chối đúng người thì hạ dần, không hạ dưới 0,35 khi chưa có thêm số liệu: mức cao nhất của cặp khác người ở đây là 0,302, và khi check-in một khuôn mặt được so với mọi hội viên chứ không chỉ một người.

## Thời gian xử lý mỗi ảnh

| Nơi đo | Số ảnh | Trung bình | Lớn nhất |
|---|---|---|---|
| Trong Docker, chỉ phần mô hình, cấu hình hiện tại | 28, đo hai lượt | 127–129 ms | 150 ms |
| Trong Docker, cấu hình mặc định của onnxruntime (đã bỏ) | 450 | 252 ms | 464 ms |
| Windows, cả đọc ảnh | 450 | 169 ms | 200 ms |
| Windows, `/embed` qua HTTP | 40 | 170 ms | 212 ms |
| Windows, `/enroll-check` (3 ảnh) | 2 | khoảng 550 ms | |

Thấp hơn mốc 1 giây ở 07 mục 11, nên giữ `buffalo_l`. Cấu hình hiện tại tắt chế độ chờ quay vòng (`allow_spinning`) của onnxruntime.

## Điểm chất lượng

`quality` là tiêu chí kém nhất trong bốn: cỡ mặt, độ nét, quá tối, quá sáng. Dưới 0,5 là `lowQuality`. Mức độ nét chọn bằng cách làm mờ ảnh của 24 người rồi so với một ảnh khác của chính họ:

| Mức mờ (sigma) | 0 | 1 | 2 | 3 | 4 | 5 |
|---|---|---|---|---|---|---|
| Độ tương đồng trung vị | 0,69 | 0,69 | 0,67 | 0,57 | 0,50 | 0,38 |
| Độ nét trung vị | 326 | 106 | 38 | 22 | 17 | 15 |

Mốc 0,5 đặt ở độ nét 50. Ảnh nhòe do chuyển động theo một chiều có thể vẫn lọt qua.
