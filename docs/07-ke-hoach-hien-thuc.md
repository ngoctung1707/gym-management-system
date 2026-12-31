# 07 – Kế hoạch hiện thực

**Căn cứ:** baseline v1.6 mục 10, tài liệu 01–06 · **Ngày:** 26/12/2026

---

# PHẦN A – PHÂN TÍCH LÝ THUYẾT

## 1. Nguyên tắc

- **Dừng ở cuối đợt nào cũng có bản demo được.** Không mở đợt sau khi đợt trước chưa đạt cổng kiểm tra.
- **Làm theo lát dọc:** một việc gồm CSDL, API, giao diện và kiểm thử của cùng một chức năng, trừ phần nền ở đợt 0.
- **Thuật toán trước, giao diện sau:** lớp thuật toán qua hết ca kiểm thử rồi mới nối vào service.
- **Phần rủi ro làm sớm:** Face Service, VNPay sandbox và Gemini được thử kết nối ngay ở đợt 0, vì nếu hỏng thì phải đổi phương án.

## 2. Hạn mức thời gian

Phân bổ cho 13 ngày. Đây là hạn mức để biết khi nào phải cắt, không phải dự báo.

| Đợt | Ngày | Khi vượt hạn mức |
|---|---|---|
| 0 – Nền | 1–2 | Bỏ thử chống giả mạo khuôn mặt |
| 1 – Trục demo | 3–7 | Chưa xong vào hết ngày 7: bỏ đợt 3, đợt 2 chỉ làm APPT, PLAN-11, CHAT, BODY-01, NOTI-01 |
| 2 – Must còn lại | 8–11 | Cắt từ cuối danh sách ở mục 6 |
| 3 – Should chọn lọc | 12 | Bỏ |
| Ổn định, tập demo | 13 | Không cắt |

## 3. Việc của bạn và việc của Claude Code

| Bạn làm tay | Cần trước |
|---|---|
| Cài Docker Desktop, JDK 21, Node 22, Flutter, Android Studio; một điện thoại Android thật | Đợt 0 |
| Khóa Gemini, tài khoản VNPay sandbox, SMTP (điền vào `.env`) | Đợt 0 |
| Webcam, 5–10 người đồng ý chụp mặt để đo ngưỡng nhận diện | Đợt 1 |
| Rà 92 bài tập: chống chỉ định, mức va đập, tên tiếng Việt; thêm liên kết video | Đợt 1 |
| Dự án Firebase, file `google-services.json` | Đợt 2 |
| File CSV thật từ máy InBody (đã xóa tên, SĐT) | Đợt 2 |
| Chạy thử tay từng cổng kiểm tra | Cuối mỗi đợt |

Claude Code viết mã, viết và chạy kiểm thử tự động. Claude Code **không** thay bạn xác nhận: VNPay thật sự trả tiền về, camera nhận đúng người, thông báo tới điện thoại.

---

# PHẦN B – ĐẦU RA KỸ THUẬT

## 4. Đợt 0 – Nền

| Việc | Nội dung | Xong khi |
|---|---|---|
| T0-01 | Tạo kho mã theo cấu trúc ở 01 mục 7; `docker-compose.yml`, `.env.example`, `.gitignore`; giữ nguyên bộ tài liệu và file SQL, ca kiểm thử đã đặt sẵn trong gói thiết kế | `docker compose up` chạy đủ postgres, backend, web, face-service |
| T0-02 | Backend: khung 15 module, Flyway V1, V2, V3; `ddl-auto=validate`; Problem Details, `traceId`; kiểm thử ranh giới module | Ứng dụng khởi động, Flyway chạy sạch, `/actuator/health` báo `UP` |
| T0-03 | `config`: `SettingService`, `GymCalendar`, `AuditService`, `FileStorage`, `Clock`; cấu hình `demo` với 3 endpoint `/demo/**` | Đổi ngày qua API, mọi nơi thấy ngày mới. Tắt cấu hình `demo` thì `/demo/**` trả 404 |
| T0-04 | Spring Security: JWT, permission, khóa Kiosk; tạo Admin đầu tiên từ `.env`; backend của `login`, `refreshSession`, `logout`, `changePassword`, `getMe` (UC-AUTH-02, 03, 06), gồm giới hạn đăng nhập sai | Có kiểm thử cho từng vai trò và cho Kiosk; thiếu quyền trả 403; đạt tiêu chí của UC-AUTH-02, 03, 06 ở mục 5 |
| T0-05 | Sinh kiểu dữ liệu từ `04-api.yaml` cho web (TypeScript) và mobile (Dart); lớp gọi API có tự làm mới phiên | Hai yêu cầu cùng lúc khi token hết hạn chỉ làm mới một lần |
| T0-06 | Web, mobile: bộ màu, chữ, thành phần cơ bản theo Figma; điều hướng theo vai trò; màn đăng nhập, đăng xuất, đổi mật khẩu (UC-AUTH-02, 03, 06); `/admin/demo` phần đồng hồ | Đăng nhập bằng Admin vào được `/admin` |
| T0-07 | Face Service: `/embed`, `/enroll-check`, `/health`; script đo ngưỡng | Hai ảnh cùng người có độ tương đồng cao hơn hai người khác nhau; ghi lại thời gian xử lý |
| T0-08 | Thử kết nối: tạo URL VNPay sandbox và nhận một IPN qua tunnel; gọi Gemini trả JSON đúng schema; gửi một email | Ba kết quả lưu trong `docs/ket-qua-thu-ket-noi.md`, không có khóa bí mật |
| T0-09 | `JobRunner`, `job_run`, chạy bù ngày bị lỡ; phần chạy tác vụ trên `/admin/demo`; `DemoDataSeeder` (mục 8) | Chạy lại seeder không tạo trùng |

**Cổng 0:** một lệnh khởi động toàn hệ thống từ máy sạch; đăng nhập được ở web và mobile.

## 5. Đợt 1 – Trục demo

| Việc | Use Case | Phụ thuộc |
|---|---|---|
| T1-01 Đăng ký, OTP (backend và màn hình); đăng nhập, đăng xuất, đổi mật khẩu đã có từ T0-04 (backend) và T0-06 (màn hình) | AUTH-01, 02, 03, 06, 09 | T0-04 → 06 |
| T1-02 Gói tập và vòng đời `Membership` | PKG-01, 02, 07, 08 | T1-01 |
| T1-03 Thanh toán VNPay, đối soát, thu tại quầy | PAY-01, 04 | T1-02, T0-08 |
| T1-04 Quản lý PT, phân công PT | ADM-02, 03 | T1-02 |
| T1-05 Đăng ký khuôn mặt, Kiosk, nhật ký check-in | AUTH-07; CHK-01, 03, 05 | T1-02, T0-07 |
| T1-06 Chỉ số cơ thể và đánh giá thể trạng | BODY-02, 06, 07 | T1-01 |
| T1-07 Thư viện bài tập, đăng và duyệt bài | EXE-01, 03, 04 | T0-06 |
| T1-08 **Thuật toán kế hoạch** (Java thuần): mục 3, 4, 6, 7, 8 của tài liệu 05 | — | T0-02 |
| T1-09 Hồ sơ tập, chọn kiểu lịch, sinh kế hoạch chạy nền, áp dụng | PLAN-01, 03 | T1-06, 07, 08 |
| T1-10 PT duyệt kế hoạch trên web | PLAN-07 | T1-04, 09 |
| T1-11 Lịch tuần, buổi tập, ghi hiệp, đổi bài | PLAN-08, 09, 10 | T1-09 |
| T1-12 Tác vụ cuối ngày và sinh lịch tuần | PLAN-12, 13 | T1-05, 11 |

T1-08 không phụ thuộc màn hình nào, có thể làm song song với T1-01 → T1-07.

UC-AUTH-06 là mức Should nhưng làm luôn ở đợt 1, vì tài khoản PT do Admin tạo dùng mật khẩu tạm. Thông báo sinh ra ở đợt 1 được lưu vào bảng `notification`, màn hộp thư và đẩy tới điện thoại có ở đợt 2.

**Cổng 1 – kịch bản trọn vẹn:** một người mới đăng ký → mua gói kèm PT qua VNPay sandbox → Admin phân công PT → đăng ký khuôn mặt → check-in ở Kiosk → nhập chỉ số, tạo kế hoạch → PT duyệt → tập, ghi hiệp, đổi một bài → đổi ngày hệ thống, chạy tác vụ cuối ngày của một ngày không check-in → lịch tuần tự lùi đúng quy tắc.

### Tiêu chí nghiệm thu đợt 1

| Use Case | Endpoint hoặc tác vụ | Đạt khi |
|---|---|---|
| UC-AUTH-01 Đăng ký tài khoản | `registerMember`, `verifyRegistration` | Email hoặc SĐT trùng với tài khoản không phải đang chờ xác thực: 409; trùng với tài khoản đang chờ xác thực thì thay tài khoản đó. Chưa đủ 18 tuổi tính đến hôm nay: `UNDER_AGE_APP`, không tạo tài khoản. Thành công: tài khoản `PENDING_VERIFICATION`, email có mã 6 số |
| UC-AUTH-02 Đăng nhập | `login` | Đăng nhập được bằng email và SĐT. Sai 5 lần trong 15 phút thì bị giới hạn. Tài khoản khóa, chưa xác thực, `NO_LOGIN` không nhận token |
| UC-AUTH-03 Đăng xuất | `refreshSession`, `logout` | Đăng xuất xong, refresh token cũ không dùng được. Dùng lại token đã xoay vòng quá 10 giây thì cả chuỗi phiên bị thu hồi; hai yêu cầu làm mới cùng lúc đều còn phiên |
| UC-AUTH-06 Đổi mật khẩu | `changePassword` | Tài khoản có mật khẩu tạm bị chặn mọi API khác đến khi đổi. Đổi xong, mọi phiên cũ hết tác dụng ngay: thiết bị đang dùng nhận phiên mới, thiết bị khác phải đăng nhập lại. Sai mật khẩu hiện tại được đếm chung với đăng nhập, quá 5 lần trong 15 phút thì `RATE_LIMITED` |
| UC-AUTH-07 Đăng ký dữ liệu khuôn mặt | `getFaceDataStatus`, `enrollFace` | Không tick đồng ý: từ chối. Ba ảnh không cùng người: từ chối. Thành công: 3 dòng `face_data`, 1 `ConsentRecord`; không có ảnh nào trên đĩa hay trong log |
| UC-AUTH-09 Xác thực OTP | `verifyRegistration`, `resendOtp`, `resetPassword` | Mã hết hạn sau 5 phút, sai quá 5 lần phải gửi mã mới, gửi lại cách nhau 60 giây, mã chỉ dùng một lần |
| UC-PKG-01 Xem danh sách gói tập | `listPackages`, `getPackage` | Chỉ hiện gói `ACTIVE`, đúng giá, đúng quyền lợi |
| UC-PKG-02 Đăng ký gói tập | `registerMembership`, `cancelPendingMembership` | Tạo gói `PENDING_PAYMENT` có hạn 15 phút. Đang có gói chờ: `PENDING_MEMBERSHIP_EXISTS`. Hai yêu cầu đồng thời chỉ một thành công |
| UC-PKG-07 Quản lý gói tập | `listAdminPackages`, `createPackage`, `updatePackage`, `setPackageStatus` | Sửa giá không đổi giá gói đã bán. Gói ẩn không mua được nhưng hội viên đang dùng không ảnh hưởng |
| UC-PKG-08 Cập nhật trạng thái hội viên tự động | Tác vụ: `membershipRollover`, `expirePendingPayments` | Quá 15 phút, gói chờ chuyển `CANCELLED`. Qua ngày: `UPCOMING → ACTIVE`, `ACTIVE → EXPIRED`, phân công PT kết thúc, buổi tập tương lai thành `SKIPPED` (BR-42) |
| UC-PAY-01 Thanh toán trực tuyến | `createPayment`, `getMyPayment`, `receiveVnpayIpn`, `handleVnpayReturn` | Thanh toán sandbox thành công thì gói `ACTIVE`. Đủ 7 ca `ipnDecision`. Gửi IPN hai lần đồng thời chỉ kích hoạt một lần. Tắt tunnel, sau tối đa 5 phút vẫn đối soát được |
| UC-PAY-04 Ghi nhận thanh toán tại quầy | `recordCounterPayment` | Thu tiền xong gói hiệu lực ngay, có `AuditLog`. Gia hạn thì gói mới nối tiếp gói cũ |
| UC-CHK-01 Check-in bằng khuôn mặt | `getKioskStatus`, `checkInByFace`, `listKioskDevices`, `createKioskDevice`, `updateKioskDevice` | Nhận đúng người đã đăng ký, người lạ bị từ chối. Quét hai lần trong 120 phút chỉ có một `CheckIn`. Từ lúc gửi ảnh đến lúc hiện kết quả không quá 2 giây trên máy demo (ghi lại số đo 20 lần) |
| UC-CHK-03 Kiểm tra hiệu lực hội viên | `checkInByFace`, `checkInByQr`, `checkInManually` | Gói hết hạn, bảo lưu, chưa bắt đầu, không có gói, tài khoản khóa: năm câu khác nhau, đều ghi `check_in_rejection` |
| UC-CHK-05 Giám sát check-in thời gian thực | `listCheckIns`, `getCheckInSummary` | Check-in ở Kiosk hiện trên màn Admin trong 2 giây mà không tải lại trang |
| UC-BODY-02 Nhập chỉ số cơ thể thủ công | `createBodyMetric` | Thiếu cân nặng hoặc chiều cao: báo lỗi tại trường. Nhập % mỡ phải kèm cách đo |
| UC-BODY-06 Xem lịch sử chỉ số và đánh giá thể trạng | `listMyBodyMetrics`, `getMyBodyAssessment`, `getAssignedMember`, `listAssignedMemberMetrics` | Biểu đồ và bảng đúng dữ liệu; có tuyên bố miễn trừ; phát hiện từ số ước lượng có nhãn "ước lượng" |
| UC-BODY-07 Đánh giá thể trạng | `createBodyMetric`, `confirmInBodyImport` | Qua hết ca `04-danh-gia-the-trang.json` |
| UC-PLAN-01 Khai báo hồ sơ tập luyện | `listTrainingGoals`, `listMuscleGroups`, `getTrainingProfile`, `saveTrainingProfile` | Không chọn được mục tiêu Thi đấu khi chưa có PT. Đổi ngày rảnh thì `planImpact` trả đúng (BR-25) |
| UC-PLAN-03 Tạo kế hoạch tập luyện | `getSplitOptions`, `requestWorkoutPlan`, `getPlanGeneration`, `applyWorkoutPlan` | Qua hết ca 01 và 05. Rút mạng Gemini vẫn ra kế hoạch với `generatedBy = RULE`. Bấm tạo hai lần liên tiếp chỉ có một yêu cầu chạy. Nội dung gửi Gemini không có tên, SĐT, mã hội viên, cân nặng, chấn thương (kiểm thử bắt nguyên nội dung gửi đi) |
| UC-PLAN-07 Duyệt kế hoạch do AI gợi ý | `listPlanReviews`, `getTrainerPlan`, `updateTrainerPlan`, `checkTrainerPlan`, `approvePlan`, `rejectPlan` | PT chỉ thấy học viên của mình. Xếp vào ngày nghỉ cố định bị chặn. Giữ bài chống chỉ định phải có lý do. Duyệt xong, kế hoạch cũ `ARCHIVED`, kế hoạch mới có buổi từ ngày hôm sau |
| UC-PLAN-08 Xem kế hoạch tập luyện và dinh dưỡng | `getMemberHome`, `listMyWorkoutPlans`, `getMyWorkoutPlan`, `getMySchedule`, `getMyWorkoutSession`, `getMyMealPlan` | Tuần có đủ 7 ngày với đúng loại ngày. Buổi đã lùi có nhãn "Đã dời" |
| UC-PLAN-09 Ghi nhận kết quả tập | `startWorkoutSession`, `finishWorkoutSession`, `saveWorkoutLog`, `deleteWorkoutLog` | Ghi, sửa, xóa hiệp trong ngày. Bài tính giờ không nhận số lần. Gợi ý mức tạ qua hết ca `suggestWeight` |
| UC-PLAN-10 Đổi bài tập trong buổi | `listSubstitutes`, `swapExercise`, `restoreExercise` | Qua hết ca `substitutes`. Đã ghi hiệp thì không đổi được. Đổi lần hai vẫn tính theo bài gốc. Kế hoạch không bị sửa |
| UC-PLAN-12 Xử lý chuyên cần cuối ngày | Tác vụ: `closeDay` | Qua hết ca 02 và 03. Chạy tác vụ hai lần cho cùng ngày, kết quả như chạy một lần. Lỗi ở một Member không chặn người khác |
| UC-PLAN-13 Sinh lịch tập tuần và chốt streak | Tác vụ: `weeklyCycle` | Chạy lại không sinh trùng buổi. Tuần có ngày nghỉ lễ xử lý đúng ca `generateWeek` |
| UC-EXE-01 Tra cứu bài tập và xem video | `listMuscleGroups`, `searchExercises`, `getExercise`, `listEquipment` | Tìm theo tên tiếng Việt có dấu và không dấu, lọc theo nhóm cơ, thiết bị, độ khó. Chỉ thấy bài `PUBLISHED` |
| UC-EXE-03 Đăng bài tập | `createExercise`, `uploadExerciseMedia` | Bài của Trainer vào `PENDING_REVIEW`, bài của Admin `PUBLISHED` ngay. Thiếu nhóm cơ chính: báo lỗi. Trùng tên: cảnh báo, xác nhận thì đăng được |
| UC-EXE-04 Duyệt bài tập | `listManagedExercises`, `updateExercise`, `approveExercise`, `rejectExercise` | Từ chối phải có lý do, bài về `DRAFT`. Trainer đã thu hồi thì Admin duyệt nhận `EXERCISE_STATE_CHANGED` |
| UC-ADM-02 Quản lý huấn luyện viên | `listTrainers`, `createTrainer`, `updateTrainer`, `lockTrainer`, `unlockTrainer` | Tạo PT: PT nhận email mật khẩu tạm. Khóa PT còn học viên: `TRAINER_HAS_MEMBERS` |
| UC-ADM-03 Phân công huấn luyện viên | `listPendingAssignments`, `assignTrainer` | Chỉ phân công được cho gói kèm PT đang hiệu lực. Đủ `maxMembers` thì từ chối. Đổi PT: phân công cũ `ENDED`, mỗi Member luôn có tối đa một phân công `ACTIVE` |

## 6. Đợt 2 – Must còn lại

Thứ tự ưu tiên từ trên xuống; thiếu thời gian thì cắt từ dưới lên.

| Việc | Use Case | Phụ thuộc |
|---|---|---|
| T2-01 Khung giờ PT, đặt, xác nhận, hủy, dời, hoàn thành, vắng; gắn với buổi tập | APPT-01 → 06; PLAN-11 | Cổng 1 |
| T2-02 Nhắn tin thời gian thực | CHAT-01 | T1-04 |
| T2-03 Hộp thư, đẩy thông báo, nhắc định kỳ | NOTI-01, 03 | T0-09 |
| T2-04 Nhập CSV InBody | BODY-01 | T1-06 |
| T2-05 Đăng ký tại quầy, hội viên 16–17 tuổi, quản lý hội viên | ADM-01, 12 | T1-05 |
| T2-06 Trainer Portal: theo dõi học viên, soạn kế hoạch | PLAN-06, 18 | T1-10 |
| T2-07 Dinh dưỡng, cân nặng, chỉnh calo hằng tuần | PLAN-02, 04, 05; BODY-05 | T1-09 |
| T2-08 Đề xuất lịch, kế hoạch mới | PLAN-14 | T1-12 |
| T2-09 Gia hạn, lịch sử gói, thanh toán, check-in, tra cứu giao dịch | PKG-03, 04; PAY-03, 05; CHK-04 | T1-03 |
| T2-10 Báo cáo doanh thu, hội viên, trang Tổng quan | RPT-01, 02 | T1-03 |
| T2-11 Trang giới thiệu | LAND-01 → 03 | T1-02 |
| T2-12 Quên mật khẩu, hồ sơ cá nhân, xóa khuôn mặt | AUTH-04, 05, 08 | T1-01 |
| T2-13 Quản lý bài đã đăng, thiết bị, mục tiêu và kiểu lịch | EXE-05; ADM-07, 10 | T1-07 |

**Cổng 2:** chạy lại kịch bản cổng 1, thêm: đặt lịch PT vào ngày tự tập và thấy buổi đổi thành buổi có PT; nhắn tin hai chiều trên hai máy; nhập file InBody có dòng lỗi; đăng ký một hội viên 17 tuổi tại quầy.

### Tiêu chí nghiệm thu đợt 2

| Use Case | Endpoint hoặc tác vụ | Đạt khi |
|---|---|---|
| UC-AUTH-04 Khôi phục mật khẩu | `forgotPassword`, `resetPassword` | Email không tồn tại vẫn trả 202. Đặt lại xong mọi phiên cũ hết hiệu lực |
| UC-AUTH-05 Cập nhật hồ sơ cá nhân | `getMe`, `updateMe`, `uploadAvatar` | Sửa tên, SĐT, ảnh. Ngày sinh không sửa được từ ứng dụng |
| UC-AUTH-08 Xóa dữ liệu khuôn mặt | `deleteFaceData` | Xóa xong không còn dòng `face_data` nào, `ConsentRecord` có `revokedAt`, Kiosk không nhận ra nữa |
| UC-LAND-01 Xem thông tin phòng gym | `getLandingContent` | Hiện giờ mở cửa, địa chỉ, cơ sở vật chất từ CSDL; đọc tốt ở 360 px và 1440 px |
| UC-LAND-02 Xem gói tập và bảng giá | `listPackages`, `getPackage` | Bảng giá khớp `GET /packages` |
| UC-LAND-03 Xem hồ sơ huấn luyện viên | `listPublicTrainers` | Chỉ hiện PT `isPublic` và không bị khóa; không lộ email, SĐT |
| UC-PKG-03 Gia hạn gói tập | `registerMembership` | Còn hạn thì gói mới `UPCOMING`, bắt đầu ngày sau `endDate`. Đã có gói nối tiếp thì từ chối |
| UC-PKG-04 Xem gói hiện tại và lịch sử đăng ký | `getMemberHome`, `listMyMemberships`, `getCurrentMembership` | Đúng gói đang dùng, gói nối tiếp, số buổi PT còn lại |
| UC-PAY-03 Xem lịch sử thanh toán và hóa đơn | `getMyPayment`, `listMyPayments` | Chỉ thấy giao dịch của mình; hóa đơn đúng số tiền, thời hạn gói |
| UC-PAY-05 Tra cứu giao dịch | `listPayments`, `getPayment` | Lọc theo trạng thái, phương thức, ngày; lọc được giao dịch cần hoàn tiền |
| UC-CHK-04 Xem lịch sử check-in | `listMyCheckIns` | Số buổi theo tuần, tháng khớp bảng `check_in` |
| UC-BODY-01 Nhập dữ liệu InBody từ file CSV | `uploadInBodyFile`, `listInBodyImports`, `getInBodyImport`, `mapInBodyRow`, `confirmInBodyImport`, `cancelInBodyImport`, `downloadInBodyReport` | File thiếu cột bắt buộc bị từ chối cả file. Dòng không khớp chọn tay được. Hủy thì không lưu gì. Nhập lại cùng file: mọi dòng `DUPLICATE` |
| UC-BODY-05 Ghi nhận cân nặng hằng tuần | `saveWeightLog`, `listMyWeightLogs` | Mỗi ngày một giá trị, ghi lại thì thay. Không nhận ngày tương lai |
| UC-PLAN-02 Khai báo hồ sơ dinh dưỡng | `getNutritionProfile`, `saveNutritionProfile` | Lưu ngân sách, dị ứng; đổi dị ứng thì lần tạo kế hoạch sau áp dụng |
| UC-PLAN-04 Tạo kế hoạch dinh dưỡng | `getPlanGeneration`, `requestMealPlan`, `applyMealPlan` | Qua hết ca `calculate` và `ruleSelectFoods`. Không bao giờ có nhóm thực phẩm gây dị ứng trong phần nên ăn |
| UC-PLAN-05 Điều chỉnh calo theo cân nặng | `getMyMealPlan` | Qua hết ca `weeklyChange`, `adjustTarget`. Không gọi AI |
| UC-PLAN-06 Soạn kế hoạch cho Member | `getTrainerPlan`, `updateTrainerPlan`, `checkTrainerPlan`, `createTrainerPlan`, `publishTrainerPlan`, `suggestSessionExercises`, `saveTrainerMealPlan` | Trainer soạn, kiểm tra, lưu nháp, áp dụng. Gợi ý bài cho một buổi chạy được cả khi mất Gemini |
| UC-PLAN-11 Xác nhận hoàn thành buổi tập có PT | `completeAppointment` | Xác nhận xong: buổi `ATTENDED`, `used + 1`, `reserved − 1`. Xác nhận muộn trong 24 giờ sửa lại buổi đã ghi `MISSED` |
| UC-PLAN-14 Phản hồi đề xuất lịch / kế hoạch mới | `listMyProposals`, `acceptProposal`, `declineProposal` | Chấp nhận thì sinh kế hoạch mới với số buổi đề xuất; từ chối thì giữ nguyên; đề xuất quá 7 ngày hết hạn |
| UC-PLAN-18 Theo dõi Member phụ trách | `getTrainerDashboard`, `listAssignedMembers`, `getAssignedMember`, `listAssignedMemberSessions` | Danh sách đúng học viên đang phụ trách; hết phân công thì mất quyền xem ngay |
| UC-APPT-01 Thiết lập khung giờ rảnh | `getTrainerSchedule`, `saveWeeklySchedule`, `addScheduleException`, `deleteScheduleException` | Khung chồng nhau bị từ chối. Sửa khung không làm mất lịch đã đặt |
| UC-APPT-02 Đặt lịch hẹn PT | `getMyTrainer`, `listFreeSlots`, `bookAppointment` | Qua hết ca `freeSlots`. Hai người đặt cùng giờ: một người nhận `SLOT_TAKEN`. Còn 1 buổi thì không đặt được 2 lịch |
| UC-APPT-03 Xác nhận / từ chối lịch hẹn | `confirmAppointment`, `rejectAppointment` | Xác nhận: buổi tự tập trong ngày thành buổi có PT (BR-39). Từ chối: trả lại buổi đã giữ |
| UC-APPT-04 Hủy / dời lịch hẹn | `confirmAppointment`, `rejectAppointment`, `cancelAppointment`, `rescheduleAppointment` | Qua hết ca `cancel`. Lịch dời phải chờ bên còn lại đồng ý (BR-54) |
| UC-APPT-05 Ghi nhận vắng mặt | `markNoShow` | Chỉ ghi vắng được sau giờ hẹn; trừ một buổi. Quá 24 giờ không ai xác nhận thì hệ thống tự kết luận (BR-38) |
| UC-APPT-06 Xem lịch hẹn | `getTrainerDashboard`, `listMyAppointments`, `listTrainerAppointments`, `getAppointment` | Lịch hai phía khớp nhau, đúng múi giờ |
| UC-EXE-05 Quản lý bài tập đã đăng | `listManagedExercises`, `updateExercise`, `submitExercise`, `withdrawExercise`, `archiveExercise`, `restoreArchivedExercise`, `deleteExercise` | Trainer không sửa được bài đã công khai. Bài đã dùng chỉ ẩn được. Bài ẩn vẫn hiện trong kế hoạch cũ |
| UC-CHAT-01 Nhắn tin Member – PT | `getMyTrainer`, `listConversations`, `listMessages`, `sendMessage`, `sendImage`, `markConversationRead` | Tin đến máy kia trong 2 giây. Mất mạng rồi gửi lại không bị trùng. Hết phân công thì chỉ đọc |
| UC-NOTI-01 Xem danh sách thông báo | `registerDeviceToken`, `listNotifications`, `countUnreadNotifications`, `markNotificationsRead` | Danh sách, đếm chưa đọc, đánh dấu đã đọc; đẩy thông báo tới máy Android thật |
| UC-NOTI-03 Gửi nhắc nhở định kỳ | Tác vụ: `membershipRollover`, `appointmentTick` | Nhắc gói còn 7 ngày và nhắc lịch hẹn trước 2 giờ, mỗi loại đúng một lần dù tác vụ chạy lại |
| UC-ADM-01 Quản lý hội viên | `listMemberBodyMetrics`, `listMembers`, `getMember`, `updateMember`, `lockMember`, `unlockMember`, `listMemberCheckIns` | Tìm theo tên không dấu, SĐT, mã. Khóa thì phiên hiện tại mất hiệu lực ngay, có `AuditLog` |
| UC-ADM-07 Quản lý danh mục thiết bị | `listEquipment`, `createEquipment`, `updateEquipment`, `removeEquipment` | Gỡ thiết bị thì bài cần thiết bị đó không còn trong tập ứng viên, kế hoạch cũ không đổi |
| UC-ADM-10 Quản lý mục tiêu và kiểu lịch tập | `getTrainingCatalog`, `createTrainingGoal`, `updateTrainingGoal`, `createWorkoutSplit`, `updateWorkoutSplit` | Cấu hình vi phạm BR-26 bị từ chối, nêu rõ kiểu lịch và số buổi |
| UC-ADM-12 Đăng ký hội viên tại quầy | `createMemberAtCounter`, `enrollMemberFace`, `grantAppAccount` | 15 tuổi: từ chối. 16–17 tuổi: `NO_LOGIN`, có người giám hộ, không mua được gói PT. Đủ 18 tuổi thì cấp được tài khoản, lịch sử giữ nguyên |
| UC-RPT-01 Xem báo cáo doanh thu | `getOverviewReport`, `getRevenueReport` | Tổng doanh thu khớp tổng `payment` `SUCCESS` không cần hoàn tiền trong kỳ |
| UC-RPT-02 Xem thống kê hội viên | `getOverviewReport`, `getMemberReport` | Hội viên mới, đang hoạt động, hết hạn khớp truy vấn trực tiếp CSDL |

## 7. Đợt 3 – Should chọn lọc

Làm theo thứ tự dưới đây, xong cái nào hiện lối vào cái đó.

| Việc | Use Case |
|---|---|
| T3-01 Hội viên vắng tập và tin động viên | CHK-07, NOTI-04 |
| T3-02 Chuỗi tuần tập | PLAN-17 |
| T3-03 Check-in QR và check-in thủ công | CHK-02, 06 |
| T3-04 Yêu cầu kế hoạch mới, checkpoint, bài yêu thích, ước lượng % mỡ | PLAN-15, 16; EXE-02; BODY-03 |
| T3-05 Cài đặt hệ thống, ngày nghỉ lễ | ADM-09 |
| T3-06 Khuyến mãi, thông báo chung, tư vấn, sửa trang giới thiệu, hai báo cáo còn lại | PAY-02; ADM-04, 05, 08; NOTI-02; LAND-04; RPT-03, 04 |

### Tiêu chí nghiệm thu đợt 3

| Use Case | Endpoint hoặc tác vụ | Đạt khi |
|---|---|---|
| UC-LAND-04 Gửi yêu cầu tư vấn / tập thử | `createConsultationRequest` | Quá 3 lần mỗi giờ thì bị giới hạn; Admin thấy yêu cầu mới |
| UC-PAY-02 Áp dụng mã khuyến mãi | `createPayment`, `previewPromotion` | Mã hết hạn, hết lượt, sai điều kiện bị từ chối. Hai người dùng lượt cuối cùng lúc: một người được |
| UC-CHK-02 Check-in bằng mã QR | `checkInByQr`, `getCheckInSecret` | Qua hết ca `qrValid`. Tạo mã được khi điện thoại tắt mạng |
| UC-CHK-06 Check-in thủ công | `checkInManually` | Không nhập lý do thì không check-in được; có `AuditLog` |
| UC-CHK-07 Xem danh sách hội viên vắng tập | `listAbsentMembers` | Qua hết ca `daysAbsent`. Người check-in lại thì biến mất khỏi danh sách |
| UC-BODY-03 Ước lượng % mỡ bằng hình tham chiếu | `createBodyMetric`, `listBodyFatReferences` | Đúng bộ hình theo giới tính; kết quả lưu là `VISUAL_ESTIMATE` |
| UC-PLAN-15 Yêu cầu tạo kế hoạch mới | `requestWorkoutPlan` | Kế hoạch cũ chạy đến khi kế hoạch mới được áp dụng |
| UC-PLAN-16 Thực hiện checkpoint kế hoạch | `listMyCheckpoints`, `completeCheckpoint` | Checkpoint mở ở tuần 4 và tuần 8, số liệu khớp dữ liệu buổi tập |
| UC-PLAN-17 Xem chuyên cần và streak | `getMyAttendance` | Qua hết ca `weeklyStreak`. Đổi kế hoạch không làm mất chuỗi |
| UC-EXE-02 Quản lý bài tập yêu thích | `searchExercises`, `addFavoriteExercise`, `removeFavoriteExercise` | Bài yêu thích được ưu tiên khi đổi bài và khi sinh kế hoạch |
| UC-NOTI-02 Gửi thông báo chung | `broadcastNotification` | Đúng nhóm người nhận, đúng số lượng |
| UC-NOTI-04 Gửi thông báo động viên | `listNotificationTemplates`, `sendMotivation` | Người đã nhận tin trong 7 ngày bị bỏ qua kèm lý do. Biến {ten}, {so_ngay_vang} được thay đúng |
| UC-ADM-04 Quản lý nội dung landing page | `updateLandingSection` | Sửa xong trang giới thiệu đổi ngay |
| UC-ADM-05 Quản lý khuyến mãi | `listPromotions`, `createPromotion`, `updatePromotion` | Mã có thời hạn, giới hạn lượt, tắt được |
| UC-ADM-08 Xử lý yêu cầu tư vấn | `listConsultationRequests`, `updateConsultationRequest` | Chuyển trạng thái và ghi chú người xử lý |
| UC-ADM-09 Cấu hình tham số hệ thống | `listSettings`, `updateSettings`, `listGymClosures`, `createGymClosure`, `deleteGymClosure` | Sửa tham số có hiệu lực không cần khởi động lại; giá trị sai kiểu bị từ chối. Khai báo ngày nghỉ xử lý đúng BR-15, BR-51 |
| UC-RPT-03 Xem lưu lượng check-in | `getTrafficReport` | Số lượt theo giờ khớp bảng `check_in` |
| UC-RPT-04 Xem hiệu suất huấn luyện viên | `getTrainerReport` | Tỉ lệ vắng = `NO_SHOW` chia tổng lịch đã đóng |

## 8. Dữ liệu demo (`DemoDataSeeder`)

Chỉ chạy ở cấu hình `demo`. Mật khẩu chung lấy từ biến `DEMO_PASSWORD`, không ghi trong mã. Mọi ngày tính **tương đối theo ngày chạy seeder**, để demo lúc nào cũng đúng. Tên và SĐT là giả.

| Nhân vật | Trạng thái | Dùng để trình diễn |
|---|---|---|
| PT Minh, PT Lan | Có khung giờ rảnh; Minh phụ trách Hà, An, Nam | Phân công, lịch hẹn, duyệt kế hoạch |
| Thu Hà | Gói 3 tháng + 8 buổi PT, đang tập 3 tuần, đủ nhật ký, còn 6 buổi PT | Trang chủ, đổi bài, gợi ý mức tạ, lịch hẹn, chat |
| Phạm An | Gói kèm PT, kế hoạch `PENDING_REVIEW`, đau vai | PT duyệt, cảnh báo chống chỉ định |
| Võ Khang | Gói thường, kế hoạch 4 buổi/tuần Trên – Dưới, hôm nay có buổi, chưa check-in | Tác vụ cuối ngày, lùi lịch |
| Lê Nam | Vắng 15 ngày, chuyên cần 2 tuần 1/4 | Nhắc mức 3, đề xuất lịch, danh sách vắng tập |
| Đỗ Mai | Gói còn 5 ngày | Nhắc hết hạn, gia hạn |
| Ngô Bình | Gói hết hạn hôm qua | Kiosk từ chối, thu tiền tại quầy |
| Bùi Khoa | 17 tuổi, `NO_LOGIN`, có người giám hộ | Hội viên do quầy quản lý |
| 40 hội viên sinh ngẫu nhiên, hạt giống cố định | Gói, thanh toán, check-in trong 90 ngày | Báo cáo, tổng quan |
| 1 bài tập chờ duyệt, 1 mã khuyến mãi | — | Duyệt bài, khuyến mãi |

Dữ liệu khuôn mặt không có trong seeder: người trình diễn tự đăng ký tại chỗ.

## 9. Kiểm thử

| Tầng | Nội dung | Công cụ |
|---|---|---|
| Đơn vị | 127 ca trong `ca-kiem-thu/` | JUnit 5 tham số hóa |
| Tích hợp | Mỗi endpoint: thành công, thiếu quyền, dữ liệu của người khác, mỗi mã lỗi nghiệp vụ | Spring Boot Test, Testcontainers |
| Đồng thời | IPN trùng, đặt trùng khung giờ, quét mặt liên tiếp, đặt lịch khi còn một buổi, chạy lại tác vụ | Hai luồng trên PostgreSQL thật |
| Hợp đồng | Phản hồi thật khớp `04-api.yaml` | Kiểm tra bằng schema trong kiểm thử tích hợp |
| Giao diện | Kịch bản cổng 1 trên web | Playwright |
| Tay | Kiosk, VNPay, thông báo đẩy, mobile | Bạn làm theo cổng kiểm tra |

## 10. Cách giao việc cho Claude Code

Mỗi việc một phiên mới, một nhánh Git. Câu lệnh:

> `/lam-viec T1-09`

Lệnh này nằm ở `.claude/skills/lam-viec/`: Claude Code đọc đúng phần tài liệu của việc, nêu kế hoạch, chờ bạn đồng ý rồi mới viết mã. Xong việc, mở phiên mới và chạy `/nghiem-thu T1-09` để đối chiếu tiêu chí nghiệm thu bằng một phiên không tham gia viết mã.

Sau mỗi việc, bạn xem thay đổi, chạy thử tay phần có giao diện rồi mới gộp nhánh. Đừng giao cả một đợt trong một phiên: phiên dài dễ trôi khỏi quy tắc và khó tìm chỗ sai.

## 11. Rủi ro

| Rủi ro | Dấu hiệu sớm | Phương án |
|---|---|---|
| Nhận diện khuôn mặt chậm hoặc nhầm trên laptop | T0-07 đo quá 1 giây mỗi ảnh | Dùng mô hình nhỏ hơn của InsightFace; nâng ngưỡng; đưa check-in thủ công (T3-03) lên đợt 1 |
| Không nhận được IPN ở hội trường | Địa chỉ tunnel đổi, mạng chặn | Đối soát chủ động khi quay về ứng dụng; phát Wi-Fi từ điện thoại |
| Gemini đổi mô hình, hết hạn mức | Lỗi 404, 429 | Đổi `GEMINI_MODEL`; bộ quy tắc dự phòng vẫn tạo được kế hoạch |
| Không kịp thời hạn | Hết ngày 7 chưa qua cổng 1 | Cắt theo mục 2, báo giảng viên hướng dẫn phạm vi mới |
| Dữ liệu bài tập sai chuyên môn | Kế hoạch có bài không hợp lý | Rà 92 bài trước khi demo; nêu giới hạn trong báo cáo |
