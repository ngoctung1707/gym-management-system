# Kết quả thử kết nối (T0-08)

Cập nhật 31/12/2026. Cách chạy: mục "Thử kết nối VNPay, Gemini, email" trong [README.md](../README.md). File này không ghi khóa, tên miền tunnel hay địa chỉ email.

| Phần | Kết quả | Ngày giờ | Thời gian phản hồi | Ghi chú |
|---|---|---|---|---|
| VNPay: tạo URL, trang thanh toán mở được | đạt | 28/12/2026, 16:03 | 8 ms (chỉ phần tạo URL) | Đơn 10.000 đồng, trả bằng thẻ thử NCB |
| VNPay: gọi thử vào backend qua ngrok | đạt | 28/12/2026, khoảng 16:02 | 1.509 ms | Gọi thẳng vào máy, không qua ngrok: 43 ms |
| VNPay: IPN tới backend qua tunnel, đúng chữ ký | đạt | 28/12/2026, 16:03–16:08 | không đo | `vnp_ResponseCode 00`, `vnp_TransactionStatus 00`. Địa chỉ IPN đã khai với VNPay là đúng |
| Gemini: JSON đúng schema ở 05 mục 7.3 | đạt | 28/12/2026, 16:00 | 2.100 ms | Mô hình `gemini-3.5-flash-lite` |
| Gemini: đọc được phản hồi khi gửi header `Api-Revision: 2026-05-20` | đạt | 28/12/2026, 16:00 | như trên | Giữ header |
| Email: gửi được và thấy trong hộp thư | đạt | 28/12/2026, 16:00 | 4.050 ms (tới khi máy chủ thư nhận) | Người dùng xác nhận đã thấy thư |

Bảng trên: mỗi phần thử một lần, bằng `scripts/thu-ket-noi.ps1` do người dùng chạy trên laptop. Thời gian trên chỉ để tham khảo, chưa đủ để kết luận về độ ổn định.

## Gemini với dữ liệu cỡ thật (31/12/2026, 20:04)

Người dùng chạy `thu-ket-noi.ps1 -Phan gemini`: 8 lần, mỗi lần gửi 18.093–27.858 ký tự.

| Nhanh nhất | Giữa | Chậm nhất | Quá 20 giây | Hợp lệ ngay |
|---|---|---|---|---|
| 2,2 giây | 2,9 giây | 4,1 giây | 0 | 7/8 |

Lần bị `PlanValidator` loại: Toàn thân 3 buổi, mới bắt đầu, 45 phút (`INVALID_TARGET` 1 lỗi, `DURATION_EXCEEDED` 2 lỗi). Mẫu mới có 8 lần ở một thời điểm, cần đo lại trước buổi trình diễn.

## Đã biết trước lần thử

- Script `kiem-tra-khoa.ps1` (không phải backend) đã nhận JSON từ `gemini-3.5-flash-lite` sau 1,3 giây; `gemini-3.8-flash` trả 503. Script này không gửi `Api-Revision`.
- Với khóa giả, backend trong Docker trả 97 khi sai chữ ký, 01 khi đúng chữ ký, và script phát hiện được khi khóa của backend lệch với `.env`.

## Hành vi cần nhớ khi thử VNPay

- Chưa có giao dịch để tra nên IPN đúng chữ ký vẫn trả 01. VNPay gọi lại tối đa 10 lần, cách 5 phút, cho tới khi tắt tunnel.
- Trả tiền xong trình duyệt gặp trang 404, vì trang quay về làm ở T1-03.
