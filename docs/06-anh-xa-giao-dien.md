# 06 – Ánh xạ giao diện

**Căn cứ:** plugin Figma "Gym Main Flows" (159 màn, tính cả màn trạng thái và bản v2), `04-api.yaml`, baseline mục 9 · **Ngày:** 26/12/2026

---

# PHẦN A – PHÂN TÍCH LÝ THUYẾT

## 1. Nguyên tắc

- **Phân tích là chuẩn, Figma chỉ lấy bố cục và câu chữ** (quyết định 16). Cột "Lưu ý" ghi mọi chỗ phải làm khác Figma.
- Có bản `v2` thì dùng bản `v2`.
- Màn trạng thái (rỗng, lỗi, sau khi lưu) là **trạng thái của cùng một route**, không tạo route riêng.
- Chức năng thuộc đợt sau thì **ẩn hẳn lối vào**, không để nút bấm không chạy.
- Endpoint ghi "(đợt N)" nghĩa là màn làm trước, phần gọi endpoint đó bổ sung ở đợt N.

## 2. Bốn trạng thái bắt buộc của mọi màn có tải dữ liệu

| Trạng thái | Cách làm |
|---|---|
| Đang tải | Khung xám giữ chỗ, không dùng vòng xoay toàn màn (trừ MB-08, MB-21) |
| Rỗng | Một câu giải thích và một nút hành động, theo mẫu MB-10e, MB-15e |
| Lỗi | Câu theo `code` của API và nút Thử lại, theo mẫu MB-18x |
| Có dữ liệu | Theo Figma |

Không hiện mã lỗi kỹ thuật cho người dùng; `traceId` chỉ hiện ở web Admin.

## 3. Quy ước hiển thị

| Loại | Hiển thị |
|---|---|
| Tiền | `1.500.000đ` |
| Ngày, giờ | `21/12/2026`, `18:02`; trong ứng dụng dùng "Hôm nay", "Thứ Tư, 16/12" |
| Số thập phân | Dấu phẩy: `62,4 kg` |
| Tên bài tập | Tên tiếng Anh là dòng chính, `nameVi` ở dòng phụ |
| Mức va đập | Thấp, Vừa, Cao |
| Trình độ | Mới bắt đầu, Trung cấp, Nâng cao |
| Câu nhắc bỏ buổi | Trung tính, không trách, không nêu số ngày vắng ở tiêu đề (NFR-04) |
| Trợ năng | Nút chỉ có biểu tượng phải có nhãn cho trình đọc màn hình; vùng chạm tối thiểu 48 × 48 |

### Màu khác Figma

Màu trong Figma không đủ tương phản theo WCAG 2.1 AA: chữ cần 4,5:1 (tiêu chí 1.4.3), viền ô nhập và hình có ý nghĩa cần 3:1 (tiêu chí 1.4.11). Người dùng đã duyệt ngày 27/12/2026. Tệp trong `docs/figma/` giữ nguyên; màu không có trong bảng lấy đúng Figma.

| Biến | Figma | Dùng | Tương phản của màu Figma | Tương phản sau khi đổi |
|---|---|---|---|---|
| `text/tertiary` | `#697586` | `#657081` | 4,47 trên `bg/canvas`; 4,24 trên `bg/surface-muted`; 4,32 trên `brand/subtle` | 4,79; 4,55; 4,64 |
| `border/input` (biến mới): viền ô nhập, OTP, ô đánh dấu, nút chọn | `border/default` `#E3E8EF`, `border/strong` `#CDD5DF` | `#89929F` | Trên `bg/surface`: 1,23 và 1,48 | 3,15 trên `bg/surface`; 3,01 trên `bg/canvas` |
| `brand/indicator` (biến mới): chấm báo, thanh tiến độ, lưới tuần, nút chọn đang bật | `brand/primary` `#FF6B2C` | `#EA580C` | 2,84 trên `bg/surface`; 2,72 trên `bg/canvas` | 3,56; 3,40 |
| `chart/weight` | `#FF6B2C` | `#EA580C` | 2,84 trên `bg/surface` | 3,56 |
| `chart/muscle` | `#22C55E` | `#15803D` | 2,28 trên `bg/surface` | 5,02 |

- `border/default`, `border/strong` giữ nguyên cho thẻ, đường kẻ và viền nút phụ; `brand/primary` giữ nguyên cho nền nút chính. Ô nhập bị khóa vẫn dùng `border/default`.
- Không đặt ô nhập, ô đánh dấu, nút chọn chưa bật lên `bg/surface-muted` hay `brand/subtle`: `border/input` ở đó chỉ đạt 2,85 và 2,91.
- Kiểm thử ở web (`contrast.test.ts`) và mobile (`contrast_test.dart`) tính tỉ lệ của từng cặp, không làm tròn. Dùng cặp màu mới thì thêm vào bảng trong hai tệp đó.

---

# PHẦN B – ĐẦU RA KỸ THUẬT

## 4. Bảng ánh xạ

### Mobile – Hội viên

| Màn | Tên | Đường dẫn | Endpoint (`operationId`) | Đợt | Lưu ý khi hiện thực |
|---|---|---|---|---|---|
| MB-01 | Chào mừng | `/welcome` | — | 1 |  |
| MB-02 | Đăng ký | `/register` | `registerMember` | 1 | Thêm email, giới tính, ngày sinh. Chưa đủ 18 tuổi: hiện câu hướng dẫn đến quầy, không gửi form |
| MB-03 | Xác thực OTP | `/register/verify` | `verifyRegistration`, `resendOtp` | 1 | OTP gửi qua **email**, sửa câu "gửi tới 0912…" |
| MB-04, MB-04s | Đăng nhập | `/login` | `login`, `refreshSession` | 1 | Nhận email hoặc SĐT. Vai trò `TRAINER` chuyển sang `/trainer/today`, `ADMIN` báo dùng bản web |
| MB-04f | Quên mật khẩu | `/forgot-password` | `forgotPassword` | 2 | Nhập email thay cho SĐT |
| MB-04r | Đặt lại mật khẩu | `/reset-password` | `resetPassword`, `resendOtp` | 2 |  |
| MB-05, MB-05p, MB-05d, MB-05n | Trang chủ "Hôm nay" | `/member/home` | `getMemberHome`, `getCurrentMembership` | 1 | MB-05p: hiện dải "đang xác nhận thanh toán" khi `pending` có giao dịch `PENDING`. Ô chuỗi tuần ẩn đến đợt 3. MB-05n: tin động viên hiện như một thông báo, bỏ nút "Chọn buổi 30 phút". Thẻ gói hiện "PT phụ trách" khi đã được phân công |
| MB-06 | Hồ sơ tập luyện (4 bước) | `/member/training-profile` | `getTrainingProfile`, `saveTrainingProfile`, `listTrainingGoals`, `listMuscleGroups` | 1 | Thay "mấy buổi mỗi tuần" bằng **chọn ngày rảnh**. Bước 1 mục tiêu và trình độ, 2 ngày rảnh và thời lượng, 3 vùng chấn thương, 4 nhóm cơ cần cải thiện. 7 mục tiêu, Thi đấu chỉ hiện khi có PT. Chưa có chỉ số cơ thể thì chuyển sang MB-16 trước. Bỏ câu "Đã lưu nháp tự động". Đang có kế hoạch thì báo theo `planImpact` |
| MB-07, MB-07v2 | Chọn kiểu lịch tập | `/member/plan/split` | `getSplitOptions` | 1 | Dùng bản v2. Chỉ một phương án thì bỏ qua màn này. `requiresTrainer = true` thì báo "Huấn luyện viên sẽ soạn kế hoạch cho bạn" và dừng, không gửi yêu cầu |
| MB-08, MB-08r | Đang tạo kế hoạch | `/member/plan/generating/:id` | `requestWorkoutPlan`, `getPlanGeneration` | 1 | Hỏi trạng thái mỗi 2 giây. Các bước hiển thị là minh họa. Rời màn vẫn chạy tiếp |
| MB-08x | Chưa tạo được kế hoạch | `/member/plan/generating/:id` | `getPlanGeneration` | 1 | Hiện khi `status = FAILED`. `CANNOT_FIT_DURATION`: gợi ý tăng thời lượng; `NOT_ENOUGH_EXERCISES`: gợi ý sửa hồ sơ |
| MB-09, MB-09b | Kết quả kế hoạch và lưu ý an toàn | `/member/plan/:id/preview` | `getMyWorkoutPlan`, `applyWorkoutPlan` | 1 | 8 tuần, bắt đầu từ ngày kế tiếp. Lịch tuần lặp lại nên bỏ tab "Tuần 1–4". Ô xác nhận **không** đánh dấu sẵn; nút Áp dụng chỉ bật sau khi đánh dấu. Bỏ nút "Nhờ PT xem trước". Lưu ý an toàn và ô xác nhận nằm ngay trên nút Áp dụng, không dùng hộp thoại. Áp dụng xong nói rõ buổi đầu tiên là ngày nào (`nextSessionDate`): tuần đầu có thể ít buổi hơn. `PLAN_OUTDATED` thì mời tạo lại |
| MB-09p | Kế hoạch chờ PT duyệt | `/member/plan/:id/preview` | `getMyWorkoutPlan` | 1 | Bỏ "Bắt đầu buổi 1": chưa duyệt thì chưa tập |
| MB-10, MB-10e, MB-10s | Lịch tuần | `/member/schedule` | `getMySchedule` | 1 | Phân biệt ngày tập, nghỉ cố định, nghỉ bổ sung, phòng nghỉ. Câu thông báo lùi lịch lấy từ `notice`. Buổi chỉ dời sang ngày tập có sẵn |
| MB-11, MB-11v2, MB-11s, MB-11sv2, MB-11a, MB-11n, MB-11f, MB-11e, MB-11x | Buổi tập hôm nay | `/member/session/:id` | `getMyWorkoutSession`, `startWorkoutSession`, `restoreExercise` | 1 | Dùng bản v2. MB-11n khi `checkedInToday = false`: đợt 1–2 hướng dẫn ra Kiosk, đợt 3 mở mã QR. MB-11f chỉ ở buổi đầu tiên, bỏ câu "nhờ PT trực sàn miễn phí" |
| MB-11L, MB-11Lv2 | Buổi có PT, khóa đổi bài | `/member/session/:id` | `getMyWorkoutSession` | 2 | Khi `sessionType = WITH_TRAINER` |
| MB-12, MB-12a, MB-12b, MB-12r, MB-12k | Ghi từng hiệp, nghỉ giữa hiệp | `/member/session/:id/exercise/:exId` | `saveWorkoutLog`, `deleteWorkoutLog`, `getExercise` | 1 | Bài tính giờ hiện đồng hồ thay cho ô số lần. Điền sẵn từ `suggestedWeightKg` hoặc lần trước. Đồng hồ nghỉ chạy cục bộ, vẫn hiện khi quay lại MB-11 |
| MB-13, MB-13v2, MB-13e | Đổi bài | bảng trượt trên MB-11 | `listSubstitutes`, `swapExercise` | 1 | Hiện 3 bài đầu, nút "Xem thêm". Bỏ câu "báo cho lễ tân" (ngoài phạm vi) |
| MB-14, MB-14e | Hoàn thành buổi tập | `/member/session/:id/done` | `finishWorkoutSession` | 1 | Lưu cảm nhận. Bỏ câu hỏi "vì sao dừng sớm" (không có nơi lưu). Ô chuỗi tuần ẩn đến đợt 3 |
| MB-15, MB-15e, MB-15s | Hồ sơ cơ thể | `/member/body` | `listMyBodyMetrics`, `getMyBodyAssessment`, `listMyWeightLogs` (đợt 2) | 1 | Bỏ thẻ "Ảnh tiến trình". Thêm khối đánh giá thể trạng kèm tuyên bố miễn trừ (câu do API trả). Ô % mỡ ghi cách đo và ngày đo. Cân nặng và % mỡ là hai biểu đồ riêng, chung trục thời gian, khoảng 4 tuần, 12 tuần, tất cả tính lùi từ lần đo mới nhất; số ước lượng vẽ vòng rỗng và có nhãn. Chênh lệch dùng màu trung tính (NFR-04). Đường cân nặng từ `WeightLog` có ở đợt 2 |
| MB-16 | Nhập chỉ số | `/member/body/new` | `createBodyMetric`, `saveWeightLog` (đợt 2) | 1 | Thêm chiều cao (bắt buộc), bỏ vòng eo. Chọn "Bây giờ" thì không gửi `measuredAt`. Hỏi lại trước khi lưu ở lần đầu, hoặc khi so với lần trước cân nặng lệch từ 10 %, chiều cao từ 3 cm, % mỡ từ 5 điểm. Trùng phút thì mời chờ một phút, giữ dữ liệu đang gõ. Đợt 2 thêm lối "Chỉ cân nặng" dùng `saveWeightLog` |
| MB-16b | Ước lượng % mỡ bằng hình | `/member/body/estimate` | `listBodyFatReferences` | 3 | 9 hình theo giới tính. Hình phải tự vẽ |
| MB-17 | Chuyên cần và chuỗi tuần | `/member/attendance` | `getMyAttendance` | 3 | Mục tiêu tuần theo BR-45, không cố định 2 buổi |
| MB-18, MB-18x | Danh sách gói tập | `/member/packages` | `listPackages` | 1 | Lọc "Tất cả", "Có PT". Không có dữ liệu cho nhãn "Phổ biến", "Tiết kiệm …" và bộ lọc "Theo tháng" nên bỏ |
| MB-19 | Chi tiết gói | `/member/packages/:id` | `getPackage`, `registerMembership`, `listPublicTrainers` (đợt 2) | 1 | "PT duyệt kế hoạch" chỉ ghi ở gói kèm PT. Gói kèm PT: chọn PT mong muốn từ `listPublicTrainers` (đợt 2). Không hiện dòng bảo lưu: chưa có chỗ nào xử lý. Có gói đang chờ thì thay nút đăng ký bằng lối sang MB-20 |
| MB-20, MB-20x | Thanh toán | `/member/checkout/:membershipId` | `createPayment`, `previewPromotion` (đợt 3), `cancelPendingMembership` | 1 | Chỉ còn một phương thức VNPay. Ô mã khuyến mãi có ở đợt 3. Đồng hồ giữ gói về 0 thì hỏi lại `getCurrentMembership`, không tự kết luận gói đã hủy |
| MB-21, MB-21v2, MB-21x | Đang xác nhận thanh toán | `/member/payment/:ref` | `getMyPayment` | 1 | Dùng bản v2. Mở lại bằng liên kết `gym://payment/:ref` khi quay về từ VNPay |
| MB-22, MB-22b | Kết quả thanh toán | `/member/payment/:ref` | `getMyPayment` | 1 |  |
| MB-23, MB-23c | Mã QR check-in | `/member/check-in` | `getFaceDataStatus`, `getCheckInSecret` (đợt 3) | 1 | Đợt 1–2: tab này hiện trạng thái khuôn mặt, nút đăng ký hoặc chụp lại, hướng dẫn ra Kiosk; bỏ phần "Mã QR" |
| MB-24 | Đăng ký khuôn mặt | `/member/face/enroll` | `enrollFace` | 1 | Đồng ý xong mới mở camera, chụp 3 ảnh rồi gửi. Ô đồng ý **không** đánh dấu sẵn. Không bắt buộc: có nút "Để sau". Câu đồng ý khác Figma: "Tôi đồng ý cho phòng tập lưu dữ liệu đặc trưng khuôn mặt của tôi để nhận ra tôi khi check-in. Hệ thống không lưu ảnh. Tôi có thể yêu cầu xóa bất cứ lúc nào tại quầy."; đổi câu này thì tăng `doc_version` |
| MB-24d, MB-24x | Dữ liệu khuôn mặt, xóa | `/member/face` | `getFaceDataStatus`, `deleteFaceData` | 2 | Trước đợt 3, câu "vẫn check-in được bằng mã QR" đổi thành "vẫn check-in được tại quầy" |
| MB-25, MB-25v2 | Thông báo | `/member/notifications` | `listNotifications`, `markNotificationsRead`, `countUnreadNotifications`, `registerDeviceToken` | 2 | Dùng bản v2 với đủ 3 mức nhắc |
| MB-26 | Tài khoản | `/member/account` | `getMe`, `updateMe` (đợt 2), `uploadAvatar` (đợt 2), `logout`, `listMyMemberships` (đợt 2) | 1 | Đợt 1 chỉ có thông tin, đổi mật khẩu và đăng xuất; sửa hồ sơ, lịch sử gói ở đợt 2. Bỏ nút Bảo lưu |
| MB-26s | Bảo mật và quyền riêng tư | `/member/account/security` | — | 2 | Bỏ dòng ảnh tiến trình và các công tắc loại thông báo (chưa có yêu cầu) |
| MB-26p | Đổi mật khẩu | `/member/account/password` | `changePassword` | 1 | Bắt buộc mở khi `mustChangePassword = true`; có mục trong Tài khoản từ đợt 1 |
| MB-28 | Checkpoint giữa kỳ | `/member/plan/checkpoint/:id` | `listMyCheckpoints`, `completeCheckpoint` | 3 | Bỏ việc chụp ảnh |
| MB-29 | Lịch hẹn PT | `/member/appointments` | `listMyAppointments`, `getMyTrainer` | 2 |  |
| MB-29b | Đặt lịch hẹn PT | `/member/appointments/new` | `listFreeSlots`, `bookAppointment` | 2 | Ngày có buổi tự tập: báo "buổi này sẽ tập cùng PT" (BR-39) |
| MB-29c | Chi tiết lịch hẹn | `/member/appointments/:id` | `getAppointment`, `cancelAppointment`, `rescheduleAppointment`, `confirmAppointment`, `rejectAppointment` | 2 | Câu cảnh báo theo `cancelWillConsumeSession`. Lịch do PT dời: hiện nút Đồng ý, Từ chối |
| MB-30 | Tin nhắn với PT | `/member/chat` | `listMessages`, `sendMessage`, `sendImage`, `markConversationRead` | 2 | Mở bằng `conversationId` của `getMyTrainer` |
| MB-31 | Kế hoạch dinh dưỡng | `/member/nutrition` | `getMyMealPlan`, `requestMealPlan`, `applyMealPlan` | 2 | Bỏ thực đơn từng bữa. Hiện calo, macro, nhóm nên ăn và nên hạn chế, tuyên bố miễn trừ |
| MB-34 | Lịch sử thanh toán | `/member/payments` | `listMyPayments` | 2 |  |
| MB-34d | Chi tiết hóa đơn | `/member/payments/:ref` | `getMyPayment` | 2 | Bỏ nút tải PDF |
| MB-35 | Lịch sử check-in | `/member/check-ins` | `listMyCheckIns` | 2 |  |
| MB-36 | Hồ sơ dinh dưỡng | `/member/nutrition/profile` | `getNutritionProfile`, `saveNutritionProfile` | 2 | Bỏ chọn mức tư vấn và số bữa; thêm ngân sách, dị ứng chọn từ danh sách |
| MB-37 | Đề xuất lịch mới | `/member/proposals/:id` | `listMyProposals`, `acceptProposal`, `declineProposal` | 2 | Lịch đề xuất chỉ dùng ngày rảnh |
| MB-38 | Kế hoạch của tôi | `/member/plan` | `listMyWorkoutPlans`, `getMyWorkoutPlan`, `getPlanGeneration` | 1 | Vào từ tab Tài khoản và tab Lịch tập. Nút "Yêu cầu kế hoạch mới" quay về MB-06, ẩn khi có kế hoạch chờ duyệt. Đang tạo kế hoạch mà rời MB-08 thì ở đây có dòng quay lại màn chờ. Luôn hiện lưu ý an toàn. Kế hoạch mới nhất bị PT trả lại thì hiện thẻ có lý do và nút tạo lại. Dòng dinh dưỡng ở đợt 2, checkpoint ở đợt 3 |
| MB-39 | Thư viện bài tập | `/member/exercises` | `searchExercises`, `getExercise`, `listMuscleGroups`, `listEquipment`, `addFavoriteExercise` (đợt 3), `removeFavoriteExercise` (đợt 3) | 1 | Vào từ tab Tài khoản. Lọc theo từng nhóm cơ thay cho "Thân trên, Thân dưới" của Figma. Chi tiết ở `/member/exercises/:id`. Video mở bằng ứng dụng YouTube hoặc trình duyệt. Yêu thích ở đợt 3 |

### Mobile – Huấn luyện viên

| Màn | Tên | Đường dẫn | Endpoint (`operationId`) | Đợt | Lưu ý khi hiện thực |
|---|---|---|---|---|---|
| TR-01 | Hôm nay | `/trainer/today` | `getTrainerDashboard` | 2 | "Chờ duyệt" mở hướng dẫn dùng Trainer Portal trên web |
| TR-02 | Học viên phụ trách | `/trainer/members` | `listAssignedMembers` | 2 |  |
| TR-03 | Chi tiết học viên | `/trainer/members/:id` | `getAssignedMember`, `listAssignedMemberMetrics`, `listAssignedMemberSessions` | 2 | Bỏ dòng ảnh tiến trình |
| TR-04 | Lịch hẹn | `/trainer/appointments` | `listTrainerAppointments`, `confirmAppointment`, `rejectAppointment` | 2 | Từ chối cần lý do |
| TR-05 | Xác nhận buổi PT | `/trainer/appointments/:id` | `getAppointment`, `completeAppointment`, `markNoShow`, `rescheduleAppointment`, `cancelAppointment` | 2 | Nút chỉ bật sau giờ bắt đầu |
| TR-06 | Tin nhắn | `/trainer/chat` | `listConversations` | 2 |  |
| TR-08 | Trò chuyện | `/trainer/chat/:id` | `listMessages`, `sendMessage`, `sendImage`, `markConversationRead` | 2 |  |

### Web – Trainer Portal

| Màn | Tên | Đường dẫn | Endpoint (`operationId`) | Đợt | Lưu ý khi hiện thực |
|---|---|---|---|---|---|
| W-01 | Đăng nhập web | `/login` | `login`, `refreshSession`, `logout` | 1 | Chuyển hướng theo vai trò. Member báo dùng ứng dụng mobile |
| W-02 | Đổi mật khẩu lần đầu | `/change-password` | `changePassword` | 1 | Áp dụng khi `mustChangePassword = true`, cả Admin |
| TP-01, TP-01e, TP-01s, TP-01r | Kế hoạch chờ duyệt | `/trainer/reviews` | `listPlanReviews` | 1 | Bỏ tab "Đã duyệt", "Đã trả lại"; xem lại ở chi tiết học viên. Cảnh báo lấy từ cùng bộ kiểm tra với TP-02. Nút "Xem học viên" ở TP-01e thêm khi có TP-03 |
| TP-02, TP-02r | Duyệt, chỉnh kế hoạch | `/trainer/plans/[id]` | `getTrainerPlan`, `updateTrainerPlan`, `checkTrainerPlan`, `approvePlan`, `rejectPlan`, `searchExercises` | 1 | Ngày nghỉ cố định bị khóa; chọn ngày của buổi khác thì hai buổi đổi ngày. Bài bị cảnh báo phải ghi lý do mới lưu được. Chỉ số cũ tính theo 90 ngày. Kiểm tra lại sau khi ngừng sửa 0,5 giây; "Duyệt và gửi" tự lưu trước, rồi lấy bản mới nhất: cảnh báo hoặc nội dung khác bản đang xem thì dừng để PT xem lại. Phát hiện thể trạng ghi chỉ số gốc, ngưỡng, ngày đo và nhãn "ước lượng" (FR-BODY-09). Giữ nguyên kiểu lịch, số buổi; đổi kiểu lịch khi duyệt có ở T2-06. Ô "Nhận xét gửi học viên" ẩn tới T2-03, khi có thông báo để gửi. "AI đã kiểm tra" ghi là "Hệ thống đã kiểm tra" |
| TP-03 | Học viên | `/trainer/members` | `listAssignedMembers`, `getAssignedMember` | 2 |  |
| TP-04 | Soạn kế hoạch | `/trainer/members/[id]/plan/new` | `createTrainerPlan`, `checkTrainerPlan`, `publishTrainerPlan`, `suggestSessionExercises`, `saveTrainerMealPlan` | 2 | Thêm tab Dinh dưỡng cho `saveTrainerMealPlan` |
| TP-05 | Lịch hẹn và khung giờ rảnh | `/trainer/schedule` | `getTrainerSchedule`, `saveWeeklySchedule`, `addScheduleException`, `deleteScheduleException`, `listTrainerAppointments`, `confirmAppointment`, `rejectAppointment`, `markNoShow` | 2 | Khung 60 phút, bỏ khung lẻ 18:30 |
| TP-06 | Thư viện bài tập | `/trainer/exercises` | `searchExercises`, `getExercise`, `listMuscleGroups`, `listEquipment`, `listManagedExercises`, `createExercise`, `updateExercise`, `uploadExerciseMedia`, `submitExercise` (đợt 2), `withdrawExercise` (đợt 2), `deleteExercise` (đợt 2) | 1 | Đợt 1: đăng, gửi duyệt, sửa. Thu hồi, xóa ở đợt 2. Video YouTube mở ở thẻ mới. `?exercise=<id>` mở sẵn một bài, dùng cho liên kết tới bài trùng tên |
| TP-07 | Tin nhắn | `/trainer/chat` | `listConversations`, `listMessages`, `sendMessage`, `sendImage`, `markConversationRead` | 2 |  |

### Web – Admin

| Màn | Tên | Đường dẫn | Endpoint (`operationId`) | Đợt | Lưu ý khi hiện thực |
|---|---|---|---|---|---|
| AD-01 | Tổng quan | `/admin` | `getOverviewReport` | 2 | "Đang trong phòng" thay bằng "Check-in trong 2 giờ qua". Bỏ % mục tiêu doanh thu |
| AD-02, AD-02v2 | Danh sách hội viên | `/admin/members` | `listMembers` | 1 | Lọc vắng tập chuyển sang AD-02m. Bỏ thao tác hàng loạt ở màn này |
| AD-02m, AD-02x, AD-02w, AD-25s | Hội viên vắng tập | `/admin/absent-members` | `listAbsentMembers` | 3 | Hai ngưỡng 7 và 14 ngày, chỉ gói `ACTIVE`. Người vừa nhận tin trong 7 ngày không chọn được, nên không cần hộp cảnh báo AD-02w |
| AD-03 | Chi tiết hội viên | `/admin/members/[id]` | `getMember`, `updateMember`, `lockMember`, `unlockMember`, `listMemberCheckIns`, `listMemberBodyMetrics`, `enrollMemberFace`, `grantAppAccount` | 2 | Bỏ tab Kế hoạch và nút Bảo lưu |
| AD-04 | Check-in trực tiếp | `/admin/check-ins` | `listCheckIns`, `getCheckInSummary` | 1 | Nghe `/topic/admin/check-ins`: có tin thì tải lại danh sách và số liệu. Mất kết nối thì tải lại mỗi 10 giây, có kết nối vẫn tải lại mỗi 60 giây. "Đang trong phòng" thay bằng "Check-in trong 2 giờ qua" như AD-01. Nút "Check-in thủ công" ẩn đến đợt 3 |
| AD-04m | Check-in thủ công | hộp thoại trên AD-04 | `checkInManually`, `listMembers` | 3 |  |
| AD-05, AD-05v2 | Thu tiền tại quầy | `/admin/counter` | `recordCounterPayment`, `listMembers`, `listPackages` | 1 | Dùng bản v2 có bước xác nhận. Tiền mặt hoặc chuyển khoản, bỏ quẹt thẻ, mã khuyến mãi và "hủy trong 10 phút" |
| AD-06 | Quản lý gói tập | `/admin/packages` | `listAdminPackages`, `createPackage`, `updatePackage`, `setPackageStatus` | 1 | Hỏi lại trước khi ẩn gói. Hộp thoại sửa ghi rõ không đổi giá của gói đã bán |
| AD-07 | Quản lý thiết bị | `/admin/equipment` | `listEquipment`, `createEquipment`, `updateEquipment`, `removeEquipment` | 2 | Chỉ là danh mục: bỏ trạng thái hỏng, bảo trì, khu vực |
| AD-08 | Báo cáo doanh thu | `/admin/reports/revenue` | `getRevenueReport` | 2 | Bỏ xuất Excel và hoàn tiền |
| AD-09 | Nhập InBody, tải file | `/admin/inbody` | `uploadInBodyFile`, `listInBodyImports`, `downloadInBodyReport` | 2 |  |
| AD-09b | Nhập InBody, xem trước | `/admin/inbody/[id]` | `getInBodyImport`, `mapInBodyRow`, `confirmInBodyImport`, `cancelInBodyImport` | 2 |  |
| AD-10 | Phân công PT | `/admin/assignments` | `listPendingAssignments`, `assignTrainer`, `listMembers`, `listTrainers` | 1 | Gợi ý theo số ngày rảnh trùng nhau; hội viên chưa khai thì ghi rõ, không ghi "Trùng 0 ngày". PT mong muốn được chọn sẵn, trừ khi đã khóa hoặc đủ học viên: khi đó ghi lý do. Thẻ "Đã phân công" bắt đầu bằng chọn PT hoặc tìm hội viên, không tải cả danh sách. `?trainer=<id>` mở thẳng học viên của một PT |
| AD-11 | Huấn luyện viên | `/admin/trainers` | `listTrainers`, `createTrainer`, `updateTrainer`, `lockTrainer`, `unlockTrainer`, `getTrainerReport` (đợt 3) | 1 | Mật khẩu tạm gửi qua **email**. Khóa PT còn học viên thì có lối sang AD-10. Vào AD-10 từ màn này, menu không có mục riêng. Cột số buổi, tỉ lệ vắng ở đợt 3 |
| AD-12 | Giao dịch | `/admin/payments` | `listPayments`, `getPayment` | 2 | Giữ bộ lọc "Cần hoàn tiền"; bỏ nút hoàn tiền và xuất Excel |
| AD-14 | Yêu cầu tư vấn | `/admin/consultations` | `listConsultationRequests`, `updateConsultationRequest` | 3 | Bỏ tab Bảo lưu |
| AD-15 | Khuyến mãi | `/admin/promotions` | `listPromotions`, `createPromotion`, `updatePromotion` | 3 |  |
| AD-16 | Bài tập, duyệt | `/admin/exercises` | `listManagedExercises`, `getExercise`, `approveExercise`, `rejectExercise`, `listMuscleGroups`, `listEquipment`, `createExercise`, `updateExercise`, `uploadExerciseMedia`, `archiveExercise` (đợt 2), `restoreArchivedExercise` (đợt 2) | 1 | Từ chối cần lý do. Duyệt gửi `submittedAt` của bản đang xem. `?exercise=<id>` như TP-06. Ẩn, khôi phục ở đợt 2 |
| AD-17 | Mục tiêu và kiểu lịch | `/admin/training-catalog` | `getTrainingCatalog`, `createTrainingGoal`, `updateTrainingGoal`, `createWorkoutSplit`, `updateWorkoutSplit` | 2 | Lỗi BR-26 hiện từ `meta` của `CATALOG_RULE_VIOLATION`. Bỏ tab hình % mỡ |
| AD-19 | Thông báo chung | `/admin/notifications` | `broadcastNotification` | 3 | Bỏ lên lịch gửi, lịch sử gửi và tab báo cáo tin nhắn |
| AD-21 | Báo cáo vận hành | `/admin/reports/operations` | `getMemberReport`, `getTrafficReport` (đợt 3), `getTrainerReport` (đợt 3) | 2 | Đợt 2 chỉ có tab Hội viên |
| AD-22 | Trang giới thiệu | `/admin/landing` | `getLandingContent`, `updateLandingSection`, `uploadExerciseMedia` | 3 | Lưu là có hiệu lực ngay, bỏ bản nháp |
| AD-23 | Cài đặt | `/admin/settings` | `listSettings`, `updateSettings`, `listGymClosures`, `createGymClosure`, `deleteGymClosure` | 3 | Bỏ tab nhật ký hệ thống |
| AD-25 | Soạn tin động viên | `/admin/absent-members/message` | `listNotificationTemplates`, `sendMotivation` | 3 | Thêm ô "Báo cho PT phụ trách". Bỏ "tự động gửi khi vắng 14 ngày" |

### Kiosk

| Màn | Tên | Đường dẫn | Endpoint (`operationId`) | Đợt | Lưu ý khi hiện thực |
|---|---|---|---|---|---|
| KS-01, KS-02 | Màn chờ, đang nhận diện | `/kiosk` | `getKioskStatus`, `checkInByFace` | 1 | Ẩn nút quét QR (đợt 3) và nút "Gọi lễ tân" (không có chức năng phía sau). Phát hiện khuôn mặt ngay trên trình duyệt trước khi gửi ảnh; cách chọn khuôn mặt ở 01 mục 8.1. Hai người đứng ngang nhau thì nhắc "Mời từng người một" |
| KS-03, KS-09 | Thành công, đã check-in | `/kiosk` | `checkInByFace` | 1 | KS-09 khi `alreadyCheckedIn = true`. Tự về màn chờ sau 3 giây |
| KS-04, KS-08 | Gói không hợp lệ | `/kiosk` | `checkInByFace` | 1 | Mỗi mã lỗi một câu, lấy từ `x-error-codes`. Không hiện số tiền, ngày hết hạn hay lịch sử. Có nút "Xong" |
| KS-05 | Không nhận diện được | `/kiosk` | `checkInByFace` | 1 | Kiosk tự thử lại; sau `maxFaceAttempts` lần thì mời gặp lễ tân. Không có nút "Thử lại": lùi ra rồi đứng vào lại |
| KS-06 | Quét mã QR | `/kiosk` | `checkInByQr` | 3 |  |
| KS-07 | Mất kết nối | `/kiosk` | `getKioskStatus` | 1 | Thử lại mỗi 5 giây |

### Trang giới thiệu

| Màn | Tên | Đường dẫn | Endpoint (`operationId`) | Đợt | Lưu ý khi hiện thực |
|---|---|---|---|---|---|
| L-01, L-02 | Trang giới thiệu | `/` | `getLandingContent`, `listPackages`, `listPublicTrainers` | 2 | Bỏ câu về ảnh tiến trình. Đợt 2: nút chính là "Xem bảng giá"; form tập thử có ở đợt 3 |
| L-03 | Đã gửi đăng ký tập thử | `/` | `createConsultationRequest` | 3 |  |

## 5. Màn có trong Figma nhưng không hiện thực

| Màn | Nội dung | Lý do |
|---|---|---|
| MB-27, TR-07 | Ảnh tiến trình | Quyết định 21 |
| MB-16c | Đọc phiếu InBody bằng ảnh | Mức Could |
| MB-33, MB-33s, AD-13 | Bảo lưu gói | Mức Could |
| MB-30r, AD-20 | Báo cáo tin nhắn | Mức Could |
| AD-12r | Hoàn tiền | Mức Could |
| AD-18 | Quản lý hình % mỡ | Mức Could; bộ hình nạp sẵn bằng SQL |
| AD-24 | Nhật ký hệ thống | Mức Could; dữ liệu `audit_log` vẫn được ghi |
| AD-25r, MB-40, MB-40s, MB-05l | Theo dõi phản hồi tin động viên, hẹn buổi quay lại | Không có trong phân tích, để hướng phát triển |

## 6. Màn cần có nhưng chưa có trong Figma

Dựng theo thành phần sẵn có của màn cùng khu vực, không cần thiết kế riêng.

| Màn | Đường dẫn | Endpoint | Đợt | Ghi chú |
|---|---|---|---|---|
| Đăng ký hội viên tại quầy | `/admin/members/new` | `createMemberAtCounter`, `enrollMemberFace` | 2 | Hai nhánh theo tuổi: từ 18 tuổi nhập email; 16–17 tuổi nhập người giám hộ và chụp khuôn mặt tại quầy |
| Thiết bị Kiosk | `/admin/kiosks` | `listKioskDevices`, `createKioskDevice`, `updateKioskDevice` | 1 | Khóa chỉ hiện một lần, có nút sao chép. Không có trong menu, vào bằng nút trên AD-04 |
| Cài đặt Kiosk | `/kiosk/setup` | `getKioskStatus` | 1 | Dán khóa thiết bị, chọn webcam, lưu trong trình duyệt của máy quầy. Hiện thời gian phản hồi của 20 lượt gần nhất |
| Bảng điều khiển demo | `/admin/demo` | `getDemoClock`, `setDemoClock`, `runDemoJob` | 0 | Chỉ có khi backend bật cấu hình `demo` |
| Quay về từ VNPay | `/payment/return` | — | 1 | Trang trung gian trên trình duyệt, có nút mở lại ứng dụng nếu liên kết tự động không chạy |

## 7. Endpoint không gắn với màn cụ thể

| Endpoint | Ai gọi |
|---|---|
| `receiveVnpayIpn` | VNPay |
| `handleVnpayReturn` | Trình duyệt, khi VNPay chuyển hướng về |
| `getFile` | Mọi màn có ảnh hoặc video |

## 8. Điều hướng

- **Thanh dưới của Member:** Trang chủ, Lịch tập, Check-in, Cơ thể, Tài khoản. Khi gói không còn hiệu lực: vẫn vào được mọi tab, nút tạo kế hoạch dẫn sang MB-18.
- **Thanh dưới của Trainer** (từ đợt 2): Hôm nay, Học viên, Lịch hẹn, Tin nhắn.
- **Menu web Admin và Trainer Portal:** theo Figma, bỏ mục của màn đã loại ở mục 5, chỉ hiện mục người dùng có quyền.
- **Liên kết mở ứng dụng:** `gym://payment/:ref`, `gym://notification/:id`. Bấm thông báo đẩy mở màn theo `type`: `WEEK_RESCHEDULED`, `MISSED_SESSION` → MB-10; `PLAN_*` → MB-38; `PROPOSAL_CREATED`, `MISSED_STREAK`, `ABSENT_LONG` → MB-37 nếu còn đề xuất chờ trả lời, không thì MB-10; `APPOINTMENT_*` → MB-29c; `CHAT_MESSAGE` → MB-30; `MEMBERSHIP_*` → MB-18; còn lại → MB-25.
