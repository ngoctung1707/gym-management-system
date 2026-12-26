---
name: nghiem-thu
description: Kiểm tra độc lập một việc đã làm xong so với tiêu chí nghiệm thu, ví dụ T1-09
argument-hint: [mã việc]
disable-model-invocation: true
---

Kiểm tra việc **$0** như người chưa từng viết phần mã này. Chỉ đọc và chạy kiểm thử, **không sửa mã**.

1. Đọc việc `$0` và tiêu chí nghiệm thu trong `docs/07-ke-hoach-hien-thuc.md`.
2. Xem thay đổi của nhánh so với nhánh chính.
3. Tự chạy kiểm thử, không dựa vào kết quả ghi trong `docs/tien-do.md`.
4. Kiểm từng mục:
   - Từng tiêu chí nghiệm thu, kèm bằng chứng (tên kiểm thử, file và dòng).
   - Đường dẫn, trường, mã lỗi, permission khớp `docs/04-api.yaml`.
   - Có kiểm tra quyền sở hữu dữ liệu; dữ liệu của người khác trả 404.
   - Các quy tắc bắt buộc trong `CLAUDE.md`, nhất là 3, 5, 11, 12, 16.
   - Có phần nào vượt phạm vi việc hoặc thuộc danh sách "Không làm".
5. Trả về bảng: tiêu chí, kết quả (đạt, chưa đạt, cần thử tay), bằng chứng. Sau đó liệt kê lỗi theo mức nghiêm trọng, kèm cách sửa đề xuất.
