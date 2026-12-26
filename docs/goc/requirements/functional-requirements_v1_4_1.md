# Đặc tả Yêu cầu Chức năng (Functional Requirements)

**Đề tài:** Xây dựng hệ thống quản lý phòng gym
**Phiên bản:** 1.4 — Bản nháp

---

## Lịch sử thay đổi

| Phiên bản | Nội dung thay đổi |
|-----------|-------------------|
| 1.0 | Bản nháp ban đầu. |
| 1.1 | (1) Chuẩn hóa mã yêu cầu, loại bỏ mã trùng/khuyết (CHK, PLAN, CHAT, mục 2.12). (2) Gộp các yêu cầu trùng lặp (BODY-02/BODY-04, CHAT-04 thứ hai). (3) Điều chỉnh MoSCoW theo phạm vi lõi: Face check-in và Chat nâng lên M; PKG-06/ADM-04 thống nhất mức C. (4) Chuyển nguồn dữ liệu InBody sang nhập file CSV; đọc ảnh phiếu hạ xuống C. (5) Tái cấu trúc module PLAN: theo dõi chuyên cần dựa trên dữ liệu `CheckIn`, bỏ thao tác đánh dấu hoàn thành từng bài tập. (6) Cập nhật nền tảng Trainer (Mobile + Web). (7) Bổ sung tác nhân phụ (Payment Gateway, Scheduler), quản lý thiết bị, các yêu cầu còn thiếu. (8) Bổ sung Quy tắc nghiệp vụ, Yêu cầu phi chức năng, Ràng buộc. (9) Loại module BOT khỏi phạm vi, chuyển sang Hướng phát triển. (10) Chốt các vấn đề còn mở tại mục 8: không tách vai trò Lễ tân, nhận diện khuôn mặt phía server, PT bắt buộc duyệt kế hoạch AI với Member có PT, theo dõi buổi tập qua `CheckIn`. |
| 1.2 | (1) Bổ sung cơ chế **dời lịch trong tuần** khi Member bỏ lỡ buổi tự tập: các buổi còn lại lùi sang **ngày tập kế tiếp theo lịch cố định**, giữ nguyên thứ tự buổi tập và không dùng ngày nghỉ; chỉ lùi trong phạm vi đến Chủ nhật của tuần hiện tại, buổi cuối tuần bị bỏ qua (VD: thứ 2 tập Ngực bị lỡ → thứ 3 tập Ngực); tuần sau trở về lịch cố định. Cập nhật FR-PLAN-11, FR-PLAN-12, FR-NOTI-07, FR-ADM-10; sửa BR-08, BR-09; thêm BR-12 → BR-15. (2) Bổ sung thuộc tính `WorkoutSession` (`originalDate`, `scheduledDate`, `rescheduledFromId`) và trạng thái `SKIPPED`. (3) Vẽ lại Phụ lục B (tách kiểm tra mức 3 thành bước độc lập, xử lý `missedStreak` ≥ 2); thêm Phụ lục D (thuật toán dời lịch) và Phụ lục E (máy trạng thái `WorkoutSession`). (4) Chốt quyết định #6 tại mục 8. |
| 1.3 | (1) Tái cấu trúc module EXE: `Equipment` chỉ là danh mục thiết bị của phòng gym, **không theo dõi trạng thái hỏng/bảo trì**; bổ sung nhóm cơ chính/phụ, vùng chống chỉ định, quy trình duyệt bài tập do Trainer tạo, tải video/nhúng YouTube; nâng FR-EXE-04 từ C lên S (sửa FR-EXE-01, 03, 04, 05; thêm FR-EXE-06 → 09; sửa FR-ADM-08). (2) Thêm chức năng **đổi bài tập** trong buổi tự tập sang bài có chung nhóm cơ chính, thay cho việc theo dõi thiết bị hỏng (FR-PLAN-16, BR-17, BR-20). (3) Chuẩn hóa **mục tiêu tập luyện** thành danh mục `TrainingGoal`; thêm danh mục **kiểu lịch tập** `WorkoutSplit`. Backend chọn kiểu lịch bằng quy tắc; Member chỉ chọn khi có từ 2 kiểu cùng đạt số buổi lớn nhất; AI Service chỉ chọn bài cho từng buổi (FR-PLAN-17, FR-PLAN-18, BR-21 → BR-24, FR-ADM-11). (4) Ngày Member không rảnh là **ngày nghỉ cố định**, hệ thống không được thay đổi; hệ thống có thể thêm **ngày nghỉ bổ sung**; luôn tạo được lịch khi Member có ít nhất 1 ngày rảnh; bỏ trường số buổi/tuần (BR-25, BR-26). (5) Sửa FR-PLAN-01, 03, 06 → 10, 12, 15, FR-ADM-10; sửa BR-08, BR-11, BR-12, BR-13, BR-15; thêm BR-16 → BR-26. (6) Bổ sung thực thể `MuscleGroup`, `ExerciseMuscleGroup`, `ExerciseContraindication`, `ExerciseEquipment`, `TrainingGoal`, `WorkoutSplit`, `GoalSplit`, `SplitSessionTemplate`, `SplitTemplateMuscleGroup`, `WorkoutPlanSession`, `WorkoutPlanExercise`, `WorkoutSessionExercise`. (7) Cập nhật Phụ lục D (nội dung buổi được lùi lịch, phạm vi bảo toàn ràng buộc phục hồi); thêm Phụ lục F (máy trạng thái `Exercise`), Phụ lục G (thuật toán xác định kiểu lịch), Phụ lục H (dữ liệu khởi tạo danh mục). (8) Chốt quyết định #7 → #10 tại mục 8. |
| 1.4 | (1) Bổ sung **đánh giá thể trạng** (`BodyAssessment`) từ chỉ số cơ thể bằng quy tắc backend: hạn chế bài va đập cao khi % mỡ/BMI cao; suy ra nhóm cơ yếu ở mức phân đoạn tay/chân từ phân tích phân đoạn InBody (phân đoạn dưới chuẩn, lệch trái – phải, lệch trên – dưới); gợi ý mục tiêu. Đánh giá chỉ tác động vào nội dung buổi tập, không thay đổi kiểu lịch, số buổi và cách xếp ngày; chỉ số mới không tự sửa kế hoạch đang chạy mà chỉ đề xuất (FR-BODY-08 → 10, FR-PLAN-19, BR-27 → BR-32). (2) Member không có dữ liệu InBody được để trống các chỉ số đặc thù; cân nặng và chiều cao bắt buộc; % mỡ nhập từ thiết bị khác hoặc **ước lượng bằng hình tham chiếu** theo giới tính; giá trị đo luôn được ưu tiên hơn giá trị ước lượng; BMR tính bằng công thức khi không có BMR đo (FR-BODY-11, FR-ADM-12, BR-33, BR-34). (3) Bổ sung `Member.gender`, `Member.dateOfBirth`; thuộc tính `Exercise.impactLevel`, `Exercise.laterality` (FR-EXE-10); `WorkoutPlan.bodyAssessmentId`; `WorkoutPlanExercise.overrideReason`. (4) Sửa FR-AUTH-01, 06, FR-BODY-01, 03, FR-PLAN-01, 03, 04, 06, 15, FR-NOTI-03, 07, FR-ADM-10; sửa BR-17, BR-18; sửa NFR-04, thêm NFR-07. (5) Bổ sung thực thể `BodySegmentMetric`, `BodyAssessment`, `BodyAssessmentFinding`, `BodyFatReference`, `SegmentMuscleGroup`. (6) Cập nhật Phụ lục G (bước 8); thêm Phụ lục H.5 (hình tham chiếu % mỡ) và Phụ lục I (quy tắc đánh giá thể trạng). (7) Bổ sung mục 1.4; chốt quyết định #11, #12 tại mục 8. |

---

## 1. Tổng quan

### 1.1. Tác nhân (Actors)

| Mã | Tác nhân | Loại | Nền tảng | Mô tả |
|----|----------|------|----------|-------|
| A1 | Guest (Khách vãng lai) | Chính | Web (Landing page) | Người chưa có tài khoản, tìm hiểu phòng gym |
| A2 | Member (Hội viên) | Chính | Mobile App | Khách hàng đã đăng ký tài khoản |
| A3 | Trainer (Huấn luyện viên – PT) | Chính | Mobile App + Web (Trainer Portal) | Huấn luyện viên cá nhân; dùng Mobile cho chat, lịch hẹn, xác nhận buổi tập; dùng Web để soạn và duyệt kế hoạch |
| A4 | Admin (Chủ phòng gym) | Chính | Web Admin + Kiosk tại quầy | Quản trị toàn bộ hệ thống, kiêm nghiệp vụ tại quầy (check-in thủ công, thu tiền, nhập dữ liệu InBody) |
| A5 | AI Service | Phụ (hệ thống ngoài) | Backend | Gợi ý `WorkoutPlan`, `MealPlan`; điều chỉnh thực đơn theo cân nặng |
| A6 | Payment Gateway | Phụ (hệ thống ngoài) | VNPay / MoMo | Xử lý thanh toán trực tuyến, gửi callback/IPN |
| A7 | Scheduler | Phụ (tác nhân thời gian) | Backend | Chạy tác vụ định kỳ: chuyển trạng thái gói tập, nhắc lịch, phát hiện buổi tập bị bỏ lỡ |

### 1.2. Quy ước

- Mã yêu cầu chức năng: `FR-<Module>-<STT>` (VD: `FR-AUTH-01`). Số thứ tự liên tục, không trùng lặp.
- Quy tắc nghiệp vụ: `BR-<STT>`; Yêu cầu phi chức năng: `NFR-<STT>`; Ràng buộc: `C-<STT>`.
- Độ ưu tiên (MoSCoW): **M** = Must, **S** = Should, **C** = Could.
- Tên thực thể viết theo `PascalCase`, thống nhất giữa tài liệu FR, Use Case, ERD và Class Diagram.
- Yêu cầu bổ sung ở các phiên bản sau được đánh số tiếp theo trong module (không đánh số lại yêu cầu cũ) và đặt tại tiểu mục phù hợp về nghiệp vụ.

### 1.3. Danh sách Module

| Mã | Module | Tác nhân tham gia |
|----|--------|-------------------|
| AUTH | Xác thực & Tài khoản | Guest, Member, Trainer, Admin |
| LAND | Landing Page | Guest, Admin |
| PKG | Gói tập & Đăng ký hội viên | Member, Admin, Scheduler |
| PAY | Thanh toán | Member, Admin, Payment Gateway |
| CHK | Check-in (Face ID / QR) | Member, Admin |
| BODY | Chỉ số cơ thể (InBody) | Member, Trainer, Admin |
| PLAN | Kế hoạch tập luyện & dinh dưỡng | Member, Trainer, AI Service, Scheduler |
| APPT | Lịch hẹn với PT | Member, Trainer, Scheduler |
| EXE | Thư viện bài tập & Video | Member, Trainer, Admin |
| CHAT | Nhắn tin Member – PT | Member, Trainer, Admin |
| NOTI | Thông báo | Member, Trainer, Admin, Scheduler |
| ADM | Quản trị hệ thống | Admin |
| RPT | Báo cáo & Thống kê | Admin |

### 1.4. Ngoài phạm vi (Hướng phát triển)

- Chatbot hỗ trợ tư vấn (BOT) cho Guest/Member.
- Đọc phiếu InBody bằng ảnh qua AI (giữ ở mức C — `FR-BODY-07`).
- Tách vai trò Lễ tân (Receptionist/Staff) thành tác nhân riêng. Hệ thống phân quyền theo permission để có thể bổ sung vai trò này mà không thay đổi kiến trúc.
- Theo dõi trạng thái hoạt động/bảo trì của từng thiết bị (`Equipment`). Trong phạm vi hiện tại, thiết bị không sử dụng được được xử lý bằng chức năng đổi bài tập (FR-PLAN-16).
- Thống kê lý do đổi bài tập (`swapReason`) để phát hiện thiết bị hỏng và hỗ trợ Admin bảo trì.
- Đánh giá nhóm cơ yếu chi tiết hơn mức phân đoạn tay/chân của InBody (VD: ngực so với lưng), thông qua bài kiểm tra sức mạnh do PT thực hiện.
- Sử dụng các chỉ số mang tính y khoa của InBody (VD: tỉ lệ nước ngoại bào ECW/TBW) trong đánh giá thể trạng.

---

## 2. Yêu cầu chức năng chi tiết

### 2.1. AUTH – Xác thực & Tài khoản

- **FR-AUTH-01 (M):** Member đăng ký tài khoản bằng email/số điện thoại + mật khẩu, xác thực OTP; khai báo giới tính và ngày sinh (đầu vào của đánh giá thể trạng BR-27 và xác định BMR BR-34).
- **FR-AUTH-02 (M):** Người dùng đăng nhập bằng email/SĐT + mật khẩu.
- **FR-AUTH-03 (M):** Hệ thống phân quyền theo vai trò (RBAC): Member, Trainer, Admin; quyền được gán theo permission để mở rộng vai trò về sau.
- **FR-AUTH-04 (M):** Người dùng đăng xuất, làm mới phiên (refresh token).
- **FR-AUTH-05 (M):** Người dùng quên mật khẩu, đặt lại qua OTP/email.
- **FR-AUTH-06 (M):** Người dùng xem và cập nhật hồ sơ cá nhân (ảnh đại diện, thông tin liên hệ; với Member gồm cả giới tính, ngày sinh).
- **FR-AUTH-07 (M):** Member đăng ký dữ liệu khuôn mặt (Face Enrollment) phục vụ check-in.
- **FR-AUTH-08 (M):** Tài khoản Trainer do Admin tạo, không tự đăng ký.
- **FR-AUTH-09 (M):** Member xác nhận đồng ý xử lý dữ liệu sinh trắc học trước khi đăng ký `FaceData`; có thể xóa hoặc đăng ký lại dữ liệu khuôn mặt.
- **FR-AUTH-10 (S):** Trainer bắt buộc đổi mật khẩu ở lần đăng nhập đầu tiên.

### 2.2. LAND – Landing Page (Web)

- **FR-LAND-01 (M):** Guest xem thông tin giới thiệu phòng gym (cơ sở vật chất, giờ mở cửa, địa chỉ).
- **FR-LAND-02 (M):** Guest xem danh sách gói tập và bảng giá.
- **FR-LAND-03 (M):** Guest xem danh sách và hồ sơ PT (chuyên môn, kinh nghiệm, chứng chỉ).
- **FR-LAND-04 (S):** Guest gửi form đăng ký tư vấn / tập thử (`ConsultationRequest`).
- **FR-LAND-05 (S):** Guest xem liên kết tải ứng dụng mobile.

### 2.3. PKG – Gói tập & Đăng ký hội viên

- **FR-PKG-01 (M):** Member xem danh sách gói tập (`MembershipPackage`): thời hạn, giá, quyền lợi.
- **FR-PKG-02 (M):** Member đăng ký/mua gói tập, hệ thống tạo `Membership` ở trạng thái `PENDING_PAYMENT`.
- **FR-PKG-03 (M):** Member xem gói đang sử dụng, ngày hết hạn, lịch sử đăng ký.
- **FR-PKG-04 (M):** Member gia hạn gói tập (áp dụng BR-01).
- **FR-PKG-05 (S):** Member đăng ký gói tập kèm PT (số buổi PT).
- **FR-PKG-06 (C):** Member yêu cầu bảo lưu (tạm dừng) gói tập (`MembershipFreezeRequest`), chờ Admin duyệt.
- **FR-PKG-07 (M):** Hệ thống tự động chuyển trạng thái `Membership` theo thời gian (kích hoạt, hết hạn) — xem Phụ lục A.
- **FR-PKG-08 (M):** Admin thêm/sửa/ẩn gói tập.
- **FR-PKG-09 (M):** Hệ thống tự hủy `Membership` ở trạng thái `PENDING_PAYMENT` khi quá thời hạn thanh toán (BR-02).
- **FR-PKG-10 (S):** Member chọn PT mong muốn khi đăng ký gói kèm PT; Admin xác nhận phân công (liên kết FR-ADM-03).

### 2.4. PAY – Thanh toán

- **FR-PAY-01 (M):** Member thanh toán trực tuyến qua cổng thanh toán (VNPay/MoMo).
- **FR-PAY-02 (M):** Hệ thống nhận callback/IPN, cập nhật trạng thái `Payment` và kích hoạt `Membership`.
- **FR-PAY-03 (M):** Member xem lịch sử thanh toán và hóa đơn.
- **FR-PAY-04 (M):** Admin ghi nhận thanh toán tại quầy (tiền mặt/chuyển khoản).
- **FR-PAY-05 (M):** Admin tra cứu, lọc danh sách giao dịch.
- **FR-PAY-06 (C):** Admin xử lý hoàn tiền.
- **FR-PAY-07 (S):** Member áp dụng mã khuyến mãi (`Promotion`) khi thanh toán.
- **FR-PAY-08 (M):** Hệ thống xác thực chữ ký callback/IPN và xử lý idempotent (callback lặp không kích hoạt gói nhiều lần).

### 2.5. CHK – Check-in

- **FR-CHK-01 (M):** Member check-in bằng nhận diện khuôn mặt (Face Recognition) tại Kiosk quầy lễ tân.
- **FR-CHK-02 (S):** Member check-in bằng mã QR động trên app (phương án dự phòng khi nhận diện khuôn mặt thất bại).
- **FR-CHK-03 (M):** Hệ thống kiểm tra `Membership` trước khi ghi nhận `CheckIn`; từ chối và hiển thị lý do nếu gói hết hạn, bị tạm dừng hoặc chưa kích hoạt.
- **FR-CHK-04 (M):** Member xem lịch sử check-in (số buổi tập theo tuần/tháng).
- **FR-CHK-05 (M):** Admin xem nhật ký check-in theo thời gian thực.
- **FR-CHK-06 (S):** Admin check-in thủ công khi thiết bị lỗi, bắt buộc ghi lý do.

### 2.6. BODY – Chỉ số cơ thể (InBody)

- **FR-BODY-01 (M):** Admin nhập file CSV xuất từ máy InBody; hệ thống ánh xạ từng bản ghi vào Member tương ứng (theo mã hội viên/SĐT) và lưu thành `BodyMetric` (`bodyFatMethod = INBODY`), gồm cả khối cơ xương, mỡ nội tạng, BMR và dữ liệu phân tích phân đoạn (khối nạc và % so với chuẩn của 5 phân đoạn), lưu thành `BodySegmentMetric`. Cột không có trong file của dòng máy đang sử dụng được để trống.
- **FR-BODY-02 (M):** Hệ thống kiểm tra dữ liệu import (sai định dạng, trùng bản ghi, không khớp Member) và trả về báo cáo lỗi.
- **FR-BODY-03 (M):** Member tự nhập chỉ số cơ thể khi không có dữ liệu InBody. Cân nặng và chiều cao là bắt buộc; BMI do hệ thống tính. Các chỉ số khác (% mỡ, khối cơ xương, BMR, mỡ nội tạng, dữ liệu phân đoạn…) được để trống. % mỡ được nhập bằng số đo từ thiết bị khác (`bodyFatMethod = DEVICE`) hoặc ước lượng bằng hình tham chiếu (FR-BODY-11).
- **FR-BODY-11 (S):** Member ước lượng % mỡ bằng cách chọn hình tham chiếu gần giống cơ thể mình nhất trong bộ hình theo giới tính (`BodyFatReference`, Phụ lục H.5); hệ thống lưu giá trị đại diện của hình với `bodyFatMethod = VISUAL_ESTIMATE`. Bước này là tùy chọn, Member có thể bỏ qua — xem Phụ lục I.5.
- **FR-BODY-04 (M):** Member ghi nhận cân nặng hằng tuần (`WeightLog`) làm đầu vào điều chỉnh thực đơn (FR-PLAN-05).
- **FR-BODY-05 (M):** Member xem lịch sử chỉ số dạng bảng và biểu đồ xu hướng.
- **FR-BODY-06 (M):** Trainer xem `BodyMetric`, `WeightLog` (cân nặng, chiều cao, chỉ số InBody…) của Member mình phụ trách.
- **FR-BODY-07 (C):** Member chụp/tải ảnh phiếu InBody, AI Service trích xuất chỉ số; Member xem lại và chỉnh sửa trước khi lưu.
- **FR-BODY-08 (M):** Mỗi khi lưu `BodyMetric`, hệ thống tự động tạo đánh giá thể trạng (`BodyAssessment`) theo BR-27 → BR-29, BR-32, BR-33 — xem Phụ lục I.
- **FR-BODY-09 (M):** Member và Trainer phụ trách xem kết quả đánh giá thể trạng: từng phát hiện kèm chỉ số gốc, ngưỡng áp dụng, căn cứ (đo bằng InBody, đo bằng thiết bị khác hoặc ước lượng), thời điểm đo và tác động lên kế hoạch; kèm tuyên bố miễn trừ (NFR-04). Với phát hiện dựa trên giá trị ước lượng hoặc chỉ số đã quá hạn hiệu lực, hệ thống gợi ý Member đo InBody tại quầy.
- **FR-BODY-10 (S):** Khi đánh giá mới làm thay đổi mức va đập cho phép hoặc tập nhóm cơ yếu so với đánh giá mà `WorkoutPlan` `ACTIVE` đang sử dụng, hệ thống thông báo cho Member (và Trainer phụ trách nếu có) và đề xuất tạo kế hoạch mới (BR-31).

### 2.7. PLAN – Kế hoạch tập luyện & dinh dưỡng

#### 2.7.1. Hồ sơ đầu vào

- **FR-PLAN-01 (M):** Member khai báo hồ sơ tập luyện (`TrainingProfile`):
  - chọn **một** mục tiêu chính từ danh mục `TrainingGoal`, không nhập tự do (danh mục tại Phụ lục H);
  - trình độ (`BEGINNER` / `INTERMEDIATE` / `ADVANCED`);
  - các ngày rảnh trong tuần (`availableDays`, tối thiểu 1 ngày); các ngày không chọn là **ngày nghỉ cố định** (BR-25);
  - vùng cơ thể bị chấn thương/khuyết tật (`BodyRegion`) và nhóm cơ yếu cần cải thiện (`MuscleGroup`). Nhóm cơ yếu suy ra từ dữ liệu InBody (BR-29) được hiển thị sẵn kèm nhãn nguồn; Member không bỏ chọn được, Trainer xem xét khi soạn hoặc duyệt kế hoạch;
  - sở thích tập luyện và bài tập yêu thích, chọn từ thư viện bài tập (`FavoriteExercise`, FR-EXE-04).

  Member không khai báo số buổi tập/tuần; số buổi do hệ thống xác định (FR-PLAN-17). Mục tiêu yêu cầu PT chỉ chọn được khi Member có PT (BR-24). Trước khi khai báo, Member phải có ít nhất một `BodyMetric` có cân nặng và chiều cao (FR-BODY-01, FR-BODY-03).
- **FR-PLAN-02 (M):** Member khai báo hồ sơ dinh dưỡng (`NutritionProfile`): ngân sách ăn uống, món ăn yêu thích, dị ứng/kiêng khem; và chọn mức tư vấn **Cơ bản** hoặc **Chi tiết**.
- **FR-PLAN-19 (S):** Khi Member chọn mục tiêu tập luyện, hệ thống hiển thị các mục tiêu được gợi ý theo `BodyAssessment` gần nhất kèm lý do (BR-32); gợi ý chỉ mang tính tham khảo, Member vẫn chọn tự do.

#### 2.7.2. Xác định lịch cố định, sinh và duyệt kế hoạch

- **FR-PLAN-17 (M):** Hệ thống xác định số buổi tập/tuần và kiểu lịch tập (`WorkoutSplit`) phù hợp theo BR-21 → BR-23, rồi xếp các buổi của kiểu lịch vào ngày rảnh để tạo lịch cố định (`WorkoutPlanSession`). Hệ thống luôn tạo được lịch khi Member có ít nhất 1 ngày rảnh (VD: chỉ rảnh 1 ngày → Full Body 1 buổi/tuần), vì tập ít vẫn tốt hơn không tập. Ngày rảnh không được xếp buổi trở thành **ngày nghỉ bổ sung** để phục hồi. Việc xác định do backend thực hiện theo quy tắc, không giao cho AI Service — xem Phụ lục G.
- **FR-PLAN-18 (M):** Khi có từ 2 kiểu lịch trở lên cùng đạt số buổi lớn nhất, Member chọn một kiểu; kiểu có mức ưu tiên cao nhất được đánh dấu "Đề xuất" và chọn sẵn. Các trường hợp còn lại, hệ thống tự áp dụng mà không yêu cầu Member chọn (BR-23).
- **FR-PLAN-03 (M):** AI Service chọn `Exercise` cho từng buổi trong lịch cố định, dựa trên nhóm cơ mục tiêu của buổi (`SplitSessionTemplate`), `TrainingProfile` và `BodyAssessment` gần nhất. Backend cung cấp tập bài tập ứng viên thỏa BR-11, BR-16, BR-28 cùng danh sách nhóm cơ cần ưu tiên (BR-29, BR-30), và kiểm tra kết quả trả về theo BR-18, BR-30. Đánh giá thể trạng không thay đổi kiểu lịch, số buổi và cách xếp ngày — xem Phụ lục I.7.
- **FR-PLAN-04 (M):** AI Service gợi ý `MealPlan` theo mức tư vấn:
  - *Cơ bản:* khuyến nghị chung — nhóm thực phẩm nên ăn, nên hạn chế.
  - *Chi tiết:* tính calo (TDEE, với BMR xác định theo BR-34) và macro, lên thực đơn cho từng bữa, từng ngày.
- **FR-PLAN-05 (M):** AI Service điều chỉnh `MealPlan` dựa trên xu hướng `WeightLog` hằng tuần so với mục tiêu.
- **FR-PLAN-06 (M):** Trainer tạo/chỉnh sửa `WorkoutPlan`, `MealPlan` cụ thể cho Member có thuê PT (thực hiện trên Trainer Portal – Web). Trainer được chọn kiểu lịch bất kỳ nhưng vẫn tuân thủ BR-22, BR-25 (không xếp buổi vào ngày nghỉ cố định của Member); hệ thống cảnh báo khi Trainer chọn bài chống chỉ định (BR-16) hoặc vượt mức va đập cho phép (BR-28).
- **FR-PLAN-07 (M):** Với Member có PT, kế hoạch do AI gợi ý ở trạng thái `PENDING_REVIEW` và chỉ được áp dụng sau khi Trainer duyệt/điều chỉnh. Với Member không có PT, kế hoạch được áp dụng ngay kèm tuyên bố miễn trừ (NFR-04). Với mục tiêu yêu cầu PT (BR-24), AI Service không sinh kế hoạch; Trainer soạn kế hoạch theo FR-PLAN-06.

#### 2.7.3. Thực hiện và ghi nhận

- **FR-PLAN-08 (M):** Member xem kế hoạch tập luyện và dinh dưỡng theo ngày/tuần. Lịch tuần phân biệt ba loại ngày: ngày tập, ngày nghỉ cố định và ngày nghỉ bổ sung (BR-25).
- **FR-PLAN-09 (M):** Member ghi nhận mức tạ, số set, số rep thực tế (`WorkoutLog`) cho các bài tập trong buổi tập (`WorkoutSessionExercise`) để theo dõi sự tăng tiến.
- **FR-PLAN-10 (S):** Hệ thống gợi ý tăng mức tạ khi số rep ghi nhận vượt ngưỡng trên của khoảng rep trong kế hoạch (VD: kế hoạch 8–10 rep, thực tế 11 rep). Với bài đã đổi, gợi ý tính theo lịch sử của bài thực tế đã tập (BR-20).
- **FR-PLAN-16 (M):** Trong buổi tự tập, Member đổi một bài tập sang bài khác có chung nhóm cơ chính khi không thể thực hiện bài gốc (VD: thiết bị hỏng, thiết bị đang có người sử dụng). Hệ thống gợi ý danh sách bài thay thế theo BR-17; Member có thể chọn lý do đổi (không bắt buộc) và khôi phục bài gốc. Việc đổi chỉ áp dụng cho buổi tập đó, không thay đổi `WorkoutPlan`.

#### 2.7.4. Theo dõi chuyên cần và điều chỉnh lịch

- **FR-PLAN-11 (M):** Cuối mỗi ngày, hệ thống xác định trạng thái từng buổi tập theo lịch (`WorkoutSession`): buổi tự tập căn cứ vào dữ liệu `CheckIn` trong ngày; buổi tập có PT căn cứ vào xác nhận của Trainer. Khi Member bỏ lỡ buổi tập, hệ thống dời lịch (FR-PLAN-12) và gửi nhắc nhở theo 3 mức (BR-09, FR-NOTI-06) — xem Phụ lục B.
- **FR-PLAN-12 (M):** Hệ thống ưu tiên duy trì lịch tập cố định theo tuần để thuận tiện theo dõi sự tăng tiến, và điều chỉnh lịch khi Member bỏ lỡ buổi tập theo hai cấp:
  - *Điều chỉnh trong tuần (tự động):* buổi tự tập bị bỏ lỡ và các buổi phía sau cùng lùi một vị trí sang ngày tập kế tiếp theo lịch cố định, giữ nguyên thứ tự buổi tập (BR-12). Ngày nghỉ cố định và ngày nghỉ bổ sung được giữ nguyên (BR-25), việc lùi chỉ diễn ra đến hết Chủ nhật của tuần hiện tại; buổi cuối tuần không còn ngày tập sẽ bị bỏ qua (BR-13). Hệ thống không có cơ chế tập bù: mất một buổi tập trong tuần là chấp nhận được để đảm bảo thời gian phục hồi. VD: theo lịch thứ 2 tập Ngực, thứ 3 tập Lưng nhưng Member nghỉ thứ 2 → thứ 3 tập Ngực, Lưng lùi sang ngày tập kế tiếp. Lịch mới được áp dụng ngay, Member nhận thông báo lịch tuần đã cập nhật; sang tuần sau, lịch trở về lịch cố định. Chi tiết thuật toán tại Phụ lục D.
  - *Điều chỉnh dài hạn (cần xác nhận):* với Member thường xuyên bỏ tập, hệ thống đề xuất lịch cố định mới phù hợp với số buổi tập thực tế bằng cách xác định lại kiểu lịch và số buổi (BR-08, FR-PLAN-17); ngày nghỉ cố định được giữ nguyên (BR-25). Member xác nhận trước khi lịch mới được áp dụng.
- **FR-PLAN-13 (S):** Với Member có PT, Trainer là người xác nhận hoàn thành các buổi tập có PT.
- **FR-PLAN-14 (S):** Member có thể yêu cầu tạo kế hoạch mới nếu thấy không phù hợp; kế hoạch cũ chuyển sang trạng thái `ARCHIVED` và vẫn tra cứu được.

#### 2.7.5. Phía Trainer

- **FR-PLAN-15 (M):** Trainer xem danh sách Member mình phụ trách kèm hồ sơ tập luyện, chỉ số cơ thể, đánh giá thể trạng (FR-BODY-09), `WorkoutLog`, các bài tập Member đã đổi (FR-PLAN-16), lịch sử chuyên cần và kế hoạch hiện hành.

### 2.8. APPT – Lịch hẹn với PT

- **FR-APPT-01 (M):** Trainer thiết lập khung giờ rảnh (`TrainerSchedule`).
- **FR-APPT-02 (M):** Member đặt lịch hẹn (`Appointment`) với PT theo khung giờ trống.
- **FR-APPT-03 (M):** Trainer xác nhận/từ chối lịch hẹn.
- **FR-APPT-04 (M):** Member/Trainer hủy hoặc dời lịch trước thời hạn quy định (BR-04).
- **FR-APPT-05 (M):** Hệ thống trừ số buổi PT còn lại (`PTSessionBalance`) khi buổi tập hoàn thành, hoặc khi Member vắng mặt/hủy muộn (BR-04).
- **FR-APPT-06 (M):** Member/Trainer xem lịch hẹn dạng lịch (calendar).
- **FR-APPT-07 (M):** Member chỉ đặt được lịch hẹn khi còn số buổi PT.
- **FR-APPT-08 (S):** Trainer ghi nhận Member vắng mặt (no-show).

### 2.9. EXE – Thư viện bài tập & Video

- **FR-EXE-01 (M):** Member tra cứu bài tập (`Exercise`) theo nhóm cơ, mục đích (kháng lực, cardio, hybrid, phục hồi…), dụng cụ (`Equipment`), độ khó. Chỉ hiển thị bài ở trạng thái `PUBLISHED`.
- **FR-EXE-02 (M):** Member xem video hướng dẫn và mô tả kỹ thuật bài tập.
- **FR-EXE-03 (M):** Admin/Trainer thêm/sửa bài tập và video. Bài đã được tham chiếu trong kế hoạch hoặc nhật ký tập chỉ được ẩn (`ARCHIVED`), không xóa (BR-19).
- **FR-EXE-04 (S):** Member lưu bài tập yêu thích (`FavoriteExercise`). Danh sách này là đầu vào của FR-PLAN-01 và được ưu tiên khi gợi ý đổi bài (BR-17).
- **FR-EXE-05 (M):** Mỗi `Exercise` được gắn với danh sách `Equipment` cần sử dụng; bài không gắn dụng cụ là bài bodyweight.
- **FR-EXE-06 (M):** Mỗi `Exercise` được gắn với các `MuscleGroup` tác động, phân biệt nhóm cơ chính (`PRIMARY`) và nhóm cơ phụ (`SECONDARY`).
- **FR-EXE-07 (M):** Admin/Trainer khai báo vùng cơ thể chống chỉ định (`ExerciseContraindication`) cho bài tập.
- **FR-EXE-08 (S):** Bài tập do Trainer tạo ở trạng thái `PENDING_REVIEW`; Admin duyệt hoặc từ chối (kèm lý do) trước khi công khai. Bài do Admin tạo được công khai ngay — xem Phụ lục F.
- **FR-EXE-09 (M):** Admin/Trainer tải video hướng dẫn lên hệ thống hoặc gắn liên kết YouTube.
- **FR-EXE-10 (M):** Admin/Trainer khai báo mức va đập (`impactLevel`: `LOW` / `MODERATE` / `HIGH`, định nghĩa tại Phụ lục I.2) và tính đối xứng (`laterality`: `BILATERAL` / `UNILATERAL`) cho mỗi `Exercise`; hai thuộc tính này là đầu vào của BR-28, BR-30.

### 2.10. CHAT – Nhắn tin Member – PT

- **FR-CHAT-01 (M):** Member nhắn tin 1–1 thời gian thực với PT phụ trách; chỉ khả dụng khi Member có `TrainerAssignment` còn hiệu lực.
- **FR-CHAT-02 (M):** Người dùng gửi văn bản và hình ảnh.
- **FR-CHAT-03 (M):** Người dùng xem lịch sử hội thoại, trạng thái đã đọc.
- **FR-CHAT-04 (C):** Người dùng báo cáo tin nhắn vi phạm (`MessageReport`); Admin xem xét và xử lý.

### 2.11. NOTI – Thông báo

- **FR-NOTI-01 (M):** Hệ thống gửi push notification nhắc gói tập sắp hết hạn.
- **FR-NOTI-02 (M):** Hệ thống nhắc lịch hẹn PT sắp diễn ra.
- **FR-NOTI-03 (S):** Hệ thống thông báo khi có tin nhắn mới, kế hoạch mới được cập nhật, hoặc có đề xuất cập nhật kế hoạch do chỉ số cơ thể thay đổi (FR-BODY-10).
- **FR-NOTI-04 (S):** Admin gửi thông báo chung (khuyến mãi, lịch nghỉ lễ) tới Member.
- **FR-NOTI-05 (M):** Người dùng xem danh sách thông báo trong app.
- **FR-NOTI-06 (M):** Hệ thống gửi thông báo nhắc nhở khi Member bỏ lỡ buổi tập theo 3 mức (FR-PLAN-11, BR-09).
- **FR-NOTI-07 (S):** Hệ thống thông báo cho Trainer khi có kế hoạch chờ duyệt, lịch hẹn mới, lịch hẹn bị hủy/dời, lịch tập trong tuần của Member mình phụ trách bị dời (BR-12), hoặc đánh giá thể trạng mới của Member ảnh hưởng tới kế hoạch hiện hành (BR-31).

### 2.12. ADM – Quản trị hệ thống (Web Admin)

- **FR-ADM-01 (M):** Admin quản lý Member: xem, tìm kiếm, khóa/mở khóa, xem gói tập và lịch sử.
- **FR-ADM-02 (M):** Admin quản lý Trainer: tạo tài khoản, cập nhật hồ sơ, khóa tài khoản.
- **FR-ADM-03 (M):** Admin phân công Trainer cho Member (`TrainerAssignment`).
- **FR-ADM-04 (C):** Admin duyệt yêu cầu bảo lưu gói tập.
- **FR-ADM-05 (S):** Admin quản lý nội dung landing page (banner, giới thiệu).
- **FR-ADM-06 (S):** Admin quản lý mã giảm giá / khuyến mãi (`Promotion`).
- **FR-ADM-07 (C):** Admin xem nhật ký thao tác hệ thống (`AuditLog`).
- **FR-ADM-08 (M):** Admin quản lý danh mục thiết bị của phòng gym (`Equipment`): thêm, sửa, gỡ khỏi danh mục khi phòng gym không còn trang bị (xóa mềm, BR-19). Hệ thống không theo dõi trạng thái hoạt động/bảo trì của từng thiết bị; thiết bị không sử dụng được xử lý bằng đổi bài tập (FR-PLAN-16).
- **FR-ADM-09 (S):** Admin xem và xử lý yêu cầu tư vấn/tập thử (`ConsultationRequest`) gửi từ Landing Page.
- **FR-ADM-10 (S):** Admin cấu hình tham số hệ thống (`SystemSetting`): giờ mở cửa, ngày nghỉ lễ, thời hạn thanh toán, thời hạn hủy lịch hẹn, số ngày nhắc hết hạn gói, ngưỡng chuyên cần, số buổi tập tối đa/tuần theo trình độ (BR-23), số lần yêu cầu AI Service sinh lại tối đa (BR-18), các ngưỡng đánh giá thể trạng và hạn hiệu lực của chỉ số cơ thể (Phụ lục I.2, I.3).
- **FR-ADM-11 (M):** Admin quản lý danh mục mục tiêu tập luyện (`TrainingGoal`) và kiểu lịch tập (`WorkoutSplit`, gồm các buổi mẫu và nhóm cơ chính của từng buổi), cùng ánh xạ mục tiêu – kiểu lịch theo mức ưu tiên (`GoalSplit`). Hệ thống kiểm tra BR-26 khi Admin lưu cấu hình.
- **FR-ADM-12 (C):** Admin quản lý bộ hình tham chiếu ước lượng % mỡ (`BodyFatReference`): hình minh họa, giới tính, khoảng %, giá trị đại diện, thứ tự hiển thị, ẩn/hiện. Hình minh họa phải do phòng gym sở hữu hoặc có giấy phép sử dụng.

### 2.13. RPT – Báo cáo & Thống kê

- **FR-RPT-01 (M):** Admin xem doanh thu theo ngày/tháng/năm, theo gói tập.
- **FR-RPT-02 (M):** Admin xem số lượng hội viên mới, đang hoạt động, hết hạn.
- **FR-RPT-03 (S):** Admin xem lưu lượng check-in theo khung giờ (giờ cao điểm).
- **FR-RPT-04 (S):** Admin xem thống kê hiệu suất Trainer (số buổi, số Member).
- **FR-RPT-05 (C):** Admin xuất báo cáo ra Excel/PDF.

---

## 3. Quy tắc nghiệp vụ (Business Rules)

| Mã | Quy tắc | Liên quan |
|----|---------|-----------|
| BR-01 | Gia hạn khi gói còn hiệu lực tạo `Membership` mới có `startDate` nối tiếp `endDate` của gói hiện tại (trạng thái `UPCOMING`). | FR-PKG-04 |
| BR-02 | `Membership` ở trạng thái `PENDING_PAYMENT` tự hủy sau thời hạn thanh toán cấu hình trong `SystemSetting`. | FR-PKG-09 |
| BR-03 | Tổng thời gian bảo lưu không vượt quá mức tối đa quy định cho từng `MembershipPackage`; `endDate` được cộng thêm số ngày bảo lưu. | FR-PKG-06, FR-ADM-04 |
| BR-04 | Hủy/dời lịch hẹn PT phải thực hiện trước giờ hẹn tối thiểu N giờ (cấu hình). Hủy muộn hoặc vắng mặt vẫn bị trừ buổi PT. | FR-APPT-04, FR-APPT-05 |
| BR-05 | Mỗi Member có tối đa một `WorkoutPlan` và một `MealPlan` ở trạng thái `ACTIVE` tại một thời điểm. | FR-PLAN-07, FR-PLAN-14 |
| BR-06 | Mỗi Member chỉ có một Trainer phụ trách tại một thời điểm. | FR-ADM-03, FR-CHAT-01 |
| BR-07 | Không ghi nhận hai `CheckIn` của cùng một Member trong khoảng thời gian cấu hình (chống quét lặp). | FR-CHK-01, FR-CHK-02 |
| BR-08 | Nếu tỉ lệ chuyên cần (số buổi `ATTENDED` / số buổi trong lịch cố định) trong 2 tuần gần nhất thấp hơn ngưỡng cấu hình, hệ thống đề xuất lịch cố định mới phù hợp với số buổi tập thực tế; ngược lại giữ nguyên lịch cố định. Buổi đã được lùi lịch (BR-12) và được `ATTENDED` vẫn tính vào tử số; buổi `SKIPPED` tính vào mẫu số. Lịch mới được xác định bằng cách thực hiện lại BR-21 → BR-23 với `cap` = min(số ngày rảnh, số buổi tối đa/tuần theo trình độ, số buổi `ATTENDED` trung bình/tuần trong 2 tuần gần nhất làm tròn lên, tối thiểu 1); ngày nghỉ cố định giữ nguyên (BR-25). | FR-PLAN-12, FR-PLAN-17 |
| BR-09 | Mức nhắc nhở bỏ buổi: **Mức 1** — bỏ lỡ 1 buổi, thông báo kèm lịch tuần đã được dời (BR-12, BR-13); **Mức 2** — bỏ lỡ từ 2 buổi liên tiếp trở lên, gửi tối đa 1 lần/tuần, kèm đề xuất lịch mới nếu thỏa BR-08; **Mức 3** — 7 ngày liên tiếp không có `CheckIn` (kiểm tra hằng ngày, độc lập với lịch tập), kèm đề xuất tạo kế hoạch mới. Bộ đếm `missedStreak` tăng 1 với mỗi buổi chuyển sang `RESCHEDULED` hoặc `MISSED`, và đặt lại về 0 khi có buổi `ATTENDED`. Buổi `SKIPPED` và buổi dời do ngày nghỉ lễ (BR-15) không làm tăng bộ đếm. | FR-PLAN-11, FR-NOTI-06 |
| BR-10 | Một buổi tập có PT được tính hoàn thành khi Trainer xác nhận; buổi tự tập được tính hoàn thành khi có `CheckIn` trong ngày. | FR-PLAN-11, FR-PLAN-13 |
| BR-11 | Chỉ `Exercise` ở trạng thái `PUBLISHED`, có toàn bộ `Equipment` yêu cầu còn trong danh mục thiết bị của phòng gym (chưa bị gỡ), mới được đưa vào kế hoạch tập hoặc danh sách bài thay thế. Hệ thống không theo dõi trạng thái hoạt động/bảo trì của thiết bị; thiết bị tạm thời không sử dụng được xử lý bằng đổi bài tập (BR-17). | FR-PLAN-03, FR-PLAN-16, FR-ADM-08 |
| BR-12 | **Lùi lịch trong tuần.** Khi một buổi tự tập bị bỏ lỡ, buổi đó và toàn bộ các buổi tự tập phía sau trong tuần cùng lùi một vị trí sang *ngày tập* kế tiếp; thứ tự các buổi được giữ nguyên. *Ngày tập* là ngày sau ngày hiện tại, đến hết Chủ nhật của tuần hiện tại, có buổi tự tập trong lịch cố định và phòng gym mở cửa. Ngày nghỉ cố định và ngày nghỉ bổ sung (BR-25) **không** được dùng để xếp buổi bị lùi, vì ngày nghỉ có mục đích (Member bận, thời gian phục hồi). Việc lùi lịch được áp dụng tự động, không cần Member xác nhận. | FR-PLAN-12 |
| BR-13 | **Bỏ buổi cuối tuần.** Không có cơ chế tập bù. Khi lùi lịch theo BR-12, buổi tự tập cuối cùng của tuần không còn ngày tập để xếp và chuyển `SKIPPED`, tức Member mất một buổi tập trong tuần. Nếu buổi bị bỏ lỡ là buổi tự tập cuối cùng của tuần (không còn ngày tập nào phía sau), buổi đó chuyển `MISSED` và không lùi. Việc dời lịch chỉ có hiệu lực trong tuần hiện tại: đầu tuần sau, Scheduler sinh `WorkoutSession` mới theo lịch cố định (`WorkoutPlanSession`) của `WorkoutPlan`. | FR-PLAN-12 |
| BR-14 | Buổi tập có PT là mốc cố định, không bị lùi và không được tính là *ngày tập* khi lùi các buổi tự tập (BR-12). Buổi có PT bị bỏ lỡ chuyển `MISSED`, được xử lý theo BR-04, và Member đặt lịch hẹn mới theo FR-APPT-02. | FR-PLAN-12, FR-APPT-05 |
| BR-15 | Khi sinh lịch tuần hoặc khi Admin khai báo ngày nghỉ lễ, buổi tự tập rơi vào ngày phòng gym nghỉ được lùi theo BR-12, BR-13 nhưng không tính là bỏ lỡ (không tăng `missedStreak`, không gửi nhắc nhở). Ngày nghỉ lễ trùng ngày nghỉ cố định hoặc ngày nghỉ bổ sung (BR-25) thì không cần xử lý. | FR-ADM-10, FR-PLAN-12 |
| BR-16 | **Chống chỉ định.** `Exercise` có vùng chống chỉ định trùng với vùng chấn thương khai báo trong `TrainingProfile` bị loại khỏi tập ứng viên của AI Service và khỏi danh sách bài thay thế (BR-17). Khi Trainer chọn bài như vậy lúc soạn kế hoạch, hệ thống hiển thị cảnh báo; Trainer có thể giữ lại nhưng phải ghi lý do. | FR-EXE-07, FR-PLAN-03, FR-PLAN-06, FR-PLAN-16 |
| BR-17 | **Đổi bài tập.** Bài thay thế phải thỏa BR-11, BR-16, BR-28 (theo `BodyAssessment` mới nhất), có ít nhất một nhóm cơ chính trùng với nhóm cơ chính của bài gốc và chưa có trong buổi tập. Danh sách gợi ý được sắp theo thứ tự: cùng loại (`category`) và kiểu chuyển động (`mechanic`) → bài yêu thích (`FavoriteExercise`) → bài Member đã từng tập → độ khó gần trình độ Member → mức trùng nhóm cơ (tính cả nhóm cơ phụ). Chỉ được đổi khi buổi tự tập ở trạng thái `PLANNED` và bài gốc chưa có `WorkoutLog`; buổi tập có PT do Trainer điều chỉnh. Không có bài thay thế phù hợp thì Member bỏ qua bài đó. Buổi được tạo khi lùi lịch (BR-12) lấy nội dung theo `WorkoutPlanExercise` gốc, không mang theo bài đã đổi. | FR-PLAN-16 |
| BR-18 | **Kiểm soát đầu ra AI.** AI Service chỉ được tham chiếu `Exercise` bằng mã (`exerciseId`) thuộc tập ứng viên do backend cung cấp. Kết quả chứa mã không hợp lệ hoặc không đạt kiểm tra độ phủ nhóm cơ yếu (BR-30) bị từ chối và yêu cầu sinh lại, tối đa N lần (cấu hình trong `SystemSetting`); vượt quá số lần cho phép thì báo lỗi và không lưu kế hoạch. | FR-PLAN-03, FR-ADM-10 |
| BR-19 | `Exercise` và `Equipment` đã được tham chiếu không bị xóa vật lý: `Exercise` chuyển `ARCHIVED`, `Equipment` được xóa mềm. Bài `ARCHIVED` vẫn hiển thị trong kế hoạch hiện hành và lịch sử nhưng không được chọn cho kế hoạch mới hoặc làm bài thay thế. Chỉ bài `DRAFT` chưa từng được tham chiếu mới được xóa vật lý. | FR-EXE-03, FR-ADM-08 |
| BR-20 | Bài thay thế kế thừa số set, khoảng rep và thời gian nghỉ của `WorkoutPlanExercise` gốc. Gợi ý tăng mức tạ (FR-PLAN-10) tính theo lịch sử `WorkoutLog` của bài thực tế đã tập. | FR-PLAN-10, FR-PLAN-16 |
| BR-21 | `WorkoutSplit` là **ứng viên** của Member khi được ánh xạ với mục tiêu Member chọn (`GoalSplit`) và trình độ Member nằm trong khoảng [`minLevel`, `maxLevel`] của kiểu lịch. | FR-PLAN-17 |
| BR-22 | **Xếp buổi vào ngày rảnh.** Các buổi chỉ được xếp vào ngày rảnh, theo thứ tự vòng lặp của buổi mẫu (`SplitSessionTemplate`). Hai buổi có chung ít nhất một nhóm cơ chính (`SplitTemplateMuscleGroup`) không được xếp vào hai ngày liền kề, xét theo vòng tuần (Chủ nhật liền kề Thứ 2 tuần sau). Trong các cách xếp hợp lệ, chọn cách có khoảng cách lớn nhất giữa hai ngày tập liên tiếp (theo vòng tuần) là nhỏ nhất; nếu bằng nhau, chọn cách có các ngày tập sớm hơn trong tuần. Ngày rảnh không được xếp buổi là ngày nghỉ bổ sung. | FR-PLAN-17 |
| BR-23 | **Chọn số buổi và kiểu lịch.** Gọi `cap` = min(số ngày rảnh, số buổi tối đa/tuần theo trình độ cấu hình trong `SystemSetting`). Với mỗi kiểu lịch ứng viên (BR-21), số buổi khả thi là giá trị lớn nhất trong `allowedSessionCounts` không vượt `cap` và xếp được theo BR-22. `N*` là số buổi khả thi lớn nhất trong các kiểu lịch ứng viên; chỉ các kiểu đạt `N*` được giữ lại. Còn 1 kiểu: hệ thống tự áp dụng. Từ 2 kiểu trở lên: Member chọn; kiểu có mức ưu tiên cao nhất (giá trị `priority` nhỏ nhất trong `GoalSplit`) được đánh dấu "Đề xuất" và chọn sẵn. Trainer có quyền chọn kiểu lịch bất kỳ cho Member mình phụ trách nhưng vẫn tuân thủ BR-22, BR-25. | FR-PLAN-06, FR-PLAN-17, FR-PLAN-18 |
| BR-24 | Mục tiêu có `requiresTrainer = true` (VD: Thi đấu) chỉ được chọn khi Member có `TrainerAssignment` còn hiệu lực. AI Service không sinh kế hoạch cho mục tiêu này; Trainer soạn kế hoạch theo FR-PLAN-06. | FR-PLAN-01, FR-PLAN-06, FR-PLAN-07 |
| BR-25 | **Ngày nghỉ.** Ngày không thuộc `availableDays` là *ngày nghỉ cố định*; ngày thuộc `availableDays` nhưng không được xếp buổi là *ngày nghỉ bổ sung* (hệ thống xếp để phục hồi). Ngày nghỉ cố định là bất biến với hệ thống: không xếp buổi tự tập vào ngày này trong mọi thao tác (sinh lịch, lùi lịch BR-12, xử lý ngày nghỉ lễ BR-15, đề xuất lịch mới BR-08); Trainer Portal hiển thị các ngày này ở trạng thái khóa. Chỉ Member thay đổi được bằng cách cập nhật `TrainingProfile`; khi đó hệ thống xác định lại lịch cố định (FR-PLAN-17): nếu kiểu lịch hoặc số buổi thay đổi thì tạo kế hoạch mới theo FR-PLAN-14, nếu chỉ thay đổi ngày tập thì lịch cố định mới áp dụng từ tuần kế tiếp. | FR-PLAN-01, FR-PLAN-08, FR-PLAN-12, FR-PLAN-17 |
| BR-26 | **Ràng buộc danh mục kiểu lịch.** (1) Mỗi `TrainingGoal` không yêu cầu PT phải có ít nhất một `WorkoutSplit` cho phép 1 buổi/tuần và áp dụng cho mọi trình độ, bảo đảm hệ thống luôn tạo được lịch. (2) Với mỗi số buổi hợp lệ `n` của một `WorkoutSplit`, xét chuỗi `n` buổi mẫu lấy theo vòng lặp (kể cả cặp buổi cuối – buổi đầu tuần sau): hoặc mọi cặp buổi liền kề đều có chung nhóm cơ chính, hoặc không cặp nào có chung; điều kiện này bảo đảm việc lùi lịch (BR-12) không phá vỡ BR-22 trong tuần. (3) Trong cùng một mục tiêu, các kiểu lịch có `priority` khác nhau. | FR-ADM-11, BR-12, BR-22 |
| BR-27 | **Đánh giá thể trạng.** Mỗi khi lưu `BodyMetric`, backend tạo `BodyAssessment` bằng quy tắc tất định (Phụ lục I), với ngưỡng cấu hình trong `SystemSetting` và ngưỡng % mỡ theo giới tính của Member; AI Service không tham gia đánh giá. Mỗi chỉ số được lấy từ bản ghi mới nhất có chỉ số đó (riêng % mỡ chọn theo BR-33). Phát hiện cần chỉ số chưa có thì bị bỏ qua, không suy diễn; chỉ các phát hiện dựa trên % mỡ được dùng giá trị ước lượng. Chỉ số có ngày đo cách hiện tại quá N ngày (cấu hình) vẫn được dùng nhưng hệ thống hiển thị cảnh báo và gợi ý đo lại. Thiếu chỉ số chỉ làm giảm số hạn chế và ưu tiên được áp dụng, không ngăn việc tạo lịch (Phụ lục I.1). | FR-BODY-08, FR-BODY-09 |
| BR-28 | **Hạn chế va đập.** Mức va đập tối đa cho phép (`maxImpactLevel`) của Member được xác định theo Phụ lục I.2. `Exercise` có `impactLevel` vượt mức này bị loại khỏi tập ứng viên của AI Service và khỏi danh sách bài thay thế (BR-17), kể cả khi là bài yêu thích; Member được hiển thị lý do. Khi Trainer chọn bài như vậy lúc soạn kế hoạch, hệ thống hiển thị cảnh báo; Trainer có thể giữ lại nhưng phải ghi lý do. Quy tắc nhằm giảm tải lên khớp, không hạn chế cardio: bài cardio va đập thấp vẫn được sử dụng. | FR-EXE-10, FR-PLAN-03, FR-PLAN-06, FR-PLAN-16 |
| BR-29 | **Nhóm cơ yếu từ InBody.** Xét trên dữ liệu phân đoạn (`BodySegmentMetric`) theo ngưỡng tại Phụ lục I.3: (1) phân đoạn có khối nạc thấp hơn ngưỡng % so với chuẩn; (2) lệch trái – phải vượt ngưỡng, bên thấp hơn là bên yếu; (3) lệch trên – dưới vượt ngưỡng, cặp phân đoạn thấp hơn là phía yếu. Phân đoạn yếu được ánh xạ sang `MuscleGroup` theo `SegmentMuscleGroup` (Phụ lục I.4); phân đoạn thân không được ánh xạ vì gộp nhiều nhóm cơ. Nhóm cơ yếu hiệu lực là hợp của nhóm Member tự khai báo và nhóm suy ra từ InBody. | FR-PLAN-01, FR-BODY-08 |
| BR-30 | **Ưu tiên nhóm cơ yếu.** Chỉ áp dụng cho các buổi có nhóm cơ chính của buổi mẫu (`SplitTemplateMuscleGroup`) chứa nhóm cơ yếu; không thay đổi kiểu lịch, số buổi, cách xếp ngày (BR-21 → BR-23) và không đưa bài của nhóm cơ yếu vào buổi không có nhóm cơ đó (bảo toàn BR-22). Trong các buổi áp dụng, AI Service ưu tiên bài có nhóm cơ yếu ở vai trò `PRIMARY` và xếp sớm trong buổi; với chi bị lệch trái – phải, ưu tiên bài `UNILATERAL`. Backend kiểm tra: mỗi nhóm cơ yếu thuộc nhóm cơ chính của ít nhất một buổi và có bài ứng viên phù hợp phải có ít nhất một bài `PRIMARY` trong tuần; không đạt thì yêu cầu sinh lại theo BR-18. | FR-PLAN-03, BR-18 |
| BR-31 | **Cập nhật khi có chỉ số mới.** `WorkoutPlan` lưu `bodyAssessmentId` của đánh giá được dùng khi tạo kế hoạch. Đánh giá mới không tự động sửa `WorkoutPlan` `ACTIVE`, nhằm giữ lịch cố định (FR-PLAN-12). Nếu `maxImpactLevel` hoặc tập nhóm cơ yếu thay đổi so với đánh giá của kế hoạch hiện hành, hệ thống đề xuất tạo kế hoạch mới theo FR-PLAN-14; kế hoạch mới chỉ được áp dụng khi Member xác nhận, và với Member có PT thì cần Trainer duyệt (FR-PLAN-07). Danh sách bài thay thế (BR-17) luôn dùng đánh giá mới nhất. | FR-BODY-10, FR-PLAN-14, FR-PLAN-16 |
| BR-32 | **Gợi ý mục tiêu.** Mục tiêu gợi ý được suy ra từ các phát hiện theo Phụ lục I.2; chỉ mang tính tham khảo, không hạn chế lựa chọn của Member và không bao gồm mục tiêu yêu cầu PT (BR-24). | FR-PLAN-19 |
| BR-33 | **Chọn giá trị % mỡ.** Giá trị % mỡ dùng để đánh giá được chọn theo độ tin cậy trước, thời gian sau: (1) giá trị đo bằng InBody (`INBODY`) mới nhất còn hạn hiệu lực (BR-27); (2) nếu không có, giá trị đo bằng thiết bị khác (`DEVICE`) mới nhất còn hạn hiệu lực; (3) nếu không có, giá trị mới nhất trong các giá trị còn lại (đo đã quá hạn hoặc ước lượng), kèm cảnh báo theo BR-27; (4) nếu không có giá trị nào, bỏ qua các quy tắc dựa trên % mỡ. Giá trị ước lượng bằng hình được lưu bằng giá trị đại diện của hình (`representativePercent`); phát hiện dựa trên giá trị ước lượng có `basis = ESTIMATED`. | FR-BODY-03, FR-BODY-08, FR-BODY-11 |
| BR-34 | **Xác định BMR.** Dùng BMR đo bằng InBody khi còn hạn hiệu lực (BR-27); nếu không có, tính BMR bằng công thức theo cân nặng, chiều cao, tuổi và giới tính (VD: Mifflin–St Jeor). Không dùng công thức dựa trên khối nạc khi % mỡ là giá trị ước lượng. | FR-PLAN-04 |

---

## 4. Yêu cầu phi chức năng (Non-functional Requirements)

| Mã | Nhóm | Nội dung |
|----|------|----------|
| NFR-01 | Hiệu năng | Thời gian nhận diện khuôn mặt và phản hồi kết quả check-in không quá 2 giây. |
| NFR-02 | Bảo mật | Mật khẩu được băm (bcrypt); xác thực bằng JWT (access token/refresh token); toàn bộ giao tiếp qua HTTPS. |
| NFR-03 | Quyền riêng tư | Chỉ lưu vector đặc trưng khuôn mặt (face embedding), không lưu ảnh gốc; dữ liệu bị xóa khi Member rút lại sự đồng ý. |
| NFR-04 | An toàn nội dung | Mọi kế hoạch do AI tạo hiển thị tuyên bố miễn trừ: nội dung mang tính tham khảo, không thay thế tư vấn y tế/dinh dưỡng chuyên môn. Kết quả đánh giá thể trạng (FR-BODY-09) là nhận định tham khảo dựa trên chỉ số trở kháng sinh học hoặc giá trị ước lượng, không phải chẩn đoán y tế. Hình tham chiếu và nội dung đánh giá dùng ngôn từ trung tính, không gắn nhãn nhận xét ngoại hình. |
| NFR-05 | Truy vết | Các thao tác nhạy cảm của Admin (check-in thủ công, hoàn tiền, khóa tài khoản) được ghi `AuditLog`. |
| NFR-06 | Tương thích | Mobile App hỗ trợ Android và iOS; Web hỗ trợ các trình duyệt Chrome, Edge, Safari phiên bản mới. |
| NFR-07 | Khả năng giải thích | Mọi hạn chế và ưu tiên áp lên kế hoạch tập truy vết được về phát hiện cụ thể (`BodyAssessmentFinding`): chỉ số gốc, ngưỡng áp dụng, căn cứ đo/ước lượng và thời điểm đo. |

---

## 5. Ràng buộc (Constraints)

- **C-01:** Kiosk check-in sử dụng một webcam gắn ngoài, kết nối với máy tính đặt tại quầy lễ tân.
- **C-02:** Dữ liệu InBody được lấy từ file CSV do máy InBody xuất ra trên máy tính tại phòng gym.
- **C-03:** Thanh toán trực tuyến tích hợp qua cổng VNPay/MoMo (môi trường sandbox trong phạm vi đồ án).

---

## 6. Ma trận Tác nhân – Module

| Module | Guest | Member | Trainer | Admin | AI Service | Payment Gateway | Scheduler |
|--------|:-----:|:------:|:-------:|:-----:|:----------:|:---------------:|:---------:|
| AUTH | ✓ | ✓ | ✓ | ✓ | | | |
| LAND | ✓ | | | ✓ | | | |
| PKG | | ✓ | | ✓ | | | ✓ |
| PAY | | ✓ | | ✓ | | ✓ | |
| CHK | | ✓ | | ✓ | | | |
| BODY | | ✓ | ✓ | ✓ | ✓ *(C)* | | |
| PLAN | | ✓ | ✓ | | ✓ | | ✓ |
| APPT | | ✓ | ✓ | | | | ✓ |
| EXE | | ✓ | ✓ | ✓ | | | |
| CHAT | | ✓ | ✓ | ✓ | | | |
| NOTI | | ✓ | ✓ | ✓ | | | ✓ |
| ADM | | | | ✓ | | | |
| RPT | | | | ✓ | | | |

---

## 7. Thực thể nghiệp vụ chính (tham chiếu cho ERD / Class Diagram)

**Người dùng & phân quyền:** `User`, `Member`, `Trainer`, `Admin`, `FaceData`, `TrainerAssignment`.
- `Member` có `gender` (`MALE` / `FEMALE`) và `dateOfBirth` (BR-27, BR-34).

**Gói tập & thanh toán:** `MembershipPackage`, `Membership`, `MembershipFreezeRequest`, `PTSessionBalance`, `Payment`, `Promotion`.

**Check-in:** `CheckIn`.

**Chỉ số cơ thể:** `BodyMetric`, `BodySegmentMetric`, `BodyFatReference`, `BodyAssessment`, `BodyAssessmentFinding`, `SegmentMuscleGroup`, `WeightLog`.
- `BodyMetric` có `source` (`INBODY_CSV` / `MANUAL` / `OCR` — nguồn của bản ghi), `bodyFatMethod` (`INBODY` / `DEVICE` / `VISUAL_ESTIMATE` — cách xác định riêng % mỡ; bản ghi từ CSV hoặc từ ảnh phiếu InBody có giá trị `INBODY`), `bodyFatReferenceId` (khi ước lượng bằng hình) và `measuredAt`. `weightKg`, `heightCm` là bắt buộc; các chỉ số khác (`bodyFatPercent`, `skeletalMuscleMassKg`, `visceralFatLevel`, `bmr`…) cho phép rỗng. BMI được tính từ cân nặng và chiều cao, không lưu riêng.
- `BodySegmentMetric` lưu khối nạc theo phân đoạn: `segment` (kiểu liệt kê `BodySegment`: `LEFT_ARM` / `RIGHT_ARM` / `TRUNK` / `LEFT_LEG` / `RIGHT_LEG`), `leanMassKg`, `leanPercentOfStandard`.
- `BodyFatReference` là hình tham chiếu ước lượng % mỡ: `gender`, `representativePercent`, `minPercent`, `maxPercent`, `imageUrl`, `displayOrder`, `isActive` — dữ liệu khởi tạo tại Phụ lục H.5.
- `BodyAssessment` là kết quả đánh giá thể trạng, tham chiếu `BodyMetric` kích hoạt đánh giá; có `assessedAt` và `maxImpactLevel` (`LOW` / `MODERATE` / `HIGH`). Mục tiêu gợi ý được suy ra từ các phát hiện theo Phụ lục I.2, không lưu riêng.
- `BodyAssessmentFinding` là từng phát hiện: `type` (`HIGH_BMI` / `HIGH_BODY_FAT` / `HIGH_VISCERAL_FAT` / `LOW_MUSCLE_MASS` / `WEAK_SEGMENT` / `LEFT_RIGHT_IMBALANCE` / `UPPER_LOWER_IMBALANCE`), `segment` (nếu có), `measuredValue`, `thresholdValue`, `basis` (`MEASURED` / `ESTIMATED`), `measuredAt`.
- `SegmentMuscleGroup` ánh xạ loại phân đoạn (`ARM` / `LEG`) với `MuscleGroup` — Phụ lục I.4.

**Danh mục tập luyện:** `TrainingGoal`, `WorkoutSplit`, `GoalSplit`, `SplitSessionTemplate`, `SplitTemplateMuscleGroup` — dữ liệu khởi tạo tại Phụ lục H.
- `TrainingGoal` có thuộc tính `requiresTrainer` (BR-24).
- `WorkoutSplit` có `allowedSessionCounts` (các số buổi/tuần hợp lệ), `minLevel`, `maxLevel`; `GoalSplit` lưu `priority` (1 là cao nhất, không trùng trong cùng mục tiêu).
- `SplitSessionTemplate` là buổi mẫu trong chu kỳ của kiểu lịch (`cycleOrder`, tên buổi, VD: Push); `SplitTemplateMuscleGroup` là các nhóm cơ chính của buổi mẫu.

**Kế hoạch:** `TrainingProfile`, `NutritionProfile`, `WorkoutPlan`, `MealPlan`, `WorkoutPlanSession`, `WorkoutPlanExercise`, `WorkoutSession`, `WorkoutSessionExercise`, `WorkoutLog`.
- `WorkoutPlan`, `MealPlan` có thuộc tính `status` (`DRAFT` / `PENDING_REVIEW` / `ACTIVE` / `ARCHIVED`) và `createdBy` (`AI` / `TRAINER` / `MEMBER`).
- `WorkoutSession` tham chiếu `WorkoutPlanSession` (`workoutPlanSessionId`), có thuộc tính `originalDate` (ngày theo lịch cố định), `scheduledDate` (ngày thực tế sau khi dời), `rescheduledFromId` (tham chiếu buổi bị bỏ lỡ mà buổi này thay thế) và `status` (`PLANNED` / `ATTENDED` / `RESCHEDULED` / `MISSED` / `SKIPPED`) — xem Phụ lục E.
- `WorkoutPlan` lưu `splitId` (kiểu lịch áp dụng), `bodyAssessmentId` (đánh giá thể trạng dùng khi tạo kế hoạch, cho phép rỗng, BR-31) và `missedStreak` (số buổi bỏ lỡ liên tiếp, BR-09).
- `TrainingProfile` lưu `goalId`, `level`, `availableDays` (các ngày rảnh trong tuần), `injuredRegions` (danh sách `BodyRegion`) và các nhóm cơ yếu do Member tự khai báo (nhóm cơ yếu từ InBody lấy từ `BodyAssessment`, BR-29); không lưu số buổi/tuần (FR-PLAN-01).
- `WorkoutPlanSession` là buổi trong lịch cố định (`sessionOrder`, `dayOfWeek`, tham chiếu `SplitSessionTemplate`). Ngày nghỉ cố định và ngày nghỉ bổ sung được suy ra từ `availableDays` và `WorkoutPlanSession`, không lưu riêng (BR-25).
- `WorkoutPlanExercise` là bài tập trong buổi cố định (`orderInSession`, `sets`, `repMin`, `repMax`, `restSeconds`, `overrideReason` — lý do Trainer giữ bài bị cảnh báo theo BR-16, BR-28).
- `WorkoutSessionExercise` là bài tập thực tế trong từng buổi (`exerciseId`, `isSwapped`, `swapReason`: `EQUIPMENT_BROKEN` / `EQUIPMENT_BUSY` / `PERSONAL` / `OTHER`), được sao từ `WorkoutPlanExercise` khi sinh buổi (FR-PLAN-16, BR-17).
- `WorkoutLog` ghi theo `WorkoutSessionExercise` (`setNo`, `weightKg`, `reps`).

**Bài tập & thiết bị:** `Exercise`, `MuscleGroup`, `ExerciseMuscleGroup`, `ExerciseContraindication`, `Equipment`, `ExerciseEquipment`, `FavoriteExercise`.
- `Exercise` có `category` (`STRENGTH` / `CARDIO` / `HYBRID` / `RECOVERY`), `mechanic` (`COMPOUND` / `ISOLATION`), `difficulty`, `impactLevel` (`LOW` / `MODERATE` / `HIGH`), `laterality` (`BILATERAL` / `UNILATERAL`), `videoSource` (`UPLOAD` / `YOUTUBE`), `videoUrl` và `status` (`DRAFT` / `PENDING_REVIEW` / `PUBLISHED` / `ARCHIVED`) — xem Phụ lục F.
- `ExerciseMuscleGroup` có `role` (`PRIMARY` / `SECONDARY`); `ExerciseContraindication` lưu `bodyRegion`. Kiểu liệt kê `BodyRegion` dùng chung cho `TrainingProfile` và `ExerciseContraindication`.
- `Equipment` là danh mục thiết bị của phòng gym, xóa mềm bằng `deletedAt`, không có trạng thái hoạt động/bảo trì (FR-ADM-08).

**Lịch hẹn:** `TrainerSchedule`, `Appointment`.

**Giao tiếp:** `Conversation`, `Message`, `MessageReport`, `Notification`.

**Quản trị:** `ConsultationRequest`, `SystemSetting`, `AuditLog`.

---

## 8. Các quyết định đã chốt

| # | Vấn đề | Quyết định | Yêu cầu liên quan |
|---|--------|------------|-------------------|
| 1 | Module CHAT thuộc phạm vi chính hay mở rộng? | Thuộc phạm vi chính, mức ưu tiên M. | FR-CHAT-01 → 03 |
| 2 | Có tách vai trò Lễ tân khỏi Admin? | Không tách. Admin kiêm các nghiệp vụ tại quầy (check-in thủ công, thu tiền, nhập dữ liệu InBody). Hệ thống phân quyền theo permission để có thể bổ sung vai trò `STAFF` trong hướng phát triển mà không thay đổi kiến trúc. | FR-AUTH-03, mục 1.4 |
| 3 | Face Recognition chạy tại thiết bị quầy (edge) hay server? | Xử lý phía server. Kiosk (ứng dụng web) tại quầy lấy khung hình từ webcam và gửi về Face Service ở backend để so khớp. Hệ thống chỉ lưu vector đặc trưng khuôn mặt (face embedding), không lưu ảnh gốc. | FR-AUTH-07, FR-AUTH-09, FR-CHK-01, NFR-01, NFR-03, C-01 |
| 4 | Kế hoạch do AI gợi ý có bắt buộc PT duyệt? | Bắt buộc với Member có PT: kế hoạch ở trạng thái `PENDING_REVIEW` cho đến khi Trainer duyệt. Member không có PT: kế hoạch được áp dụng ngay, kèm tuyên bố miễn trừ. | FR-PLAN-07, NFR-04 |
| 5 | Theo dõi buổi tập bằng cách nào? | Buổi tự tập được xác định qua dữ liệu `CheckIn` trong ngày; buổi tập có PT được xác định qua xác nhận của Trainer. Member không phải đánh dấu hoàn thành từng bài tập, chỉ ghi nhận tạ/set/rep thực tế. | FR-PLAN-09, FR-PLAN-11, FR-PLAN-13, BR-09, BR-10 |
| 6 | Member bỏ lỡ 1 buổi trong tuần thì xử lý lịch thế nào? | Tự động lùi buổi bị lỡ và các buổi phía sau sang ngày tập kế tiếp theo lịch cố định, giữ nguyên thứ tự (VD: thứ 2 tập Ngực bị lỡ → thứ 3 tập Ngực). Không dùng ngày nghỉ, chỉ lùi đến Chủ nhật của tuần hiện tại; buổi cuối tuần chuyển `SKIPPED` (không tập bù, ưu tiên thời gian phục hồi). Tuần sau trở về lịch cố định. Buổi có PT không bị lùi. | FR-PLAN-12, BR-12 → BR-15 |
| 7 | Có theo dõi trạng thái hỏng/bảo trì của thiết bị? | Không. `Equipment` chỉ là danh mục thiết bị của phòng gym. Khi thiết bị không sử dụng được (hỏng hoặc đang có người dùng), Member tự đổi sang bài có chung nhóm cơ chính; việc đổi chỉ áp dụng cho buổi tập đó, không sửa kế hoạch. | FR-ADM-08, FR-PLAN-16, BR-11, BR-17 |
| 8 | Mục tiêu tập luyện và kiểu lịch tập được xác định thế nào? | Mục tiêu là danh mục có sẵn, Member chọn một. Mỗi mục tiêu ánh xạ với các kiểu lịch (Full Body, Upper/Lower, Push/Pull/Legs…) theo mức ưu tiên. Backend chọn kiểu lịch bằng quy tắc, không dùng AI; Member chỉ được chọn khi có từ 2 kiểu cùng đạt số buổi lớn nhất. AI Service chỉ chọn bài tập cho từng buổi. | FR-PLAN-01, FR-PLAN-17, FR-PLAN-18, BR-21 → BR-24 |
| 9 | Xử lý ngày Member không rảnh thế nào? | Là ngày nghỉ cố định; hệ thống không được thay đổi, chỉ xếp lịch xung quanh. Hệ thống có thể thêm ngày nghỉ bổ sung để phục hồi. Luôn tạo được lịch khi Member có ít nhất 1 ngày rảnh (VD: rảnh 1 ngày → Full Body), vì tập ít vẫn tốt hơn không tập. Bỏ trường số buổi/tuần. | FR-PLAN-01, FR-PLAN-08, FR-PLAN-17, BR-25, BR-26 |
| 10 | Bài tập do Trainer tạo có cần duyệt? | Có. Bài do Trainer tạo phải được Admin duyệt trước khi công khai. Bài đã được tham chiếu chỉ được ẩn, không xóa. | FR-EXE-08, BR-19 |
| 11 | Dữ liệu InBody ảnh hưởng kế hoạch tập thế nào? | Backend đánh giá thể trạng bằng quy tắc, không dùng AI. Hai tác động lên nội dung buổi tập: loại bài va đập cao khi % mỡ/BMI cao (ràng buộc cứng) và ưu tiên nhóm cơ yếu ở mức phân đoạn tay/chân (ưu tiên mềm); ngoài ra gợi ý mục tiêu. Không thay đổi kiểu lịch, số buổi và cách xếp ngày. Chỉ số mới không tự sửa kế hoạch đang chạy, chỉ đề xuất kế hoạch mới. | FR-BODY-08 → 10, FR-PLAN-03, FR-PLAN-19, BR-27 → BR-32 |
| 12 | Member không có dữ liệu InBody thì xử lý thế nào? | Các chỉ số đặc thù của InBody được để trống; cân nặng và chiều cao bắt buộc. % mỡ nhập từ thiết bị khác hoặc ước lượng bằng hình tham chiếu theo giới tính (hình minh họa tự thiết kế hoặc có giấy phép). Giá trị đo luôn được ưu tiên hơn giá trị ước lượng; kế hoạch vẫn được tạo ở mọi mức dữ liệu. | FR-BODY-03, FR-BODY-11, FR-ADM-12, BR-33, BR-34 |

---

## Phụ lục A. Máy trạng thái `Membership`

```mermaid
stateDiagram-v2
    [*] --> PENDING_PAYMENT : Member đăng ký / gia hạn gói
    PENDING_PAYMENT --> ACTIVE : Thanh toán thành công, startDate là hôm nay hoặc trước đó
    PENDING_PAYMENT --> UPCOMING : Thanh toán thành công, startDate sau hôm nay (gia hạn nối tiếp)
    PENDING_PAYMENT --> CANCELLED : Quá hạn thanh toán / Member hủy
    UPCOMING --> ACTIVE : Scheduler - đến startDate
    ACTIVE --> PAUSED : Admin duyệt yêu cầu bảo lưu
    PAUSED --> ACTIVE : Hết thời gian bảo lưu (endDate cộng thêm số ngày bảo lưu)
    ACTIVE --> EXPIRED : Scheduler - quá endDate
    ACTIVE --> CANCELLED : Admin hoàn tiền
    EXPIRED --> [*]
    CANCELLED --> [*]
```

Điều kiện check-in (FR-CHK-03): Member có ít nhất một `Membership` ở trạng thái `ACTIVE`.

## Phụ lục B. Luồng phát hiện buổi tập bị bỏ lỡ

```mermaid
flowchart TD
    A[Scheduler chạy cuối ngày cho từng Member] --> P{Membership ACTIVE?}
    P -- Không --> END[Kết thúc]
    P -- Có --> B{"Hôm nay có WorkoutSession<br/>ở trạng thái PLANNED?"}
    B -- Không --> L3
    B -- Có --> C{Buổi tập có PT?}
    C -- Có --> D{Trainer đã xác nhận hoàn thành?}
    C -- Không --> E{Member có CheckIn trong ngày?}
    D -- Có --> OK["status = ATTENDED<br/>missedStreak = 0"]
    E -- Có --> OK
    D -- Không --> PT["status = MISSED<br/>xử lý theo BR-04, BR-14<br/>missedStreak + 1"]
    E -- Không --> G{"Còn ngày tập theo lịch<br/>đến hết Chủ nhật? (BR-12)"}
    G -- Có --> R["Buổi cũ: RESCHEDULED<br/>Lùi các buổi sang ngày tập kế tiếp<br/>Buổi cuối tuần: SKIPPED (Phụ lục D)<br/>missedStreak + 1"]
    G -- Không --> MS["status = MISSED (BR-13)<br/>missedStreak + 1"]
    R --> F{missedStreak}
    MS --> F
    PT --> F
    F -- "= 1" --> N1["Nhắc mức 1<br/>+ gửi lịch tuần đã cập nhật"]
    F -- ">= 2" --> N2["Nhắc mức 2 (tối đa 1 lần/tuần)<br/>+ đề xuất lịch mới nếu thỏa BR-08"]
    OK --> L3
    N1 --> L3
    N2 --> L3
    L3{"7 ngày liên tiếp không CheckIn<br/>và chưa gửi mức 3 trong chuỗi này?"}
    L3 -- Có --> N3[Nhắc mức 3 + đề xuất tạo kế hoạch mới]
    L3 -- Không --> END
    N3 --> END
```

*Ghi chú:* bước kiểm tra mức 3 chạy cho mọi Member có `Membership` ở trạng thái `ACTIVE`, kể cả ngày không có lịch tập. Đề xuất lịch mới (mức 2) và kế hoạch mới (mức 3) chỉ được áp dụng sau khi Member xác nhận; riêng việc dời lịch trong tuần được áp dụng tự động.

## Phụ lục C. Bảng ánh xạ mã yêu cầu (v1.0 → v1.1)

| Mã v1.0 | Mã v1.1 | Ghi chú |
|---------|---------|---------|
| FR-AUTH-07 (S) | FR-AUTH-07 (M) | Nâng ưu tiên theo phạm vi lõi |
| FR-CHK-03 (Face Recognition) | FR-CHK-01 (M) | Nâng ưu tiên |
| FR-CHK-03 (webcam) | C-01 | Chuyển sang Ràng buộc |
| FR-CHK-04 → 07 | FR-CHK-03 → 06 | Đánh số lại |
| FR-BODY-01 (chụp ảnh phiếu) | FR-BODY-07 (C) | Thay bằng nhập CSV (FR-BODY-01) |
| FR-BODY-02, FR-BODY-04 | FR-BODY-03 | Gộp yêu cầu trùng |
| FR-BODY-03 (xem lại kết quả trích xuất) | FR-BODY-07 | Gộp vào luồng đọc ảnh |
| FR-PLAN-01 (mục tiêu tập) | FR-PLAN-01 | |
| FR-PLAN-01 (chế độ ăn) | FR-PLAN-02, FR-PLAN-04 | Tách hồ sơ đầu vào và mức tư vấn |
| FR-PLAN-02 | FR-PLAN-03 | |
| FR-PLAN-04 | FR-PLAN-04 | |
| FR-PLAN-05 (Trainer tạo kế hoạch) | FR-PLAN-06 | |
| FR-PLAN-05 (Trainer duyệt AI) | FR-PLAN-07 (M) | Làm rõ quy tắc duyệt |
| FR-PLAN-06 (xem kế hoạch, đánh dấu hoàn thành) | FR-PLAN-08 | Bỏ đánh dấu hoàn thành từng bài; chuyên cần xác định qua `CheckIn` |
| FR-PLAN-06 (cân nặng hằng tuần) | FR-BODY-04, FR-PLAN-05 | |
| FR-PLAN-06 (tạ/rep/set) | FR-PLAN-09, FR-PLAN-10 | |
| FR-PLAN-03 (thông báo nghỉ tập) | FR-PLAN-11, FR-NOTI-06, BR-09 | Định nghĩa rõ các mức nhắc |
| FR-PLAN-03 (lên lại lịch) | FR-PLAN-12 | |
| FR-PLAN-03 (duy trì lịch / Member hay bỏ tập) | FR-PLAN-12, BR-08 | |
| FR-PLAN-07 (Trainer xác nhận buổi tập) | FR-PLAN-13 | |
| FR-PLAN-07 (Member tạo lịch mới) | FR-PLAN-14 | |
| Mục 2.12 (Trainer lên lịch trên Web) | FR-PLAN-06 | Gộp; cập nhật nền tảng Trainer |
| FR-CHAT-01 → 03 (S) | FR-CHAT-01 → 03 (M) | Nâng ưu tiên theo phạm vi lõi |
| FR-CHAT-04 (PT xem chỉ số Member) | FR-BODY-06, FR-PLAN-15 | Chuyển đúng module |
| FR-ADM-04 (S) | FR-ADM-04 (C) | Thống nhất với FR-PKG-06 |
| Module BOT (ma trận) | — | Chuyển sang Ngoài phạm vi (mục 1.4) |

## Phụ lục D. Thuật toán lùi lịch trong tuần (BR-12, BR-13)

**Nguyên tắc:** ngày nghỉ cố định và ngày nghỉ bổ sung (BR-25) có mục đích (Member bận, thời gian phục hồi) nên không bao giờ được dùng để xếp buổi bị lùi. Hệ thống không có cơ chế tập bù; mất một buổi tập trong tuần là chấp nhận được.

**Đầu vào:** buổi tự tập `S` bị bỏ lỡ vào ngày `d`; danh sách `WorkoutSession` của tuần hiện tại; lịch nghỉ lễ trong `SystemSetting`.

1. Lập danh sách *ngày tập* còn lại `D` = các ngày `x` với `d < x ≤ Chủ nhật` của tuần, sao cho ngày `x` có buổi tự tập ở trạng thái `PLANNED` và phòng gym mở cửa. Ngày nghỉ (cố định và bổ sung) và ngày có buổi tập có PT không thuộc `D`. Sắp xếp `D` tăng dần.
2. Nếu `D` rỗng (buổi `S` là buổi tự tập cuối tuần): `S.status = MISSED`, chuyển sang bước 6.
3. `S.status = RESCHEDULED`. Tạo buổi mới `S'` thuộc cùng buổi cố định với `S` (`workoutPlanSessionId`), có `originalDate = S.originalDate`, `rescheduledFromId = S.id`, `status = PLANNED`; danh sách `WorkoutSessionExercise` của `S'` lấy theo `WorkoutPlanExercise` gốc, không mang theo bài đã đổi (BR-17). Gán `current = S'`.
4. Duyệt lần lượt từng ngày `x` trong `D`: gọi `P` là buổi đang xếp ở ngày `x`; đặt `current.scheduledDate = x`; gán `current = P` (buổi `P` bị lùi sang ngày tập kế tiếp).
5. Sau khi duyệt hết `D`, buổi `current` còn lại (buổi cuối tuần) chuyển `status = SKIPPED`.
6. Gửi thông báo lịch tuần đã cập nhật cho Member (FR-NOTI-06), và cho Trainer phụ trách nếu có (FR-NOTI-07).

*Hệ quả:* mỗi lần bỏ lỡ một buổi tự tập, Member mất đúng một buổi (buổi cuối tuần). Khoảng nghỉ giữa các ngày tập trong tuần không thay đổi. Nhờ ràng buộc BR-26(2) của danh mục kiểu lịch, ràng buộc phục hồi BR-22 được bảo toàn cho mọi cặp ngày trong tuần sau khi lùi. Riêng cặp Chủ nhật – Thứ 2 tuần kế tiếp có thể có hai buổi chung nhóm cơ chính khi lịch có buổi vào cả hai ngày này; trường hợp hiếm này được chấp nhận để giữ nguyên quy tắc tuần sau trở về lịch cố định.

**Ví dụ minh họa** (ô `—` là ngày nghỉ cố định hoặc ngày nghỉ bổ sung):

*Ví dụ 1 — Lùi lịch thông thường.* Member nghỉ Thứ 2. Các buổi lùi sang ngày tập kế tiếp; Thứ 4 và cuối tuần vẫn là ngày nghỉ; buổi Vai bị bỏ.

| | T2 | T3 | T4 | T5 | T6 | T7 | CN |
|---|---|---|---|---|---|---|---|
| Lịch cố định | Ngực | Lưng | — | Chân | Vai | — | — |
| Sau khi lùi | ~~Ngực~~ (`RESCHEDULED`) | **Ngực** | — | **Lưng** | **Chân** | — | — |

Buổi Vai: `SKIPPED`.

*Ví dụ 2 — Có buổi tập với PT.* Member nghỉ Thứ 2. Buổi có PT ở Thứ 4 giữ nguyên, các buổi tự tập lùi qua nó; buổi Chân bị bỏ.

| | T2 | T3 | T4 | T5 | T6 | T7 | CN |
|---|---|---|---|---|---|---|---|
| Lịch cố định | Ngực | Lưng | Buổi PT | — | Chân | — | — |
| Sau khi lùi | ~~Ngực~~ (`RESCHEDULED`) | **Ngực** | Buổi PT | — | **Lưng** | — | — |

Buổi Chân: `SKIPPED`.

*Ví dụ 3 — Bỏ lỡ buổi cuối tuần.* Member nghỉ Thứ 6. Không còn ngày tập nào phía sau, buổi Chân chuyển `MISSED` và không được xếp sang Thứ 7 hay Chủ nhật.

| | T2 | T3 | T4 | T5 | T6 | T7 | CN |
|---|---|---|---|---|---|---|---|
| Lịch cố định | Ngực | — | Lưng | — | Chân | — | — |
| Kết quả | Ngực ✓ | — | Lưng ✓ | — | ~~Chân~~ (`MISSED`) | — | — |

Tuần sau, Scheduler sinh lịch mới theo lịch cố định ban đầu.

## Phụ lục E. Máy trạng thái `WorkoutSession`

```mermaid
stateDiagram-v2
    [*] --> PLANNED : Scheduler sinh lịch đầu tuần từ lịch cố định / tạo mới khi dời lịch (BR-12)
    PLANNED --> PLANNED : Bị lùi sang ngày tập kế tiếp - cập nhật scheduledDate
    PLANNED --> ATTENDED : Có CheckIn trong ngày / Trainer xác nhận (BR-10)
    PLANNED --> RESCHEDULED : Bỏ lỡ, đã lùi sang ngày tập kế tiếp (BR-12)
    PLANNED --> MISSED : Bỏ lỡ buổi tự tập cuối tuần (BR-13) hoặc buổi có PT (BR-14)
    PLANNED --> SKIPPED : Buổi cuối tuần bị đẩy ra ngoài tuần khi lùi lịch (BR-13)
    ATTENDED --> [*]
    RESCHEDULED --> [*]
    MISSED --> [*]
    SKIPPED --> [*]
```

| Trạng thái | Ý nghĩa | Tăng `missedStreak` |
|---|---|:---:|
| `PLANNED` | Đã xếp lịch, chưa diễn ra | — |
| `ATTENDED` | Đã hoàn thành (đặt lại bộ đếm về 0) | — |
| `RESCHEDULED` | Bị bỏ lỡ và đã được lùi sang ngày tập kế tiếp trong tuần | ✓ |
| `MISSED` | Bị bỏ lỡ và không lùi được (buổi tự tập cuối tuần, hoặc buổi có PT) | ✓ |
| `SKIPPED` | Không bị Member bỏ lỡ, nhưng là buổi cuối tuần bị đẩy ra ngoài tuần khi lùi lịch | ✗ |

## Phụ lục F. Máy trạng thái `Exercise`

```mermaid
stateDiagram-v2
    [*] --> DRAFT : Trainer tạo bài tập
    [*] --> PUBLISHED : Admin tạo bài tập
    DRAFT --> PENDING_REVIEW : Trainer gửi duyệt
    PENDING_REVIEW --> PUBLISHED : Admin duyệt (FR-EXE-08)
    PENDING_REVIEW --> DRAFT : Admin từ chối, ghi lý do
    PUBLISHED --> ARCHIVED : Admin ẩn bài tập (BR-19)
    ARCHIVED --> PUBLISHED : Admin khôi phục
    DRAFT --> [*] : Xóa vật lý (chưa từng được tham chiếu)
```

| Trạng thái | Ý nghĩa | Hiển thị trong thư viện | Được chọn cho kế hoạch mới / đổi bài |
|---|---|:---:|:---:|
| `DRAFT` | Trainer đang soạn hoặc bị Admin từ chối | ✗ | ✗ |
| `PENDING_REVIEW` | Chờ Admin duyệt | ✗ | ✗ |
| `PUBLISHED` | Đã công khai | ✓ | ✓ |
| `ARCHIVED` | Đã ẩn; vẫn hiển thị trong kế hoạch hiện hành và lịch sử tập | ✗ | ✗ |

## Phụ lục G. Thuật toán xác định kiểu lịch và lịch cố định (BR-21 → BR-23)

**Nguyên tắc:** ngày nghỉ cố định (Member không rảnh) là bất biến; hệ thống chỉ xếp lịch xung quanh các ngày này và có thể thêm ngày nghỉ bổ sung để phục hồi. Tập ít vẫn tốt hơn không tập, nên hệ thống luôn tạo được lịch khi Member có ít nhất 1 ngày rảnh. Việc xác định do backend thực hiện theo quy tắc (tất định, kiểm thử được); AI Service chỉ chọn bài tập cho từng buổi. Đánh giá thể trạng (Phụ lục I) không tham gia xác định kiểu lịch, chỉ tác động vào bước 8.

**Đầu vào:** mục tiêu, trình độ, `availableDays` (tối thiểu 1 ngày) trong `TrainingProfile`; số buổi tối đa/tuần theo trình độ trong `SystemSetting`.

1. Nếu mục tiêu có `requiresTrainer = true`: chuyển Trainer soạn kế hoạch (BR-24), kết thúc.
2. `cap` = min(số ngày rảnh, số buổi tối đa/tuần theo trình độ).
3. Lập tập kiểu lịch ứng viên theo BR-21.
4. Với mỗi kiểu lịch ứng viên, xét các giá trị `n` trong `allowedSessionCounts` với `n ≤ cap`, theo thứ tự giảm dần:
   - lấy chuỗi `n` buổi mẫu theo vòng lặp `cycleOrder` (VD: Push/Pull/Legs với `n` = 6 → Push, Pull, Legs, Push, Pull, Legs);
   - duyệt các cách chọn `n` ngày trong `availableDays` (tối đa C(7, n) tổ hợp), gán chuỗi buổi theo thứ tự ngày trong tuần;
   - nếu có cách xếp thỏa BR-22 thì `n` là số buổi khả thi của kiểu lịch; dừng xét kiểu lịch này.
5. `N*` = số buổi khả thi lớn nhất; giữ các kiểu lịch đạt `N*` (BR-23).
6. Còn 1 kiểu lịch: tự áp dụng. Từ 2 kiểu trở lên: Member chọn, kiểu có mức ưu tiên cao nhất được đánh dấu "Đề xuất" (FR-PLAN-18).
7. Tạo `WorkoutPlanSession` theo cách xếp tốt nhất của kiểu lịch được chọn (BR-22). Ngày rảnh không được xếp buổi là ngày nghỉ bổ sung.
8. AI Service chọn `Exercise` cho từng buổi (FR-PLAN-03) từ tập ứng viên đã lọc theo đánh giá thể trạng, ưu tiên nhóm cơ yếu (Phụ lục I.7); kế hoạch được duyệt hoặc áp dụng theo FR-PLAN-07.

*Tính đúng:* nhờ BR-26(1), bước 5 luôn có ít nhất một kiểu lịch với `N*` ≥ 1, nên luồng không có nhánh "không xếp được lịch".

```mermaid
flowchart TD
    A["Đầu vào: mục tiêu, trình độ,<br/>ngày rảnh (tối thiểu 1 ngày)"] --> R{"Mục tiêu yêu cầu PT? (BR-24)"}
    R -- Có --> TR["Trainer soạn kế hoạch<br/>(ngày nghỉ cố định bị khóa - BR-25)"]
    R -- Không --> B["cap = min(số ngày rảnh,<br/>số buổi tối đa theo trình độ)"]
    B --> C["Lọc kiểu lịch ứng viên<br/>theo mục tiêu, trình độ (BR-21)"]
    C --> D["Mỗi kiểu lịch: tìm số buổi hợp lệ lớn nhất ≤ cap<br/>xếp được vào ngày rảnh (BR-22)"]
    D --> E["N* = số buổi lớn nhất<br/>Giữ các kiểu lịch đạt N* (BR-23)"]
    E --> F{Số kiểu lịch đạt N*}
    F -- "1" --> G[Tự áp dụng kiểu lịch]
    F -- ">= 2" --> H["Member chọn<br/>kiểu ưu tiên cao nhất được đánh dấu Đề xuất"]
    H --> G
    G --> I["Tạo WorkoutPlanSession theo cách xếp đều nhất (BR-22)<br/>Ngày rảnh còn lại = ngày nghỉ bổ sung"]
    I --> J["AI Service chọn Exercise cho từng buổi<br/>theo đánh giá thể trạng (FR-PLAN-03, Phụ lục I.7)"]
    J --> K{Member có PT?}
    K -- Có --> L["WorkoutPlan: PENDING_REVIEW<br/>Trainer duyệt (FR-PLAN-07)"]
    K -- Không --> M["WorkoutPlan: ACTIVE<br/>kèm tuyên bố miễn trừ (NFR-04)"]
```

**Ví dụ minh họa** (mục tiêu Tăng cơ; **✕** = ngày nghỉ cố định, **○** = ngày nghỉ bổ sung; số liệu theo Phụ lục H):

*Ví dụ 1 — Chỉ rảnh Thứ 4, trình độ bất kỳ.* `cap` = 1. Chỉ Full Body cho phép 1 buổi, hệ thống tự áp dụng.

| T2 | T3 | T4 | T5 | T6 | T7 | CN |
|---|---|---|---|---|---|---|
| ✕ | ✕ | **Full Body** | ✕ | ✕ | ✕ | ✕ |

*Ví dụ 2 — Rảnh T2, T3, T4, trình độ Trung cấp.* `cap` = 3. Số buổi khả thi: Push/Pull/Legs 3 buổi; Full Body 2 buổi (không tập 2 ngày liền); Upper/Lower 2 buổi (chỉ hợp lệ ở 2 hoặc 4 buổi). `N*` = 3, chỉ Push/Pull/Legs đạt, hệ thống tự áp dụng.

| T2 | T3 | T4 | T5 | T6 | T7 | CN |
|---|---|---|---|---|---|---|
| **Push** | **Pull** | **Legs** | ✕ | ✕ | ✕ | ✕ |

*Ví dụ 3 — Rảnh T2, T3, T4, trình độ Mới bắt đầu.* Push/Pull/Legs bị loại theo trình độ. Upper/Lower và Full Body cùng đạt `N*` = 2, **Member được chọn**; Upper/Lower được đánh dấu "Đề xuất" vì có mức ưu tiên cao hơn với mục tiêu Tăng cơ. Cả hai phương án đều xếp vào T2, T4 (cách đều nhất); T3 là ngày nghỉ bổ sung.

| Phương án | T2 | T3 | T4 | T5 | T6 | T7 | CN |
|---|---|---|---|---|---|---|---|
| Upper/Lower *(Đề xuất)* | **Upper** | ○ | **Lower** | ✕ | ✕ | ✕ | ✕ |
| Full Body | **FB-A** | ○ | **FB-B** | ✕ | ✕ | ✕ | ✕ |

*Ví dụ 4 — Rảnh cả 7 ngày, trình độ Mới bắt đầu.* `cap` = min(7, 4) = 4. Upper/Lower đạt 4 buổi, Full Body tối đa 3 buổi, hệ thống tự áp dụng Upper/Lower và thêm 3 ngày nghỉ bổ sung. Cách xếp được chọn có khoảng cách lớn nhất giữa hai ngày tập là 2 ngày, với các ngày tập sớm nhất trong tuần.

| T2 | T3 | T4 | T5 | T6 | T7 | CN |
|---|---|---|---|---|---|---|
| **Upper** | **Lower** | ○ | **Upper** | ○ | **Lower** | ○ |

Kiểm tra BR-22: hai buổi Upper (T2, T5) và hai buổi Lower (T3, T7) không rơi vào hai ngày liền kề, kể cả cặp Chủ nhật – Thứ 2 tuần sau.

## Phụ lục H. Dữ liệu khởi tạo danh mục mục tiêu và kiểu lịch

*Dữ liệu minh họa để khởi tạo hệ thống; cần huấn luyện viên chuyên môn xác nhận trước khi vận hành. Admin chỉnh sửa được qua FR-ADM-11.*

**H.1. Mục tiêu tập luyện (`TrainingGoal`)**

| Mã | Tên | Yêu cầu PT | Mô tả |
|---|---|:---:|---|
| `FAT_LOSS` | Giảm mỡ | ✗ | Giảm tỉ lệ mỡ cơ thể, duy trì khối cơ |
| `MUSCLE_GAIN` | Tăng cơ | ✗ | Tăng khối lượng cơ |
| `RECOMPOSITION` | Tái cấu trúc cơ thể | ✗ | Đồng thời giảm mỡ và tăng cơ, cải thiện vóc dáng |
| `STRENGTH` | Tăng sức mạnh | ✗ | Tăng mức tạ tối đa ở các bài compound |
| `ENDURANCE` | Sức bền & khỏe khoắn | ✗ | Cải thiện sức bền tim mạch và thể lực chung |
| `MOBILITY` | Dẻo dai & phục hồi | ✗ | Cải thiện độ linh hoạt, hỗ trợ phục hồi |
| `MAINTENANCE` | Duy trì | ✗ | Duy trì thể trạng hiện tại |
| `COMPETITION` | Thi đấu | ✓ | Chuẩn bị thi đấu; kế hoạch do Trainer soạn (BR-24) |

**H.2. Kiểu lịch tập (`WorkoutSplit`)**

| Mã | Kiểu lịch | Số buổi hợp lệ | Trình độ | Chu kỳ buổi mẫu (nhóm cơ chính) |
|---|---|---|---|---|
| `FULL_BODY` | Full Body | 1, 2, 3 | Mọi trình độ | FB-A, FB-B, FB-C (toàn thân) |
| `UPPER_LOWER` | Upper/Lower | 2, 4 | Mọi trình độ | Upper (ngực, lưng, vai, tay) → Lower (đùi, mông, bắp chân) |
| `PPL` | Push/Pull/Legs | 3, 6 | Trung cấp → Nâng cao | Push (ngực, vai, tay sau) → Pull (lưng, tay trước) → Legs (đùi, mông, bắp chân) |
| `UL_PPL` | Upper/Lower + PPL | 5 | Trung cấp → Nâng cao | Upper → Lower → Push → Pull → Legs |
| `BRO_SPLIT` | Bro Split | 5 | Trung cấp → Nâng cao | Ngực → Lưng → Vai → Chân → Tay |
| `HYBRID` | Hybrid (kháng lực + cardio) | 2, 4 | Mọi trình độ | Strength (toàn thân) → Conditioning (hệ tim mạch) |
| `MOBILITY` | Mobility & Recovery | 1, 2, 3 | Mọi trình độ | Mobility-A, Mobility-B, Mobility-C (toàn thân) |

*Kiểm tra BR-26(2):* Full Body và Mobility có mọi cặp buổi liền kề chung nhóm cơ chính; các kiểu còn lại không có cặp buổi liền kề nào chung nhóm cơ chính ở mọi số buổi hợp lệ (kể cả cặp buổi cuối – buổi đầu tuần sau). Hybrid chỉ nhận 2 hoặc 4 buổi, vì với số buổi lẻ, cặp buổi cuối – buổi đầu tuần sau là hai buổi Strength, vi phạm điều kiện này.

**H.3. Ánh xạ mục tiêu – kiểu lịch (`GoalSplit.priority`, 1 là cao nhất; — là không áp dụng)**

| Kiểu lịch | Giảm mỡ | Tăng cơ | Tái cấu trúc | Sức mạnh | Sức bền | Dẻo dai | Duy trì |
|---|:---:|:---:|:---:|:---:|:---:|:---:|:---:|
| Full Body | 1 | 4 | 2 | 3 | 2 | — | 1 |
| Upper/Lower | 3 | 2 | 1 | 1 | — | — | 2 |
| Push/Pull/Legs | — | 1 | 3 | — | — | — | — |
| Upper/Lower + PPL | — | 3 | — | 2 | — | — | — |
| Bro Split | — | 5 | — | — | — | — | — |
| Hybrid | 2 | — | — | — | 1 | — | — |
| Mobility & Recovery | — | — | — | — | — | 1 | 3 |

*Kiểm tra BR-26(1):* mọi mục tiêu không yêu cầu PT đều có Full Body hoặc Mobility & Recovery — kiểu lịch cho phép 1 buổi/tuần và áp dụng mọi trình độ. Mục tiêu Thi đấu không cần ánh xạ vì Trainer tự chọn kiểu lịch.

**H.4. Tham số mặc định (`SystemSetting`)**

| Tham số | Giá trị mặc định |
|---|---|
| Số buổi tập tối đa/tuần — Mới bắt đầu | 4 |
| Số buổi tập tối đa/tuần — Trung cấp | 5 |
| Số buổi tập tối đa/tuần — Nâng cao | 6 |
| Số lần yêu cầu AI Service sinh lại tối đa (BR-18) | 3 |

*Các ngưỡng đánh giá thể trạng và hạn hiệu lực chỉ số cơ thể: xem Phụ lục I.2, I.3.*

**H.5. Hình tham chiếu ước lượng % mỡ (`BodyFatReference`)**

*Các mức lấy theo thang tham khảo phổ biến. Khoảng giá trị dùng để hiển thị cho Member; quy tắc đánh giá dùng giá trị đại diện (BR-33). Hình minh họa phải do phòng gym tự thiết kế hoặc có giấy phép sử dụng (FR-ADM-12), ưu tiên dạng hình vẽ (silhouette) thay cho ảnh chụp người thật.*

| Thứ tự | Nam — đại diện | Nam — khoảng | Nữ — đại diện | Nữ — khoảng |
|:---:|:---:|:---:|:---:|:---:|
| 1 | 4% | ≤ 5% | 11% | ≤ 13% |
| 2 | 7% | 6–8% | 16% | 14–18% |
| 3 | 11% | 9–13% | 21% | 19–23% |
| 4 | 15% | 14–17% | 25% | 24–27% |
| 5 | 20% | 18–22% | 30% | 28–32% |
| 6 | 25% | 23–27% | 35% | 33–37% |
| 7 | 30% | 28–32% | 40% | 38–42% |
| 8 | 35% | 33–37% | 45% | 43–47% |
| 9 | 40% | ≥ 38% | 50% | ≥ 48% |

Với ngưỡng mặc định tại Phụ lục I.2 (nam 25%, nữ 32%), các hình dẫn tới phát hiện `HIGH_BODY_FAT` là hình nam từ 25% và hình nữ từ 35% trở lên, khi BMI đồng thời ≥ 25.

## Phụ lục I. Đánh giá thể trạng (BR-27 → BR-34)

**Nguyên tắc:** đánh giá do backend thực hiện bằng quy tắc tất định; AI Service chỉ nhận kết quả (tập bài ứng viên đã lọc và danh sách nhóm cơ cần ưu tiên). Đánh giá chỉ tác động vào nội dung buổi tập và gợi ý mục tiêu; không thay đổi kiểu lịch, số buổi và cách xếp ngày (Phụ lục G). Thiếu dữ liệu chỉ làm giảm số quy tắc được áp dụng, không ngăn việc tạo lịch.

**Giới hạn:** phân tích phân đoạn của InBody chỉ gồm 5 phân đoạn (hai tay, thân, hai chân), nên hệ thống không suy ra được nhóm cơ chi tiết hơn (VD: ngực so với lưng). Các ngưỡng dưới đây là giá trị minh họa để khởi tạo, cần chuyên gia xác nhận trước khi vận hành; Admin chỉnh được qua FR-ADM-10.

**I.1. Mức dữ liệu và quy tắc áp dụng**

| Quy tắc / Phát hiện | Mức 1: Có dữ liệu InBody | Mức 2: Nhập tay có % mỡ (đo thiết bị hoặc ước lượng) | Mức 3: Chỉ có cân nặng, chiều cao |
|---|:---:|:---:|:---:|
| `HIGH_BMI` (BMI ≥ 30) | ✓ | ✓ | ✓ |
| `HIGH_BODY_FAT` (% mỡ kết hợp BMI) | ✓ | ✓ *(`ESTIMATED` nếu từ hình)* | ✗ |
| `HIGH_VISCERAL_FAT`, `LOW_MUSCLE_MASS` | ✓ | ✓ nếu được đo, ✗ nếu thiếu | ✗ |
| `WEAK_SEGMENT`, `LEFT_RIGHT_IMBALANCE`, `UPPER_LOWER_IMBALANCE` | ✓ | ✗ | ✗ |
| BMR đo trực tiếp dùng cho TDEE (BR-34) | ✓ | ✗ — tính bằng công thức | ✗ — tính bằng công thức |
| Tạo được kế hoạch | ✓ | ✓ | ✓ |

**I.2. Mức va đập cho phép và gợi ý mục tiêu**

| Điều kiện | Phát hiện | `maxImpactLevel` | Mục tiêu gợi ý |
|---|---|:---:|---|
| BMI ≥ 30 | `HIGH_BMI` | `LOW` | Giảm mỡ |
| % mỡ ≥ ngưỡng theo giới (nam 25%, nữ 32%) **và** BMI ≥ 25 | `HIGH_BODY_FAT` | `MODERATE` | Giảm mỡ, Tái cấu trúc |
| % mỡ ≥ ngưỡng theo giới **và** BMI < 25 | `HIGH_BODY_FAT` | `HIGH` (không hạn chế) | Tái cấu trúc |
| Mỡ nội tạng ≥ 10 | `HIGH_VISCERAL_FAT` | không đổi | Giảm mỡ, Sức bền & khỏe khoắn |
| Khối cơ xương < 90% chuẩn | `LOW_MUSCLE_MASS` | không đổi | Tăng cơ, Tái cấu trúc |
| Không có phát hiện nào | — | `HIGH` (không hạn chế) | — |

- Khi nhiều điều kiện cùng thỏa, `maxImpactLevel` lấy mức chặt nhất; mục tiêu gợi ý là hợp các gợi ý.
- Ngưỡng BMI 25 và 30 theo phân loại của WHO cho khu vực châu Á – Thái Bình Dương. BMI được kết hợp với % mỡ để tránh hạn chế sai với người nhiều cơ (BMI cao, % mỡ thấp) và người % mỡ cao nhưng khối lượng cơ thể thấp (tải lên khớp nhỏ).
- Khi không có % mỡ (Mức 3), chỉ xét dòng BMI ≥ 30.

*Định nghĩa `impactLevel` (FR-EXE-10):*

| Mức | Định nghĩa | Ví dụ |
|---|---|---|
| `HIGH` | Có pha bay và tiếp đất | Chạy bộ, nhảy dây, box jump, burpee, jumping jack |
| `MODERATE` | Chuyển động nhanh có va chạm nhẹ, luôn có ít nhất một chân chạm đất | Mountain climber, step-up tốc độ cao |
| `LOW` | Không có va đập | Đạp xe, elliptical, máy chèo, đi bộ dốc, hầu hết bài kháng lực |

**I.3. Ngưỡng phân đoạn và hạn hiệu lực (`SystemSetting`)**

| Tham số | Điều kiện | Mặc định |
|---|---|---|
| Ngưỡng phân đoạn yếu (`WEAK_SEGMENT`) | Khối nạc % so với chuẩn của phân đoạn < ngưỡng | 90% |
| Ngưỡng lệch trái – phải (`LEFT_RIGHT_IMBALANCE`) | \|trái − phải\| / max(trái, phải) > ngưỡng, xét riêng tay và chân | 10% |
| Ngưỡng lệch trên – dưới (`UPPER_LOWER_IMBALANCE`) | \|TB % hai tay − TB % hai chân\| > ngưỡng | 10 điểm % |
| Ngưỡng % mỡ cao — nam / nữ | Xem I.2 | 25% / 32% |
| Ngưỡng BMI | Xem I.2 | 25 / 30 |
| Ngưỡng mỡ nội tạng | Xem I.2 | 10 |
| Ngưỡng khối cơ xương thấp | Xem I.2 | 90% chuẩn |
| Hạn hiệu lực chỉ số cơ thể | Ngày đo cách hiện tại > ngưỡng thì hiển thị cảnh báo (BR-27) | 90 ngày |

**I.4. Ánh xạ phân đoạn → nhóm cơ (`SegmentMuscleGroup`)**

| Loại phân đoạn | Nhóm cơ | Ghi chú |
|---|---|---|
| `ARM` (tay trái, tay phải) | Tay trước, Tay sau | |
| `LEG` (chân trái, chân phải) | Đùi, Mông, Bắp chân | |
| `TRUNK` | — | Gộp ngực, lưng, bụng; không đủ độ phân giải để suy ra nhóm cơ cụ thể |

**I.5. Luồng nhập chỉ số cơ thể thủ công** (FR-BODY-03, FR-BODY-11)

```mermaid
flowchart TD
    A["Member mở form chỉ số cơ thể"] --> B["Nhập cân nặng, chiều cao (bắt buộc)"]
    B --> C{"Cách xác định % mỡ?"}
    C -- "Nhập số từ thiết bị" --> D["bodyFatMethod = DEVICE"]
    C -- "Chọn hình tham chiếu" --> E["Hiển thị bộ hình theo Member.gender<br/>Member chọn hình gần nhất"]
    E --> F["bodyFatPercent = representativePercent<br/>bodyFatMethod = VISUAL_ESTIMATE"]
    C -- "Bỏ qua" --> G["bodyFatPercent = null"]
    D --> H["Các chỉ số khác: tùy chọn"]
    F --> H
    G --> H
    H --> I["Lưu BodyMetric (source = MANUAL)"]
    I --> J["Tạo BodyAssessment (Phụ lục I.6)"]
```

**I.6. Luồng tạo đánh giá thể trạng** (FR-BODY-08 → 10)

```mermaid
flowchart TD
    A["BodyMetric được lưu<br/>(import CSV / nhập tay / OCR)"] --> B["Lấy mỗi chỉ số từ bản ghi mới nhất có chỉ số đó<br/>% mỡ chọn theo BR-33"]
    B --> C["Xét BMI, % mỡ theo giới tính,<br/>mỡ nội tạng, khối cơ xương (I.2)"]
    C --> D{"Có dữ liệu phân đoạn?"}
    D -- Có --> E["Xét phân đoạn yếu, lệch trái – phải,<br/>lệch trên – dưới (I.3, I.4)"]
    D -- Không --> F
    E --> F["Lưu BodyAssessment và BodyAssessmentFinding<br/>(maxImpactLevel, basis, measuredAt)"]
    F --> G{"Có phát hiện ESTIMATED<br/>hoặc chỉ số quá hạn?"}
    G -- Có --> H["Gợi ý đo InBody tại quầy (FR-BODY-09)"]
    G -- Không --> P
    H --> P{"Member có WorkoutPlan ACTIVE?"}
    P -- Không --> END[Kết thúc]
    P -- Có --> Q{"maxImpactLevel hoặc nhóm cơ yếu khác<br/>đánh giá của kế hoạch hiện hành?"}
    Q -- Không --> END
    Q -- Có --> R["Thông báo Member (và Trainer)<br/>đề xuất tạo kế hoạch mới (BR-31)"]
    R --> END
```

**I.7. Chọn bài tập theo đánh giá thể trạng** (bước 8 của Phụ lục G, FR-PLAN-03)

```mermaid
flowchart TD
    A["Lịch cố định đã xác định<br/>(Phụ lục G, bước 1–7)"] --> B["Lấy BodyAssessment gần nhất<br/>cảnh báo nếu chỉ số quá hạn (BR-27)"]
    B --> C["Lập tập ứng viên: PUBLISHED, đủ thiết bị (BR-11),<br/>không chống chỉ định (BR-16),<br/>impactLevel ≤ maxImpactLevel (BR-28)"]
    C --> D["Nhóm cơ yếu hiệu lực =<br/>tự khai báo ∪ suy ra từ InBody (BR-29)"]
    D --> E["AI Service chọn bài cho từng buổi<br/>ưu tiên nhóm cơ yếu, bài unilateral (BR-30)"]
    E --> F{"Hợp lệ theo BR-18<br/>và đạt độ phủ nhóm cơ yếu (BR-30)?"}
    F -- Có --> G["Lưu WorkoutPlan kèm bodyAssessmentId<br/>duyệt / áp dụng theo FR-PLAN-07"]
    F -- Không --> H{"Còn lượt sinh lại?"}
    H -- Có --> E
    H -- Không --> X["Báo lỗi, không lưu kế hoạch"]
```

**I.8. Ví dụ minh họa**

*Ví dụ 1 — Có dữ liệu InBody (Mức 1).* Member nam, 80 kg, cao 172 cm (BMI ≈ 27,0), trình độ Trung cấp, mục tiêu Tăng cơ, rảnh T2, T3, T4. InBody: % mỡ 29%, mỡ nội tạng 8, khối cơ xương 98% chuẩn; khối nạc tay trái 86%, tay phải 97%, thân 100%, chân trái 104%, chân phải 103% so với chuẩn.

| Phát hiện | Tính toán | Tác động |
|---|---|---|
| `HIGH_BODY_FAT` (`MEASURED`) | 29% ≥ 25% và BMI ≥ 25 | `maxImpactLevel = MODERATE`: loại chạy bộ, nhảy dây, box jump khỏi tập ứng viên. Gợi ý Giảm mỡ, Tái cấu trúc; Member vẫn giữ Tăng cơ. |
| `WEAK_SEGMENT` (tay trái) | 86% < 90% | Tay trước, Tay sau là nhóm cơ yếu |
| `LEFT_RIGHT_IMBALANCE` (tay) | \|86 − 97\| / 97 ≈ 11,3% > 10% | Ưu tiên bài một bên cho tay |
| `UPPER_LOWER_IMBALANCE` | TB tay 91,5% so với TB chân 103,5%: chênh 12 điểm % > 10 | Phía trên yếu hơn (cùng nhóm Tay trước, Tay sau) |

Kết quả: kiểu lịch vẫn là Push/Pull/Legs như Phụ lục G, ví dụ 2. Buổi Push (có Tay sau) và buổi Pull (có Tay trước) ưu tiên bài tay một bên, xếp sớm trong buổi; buổi Legs không bị đưa thêm bài tay (BR-30). BMR lấy từ InBody (BR-34).

*Ví dụ 2 — Ước lượng bằng hình (Mức 2).* Member nữ, 61 kg, cao 155 cm (BMI ≈ 25,4), chưa đo InBody, chọn hình 35%.

- `bodyFatPercent = 35`, `bodyFatMethod = VISUAL_ESTIMATE`. 35% ≥ 32% và BMI ≥ 25, nên ghi nhận `HIGH_BODY_FAT` với `basis = ESTIMATED` và `maxImpactLevel = MODERATE`.
- Không có dữ liệu phân đoạn: nhóm cơ yếu chỉ gồm nhóm Member tự khai báo.
- BMR tính bằng công thức theo cân nặng, chiều cao, tuổi và giới tính (BR-34).
- Kết quả đánh giá hiển thị gợi ý đo InBody tại quầy (FR-BODY-09).
- Tuần sau, Member đo InBody được 30%. Theo BR-33, giá trị đo được ưu tiên hơn giá trị ước lượng, nên không còn `HIGH_BODY_FAT` và `maxImpactLevel = HIGH`. Mức va đập thay đổi so với đánh giá của kế hoạch hiện hành, nên hệ thống đề xuất tạo kế hoạch mới (BR-31); kế hoạch đang chạy không tự thay đổi.
