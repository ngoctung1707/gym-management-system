# Hệ thống quản lý phòng gym

Đồ án tốt nghiệp. Một người phát triển, chạy trên laptop bằng Docker Compose. Trả lời, ghi chú và tài liệu bằng **tiếng Việt**; tên trong mã bằng tiếng Anh theo đúng tài liệu.

## Tài liệu

| File trong `docs/` | Đọc khi |
|---|---|
| `baseline-v1.6-dau-vao-thiet-ke.md` | Cần biết quy tắc nghiệp vụ (BR-38 → BR-56), phạm vi, phần đã bỏ |
| `01-kien-truc.md` | Tạo module, sự kiện, transaction, bảo mật, tác vụ định kỳ |
| `02-mo-hinh-lop.md` | Tạo entity, enum, máy trạng thái |
| `03-co-so-du-lieu.dbml` | Tra nhanh bảng, khóa ngoại (chỉ để đọc) |
| `04-api.yaml` | Làm endpoint hoặc gọi API |
| `05-thuat-toan.md` | Xếp lịch, lùi lịch, chọn bài, dinh dưỡng, VNPay, CSV |
| `06-anh-xa-giao-dien.md` | Làm bất kỳ màn nào |
| `07-ke-hoach-hien-thuc.md` | Biết việc tiếp theo và tiêu chí nghiệm thu |
| `tien-do.md` | Trạng thái từng việc; cập nhật sau mỗi việc |

File lớn thì tìm đúng mục cần đọc, không đọc cả file.

**Khi tài liệu mâu thuẫn**, theo thứ tự: baseline → SQL trong `db/migration` → `04-api.yaml` → 05 → 01, 02 → 06, 07. Phát hiện mâu thuẫn hoặc chỗ chưa rõ thì **dừng và hỏi**, không tự chọn. Không đọc `docs/goc/` (đặc tả v1.4, phân tích v1.1, báo cáo Word): phần còn hiệu lực đã nằm trong các file trên.

## Cấu trúc

```
backend/       Java 21, Spring Boot 4.1.x, Maven, PostgreSQL 16, Flyway
  src/main/java/com/gym/<module>/{api,application,domain,infrastructure}
  src/main/resources/db/migration/   V1, V2, V3
  src/test/resources/ca-kiem-thu/    127 ca có đáp án
web/           Next.js 16, TypeScript, Tailwind, shadcn/ui, TanStack Query
mobile/        Flutter 3.50, Riverpod, go_router, dio
face-service/  Python 3.12, FastAPI, InsightFace
docs/
```

Module: `config identity profile membership payment checkin body exercise appointment plan chat notification report landing job`.

## Lệnh

| Việc | Lệnh |
|---|---|
| Chạy tất cả | `docker compose up --build` |
| Chạy kèm chế độ demo | Đặt `SPRING_PROFILES_ACTIVE=demo`, `DEMO_PASSWORD` trong `.env` rồi `docker compose up --build` |
| Kiểm thử backend | `cd backend && ./mvnw verify` |
| Chỉ thuật toán | `cd backend && ./mvnw test -Dgroups=algorithm` |
| Thử kết nối thật VNPay, Gemini, email (người dùng chạy, đọc `.env`) | `powershell -ExecutionPolicy Bypass -File .\scripts\thu-ket-noi.ps1` |
| Web | `cd web && npm run lint && npm run typecheck && npm test` |
| Mobile | `cd mobile && flutter analyze && flutter test` |
| Face Service | `cd face-service && pip install -r requirements-dev.txt && python -m pytest` |
| Sinh lại kiểu từ API | `./scripts/gen-api.sh` |

Các lệnh này do việc T0-01, T0-05 tạo ra. Đổi lệnh thì sửa bảng này.

## Quy tắc bắt buộc

**Kiến trúc**
1. Phụ thuộc một chiều `api → application → domain ← infrastructure`. Module khác chỉ gọi qua `<Module>Api` hoặc sự kiện. Ngoại lệ: `config` không có `ConfigApi`, module khác gọi thẳng `SettingService`, `GymCalendar`, `AuditService`, `FileStorage` ở gói gốc `com.gym.config`. Kiểm thử ranh giới module phải luôn xanh.
2. Lớp thuật toán là Java thuần: không Spring, không `Instant.now()`, không repository.
3. Lấy giờ qua bean `java.time.Clock` của module `config`. Cấm `LocalDate.now()`, `new Date()`, `now()` của SQL trong mã nghiệp vụ. Mọi entity tự gán `created_at`, `updated_at` từ `Clock`, không dựa vào `DEFAULT now()` của CSDL: cột đó không theo giờ giả lập. Ngoại lệ: phiên đăng nhập (mọi cột của `refresh_token`, hạn access token), giới hạn đăng nhập, mã OTP (mọi cột của `otp_code`, khoảng cách 60 giây và giới hạn 24 giờ khi gửi mã) và thời gian gửi VNPay dùng giờ thật qua `com.gym.config.RealTime`; lớp nào được dùng phải có tên trong `ModuleBoundaryTests`.
4. Đổi trạng thái chỉ qua phương thức của entity, không gán `status` từ service.
5. Không gọi Gemini, VNPay, FCM, SMTP, Face Service khi đang mở transaction.
6. Không trả entity ra ngoài API.

**Cơ sở dữ liệu**
7. Không sửa file migration đã chạy; thêm file `V4__…` trở đi. `ddl-auto=validate`.
8. Ràng buộc trong CSDL là lớp chặn cuối: bắt lỗi theo tên ràng buộc và đổi thành mã lỗi API, không để lộ lỗi SQL.

**API**
9. Đúng đường dẫn, tên trường, mã lỗi, permission trong `04-api.yaml`. Cần khác thì đề xuất sửa file đó trước.
10. Mỗi endpoint kiểm tra permission **và** quyền sở hữu dữ liệu. Permission khai báo bằng `@EndpointPermission` đúng giá trị `x-permission`, thiếu thì không ai gọi được. Dữ liệu của người khác trả 404.

**Quyền riêng tư và an toàn**
11. Không lưu, không ghi log ảnh khuôn mặt, vector, mật khẩu, token, nội dung chat, khóa bí mật.
12. Dữ liệu gửi Gemini chỉ gồm các trường ở 05 mục 7.3. Không có tên, SĐT, mã hội viên, chỉ số cơ thể, chấn thương.
13. Tài khoản dưới 18 tuổi không đăng nhập, không dùng AI (BR-49, BR-50). Tuổi tính ở backend.
14. Mọi màn có kế hoạch hoặc đánh giá thể trạng phải có tuyên bố miễn trừ.
15. Khóa bí mật chỉ nằm trong `.env`. Thêm biến mới thì thêm vào `.env.example` với giá trị giả.

**Kiểm thử**
16. Không sửa `ketQua` trong `ca-kiem-thu/`, không bỏ qua hay xóa kiểm thử để qua. Nghi đáp án sai thì dừng và báo.
17. Báo đúng những gì đã chạy. Phần cần webcam, điện thoại, VNPay thật thì ghi "chưa kiểm tra, cần thử tay".

## Không làm

- Ảnh tiến trình, so sánh ảnh; dữ liệu phân đoạn InBody, `laterality`; thực đơn từng bữa; trạng thái hỏng của thiết bị.
- Mức Could: bảo lưu gói, hoàn tiền, báo cáo tin nhắn, đọc ảnh phiếu InBody, màn nhật ký hệ thống, quản lý hình % mỡ, xuất Excel/PDF.
- MoMo, SMS, Redis, hàng đợi thông điệp, microservices.
- Chức năng của đợt sau khi đợt hiện tại chưa qua cổng kiểm tra.
- Thêm thư viện mới mà không nêu lý do và hỏi trước.

## Quy trình một việc

Bắt đầu bằng `/lam-viec <mã việc>`, kiểm lại ở phiên mới bằng `/nghiem-thu <mã việc>`.

1. Đọc mục của việc trong 07, các endpoint và màn liên quan.
2. Nêu kế hoạch ngắn, file sẽ tạo hoặc sửa, điểm chưa rõ. Chờ đồng ý.
3. Viết kiểm thử thuật toán và nghiệp vụ trước, rồi viết mã.
4. Chạy kiểm thử của phần đã sửa, rồi toàn bộ `./mvnw verify`.
5. Đối chiếu từng tiêu chí nghiệm thu ở 07. Ghi vào `docs/tien-do.md`: đã đạt, chưa đạt, cần thử tay.
6. Commit theo mẫu `T1-09: sinh kế hoạch tập chạy nền`. Không đẩy lên kho từ xa khi chưa được yêu cầu.

## Từ hay nhầm

| Từ | Nghĩa |
|---|---|
| `WorkoutPlanSession` / `WorkoutSession` | Buổi mẫu trong tuần / buổi thật của một ngày |
| `SplitSessionTemplate` | Buổi trong danh mục kiểu lịch |
| `RESCHEDULED` / `SKIPPED` / `MISSED` | Buổi lỡ đã lùi / buổi cuối tuần bị đẩy ra / buổi lỡ không lùi được |
| "Member có PT" | Có `TrainerAssignment` `ACTIVE`, không phải chỉ mua gói kèm PT |
| `reserved` / `used` | Buổi PT đang giữ chỗ / đã trừ |
| Nghỉ cố định / nghỉ bổ sung | Ngày Member không rảnh / ngày rảnh nhưng hệ thống để nghỉ |
