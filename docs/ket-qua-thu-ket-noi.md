# Kết quả thử kết nối (T0-08)

Cập nhật 28/12/2026. Cách chạy: mục "Thử kết nối VNPay, Gemini, email" trong [README.md](../README.md). File này không ghi khóa, tên miền tunnel hay địa chỉ email.

| Phần | Kết quả | Ngày giờ | Thời gian phản hồi | Ghi chú |
|---|---|---|---|---|
| VNPay: tạo URL, trang thanh toán mở được | chưa thử | | | |
| VNPay: IPN tới backend qua tunnel, đúng chữ ký | chưa thử | | | |
| Gemini: JSON đúng schema ở 05 mục 7.3 | chưa thử | | | |
| Gemini: đọc được phản hồi khi gửi header `Api-Revision: 2026-05-20` | chưa thử | | | Không đọc được thì bỏ header này |
| Email: gửi được và thấy trong hộp thư | chưa thử | | | |

## Đã biết trước lần thử

- Script `kiem-tra-khoa.ps1` (không phải backend) đã nhận JSON từ `gemini-3.5-flash-lite` sau 1,3 giây; `gemini-3.8-flash` trả 503. Script này không gửi `Api-Revision`.
- Với khóa giả, backend trong Docker trả 97 khi sai chữ ký, 01 khi đúng chữ ký, và script phát hiện được khi khóa của backend lệch với `.env`.

## Hành vi cần nhớ khi thử VNPay

- Chưa có giao dịch để tra nên IPN đúng chữ ký vẫn trả 01. VNPay gọi lại tối đa 10 lần, cách 5 phút, cho tới khi tắt tunnel.
- Trả tiền xong trình duyệt gặp trang 404, vì trang quay về làm ở T1-03.
