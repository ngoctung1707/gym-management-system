# Tiến độ

Cập nhật sau mỗi việc. Trạng thái: chưa làm, đang làm, xong, cần thử tay.

| Việc | Trạng thái | Ngày | Đã kiểm tra | Còn lại / cần thử tay |
|---|---|---|---|---|
| T0-01 Tạo kho mã theo cấu trúc ở 01 mục 7 | xong | 26/12/2026 | Đạt: `docker compose up --build` chạy đủ postgres, backend, web, face-service, cả 4 `healthy`; cổng face-service không mở ra máy; `./mvnw verify` trên máy bằng JDK 21: 2 kiểm thử đạt; web: 1 kiểm thử đạt, lint và typecheck sạch; face-service: 1 kiểm thử đạt; mobile (Flutter 3.50.4): `flutter analyze` sạch, `flutter test` 1 kiểm thử đạt, đóng được APK debug mã `com.gym.mobile`; đã thử tay trên điện thoại CPH2325 (Android 13): màn tạm hiện đúng tiếng Việt, đúng tên ứng dụng, mở lại và xoay ngang không lỗi | |
| T0-02 Backend: khung 15 module, Flyway V1, V2, V3 | xong | 26/12/2026 | Đạt: `./mvnw clean verify` 36 kiểm thử đạt, PostgreSQL thật qua Testcontainers cùng ảnh với `docker-compose.yml`; Flyway áp dụng V1, V2, V3 từ lược đồ rỗng, khởi động lại không chạy lại; `ddl-auto=validate`; lỗi 400, 404, 500 đúng mẫu `Problem`, 500 không lộ thông tin nội bộ; `docker compose up --build` cả 4 `healthy`, `/actuator/health` báo `UP`; tắt Face Service backend vẫn khởi động và báo `UP`. Đã cố ý vi phạm ranh giới trên bản sao tạm: kiểm thử báo đỏ cả 8 chiều phụ thuộc sai giữa các lớp, gọi module ngoài sơ đồ, gọi lớp nội bộ của module khác, `domain` dùng Spring. Sau nghiệm thu: bỏ `hibernate.jdbc.time_zone` vì làm lệch cột `time` 8 giờ, có kiểm thử ghi và đọc `LocalTime`, `LocalDate`, `Instant` ở múi giờ Việt Nam; thêm hai quy tắc ArchUnit: chỉ lấy giờ qua `Clock`, lớp trong `api` không dùng lớp có `@Entity` | `validate` chưa có entity để so khớp, có tác dụng từ việc tạo entity đầu tiên. 405 trả `NOT_FOUND`; 406, 415 trả `VALIDATION_FAILED`; 413 trả `FILE_INVALID`. Trạng thái Face Service trong health làm ở T0-07, không được kéo health chung thành `DOWN`. Ngoại lệ được chấp nhận: yêu cầu bị Tomcat từ chối sớm (URL có ký tự không hợp lệ, `%2F`, header quá lớn) trả 400 dạng HTML, không theo mẫu `Problem` |
| T0-03 `config`: `SettingService`, `GymCalendar`, `AuditService`, `FileStorag | xong | 27/12/2026 | Đạt: `./mvnw clean verify` 113 kiểm thử đạt, thêm 77. Bật `demo`: đổi ngày qua API thì `GymCalendar` (gồm ngày nghỉ lễ) và `created_at` của `audit_log` theo ngày mới; giờ giả lập chạy tiếp; gửi `null` về giờ thật; giờ thiếu múi giờ, chuỗi rỗng, số, năm ngoài 2000–2100 trả 400 và đồng hồ giữ nguyên, kể cả khi đang giả lập. Tắt `demo`: cả 3 endpoint `/demo/**` trả 404 `NOT_FOUND`, `Clock` là đồng hồ của JDK. 32 khóa tham số khớp CSDL, sửa trong CSDL có hiệu lực ngay. Nhật ký hủy cùng transaction của thao tác gốc. Kho tệp chặn `../` và mọi đường dẫn không do hệ thống sinh. Đã chạy thật bằng Docker Compose ở cả hai chế độ; tệp trong volume `file-data` còn nguyên sau khi tạo lại container | Giờ giả lập nằm trong bộ nhớ, khởi động lại backend thì về giờ thật. `SystemSetting`, `GymClosure` mới ánh xạ các cột cần để đọc, T3-05 bổ sung khi làm phần sửa. Loại và dung lượng tệp do từng việc tải tệp lên kiểm tra |
| T0-04 Spring Security: JWT, permission, khóa Kiosk | xong | 27/12/2026 | Đạt: `./mvnw clean verify` 214 kiểm thử đạt, thêm 101. Từng vai trò và Kiosk: đúng quyền thì qua, thiếu quyền 403 `FORBIDDEN`, chưa đăng nhập 401, khóa Kiosk thiếu, sai hoặc đã tắt 401 `KIOSK_KEY_INVALID`; khóa Kiosk và phiên Admin không dùng thay cho nhau. Quyền của mọi endpoint đang có khớp `x-permission`, endpoint quên khai báo thì bị chặn. UC-AUTH-02, 03, 06 (backend): đăng nhập bằng email và SĐT, giới hạn 5 lần sai trong 15 phút theo tài khoản, xoay vòng refresh token, dùng lại sau 10 giây thì thu hồi cả chuỗi, hai yêu cầu làm mới cùng lúc đều còn phiên, đổi mật khẩu thì thiết bị khác mất phiên ngay. Tua giờ tới 2100 hay lùi về 2000 Admin vẫn còn phiên. Đã cố ý làm sai 6 chỗ trên bản sao tạm: kiểm thử báo đỏ cả 6. Đã chạy thật bằng Docker Compose ở chế độ `demo` với CSDL riêng: tạo Admin, đăng nhập, đổi mật khẩu tạm, tua giờ, làm mới phiên, khởi động lại không tạo thêm Admin; log không có mật khẩu, token | Phải thêm `JWT_SECRET`, `ADMIN_EMAIL`, `ADMIN_INITIAL_PASSWORD` vào `.env` rồi mới chạy lại Docker được. Chưa thử trên trình duyệt thật: cookie `Secure` ở `http://localhost` thử cùng T0-06. Bộ đếm đăng nhập sai nằm trong bộ nhớ, khởi động lại backend thì đếm lại. Khóa Kiosk mới thử trên controller mẫu trong mã kiểm thử, endpoint thật ở T1-05 |
| T0-05 Sinh kiểu dữ liệu từ `04-api.yaml` cho web (TypeScript) và mobile (Dar | chưa làm | | | Lớp gọi API ở web và mobile phải xử lý được phản hồi lỗi không phải JSON (400 dạng HTML của Tomcat, xem T0-02). Next.js phải chuyển tiếp `/api` sang backend (01 mục 4), backend không mở CORS. Mobile gửi `X-Client-Type: mobile` khi `login`. Không gửi cả cookie lẫn body khi làm mới phiên |
| T0-06 Web, mobile: bộ màu, chữ, thành phần cơ bản theo Figma | chưa làm | | | Làm cả màn `/admin/demo` (06 mục 6), 07 chưa giao cho việc nào |
| T0-07 Face Service: `/embed`, `/enroll-check`, `/health` | chưa làm | | | |
| T0-08 Thử kết nối: tạo URL VNPay sandbox và nhận một IPN qua tunnel | chưa làm | | | Thời gian gửi sang VNPay phải là giờ thật kể cả khi đang giả lập: nêu phương án trong kế hoạch. Dùng `com.gym.config.RealTime` cho giờ gửi VNPay, thêm tên lớp vào danh sách trong `ModuleBoundaryTests` |
| T0-09 `JobRunner`, `job_run`, chạy bù ngày bị lỡ | chưa làm | | | Nối phần chạy thật cho `runDemoJob` (`DemoJobController` ở module `job`), trả `JobRun`; hiện mọi tên đều trả 404 `JOB_UNKNOWN`, sửa kiểm thử `chuaCoTacVuNaoDeChay` theo. `businessDate` cũng giới hạn năm 2000–2100 như giờ giả lập, ngoài khoảng trả 400 `VALIDATION_FAILED` |
| T1-01 Đăng ký, OTP, đăng nhập, đăng xuất, đổi mật khẩu tạm | chưa làm | | | Đổi tên ràng buộc CSDL thành mã lỗi API (quy tắc 8), ví dụ trùng email, SĐT trả 409; hiện mọi lỗi ràng buộc đều trả 500. Backend đăng nhập, đăng xuất, đổi mật khẩu đã có từ T0-04. Lưu email, SĐT qua `LoginIdentifier`, kiểm tra mật khẩu bằng `@NewPassword`. Bổ sung `member` trong `Me` |
| T1-02 Gói tập và vòng đời `Membership` | chưa làm | | | |
| T1-03 Thanh toán VNPay, đối soát, thu tại quầy | chưa làm | | | Thời gian gửi sang VNPay phải là giờ thật kể cả khi đang giả lập: nêu phương án trong kế hoạch. Dùng `com.gym.config.RealTime` như T0-08. `EndpointPermission` chưa hỗ trợ giá trị `gateway` |
| T1-04 Quản lý PT, phân công PT | chưa làm | | | Khóa PT phải thu hồi mọi phiên của tài khoản, nếu không mở khóa xong phiên cũ dùng lại được. Bổ sung `trainer` trong `Me` |
| T1-05 Đăng ký khuôn mặt, Kiosk, nhật ký check-in | chưa làm | | | Sinh và băm khóa Kiosk bằng `SecretToken`; cập nhật `last_seen_at`; `KioskDevice` mới ánh xạ các cột cần để kiểm tra khóa |
| T1-06 Chỉ số cơ thể và đánh giá thể trạng | chưa làm | | | |
| T1-07 Thư viện bài tập, đăng và duyệt bài | chưa làm | | | Làm cả endpoint `getFile`, 07 chưa giao cho việc nào. `04-api.yaml` đang mâu thuẫn: mô tả cho xem công khai ảnh, video bài tập và ảnh PT nhưng `x-permission` là `auth`; đề xuất sửa trước khi làm |
| T1-08 Thuật toán kế hoạch (Java thuần): mục 3, 4, 6, 7, 8 của tài liệu 05 | chưa làm | | | |
| T1-09 Hồ sơ tập, chọn kiểu lịch, sinh kế hoạch chạy nền, áp dụng | chưa làm | | | |
| T1-10 PT duyệt kế hoạch trên web | chưa làm | | | |
| T1-11 Lịch tuần, buổi tập, ghi hiệp, đổi bài | chưa làm | | | |
| T1-12 Tác vụ cuối ngày và sinh lịch tuần | chưa làm | | | |
| T2-01 Khung giờ PT, đặt, xác nhận, hủy, dời, hoàn thành, vắng | chưa làm | | | |
| T2-02 Nhắn tin thời gian thực | chưa làm | | | Ảnh chat chỉ hai người trong hội thoại xem được (`getFile`, nhóm `chat`) |
| T2-03 Hộp thư, đẩy thông báo, nhắc định kỳ | chưa làm | | | `logout` chưa gỡ `deviceToken`; WebSocket chưa xác thực access token |
| T2-04 Nhập CSV InBody | chưa làm | | | |
| T2-05 Đăng ký tại quầy, hội viên 16–17 tuổi, quản lý hội viên | chưa làm | | | Khóa hội viên phải thu hồi mọi phiên của tài khoản, như T1-04 |
| T2-06 Trainer Portal: theo dõi học viên, soạn kế hoạch | chưa làm | | | |
| T2-07 Dinh dưỡng, cân nặng, chỉnh calo hằng tuần | chưa làm | | | |
| T2-08 Đề xuất lịch, kế hoạch mới | chưa làm | | | |
| T2-09 Gia hạn, lịch sử gói, thanh toán, check-in, tra cứu giao dịch | chưa làm | | | |
| T2-10 Báo cáo doanh thu, hội viên, trang Tổng quan | chưa làm | | | |
| T2-11 Trang giới thiệu | chưa làm | | | |
| T2-12 Quên mật khẩu, hồ sơ cá nhân, xóa khuôn mặt | chưa làm | | | Bổ sung `avatarUrl` trong `Me`; đặt lại mật khẩu phải thu hồi mọi phiên |
| T2-13 Quản lý bài đã đăng, thiết bị, mục tiêu và kiểu lịch | chưa làm | | | |
| T3-01 Hội viên vắng tập và tin động viên | chưa làm | | | |
| T3-02 Chuỗi tuần tập | chưa làm | | | |
| T3-03 Check-in QR và check-in thủ công | chưa làm | | | |
| T3-04 Yêu cầu kế hoạch mới, checkpoint, bài yêu thích, ước lượng % mỡ | chưa làm | | | |
| T3-05 Cài đặt hệ thống, ngày nghỉ lễ | chưa làm | | | |
| T3-06 Khuyến mãi, thông báo chung, tư vấn, sửa trang giới thiệu, hai báo cáo | chưa làm | | | |
