# Baseline v1.6 – Kết quả duyệt phân tích và đầu vào thiết kế

**Đề tài:** Xây dựng hệ thống quản lý phòng gym
**Ngày:** 26/12/2026
**Đã duyệt:** Đặc tả yêu cầu chức năng v1.4; Tài liệu phân tích hệ thống v1.1; bộ màn hình trong plugin Figma "Gym Main Flows"
**Dùng cho:** bước viết tài liệu thiết kế, sau đó giao Claude Code hiện thực

## 0. Cách dùng tài liệu này

**Thứ tự ưu tiên khi các tài liệu mâu thuẫn** (số nhỏ thắng):

1. Tài liệu này (baseline v1.6)
2. Tài liệu phân tích hệ thống v1.1 (gồm Bảng 1.2, 1.3, 1.4)
3. Đặc tả yêu cầu chức năng v1.4
4. Figma: chỉ lấy bố cục, câu chữ và các điểm ghi "Nhận" ở mục 9

**Nhãn nguồn của mỗi quyết định**

| Nhãn | Nghĩa |
|---|---|
| **[CHỐT]** | Bạn đã chọn ngày 26/12/2026 |
| **[ĐX]** | Tôi đề xuất để lấp chỗ thiếu. Mặc định áp dụng nếu bạn không sửa |

---

# PHẦN A – PHÂN TÍCH LÝ THUYẾT

## 1. Kết luận duyệt

**Phần phân tích đủ tốt để sang thiết kế, với điều kiện áp dụng các sửa đổi trong tài liệu này.** Khung tác nhân, 96 Use Case, 12 đặc tả lõi và các quy tắc xếp lịch nhất quán với nhau. Chỗ yếu nằm ở mô hình dữ liệu của buổi PT, bài tập theo thời gian, dinh dưỡng và ở việc quyết định nằm rải trên nhiều file.

Những gì tôi kiểm chứng bằng chương trình:

| Nội dung kiểm | Kết quả |
|---|---|
| Phụ lục G: mọi tổ hợp 7 mục tiêu × 3 trình độ × 127 tập ngày rảnh (2.667 trường hợp) | Luôn tạo được lịch, đúng như khẳng định ở BR-26(1) |
| Ví dụ 2, 3, 4 của Phụ lục G | Khớp hoàn toàn |
| BR-26(2) trên toàn bộ danh mục H.2 | Đạt |
| Lùi lịch (Phụ lục D) khi tuần **không** có buổi PT | 0/1.548 trường hợp vi phạm BR-22 |
| Lùi lịch khi tuần **có** một buổi PT | **259/2.725 trường hợp vi phạm BR-22** (xem T-02) |
| Tổng số Use Case (trước quyết định 21) | Đúng 96: 63 Must, 24 Should, 9 Could |

## 2. Quyết định mới đã chốt

Đánh số tiếp theo mục 8 của đặc tả v1.4.

| # | Vấn đề | Quyết định [CHỐT] |
|---|---|---|
| 13 | Công nghệ | Backend Spring Boot nguyên khối chia module; web Next.js (landing, Trainer Portal, Admin, Kiosk là các route); mobile Flutter (một app cho Member và Trainer); PostgreSQL; Face Service là dịch vụ Python riêng |
| 14 | Phạm vi hiện thực | Mức Must trước, Should sau; Could để hướng phát triển |
| 15 | Buổi PT và kế hoạch tập | Đặt lịch PT vào ngày có buổi tự tập thì buổi đó trở thành buổi có PT. Ngày không có buổi thì là buổi thêm, không tính vào chuyên cần của kế hoạch |
| 16 | Figma và phân tích mâu thuẫn | Phân tích là chuẩn |
| 17 | Nhà cung cấp AI | Gemini API |
| 18 | Dinh dưỡng | Chỉ làm mức Cơ bản: calo, macro, nhóm thực phẩm nên ăn / nên hạn chế. Bỏ thực đơn từng bữa |
| 19 | Khi nào Member "có PT" | Chỉ với gói kèm PT, đến khi gói đó hết hạn. Hết buổi PT nhưng gói còn hạn thì vẫn chat và được duyệt kế hoạch, chỉ không đặt lịch được |
| 20 | Thời hạn | Dưới 2 tuần để có sản phẩm chạy được |
| 21 | Ảnh tiến trình | Bỏ hoàn toàn: không lưu, không chia sẻ, không so sánh ảnh. Member theo dõi tiến bộ qua lịch sử chỉ số cơ thể, cân nặng, `WorkoutLog` và chuyên cần |
| 22 | PT quên xác nhận buổi tập | Áp dụng BR-38: sau 24 giờ hệ thống tự kết luận theo check-in, cả hai trường hợp đều trừ buổi |
| 23 | Độ tuổi | Phòng gym nhận từ 16 tuổi. Ứng dụng và tính năng AI chỉ dành cho người từ 18 tuổi; hội viên 16–17 tuổi do quầy quản lý (BR-49, BR-50) |
| 24 | Hệ số dinh dưỡng | Lấy theo tài liệu đã công bố, liệt kê ở mục 13 |
| 25 | Triển khai | Chạy trên laptop bằng Docker Compose, mở tunnel để VNPay gọi vào |

Tổng số Use Case hiện tại: **94** (66 Must, 19 Should, 9 Could), gồm 96 ban đầu, bỏ 3 về ảnh và thêm UC-ADM-12.

## 3. Mâu thuẫn trong tài liệu và cách xử lý

| Mã | Vấn đề | Xử lý |
|---|---|---|
| M-01 | Đặc tả v1.4 còn nguyên phần đã bị v1.5 loại bỏ. Người (hoặc AI) đọc riêng file này sẽ hiện thực nhầm. | Áp dụng danh sách vô hiệu ở mục 5 |
| M-02 | Bảng 1.2 dòng 1 bỏ cả Phụ lục I.3, nhưng I.3 còn chứa ngưỡng BMI, % mỡ, mỡ nội tạng, khối cơ xương và hạn 90 ngày mà BR-27, BR-28 vẫn dùng. | [ĐX] Chỉ bỏ 3 dòng về phân đoạn, giữ các dòng còn lại |
| M-03 | Ưu tiên ngược: `FR-APPT-05`, `FR-APPT-07`, `FR-CHAT-01`, `FR-PLAN-11` là Must nhưng phụ thuộc `FR-PKG-05`, `FR-PLAN-13`, `FR-APPT-08` là Should. | [ĐX] Nâng 3 yêu cầu này lên Must. UC-PLAN-11 và UC-APPT-05 thành Must (số liệu tổng ở cuối mục 2) |
| M-04 | PT quên xác nhận thì buổi chuyển `MISSED` và Member mất một buổi PT (UC-PLAN-12, bước 4a), dù Member có đến tập. | [ĐX] Theo BR-38 (mục 6) |
| M-05 | Số ngày vắng: BR-36 tính đến hết hôm qua, sơ đồ A.14 ghi đến hôm nay; nhắc mức 3 (BR-09) đếm ngày lịch, BR-36 đếm ngày mở cửa. | [ĐX] Dùng chung một hàm `daysAbsent(asOf)` đếm ngày mở cửa. Màn hình Admin dùng `asOf` = hôm qua; tác vụ cuối ngày dùng `asOf` = hôm nay. Sửa chú thích A.14 |
| M-06 | Mục 3.2 nói mọi FR mức Must đều có Use Case, nhưng `FR-AUTH-03` (phân quyền) không có. | [ĐX] Ghi rõ đây là yêu cầu xuyên suốt, hiện thực ở tầng bảo mật |
| M-07 | Các FR bổ sung ở v1.5 chưa ghi mức ưu tiên. | [ĐX] Lấy theo Use Case: FR-PLAN-20 Must; FR-PLAN-21, 22, FR-CHK-07, FR-NOTI-08 Should |

## 4. Phần còn thiếu và cách lấp

| Mã | Chỗ thiếu | Cách lấp |
|---|---|---|
| T-01 | `WorkoutSession` không có gì cho biết là buổi PT, cũng không liên kết `Appointment`. | Quyết định 15; thêm `sessionType`, `appointmentId` (BR-39) |
| T-02 | BR-26(2) chỉ bảo đảm an toàn khi mọi buổi cùng lùi. Buổi PT đứng yên giữa chuỗi có thể làm hai buổi cùng nhóm cơ nằm liền kề. Ví dụ Upper/Lower 4 buổi T2–T5, PT ở T3, nghỉ T2: Upper dồn vào T4, buổi Upper kế tiếp vào T5. | [ĐX] BR-40: nếu kết quả lùi vi phạm BR-22 thì không lùi, buổi bị lỡ chuyển `MISSED` |
| T-03 | `WorkoutPlanExercise` và `WorkoutLog` chỉ có số rep và mức tạ. Bài cardio, plank, giãn cơ không ghi được, trong khi các mục tiêu Sức bền, Dẻo dai và kiểu lịch Hybrid, Mobility đều cần. | [ĐX] Thêm `Exercise.measurementType` và các trường thời gian (mục 7.3) |
| T-04 | Chưa có danh sách chuẩn cho `MuscleGroup` và `BodyRegion`. "Đùi" ở đặc tả, "đùi trước / đùi sau" ở Figma. Nhóm bụng không thuộc kiểu lịch nào, nên Member chọn cải thiện bụng sẽ bị bỏ qua mà không ai biết. | [ĐX] Danh mục ở mục 8.1, đưa `CORE` vào Full Body, Lower, Legs. Đã kiểm lại: BR-26(2) vẫn đạt |
| T-05 | Công thức ước lượng thời lượng buổi (FR-PLAN-20) chưa có số cụ thể. | [ĐX] BR-41 |
| T-06 | Đề xuất lịch hoặc kế hoạch mới (UC-PLAN-14) không có nơi lưu. | [ĐX] Thực thể `PlanProposal` |
| T-07 | `SKIPPED` và `RESCHEDULED` do nghỉ lễ phải xử lý khác do bỏ tập, nhưng không có trường phân biệt. | [ĐX] Thêm `statusReason` |
| T-08 | Chưa nói kế hoạch tập ra sao khi gói hết hạn. | [ĐX] BR-42 |
| T-09 | Bảo lưu làm lùi `endDate` nhưng gói gia hạn `UPCOMING` không lùi theo, nên hai gói chồng ngày. | [ĐX] BR-43 |
| T-10 | Không có máy trạng thái cho `Appointment`, `Payment`, `WorkoutPlan`. Member còn 1 buổi PT vẫn đặt được nhiều lịch. | [ĐX] Mục 7.4 và BR-44 |
| T-11 | `LOW_MUSCLE_MASS` so với "90% chuẩn", nhưng `BodyMetric` không lưu tỉ lệ so với chuẩn. | [ĐX] Thêm `skeletalMusclePercentOfStandard`; thiếu thì bỏ qua phát hiện này |
| T-12 | H.4 mới có 4 tham số, trong khi nhiều quy tắc ghi "cấu hình". | [ĐX] Bảng đầy đủ ở mục 8.3 |
| T-13 | Kiosk chạy bằng phiên đăng nhập Admin đặt nơi công cộng: ai cũng có thể vào trang quản trị. | [ĐX] Kiosk dùng khóa thiết bị riêng, chỉ có quyền `kiosk:checkin` |
| T-14 | Khách đến quầy chưa có tài khoản thì Admin không thu tiền được. | Thêm FR-ADM-13 và UC-ADM-12 (M): Admin đăng ký hội viên tại quầy. Bắt buộc phải có để phục vụ quyết định 23 |
| T-15 | Chưa quy định múi giờ, trong khi mọi tác vụ đều theo ngày và tuần. | [ĐX] Nghiệp vụ theo `Asia/Ho_Chi_Minh`, tuần bắt đầu thứ Hai; lưu mốc thời gian dạng UTC |

### 4.1. Ràng buộc từ điều khoản Gemini API

Điều khoản có hiệu lực 23/03/2026 (https://ai.google.dev/gemini-api/terms) ảnh hưởng trực tiếp tới thiết kế:

| Điều khoản | Hệ quả thiết kế [ĐX] |
|---|---|
| Ứng dụng không được nhắm tới hoặc có khả năng được dùng bởi người dưới 18 tuổi | Quyết định 23: chỉ người từ 18 tuổi có tài khoản đăng nhập ứng dụng. Kiểm tra ngày sinh ở backend khi đăng ký |
| Bản miễn phí: dữ liệu có thể được dùng để cải thiện sản phẩm và có người đọc; không được gửi thông tin cá nhân, nhạy cảm | Không gửi tên, SĐT, mã hội viên, chỉ số cơ thể. Chỉ gửi mục tiêu, trình độ, nhóm cơ và danh sách mã bài đã lọc |
| Từ 26/10/2026, dự án mới dùng Generate Content API có thể bị bật lưu dữ liệu mặc định (theo nhật ký thay đổi của Gemini API) | Kiểm tra và tắt lưu trữ trong cấu hình dự án hoặc trong lời gọi khi hiện thực |
| Bản trả phí: không dùng để cải thiện sản phẩm nhưng vẫn ghi log trong thời gian giới hạn | Không bắt buộc dùng bản trả phí, vì hệ thống không gửi ảnh hay dữ liệu cá nhân cho Gemini. Riêng đọc ảnh phiếu InBody (UC-BODY-04, mức Could) nếu làm sau này thì cần bản trả phí |
| Không dùng để tư vấn y tế | Giữ tuyên bố miễn trừ NFR-04; không đưa thông tin chấn thương vào prompt, vì backend đã lọc bài trước |

---

# PHẦN B – ĐẦU RA KỸ THUẬT

## 5. Danh sách vô hiệu trong đặc tả v1.4 và tài liệu phân tích v1.1

Claude Code **không** hiện thực các mục sau:

| Mục | Trạng thái |
|---|---|
| BR-29; Phụ lục I.4; 3 dòng phân đoạn trong I.3 | Bỏ |
| `BodySegmentMetric`, `SegmentMuscleGroup`, `Exercise.laterality` | Bỏ |
| `WEAK_SEGMENT`, `LEFT_RIGHT_IMBALANCE`, `UPPER_LOWER_IMBALANCE` | Bỏ |
| FR-BODY-01, phần dữ liệu phân đoạn | Bỏ, cột phân đoạn trong CSV bị bỏ qua |
| FR-PLAN-01, phần nhóm cơ yếu suy ra từ InBody | Thay bằng `focusMuscleGroups` do Member chọn |
| BR-30, phần ưu tiên bài một bên | Bỏ, phần còn lại áp dụng cho `focusMuscleGroups` |
| BR-31, FR-BODY-10, điều kiện "nhóm cơ yếu thay đổi" | Bỏ, chỉ xét `maxImpactLevel` |
| Ví dụ 1 ở I.8, các dòng về phân đoạn | Bỏ |
| FR-PLAN-02, FR-PLAN-04, mức tư vấn Chi tiết và thực đơn từng bữa | Bỏ (quyết định 18) |
| FR-EXE-08 mức S | Đã nâng lên M (Bảng 1.2 dòng 8) |
| FR-BODY-12, 13, 14; UC-BODY-08, 09, 10; Bảng 1.2 dòng 7; giả định 10 ở Bảng 1.4 | Bỏ (quyết định 21) |
| `ProgressPhoto`, `PhotoComparison`, permission `progress_photo:*` | Bỏ |
| Nhắc chụp ảnh sau 3 tuần (Bảng 2.5, UC-NOTI-03) và bước chụp ảnh ở checkpoint giữa kỳ (FR-PLAN-21) | Bỏ; checkpoint chỉ còn nhắc đo lại chỉ số và hiển thị tiến độ |
| Vai trò so sánh ảnh của AI Service (Bảng 2.4, mục 5) | Bỏ |

## 6. Quy tắc nghiệp vụ bổ sung

| Mã | Quy tắc [ĐX] |
|---|---|
| BR-38 | **[CHỐT] Buổi PT chưa được xác nhận.** Cuối ngày, nếu Trainer chưa xác nhận: Member có `CheckIn` trong ngày thì `WorkoutSession` chuyển `ATTENDED`; không có thì `MISSED`. `Appointment` giữ `CONFIRMED` và nhắc Trainer. Sau 24 giờ kể từ giờ kết thúc, hệ thống tự chuyển `COMPLETED` (có check-in) hoặc `NO_SHOW` (không có); cả hai đều trừ một buổi PT. Nếu Trainer xác nhận hoặc ghi vắng trong 24 giờ đó thì dùng kết quả của Trainer và sửa lại trạng thái buổi tập cho khớp. |
| BR-39 | **Gắn lịch PT với kế hoạch.** Khi `Appointment` chuyển `CONFIRMED` và ngày đó có `WorkoutSession` `PLANNED` loại `SELF`, buổi chuyển thành `WITH_TRAINER` và gắn `appointmentId`. Lịch bị hủy thì buổi trở lại `SELF`. Ngày không có buổi thì lịch hẹn là buổi thêm: không tính vào streak, BR-08, `missedStreak`. Member được tự đặt lịch PT vào ngày nghỉ cố định của mình, vì BR-25 chỉ cấm hệ thống xếp buổi. |
| BR-40 | **Chặn lùi lịch không an toàn.** Sau khi tính kết quả lùi theo Phụ lục D, kiểm tra BR-22 trên toàn bộ buổi của tuần, gồm cả buổi PT, và giữa buổi Chủ nhật với buổi thứ Hai tuần sau. Nếu vi phạm thì hủy kết quả: buổi bị lỡ chuyển `MISSED`, các buổi sau giữ nguyên ngày. |
| BR-41 | **Ước lượng thời lượng buổi.** Tổng = 5 phút khởi động + mỗi bài [1 phút chuyển bài + `sets` × (thời gian thực hiện + `restSeconds`)]. Thời gian thực hiện = 4 giây × `repMax`, nhân đôi nếu `perSide`; bài theo thời gian dùng `durationSeconds`. Thử với buổi "Thân dưới" trong Figma ra 45 phút, khớp con số hiển thị. |
| BR-42 | **Gói không còn hiệu lực.** Khi Member không còn `Membership` `ACTIVE`: các buổi tương lai còn `PLANNED` chuyển `SKIPPED` (`MEMBERSHIP_INACTIVE`), ngừng sinh lịch tuần; `WorkoutPlan` vẫn `ACTIVE`. Khi có gói trở lại, sinh lịch từ ngày kế tiếp. |
| BR-43 | **Lùi gói nối tiếp.** Khi `endDate` của gói hiện tại thay đổi, `startDate` và `endDate` của gói `UPCOMING` dịch cùng số ngày. Mỗi Member có tối đa một gói `ACTIVE`, một `UPCOMING` và một `PENDING_PAYMENT`. |
| BR-44 | **Giữ chỗ buổi PT.** Số buổi được đặt = `total − used − reserved`, trong đó `reserved` là số lịch `REQUESTED` và `CONFIRMED`. Trainer hủy hoặc từ chối không trừ buổi. Buổi PT chưa dùng hết hạn cùng gói. |
| BR-45 | **Tuần tính streak.** Tuần đạt khi `ATTENDED` ≥ max(1, số buổi được sinh trong tuần − 1). Không đếm bản tạo do lùi lịch và buổi `SKIPPED` vì `HOLIDAY`, `PLAN_REPLACED`, `MEMBERSHIP_INACTIVE`. Tuần không còn buổi nào để đếm là tuần trung tính: không tăng, không đứt. |
| BR-46 | **Dự phòng AI.** Khi Gemini lỗi, quá thời gian chờ hoặc vượt số lần sinh lại (BR-18), backend dùng bộ chọn bài theo quy tắc trên cùng tập ứng viên và ghi `generatedBy = RULE`. Chỉ báo lỗi khi bộ quy tắc cũng không đạt thời lượng; khi đó gợi ý tăng thời lượng mỗi buổi. |
| BR-47 | **Tính dinh dưỡng.** Backend tính bằng công thức; AI chỉ chọn mã trong danh mục `FoodGroup` sau khi đã loại nhóm gây dị ứng. (1) BMR: giá trị InBody còn hạn; nếu không có thì Mifflin–St Jeor: nam `10×kg + 6,25×cm − 5×tuổi + 5`, nữ `10×kg + 6,25×cm − 5×tuổi − 161`. (2) TDEE = BMR × 1,375 (1–2 buổi/tuần), × 1,55 (3–5 buổi), × 1,725 (6 buổi). (3) Calo mục tiêu = TDEE × (1 + tỉ lệ theo mục tiêu ở mục 8.4), mức giảm không quá 500 kcal/ngày. (4) Sàn = giá trị lớn hơn giữa BMR và 1.200 kcal (nữ) / 1.500 kcal (nam). (5) Đạm theo g/kg ở mục 8.4; BMI ≥ 30 thì dùng cân nặng quy về BMI 25. Chất béo = 25% calo. Tinh bột = phần còn lại. |
| BR-48 | **Điều chỉnh calo theo cân nặng** (thay FR-PLAN-05). Đầu mỗi tuần, tính tốc độ đổi cân (%/tuần) từ các lần cân trong 14 ngày gần nhất; cần ít nhất hai lần cân cách nhau từ 6 ngày. Ngoài khoảng mục tiêu ở mục 8.4 thì tăng hoặc giảm 150 kcal, trong giới hạn [sàn BR-47; TDEE × 1,2]. Trong khoảng thì giữ nguyên. Tạo `MealPlan` mới thay bản cũ. Thực hiện bằng quy tắc, không gọi AI. |
| BR-49 | **[CHỐT] Hội viên 16–17 tuổi.** Admin đăng ký tại quầy kèm thông tin và sự đồng ý của người giám hộ (`ConsentRecord` loại `GUARDIAN`). `User.status = NO_LOGIN`: không đăng nhập được. Chỉ mua gói **không kèm PT**, thanh toán tại quầy, check-in bằng khuôn mặt (Admin chụp đăng ký tại quầy) hoặc thủ công. Không dùng: kế hoạch tập, dinh dưỡng, đánh giá thể trạng, chat, lịch PT, mọi tính năng AI. Dòng CSV InBody của nhóm này bị bỏ qua kèm lý do. Trong danh sách vắng tập, họ hiển thị SĐT để gọi, không chọn được để gửi thông báo. |
| BR-50 | **Kiểm tra tuổi.** Dưới 16 tuổi: không nhận. Tự đăng ký trên ứng dụng khi chưa đủ 18: từ chối và hướng dẫn đến quầy. Khi hội viên đủ 18 tuổi, Admin bấm "Cấp tài khoản ứng dụng": nhập email, hệ thống gửi mật khẩu tạm, `status` chuyển `ACTIVE`; lịch sử gói và check-in được giữ nguyên. |
| BR-51 | **Lịch PT và ngày nghỉ khi sinh lịch.** Khi sinh lịch tuần, ngày đã có `Appointment` `CONFIRMED` thì tạo buổi `WITH_TRAINER` ngay. Khi Admin khai báo ngày nghỉ: lịch PT trong ngày bị hủy và không trừ buổi, buổi trở về `SELF` rồi lùi theo BR-15. Nhiều ngày nghỉ trong một tuần thì xử lý từ ngày muộn về ngày sớm. |
| BR-52 | **Độ khó.** Khi hệ thống tự chọn bài, Member `BEGINNER` không nhận bài `ADVANCED`. Trainer vẫn chọn được. |
| BR-53 | **Bài đúng loại buổi.** `SplitSessionTemplate` có thêm `category`. Bài tự chọn phải đúng loại buổi và mọi nhóm cơ chính của bài nằm trong nhóm cơ của buổi. Mỗi buổi 3–10 bài. |
| BR-54 | **Dời lịch PT.** Bên đề nghị dời lịch hủy lịch cũ và tạo lịch mới; bên còn lại xác nhận. Member chỉ dời được trong hạn BR-04. |
| BR-55 | **Thời lượng tối thiểu.** Hồ sơ tập luyện nhận `maxSessionMinutes` từ 30 phút. |
| BR-56 | **Kiểu lịch đủ bài.** Khi có từ hai kiểu lịch đạt `N*`, bỏ kiểu có buổi nào dưới 3 bài ứng viên, miễn là còn ít nhất một kiểu khác. |

*Nguồn của BR-47, BR-48 ở mục 13. Ngưỡng cụ thể trong khoảng khuyến nghị (VD: −15%, 25% chất béo, bước 150 kcal) và công thức BR-41 là lựa chọn thiết kế, cần người có chuyên môn xác nhận trước khi vận hành thật.*

**Yêu cầu bổ sung:** FR-ADM-13 (M), UC-ADM-12 – Admin đăng ký hội viên tại quầy (họ tên, SĐT, giới tính, ngày sinh). Từ 18 tuổi: nhập thêm email, hệ thống gửi mật khẩu tạm và bắt buộc đổi ở lần đăng nhập đầu. 16–17 tuổi: nhập thông tin người giám hộ, theo BR-49.

## 7. Mô hình miền

### 7.1. Danh sách thực thể chuẩn

Tên dùng thống nhất cho Class Diagram, ERD, API. *(S)* là phần thuộc mức Should.

| Module | Thực thể |
|---|---|
| AUTH | `User`, `Role`, `Permission`, `Member`, `Trainer`, `Admin`, `RefreshToken`, `OtpCode`, `FaceData`, `ConsentRecord`, `DeviceToken`. `Admin` là `User` có role `ADMIN`, không có bảng riêng vì không có thuộc tính riêng |
| PKG, PAY | `MembershipPackage`, `Membership`, `PTSessionBalance`, `Payment`, `Promotion` *(S)*, `PromotionRedemption` *(S)* |
| CHK | `CheckIn`, `CheckInRejection` (lượt bị từ chối, hiển thị ở nhật ký check-in), `KioskDevice` |
| BODY | `BodyMetric`, `WeightLog`, `BodyAssessment`, `BodyAssessmentFinding`, `InBodyImportBatch`, `BodyFatReference` *(S)* |
| PLAN – danh mục | `TrainingGoal`, `WorkoutSplit`, `GoalSplit`, `SplitSessionTemplate`, `SplitTemplateMuscleGroup`, `FoodGroup` |
| PLAN – dữ liệu | `TrainingProfile`, `NutritionProfile`, `WorkoutPlan`, `WorkoutPlanSession`, `WorkoutPlanExercise`, `WorkoutSession`, `WorkoutSessionExercise`, `WorkoutLog`, `MealPlan`, `PlanGeneration` (yêu cầu sinh kế hoạch chạy nền, nhật ký gọi AI), `PlanProposal`, `PlanCheckpoint` *(S)*, `WeeklyStreak` *(S)* |
| EXE | `Exercise`, `MuscleGroup`, `ExerciseMuscleGroup`, `ExerciseContraindication`, `Equipment`, `ExerciseEquipment`, `FavoriteExercise` *(S)* |
| APPT | `TrainerAssignment`, `TrainerSchedule`, `Appointment` |
| CHAT, NOTI | `Conversation`, `Message`, `Notification`, `NotificationTemplate` *(S)* |
| ADM | `SystemSetting`, `GymClosure`, `AuditLog`, `JobRun` (nhật ký tác vụ định kỳ), `ConsultationRequest` *(S)*, `LandingContent` *(S)* |
| Mức Could, chưa hiện thực | `MembershipFreezeRequest`, `MessageReport` |

`GymClosure` (ngày nghỉ lễ) tách khỏi `SystemSetting`, vì BR-12, BR-15, BR-36 đều truy vấn theo ngày.

### 7.2. Quan hệ quan trọng

- `Membership` 1–0..1 `PTSessionBalance`; `Membership` 1–0..n `TrainerAssignment` (cho phép đổi PT; mỗi thời điểm tối đa một phân công hiệu lực, kết thúc cùng ngày với gói, quyết định 19).
- "Member có PT" nghĩa là có `TrainerAssignment` đang hiệu lực. Gói đã trả tiền nhưng Admin chưa phân công thì xử lý như Member chưa có PT.
- `WorkoutPlan` 1–n `WorkoutPlanSession` 1–n `WorkoutPlanExercise`: mẫu một tuần, lặp lại suốt chu kỳ.
- `WorkoutPlanSession` 1–n `WorkoutSession` 1–n `WorkoutSessionExercise` 1–n `WorkoutLog`: buổi thực tế.
- `WorkoutSession` 0..1–0..1 `Appointment`.

### 7.3. Thuộc tính thêm so với đặc tả

| Thực thể | Thuộc tính |
|---|---|
| `Exercise` | `measurementType` (`REPS` / `DURATION`), `perSide` (boolean, chỉ dùng tính thời lượng), `nameVi`, `createdById`, `submittedAt`, `reviewedById`, `reviewedAt`, `reviewNote` |
| `WorkoutPlanExercise` | `durationSeconds` (bài `DURATION`; khi đó `repMin`, `repMax` rỗng) |
| `WorkoutLog` | `durationSeconds`; `weightKg` cho phép rỗng với bài bodyweight |
| `WorkoutPlan` | `generatedBy` (`AI` / `RULE` / `TRAINER`), `reviewedById`, `reviewedAt`, `rejectReason`, `startDate`, `endDate` |
| `WorkoutSession` | `sessionType` (`SELF` / `WITH_TRAINER`), `appointmentId`, `statusReason` (`MISSED_SHIFT` / `HOLIDAY` / `PLAN_REPLACED` / `MEMBERSHIP_INACTIVE`), `startedAt`, `finishedAt`, `perceivedEffort` (`EASY` / `MODERATE` / `HARD`) |
| `BodyMetric` | `skeletalMusclePercentOfStandard`, `importBatchId` |
| `TrainingProfile` | `focusMuscleGroups`, `maxSessionMinutes` |
| `SplitSessionTemplate` | `category` (loại bài của buổi, BR-53) |
| `FoodGroup` | `costLevel` (`LOW` / `MEDIUM` / `HIGH`, so với `NutritionProfile.budgetLevel`) |
| `NutritionProfile` | `budgetLevel`, `favoriteFoods`, `allergies`; **không** có mức tư vấn |
| `MealPlan` | `bmrKcal`, `bmrSource`, `tdeeKcal`, `targetKcal`, `proteinG`, `carbG`, `fatG`, `effectiveFrom`; nhóm thực phẩm nên ăn / hạn chế lưu ở bảng liên kết với `FoodGroup` |
| `Payment` | `transactionRef` (duy nhất), `method` (`VNPAY` / `CASH` / `BANK_TRANSFER`), `refundRequired`, `gatewayPayload` |
| `PlanProposal` | `type` (`REDUCE_SCHEDULE` / `INACTIVE_RESTART` / `IMPACT_CHANGED` / `CYCLE_END`), `payload`, `status` (`PENDING` / `ACCEPTED` / `DECLINED` / `EXPIRED`), `expiresAt` |

### 7.4. Máy trạng thái bổ sung

**`WorkoutPlan`** – Member xem trước rồi mới áp dụng (nhận từ Figma, màn MB-09).

```mermaid
stateDiagram-v2
    [*] --> DRAFT : AI/quy tắc sinh xong, hoặc Trainer soạn
    DRAFT --> ACTIVE : Member không có PT bấm Áp dụng, hoặc Trainer áp dụng
    DRAFT --> PENDING_REVIEW : Member có PT bấm Áp dụng
    DRAFT --> ARCHIVED : Tạo lại, hoặc quá 24 giờ không áp dụng
    PENDING_REVIEW --> ACTIVE : Trainer duyệt
    PENDING_REVIEW --> ARCHIVED : Trainer từ chối, kèm lý do
    PENDING_REVIEW --> DRAFT : PT hết phân công, Member tự quyết định
    ACTIVE --> ARCHIVED : Kế hoạch mới được áp dụng
    ARCHIVED --> [*]
```

**`Appointment`**

```mermaid
stateDiagram-v2
    [*] --> REQUESTED : Member đặt lịch (giữ 1 buổi, BR-44)
    REQUESTED --> CONFIRMED : Trainer xác nhận (gắn buổi tập, BR-39)
    REQUESTED --> REJECTED : Trainer từ chối
    REQUESTED --> EXPIRED : Quá giờ hẹn chưa xác nhận
    REQUESTED --> CANCELLED : Member hủy
    CONFIRMED --> CANCELLED : Hủy đúng hạn, hoặc Trainer hủy (không trừ buổi)
    CONFIRMED --> LATE_CANCELLED : Member hủy muộn (trừ buổi, BR-04)
    CONFIRMED --> COMPLETED : Trainer xác nhận, hoặc tự động sau 24 giờ (BR-38)
    CONFIRMED --> NO_SHOW : Trainer ghi vắng, hoặc tự động sau 24 giờ (BR-38)
```

Dời lịch = hủy lịch cũ + tạo lịch mới có `rescheduledFromId`; bên còn lại xác nhận.

**`Payment`**

```mermaid
stateDiagram-v2
    [*] --> PENDING : Tạo giao dịch online
    [*] --> SUCCESS : Admin ghi nhận thu tại quầy
    PENDING --> SUCCESS : IPN hợp lệ hoặc đối soát thành công
    PENDING --> FAILED : IPN thất bại, Member hủy, hoặc quá hạn
    FAILED --> SUCCESS : IPN thành công đến muộn (đặt refundRequired nếu gói đã hủy)
    SUCCESS --> REFUNDED : Admin hoàn tiền (mức Could)
```

`WorkoutSession` giữ Phụ lục E. Buổi vẫn là `PLANNED` cho đến tác vụ cuối ngày, vì UC-PLAN-10 chỉ cho đổi bài khi buổi `PLANNED` mà Member thường đã check-in trước đó. Ứng dụng hiển thị "Hoàn thành" dựa vào `finishedAt`.

## 8. Danh mục và tham số khởi tạo [ĐX]

### 8.1. Nhóm cơ, vùng cơ thể

- `MuscleGroup`: `CHEST`, `BACK`, `SHOULDERS`, `BICEPS`, `TRICEPS`, `QUADS`, `HAMSTRINGS`, `GLUTES`, `CALVES`, `CORE`, `CARDIO`
- `BodyRegion`: `NECK`, `SHOULDER`, `ELBOW`, `WRIST`, `LOWER_BACK`, `HIP`, `KNEE`, `ANKLE`

| Buổi mẫu | Nhóm cơ chính |
|---|---|
| FB-A/B/C, Strength, Mobility-A/B/C | Tất cả trừ `CARDIO` |
| Upper | `CHEST`, `BACK`, `SHOULDERS`, `BICEPS`, `TRICEPS` |
| Lower, Legs, "Chân" (Bro Split) | `QUADS`, `HAMSTRINGS`, `GLUTES`, `CALVES`, `CORE` |
| Push / Pull | `CHEST`, `SHOULDERS`, `TRICEPS` / `BACK`, `BICEPS` |
| Conditioning | `CARDIO` |
| Các buổi còn lại của Bro Split | `CHEST` / `BACK` / `SHOULDERS` / `BICEPS` + `TRICEPS` |

### 8.2. Thư viện bài tập

Đã soạn 92 bài trong `V3__seed_catalog.sql`, gắn đủ nhóm cơ, thiết bị, chống chỉ định, mức va đập, hướng dẫn tiếng Việt; chưa có ảnh và video. Cần bạn hoặc huấn luyện viên rà lại trước khi demo. Muốn mở rộng thư viện, có thể dùng https://github.com/yuhonas/free-exercise-db (hơn 800 bài, giấy phép Unlicense). Bộ này không có vùng chống chỉ định, mức va đập và tên tiếng Việt, nên ba trường đó phải bổ sung tay. Nên tự kiểm quyền dùng ảnh: kho mã có một issue đang hỏi về giấy phép của ảnh.

### 8.3. `SystemSetting`

| Khóa | Mặc định | Nguồn |
|---|---|---|
| `payment.pending_timeout_minutes` | 15 | Figma |
| `membership.expiry_reminder_days` | 7 | Figma |
| `checkin.dedup_minutes` | 120 | Figma |
| `face.max_attempts` | 3 | Figma |
| `face.similarity_threshold` | Đo trên dữ liệu thử rồi chốt | — |
| `appointment.cancel_before_hours` | 12 | Figma |
| `appointment.slot_minutes` | 60 | Figma |
| `appointment.auto_complete_hours` | 24 | BR-38 |
| `appointment.reminder_hours` | 2 | ĐX |
| `attendance.low_ratio` (BR-08) | 0,6 | ĐX |
| `attendance.absent_days_tier1` / `tier2` | 7 / 14 | BR-36 |
| `motivation.min_interval_days` | 7 | BR-37 |
| `plan.max_sessions.beginner` / `intermediate` / `advanced` | 4 / 5 / 6 | H.4 |
| `plan.ai_max_retries` | 3 | H.4 |
| `plan.cycle_weeks` | 8 | Giả định 2 |
| `body.metric_valid_days` | 90 | I.3 |
| `body.bmi_moderate` / `bmi_high` | 25 / 30 | I.2 |
| `body.fat_high_male` / `fat_high_female` | 25 / 32 | I.2 |
| `body.visceral_high` | 10 | I.2 |
| `body.smm_low_percent` | 90 | I.2 |
| `gym.name`, `gym.open_time`, `gym.close_time` | SBL Fitness, 05:30, 22:00 | Figma |
| `face.spoof_threshold` | Đo trên dữ liệu thử rồi chốt | — |
| `plan.draft_ttl_hours` | 24 | Mục 7.4 |
| `plan.proposal_ttl_days` | 7 | ĐX |
| `plan.generations_per_day` | 5 | ĐX |

### 8.4. Hệ số dinh dưỡng theo mục tiêu (cột của `TrainingGoal`)

| Mục tiêu | Điều chỉnh calo | Đạm (g/kg) | Khoảng đổi cân mục tiêu (%/tuần) |
|---|---|---|---|
| Giảm mỡ | −15%, tối đa −500 kcal | 1,8 | −0,75 → −0,25 |
| Tái cấu trúc | −10% | 1,8 | −0,50 → 0 |
| Tăng cơ | +10% | 1,8 | +0,25 → +0,50 |
| Tăng sức mạnh | 0% | 1,8 | −0,25 → +0,25 |
| Sức bền | 0% | 1,6 | −0,25 → +0,25 |
| Dẻo dai | 0% | 1,4 | −0,25 → +0,25 |
| Duy trì | 0% | 1,6 | −0,25 → +0,25 |
| Thi đấu | 0%, Trainer chỉnh | 1,8 | Trainer theo dõi |

Ca kiểm thử: nam, 28 tuổi, 80 kg, 172 cm, 3 buổi/tuần, Giảm mỡ → BMR 1.740; TDEE 2.697; mục tiêu 2.292 kcal; đạm 144 g; béo 64 g; tinh bột 286 g.

## 9. Đối chiếu Figma với phân tích

**Không theo Figma** (phân tích là chuẩn):

| Màn | Figma | Hiện thực |
|---|---|---|
| MB-02 | Đăng ký thiếu giới tính, ngày sinh, email | Thêm cả ba (FR-AUTH-01, OTP qua email); chặn khi chưa đủ 18 tuổi (BR-50) |
| MB-06 | Hỏi "mỗi tuần mấy buổi", 4 mục tiêu | Hỏi **ngày rảnh**; 7 mục tiêu, Thi đấu chỉ hiện khi có PT |
| MB-07 | Trên – Dưới 3 buổi/tuần | Không tồn tại: Upper/Lower chỉ có 2 hoặc 4 buổi. Với Giảm mỡ, T2·T4·T6, hệ thống tự chọn Full Body và bỏ qua màn này |
| MB-09 | Chu kỳ 4 tuần, bắt đầu thứ Hai tuần sau | 8 tuần, hiệu lực từ ngày kế tiếp (giả định 2, 8) |
| MB-09p | Tập buổi 1 trong lúc chờ PT duyệt | Không: kế hoạch chỉ áp dụng sau khi duyệt (FR-PLAN-07) |
| MB-10 | Buổi T5 dời sang T7 là ngày nghỉ | Chỉ dời sang ngày tập có sẵn (BR-12) |
| MB-17 | Mục tiêu cố định ≥ 2 buổi/tuần | Theo BR-45 |
| MB-19 | Gói thường có PT duyệt kế hoạch | Chỉ gói kèm PT (quyết định 19) |
| MB-27, TR-07; các mục ảnh ở MB-15, MB-26s, MB-28, TR-03; lời giới thiệu ở L-01 | Ảnh tiến trình, so sánh AI, chia sẻ với PT | Bỏ màn và mọi lối vào (quyết định 21) |
| MB-31, MB-36 | Thực đơn từng bữa, chọn mức tư vấn | Chỉ calo, macro, nhóm thực phẩm (quyết định 18) |
| MB-37 | Đề xuất T3, T7 cho người rảnh T2, T4, T6 | Chỉ đề xuất trong ngày rảnh (BR-25) |
| AD-01, AD-04 | "Đang trong phòng: 38" | Không có check-out nên không tính được; thay bằng "Check-in trong 2 giờ qua" |
| AD-03 | Admin xem tab Kế hoạch | Bỏ tab (Bảng 2.3) |
| AD-07 | Trạng thái hỏng / cần bảo trì | Bỏ, chỉ là danh mục (quyết định 7) |
| AD-02m, AD-25 | Danh sách vắng gồm gói hết hạn, bảo lưu; tự động gửi tin | Chỉ gói `ACTIVE` (BR-36); Admin gửi tay |
| AD-25r, MB-40 | Thống kê phản hồi, hẹn "buổi quay lại 30 phút" | Để hướng phát triển |

**Nhận từ Figma** (không trái quy tắc): xem trước kế hoạch rồi bấm Áp dụng; hộp lưu ý an toàn, ô xác nhận **không** đánh dấu sẵn; đồng hồ nghỉ giữa hiệp; cảm nhận sau buổi (`perceivedEffort`); hoàn tác đổi bài; tên bài tiếng Việt; dải "đang xác nhận thanh toán" ở Trang chủ; hộp xác nhận trước khi thu tiền tại quầy; câu chữ trung tính cho nhắc nhở; mã QR đổi theo thời gian, dùng được khi mất mạng.

## 10. Phạm vi và thứ tự hiện thực

**Cảnh báo phạm vi:** 66 Use Case Must gồm app Flutter, bốn khu vực web, backend và Face Service. Với thời hạn dưới 2 tuần, rủi ro không xong là cao, kể cả khi dùng Claude Code, vì phần kiểm thử, tích hợp VNPay, webcam và dữ liệu bài tập vẫn cần bạn làm tay. Vì vậy phạm vi được chia để **dừng ở cuối đợt nào cũng có sản phẩm demo được**.

| Đợt | Nội dung | Use Case |
|---|---|---|
| 0 | Khung dự án, CSDL, phân quyền, dữ liệu mẫu, đồng hồ giả lập | — |
| 1 – Trục demo (30 UC) | Đăng ký → mua gói → check-in khuôn mặt → tạo kế hoạch → PT duyệt → tập, đổi bài → tác vụ cuối ngày lùi lịch | AUTH-01, 02, 03, 07, 09; ADM-02, 03; PKG-01, 02, 07, 08; PAY-01, 04; CHK-01, 03, 05; BODY-02, 06, 07; PLAN-01, 03, 07, 08, 09, 10, 12, 13; EXE-01, 03, 04 |
| 2 – Must còn lại (36 UC) | Lịch PT, chat, dinh dưỡng, InBody CSV, landing, báo cáo | APPT-01 → 06; PLAN-02, 04, 05, 06, 11, 14, 18; CHAT-01; BODY-01, 05; AUTH-04, 05, 08; LAND-01 → 03; PKG-03, 04; PAY-03, 05; CHK-04; EXE-05; NOTI-01, 03; ADM-01, 07, 10, 12; RPT-01, 02 |
| 3 – Should chọn lọc | Ưu tiên điểm khác biệt, dễ làm | CHK-07 + NOTI-04, PLAN-17 (streak), CHK-02 (QR), rồi các UC Should khác |

**Quy tắc cắt:** chưa xong đợt 1 thì không mở đợt 2. Hết nửa thời hạn mà đợt 1 chưa chạy trọn vẹn thì bỏ đợt 3 và rút đợt 2 còn APPT, PLAN-11, CHAT, BODY-01, NOTI-01.

**Bắt buộc có từ đợt 0:** mọi tác vụ định kỳ đọc giờ qua một lớp `Clock` dùng chung, và có lệnh chạy tác vụ cho ngày bất kỳ (chỉ bật ở môi trường demo). Không có phần này thì không thể trình diễn lùi lịch, streak hay hết hạn gói trước hội đồng.

**Rút gọn kỹ thuật [ĐX]:** chỉ tích hợp VNPay sandbox, MoMo để sau; OTP gửi qua email, SMS chỉ để sẵn giao diện; kiểm tra giả mạo khuôn mặt ở mức cơ bản, làm sau khi nhận diện đã chạy ổn; video bài tập ưu tiên liên kết YouTube.

## 11. Bộ tài liệu thiết kế

Đã đủ (26/12/2026).

| File | Nội dung |
|---|---|
| `CLAUDE.md` | Quy ước dự án, lệnh chạy, thứ tự ưu tiên tài liệu, những điều không được làm |
| `01-kien-truc.md` | Sơ đồ ngữ cảnh, container, module backend và quan hệ phụ thuộc, luồng tích hợp, bảo mật |
| `02-mo-hinh-lop.md` | Sơ đồ lớp theo module (PlantUML), phân tầng, máy trạng thái |
| `03-co-so-du-lieu.dbml` | Lược đồ đầy đủ, chỉ mục, ràng buộc |
| `V1__schema_must.sql`, `V2__schema_should.sql` | Lược đồ chạy được trên PostgreSQL (Flyway). **Bản chuẩn của CSDL**; file DBML sinh ra từ đây để vẽ ERD |
| `V3__seed_catalog.sql` | Vai trò, quyền, tham số, gói tập, mục tiêu, kiểu lịch, bài tập, nhóm thực phẩm |
| `04-api.yaml` | OpenAPI, mã lỗi, quyền của từng endpoint |
| `05-thuat-toan.md` | Xếp lịch, lùi lịch, đánh giá thể trạng, kiểm tra đầu ra AI, dinh dưỡng |
| `ca-kiem-thu/`, `tham-chieu/thuat_toan.py` | 127 ca kiểm thử có đáp án và bản tham chiếu đã sinh ra chúng |
| `06-anh-xa-giao-dien.md` | Màn hình Figma ↔ route ↔ API, kèm điểm sửa ở mục 9 |
| `07-ke-hoach-hien-thuc.md` | Danh sách việc theo đợt, tiêu chí nghiệm thu từng Use Case |

## 12. Việc bạn cần chuẩn bị

| # | Việc | Cần cho |
|---|---|---|
| 1 | Một file CSV thật xuất từ máy InBody (đã xóa tên, SĐT). Chưa có thì dùng mẫu tự định nghĩa và cấu hình ánh xạ cột | UC-BODY-01 |
| 2 | Tài khoản VNPay sandbox | UC-PAY-01 |
| 3 | Khóa Gemini API | UC-PLAN-03, UC-PLAN-04 |
| 4 | Dự án Firebase cho thông báo đẩy, tài khoản SMTP gửi email | NOTI, OTP |
| 5 | Webcam và máy để thử Kiosk | UC-CHK-01 |
| 6 | Rà lại 92 bài tập trong `V3__seed_catalog.sql`: tên tiếng Việt, chống chỉ định, mức va đập; thêm liên kết video | UC-PLAN-03, UC-EXE-01 |

Các khóa bí mật đặt trong file `.env` trên máy bạn, không dán vào chat và không đưa lên Git.

## 13. Nguồn của hệ số dinh dưỡng

| Nội dung | Nguồn |
|---|---|
| Công thức BMR, xây dựng trên 498 người khỏe mạnh 19–78 tuổi | Mifflin và cộng sự, 1990, Am J Clin Nutr. https://pubmed.ncbi.nlm.nih.gov/2305711/ |
| Hệ số vận động 1,375 / 1,55 / 1,725 | De Anza College, LibreTexts. https://med.libretexts.org/Courses/De_Anza_College/Fit_Happens%3A_Essential_Principles_of_Fitness_Wellness_and_Health_-_Lab_Compendium/08%3A_Nutrition/8.01%3A_Calculating_TDEE_and_Macronutrient_Intake_Goals |
| Mức giảm 500 hoặc 750 kcal/ngày; 1.200–1.500 kcal cho nữ, 1.500–1.800 kcal cho nam (người thừa cân, béo phì) | Hướng dẫn AHA/ACC/TOS 2013. https://pmc.ncbi.nlm.nih.gov/articles/PMC5819889 |
| Đạm 1,4–2,0 g/kg/ngày cho người tập luyện | ISSN, 2017. https://pubmed.ncbi.nlm.nih.gov/28642676/ |
| Tăng cơ: dư 10–20% năng lượng, tăng 0,25–0,5% cân nặng/tuần, béo 0,5–1,5 g/kg | Iraki và cộng sự, 2019, Sports. https://pubmed.ncbi.nlm.nih.gov/31247944/ |

Ba lưu ý khi viết báo cáo: hệ số vận động là quy ước phổ biến, sai số từng người lớn, nên BR-48 mới hiệu chỉnh theo cân nặng thật; công thức BMR không được kiểm chứng cho người dưới 19 tuổi; khuyến nghị của Iraki dành cho người tập thể hình nên hệ thống lấy mức thấp nhất của khoảng.
