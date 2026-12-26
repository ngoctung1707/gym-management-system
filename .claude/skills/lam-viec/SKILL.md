---
name: lam-viec
description: Thực hiện một việc trong docs/07-ke-hoach-hien-thuc.md theo mã, ví dụ T1-09
argument-hint: [mã việc]
disable-model-invocation: true
---

Thực hiện việc **$0**. Không làm việc khác, không làm trước phần của việc sau.

## Bước 1. Chuẩn bị, chưa viết mã

1. Tìm `$0` trong `docs/07-ke-hoach-hien-thuc.md`: nội dung, Use Case, việc phụ thuộc. Không có mã này thì dừng và báo.
2. Xem `docs/tien-do.md`. Việc phụ thuộc chưa xong thì dừng và báo.
3. Với mỗi Use Case của việc, đọc đúng phần liên quan, không đọc cả file:
   - `docs/07-ke-hoach-hien-thuc.md`: tiêu chí nghiệm thu.
   - `docs/04-api.yaml`: tìm `UC-<mã>` trong `x-use-cases`, rồi đọc schema được dùng.
   - `docs/06-anh-xa-giao-dien.md`: các màn gọi những endpoint đó, nhất là cột "Lưu ý".
   - `docs/05-thuat-toan.md`: mục thuật toán liên quan và tên file ca kiểm thử.
   - Baseline: các BR được nhắc tới.
4. Trình bày ngắn gọn:
   - Phạm vi sẽ làm và phần để lại cho việc khác.
   - File sẽ tạo, sửa.
   - Kiểm thử sẽ viết.
   - Chỗ tài liệu mâu thuẫn hoặc chưa rõ.

**Dừng ở đây và chờ người dùng đồng ý.**

## Bước 2. Hiện thực

1. Tạo nhánh `$0` từ nhánh chính nếu chưa có.
2. Viết kiểm thử trước, rồi viết mã theo các quy tắc trong `CLAUDE.md`.
3. Chạy kiểm thử của phần vừa sửa, sau đó chạy toàn bộ kiểm thử của phần đó (backend, web hoặc mobile).

## Bước 3. Kết thúc

1. Đối chiếu từng tiêu chí nghiệm thu: đạt, chưa đạt, hoặc cần thử tay. Chỉ ghi "đạt" khi có kiểm thử hoặc lệnh đã chạy chứng minh.
2. Cập nhật dòng `$0` trong `docs/tien-do.md`.
3. Commit theo mẫu `$0: mô tả ngắn`. Không push.
4. Liệt kê những bước người dùng cần thử tay.
