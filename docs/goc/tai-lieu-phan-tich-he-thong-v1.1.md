\cover org ĐẠI HỌC BÁCH KHOA HÀ NỘI
\cover sub TRƯỜNG CÔNG NGHỆ THÔNG TIN VÀ TRUYỀN THÔNG
\cover kind ĐỒ ÁN TỐT NGHIỆP
\cover title XÂY DỰNG HỆ THỐNG QUẢN LÝ PHÒNG GYM
\cover doc TÀI LIỆU PHÂN TÍCH HỆ THỐNG (SYSTEM ANALYSIS)
\cover info Sinh viên thực hiện: Nguyễn Ngọc Tùng – MSSV: 20204703
\cover info Giảng viên hướng dẫn: ThS. Nguyễn Duy Hiệp
\cover info Tài liệu căn cứ: Đặc tả yêu cầu chức năng v1.4 và các quyết định v1.5
\cover info Phiên bản tài liệu: 1.1 (cập nhật ngày 26/12/2026)
\cover date Hà Nội, tháng 10 năm 2026

\pagebreak

\toc

# Chương 1. Giới thiệu và phạm vi phân tích

## 1.1. Mục đích tài liệu

Tài liệu trình bày kết quả **giai đoạn phân tích hệ thống** (System Analysis) của đề tài "Xây dựng hệ thống quản lý phòng gym". Nội dung gồm phân tích tác nhân, phân tích Use Case và các sơ đồ phân tích (Use Case, Sequence, Activity). Đây là đầu vào trực tiếp cho giai đoạn thiết kế: kiến trúc hệ thống, sơ đồ lớp chi tiết và mô hình cơ sở dữ liệu.

Tài liệu tuân thủ ba nguyên tắc xuyên suốt:

- Đi từ tổng quan đến chi tiết: tác nhân → danh sách Use Case → đặc tả Use Case lõi → sơ đồ.
- Mỗi tính năng được xem xét ở cả phía người dùng (Member, Trainer, Admin tại quầy) và phía quản trị/backend.
- Tên thực thể (`PascalCase`) thống nhất giữa đặc tả yêu cầu, Use Case, Class Diagram và ERD.

## 1.2. Tài liệu căn cứ và quy ước

::tcap Bảng 1.1. Quy ước sử dụng trong tài liệu
::widths 22,78
| Ký hiệu | Ý nghĩa |
|---------|---------|
| `FR-<Module>-<STT>` | Mã yêu cầu chức năng, theo đặc tả yêu cầu v1.4 (bổ sung các mã v1.5 tại Bảng 1.2) |
| `BR-<STT>`, `NFR-<STT>`, `C-<STT>` | Quy tắc nghiệp vụ, yêu cầu phi chức năng, ràng buộc |
| `UC-<Module>-<STT>` | Mã Use Case, đánh số liên tục trong từng module |
| `A0` → `A7` | Mã tác nhân |
| M / S / C | Mức ưu tiên MoSCoW: Must / Should / Could |
| [GĐ] | Giả định do nhóm phân tích đề xuất, đã được xác nhận (tổng hợp tại Bảng 1.4) |
| ★ | Use Case lõi, có đặc tả chi tiết tại mục 3.4 |

## 1.3. Phạm vi phân tích (baseline v1.5)

Phạm vi phân tích lấy **Đặc tả yêu cầu chức năng v1.4** làm nền và áp dụng các điều chỉnh đã chốt dưới đây. Mọi sơ đồ và mô hình trong tài liệu này và các tài liệu thiết kế tiếp theo đều bám theo baseline này.

::tcap Bảng 1.2. Các điều chỉnh so với đặc tả v1.4
::widths 4,15,50,31
| # | Loại | Nội dung | Ảnh hưởng tới mô hình |
|---|------|----------|----------------------|
| 1 | Loại bỏ | Suy ra nhóm cơ yếu và độ lệch trái – phải, trên – dưới từ dữ liệu phân đoạn InBody (BR-29). Bỏ các loại phát hiện `WEAK_SEGMENT`, `LEFT_RIGHT_IMBALANCE`, `UPPER_LOWER_IMBALANCE`. | Bỏ `BodySegmentMetric`, `SegmentMuscleGroup`, `Exercise.laterality`, Phụ lục I.3 – I.4 của đặc tả. Cột phân đoạn trong file CSV bị bỏ qua khi nhập. |
| 2 | Sửa đổi | Nhóm cơ cần cải thiện chỉ do Member tự chọn (`TrainingProfile.focusMuscleGroups`). BR-30 giữ cơ chế ưu tiên và kiểm tra độ phủ, áp dụng cho danh sách này. | `BodyAssessment` chỉ còn quyết định `maxImpactLevel` và gợi ý mục tiêu. |
| 3 | Sửa đổi | BR-31 và FR-BODY-10 chỉ đề xuất kế hoạch mới khi `maxImpactLevel` thay đổi. | — |
| 4 | Bổ sung (FR-PLAN-20) | Member khai báo **thời lượng tối đa mỗi buổi** (`maxSessionMinutes`). Backend ước lượng thời lượng buổi từ số set × (thời gian thực hiện + thời gian nghỉ); buổi vượt giới hạn thì yêu cầu AI sinh lại (mở rộng BR-18). | `TrainingProfile`, BR-18. |
| 5 | Bổ sung (FR-PLAN-21) | **Chu kỳ kế hoạch** mặc định 8 tuần, gồm 2 checkpoint: giữa kỳ (nhắc đo lại chỉ số, chụp ảnh, hiển thị tiến độ) và cuối kỳ (tổng kết, đề xuất kế hoạch mới theo FR-PLAN-14). | Thực thể mới `PlanCheckpoint`. |
| 6 | Bổ sung (FR-PLAN-22) | **Streak theo tuần**: tuần "đạt" khi số buổi `ATTENDED` ≥ số buổi của lịch cố định − 1 (tối thiểu 1). Buổi `SKIPPED` do nghỉ lễ không tính là thiếu. Streak gắn với Member, không reset khi đổi kế hoạch. | Thực thể mới `WeeklyStreak`. |
| 7 | Bổ sung (FR-BODY-12 → 14) | **Ảnh tiến trình**: FR-BODY-12 lưu và quản lý ảnh (mặc định riêng tư); FR-BODY-13 chia sẻ ảnh với PT đang phụ trách; FR-BODY-14 nhắc chụp ảnh sau 3 tuần và so sánh hai ảnh bằng AI với nhận xét mang tính động viên, ngôn từ trung tính. Admin không bao giờ được xem ảnh. | Thực thể mới `ProgressPhoto`, `PhotoComparison`; bổ sung yêu cầu quyền riêng tư cho ảnh. |
| 8 | Sửa đổi (FR-EXE-03, FR-EXE-08) | **Quy trình đăng và duyệt bài tập**: Trainer là người đăng bài tập chính; bài do Trainer đăng chỉ được công khai sau khi Admin (chủ phòng gym) duyệt; Admin cũng được đăng bài và bài của Admin công khai ngay. Từ chối bắt buộc kèm lý do; Trainer sửa và gửi duyệt lại. FR-EXE-08 nâng từ S lên M. Bổ sung BR-35. | `Exercise` bổ sung `createdById`, `submittedAt`, `reviewedById`, `reviewedAt`, `reviewNote`. UC-EXE-03 "Quản lý bài tập" được tách thành UC-EXE-03, 04, 05. |
| 9 | Bổ sung (FR-CHK-07, FR-NOTI-08) | **Hội viên vắng tập**: Admin xem danh sách hội viên vắng tập từ 7 hoặc từ 14 ngày, rồi gửi thông báo động viên đến tập (chọn mẫu theo mức vắng, chỉnh nội dung, tùy chọn báo cho PT phụ trách). Bổ sung BR-36 (cách tính số ngày vắng), BR-37 (giới hạn tần suất động viên). | `Notification` bổ sung `type = MOTIVATION`, `senderId`; thực thể mới `NotificationTemplate`. UC mới: UC-CHK-07, UC-NOTI-04. |

Các điều chỉnh 8 và 9 phát sinh ba quy tắc nghiệp vụ mới, đánh số tiếp theo đặc tả v1.4:

::tcap Bảng 1.3. Quy tắc nghiệp vụ bổ sung
::widths 9,71,20
| Mã | Quy tắc | Liên quan |
|----|---------|-----------|
| BR-35 | **Đăng và duyệt bài tập.** (1) Bài do Trainer đăng có `status = DRAFT` khi lưu nháp và `PENDING_REVIEW` khi gửi duyệt; chỉ người có permission `exercise:approve` (Admin) được chuyển bài sang `PUBLISHED`. (2) Bài do Admin đăng được `PUBLISHED` ngay, `reviewedById` là chính người đăng. (3) Từ chối bắt buộc nhập lý do (`reviewNote`), bài trở về `DRAFT`. (4) Trainer chỉ sửa, thu hồi (`PENDING_REVIEW` → `DRAFT`) hoặc xóa bài do mình đăng khi bài chưa `PUBLISHED`; bài `PUBLISHED` chỉ Admin được sửa, ẩn hoặc khôi phục (BR-19). (5) Chỉ bài `PUBLISHED` hiển thị trong thư viện và được đưa vào tập bài ứng viên (BR-11). | FR-EXE-03, FR-EXE-08, BR-11, BR-19 |
| BR-36 | **Số ngày vắng tập.** Chỉ xét Member có `Membership` ở trạng thái `ACTIVE` (không xét `PAUSED`, `UPCOMING`, `EXPIRED`). Mốc tính là ngày muộn hơn giữa ngày có `CheckIn` gần nhất và `startDate` của `Membership` `ACTIVE` hiện tại, để khoảng thời gian gói đã hết hạn không bị tính là vắng. `daysAbsent` là số ngày phòng gym mở cửa (trừ ngày nghỉ lễ, BR-15) từ sau mốc đến hết hôm qua. Member có `daysAbsent` ≥ 7 thuộc nhóm "vắng 7–13 ngày", ≥ 14 thuộc nhóm "vắng từ 14 ngày"; hai ngưỡng cấu hình trong `SystemSetting`. | FR-CHK-07, BR-09, BR-15 |
| BR-37 | **Thông báo động viên.** Mỗi Member nhận tối đa 1 thông báo động viên do Admin gửi trong 7 ngày (cấu hình); khi gửi hàng loạt, Member vi phạm bị bỏ qua và được nêu lý do trong kết quả. Nội dung dùng ngôn từ tích cực, trung tính, không trách móc và không nêu chỉ số cơ thể (NFR-04). Thông báo động viên không thay đổi `missedStreak` và không thay thế nhắc nhở tự động mức 3 (BR-09). | FR-NOTI-08, BR-09, NFR-04 |

## 1.4. Tổng hợp giả định đã xác nhận

::tcap Bảng 1.4. Tổng hợp giả định
::widths 5,60,35
| # | Giả định | Phạm vi áp dụng |
|---|----------|-----------------|
| 1 | Nhà cung cấp hạ tầng (FCM/APNs, SMTP, SMS OTP) không được mô hình hóa là tác nhân trong sơ đồ Use Case; được thể hiện ở thiết kế kiến trúc. | Chương 2 |
| 2 | Chu kỳ kế hoạch mặc định 8 tuần (cấu hình trong `SystemSetting`). | FR-PLAN-21 |
| 3 | Tuần đạt streak khi số buổi `ATTENDED` ≥ (số buổi lịch cố định − 1), tối thiểu 1; streak không reset khi đổi kế hoạch. | FR-PLAN-22 |
| 4 | Admin chỉ đọc được tin nhắn nằm trong `MessageReport`, không đọc tự do mọi hội thoại. | CHAT, Chương 2 |
| 5 | Kiểm tra liveness cơ bản khi check-in bằng khuôn mặt. | UC-CHK-01 |
| 6 | IPN thành công đến sau khi gói đã bị hủy được ghi nhận kèm cờ cần hoàn tiền; khi không nhận được IPN, backend đối soát bằng API truy vấn giao dịch của cổng. | UC-PAY-01 |
| 7 | Admin được ánh xạ Member thủ công cho dòng CSV không khớp. | UC-BODY-01 |
| 8 | Phải có `Membership` `ACTIVE` mới tạo được kế hoạch; kế hoạch có hiệu lực từ ngày kế tiếp. | UC-PLAN-03 |
| 9 | Kế hoạch bị Trainer từ chối chuyển `ARCHIVED` kèm lý do; khi PT hết phân công trong lúc kế hoạch chờ duyệt, Member tự xác nhận áp dụng kèm tuyên bố miễn trừ. | UC-PLAN-07 |
| 10 | So sánh ảnh theo cùng góc chụp (`FRONT` / `SIDE` / `BACK`); PT chỉ xem kết quả so sánh khi cả hai ảnh đều được chia sẻ; nhắc lại một lần sau 3 ngày nếu Member bỏ qua; AI Service không lưu ảnh sau khi xử lý. | UC-BODY-09 |
| 11 | Trainer chỉ sửa, thu hồi hoặc xóa bài do mình đăng khi bài chưa công khai (`DRAFT`, `PENDING_REVIEW`); bài đã `PUBLISHED` chỉ Admin sửa. Cơ chế "bản sửa đổi chờ duyệt" cho bài đã công khai để ở hướng phát triển. | UC-EXE-05, BR-35 |
| 12 | Admin được chỉnh sửa nhỏ (chính tả, mô tả) trước khi duyệt; thay đổi về chuyên môn thì từ chối kèm lý do để Trainer tự sửa. | UC-EXE-04 |
| 13 | Tên bài trùng với bài đã có chỉ bị cảnh báo, không bị chặn (có thể là biến thể hợp lệ). | UC-EXE-03 |
| 14 | "Vắng trên 7 / 14 ngày" được hiểu là vắng **từ** 7 / 14 ngày trở lên, thống nhất với nhắc mức 3 (BR-09). Số ngày vắng tính theo số ngày phòng gym mở cửa kể từ lần check-in gần nhất, hoặc kể từ ngày gói có hiệu lực nếu chưa từng check-in; chỉ xét Member có `Membership` `ACTIVE`. | UC-CHK-07, BR-36 |
| 15 | Mỗi Member nhận tối đa 1 thông báo động viên do Admin gửi trong 7 ngày; danh sách hiển thị thêm trạng thái nhắc tự động mức 3 để Admin tránh gửi trùng ý. | UC-NOTI-04, BR-37 |
| 16 | Admin có thể chọn báo kèm cho PT phụ trách để PT nhắn tin động viên qua CHAT. | UC-NOTI-04 |

## 1.5. Lịch sử cập nhật tài liệu

::tcap Bảng 1.5. Lịch sử cập nhật tài liệu
::widths 12,16,72
| Phiên bản | Ngày | Nội dung |
|-----------|------|----------|
| 1.0 | 13/10/2026 | Bản đầu: baseline v1.5, phân tích tác nhân, phân tích Use Case, sơ đồ phân tích. |
| 1.1 | 26/12/2026 | (1) Quy trình Trainer đăng bài tập – Admin duyệt, Admin cũng được đăng (Bảng 1.2 dòng 8; UC-EXE-03 → 05). (2) Danh sách hội viên vắng tập từ 7 / 14 ngày và thông báo động viên (Bảng 1.2 dòng 9; UC-CHK-07, UC-NOTI-04). (3) Bổ sung 4 đặc tả Use Case lõi, 1 sơ đồ tuần tự và 1 sơ đồ hoạt động. (4) Đính chính tổng số Use Case: bản 1.0 ghi 82, số đúng là 93; sau cập nhật là 96. |

# Chương 2. Phân tích tác nhân

## 2.1. Cơ sở phân tích

### 2.1.1. Tiêu chí xác định tác nhân

Theo UML, tác nhân là thực thể **nằm ngoài ranh giới hệ thống**, tương tác với hệ thống để đạt một mục tiêu, hoặc được hệ thống gọi tới để hoàn thành mục tiêu đó. Tác nhân được phân loại theo hai trục:

- **Vai trò trong Use Case:** tác nhân chính (Primary) khởi xướng Use Case để đạt mục tiêu của mình; tác nhân phụ (Supporting) được hệ thống gọi tới để hỗ trợ.
- **Bản chất:** con người; hệ thống ngoài; tác nhân thời gian (Time Actor) – Use Case được kích hoạt theo lịch, không do người khởi xướng.

### 2.1.2. Các đối tượng không được mô hình hóa là tác nhân

::tcap Bảng 2.1. Đối tượng không được mô hình hóa là tác nhân
::widths 28,72
| Đối tượng | Lý do |
|-----------|-------|
| Kiosk tại quầy | Là một giao diện (boundary) của chính hệ thống – một route của Web App. Tác nhân thực sự là Member (quét mặt) và Admin (check-in thủ công). |
| Webcam | Thiết bị phần cứng của Kiosk, đã mô tả trong ràng buộc C-01. |
| Face Service | Nhận diện khuôn mặt chạy phía server (quyết định #3), là thành phần nội bộ nằm trong ranh giới hệ thống. |
| Máy InBody | Không giao tiếp trực tiếp với hệ thống; dữ liệu đi qua file CSV do Admin nhập (C-02), nên tác nhân là Admin. |
| Nhà cung cấp hạ tầng (FCM/APNs, SMTP, SMS) | Là kênh phân phối, không chứa logic nghiệp vụ; nếu đưa vào sơ đồ Use Case sẽ gắn vào hầu hết UC thuộc NOTI và AUTH. Được thể hiện ở thiết kế kiến trúc. Ngược lại, Payment Gateway được giữ là tác nhân vì có nghiệp vụ riêng (IPN, xác thực chữ ký, idempotency – FR-PAY-08). |

### 2.1.3. Tổng quát hóa tác nhân và ánh xạ RBAC

Member, Trainer và Admin cùng dùng nhóm Use Case xác thực (đăng nhập, đăng xuất, khôi phục mật khẩu, cập nhật hồ sơ, xem thông báo). Vì vậy tác nhân trừu tượng **User (Người dùng đã xác thực)** được đặt làm cha của ba tác nhân này; các Use Case chung chỉ cần nối với `User` một lần. Guest không kế thừa `User` vì chưa có danh tính trong hệ thống.

Tác nhân là khái niệm *phân tích*, còn role là khái niệm *thiết kế*. Mỗi tác nhân con người đã xác thực ánh xạ với một `Role`; quyền được gán theo `Permission` (FR-AUTH-03). Nhờ đó, vai trò Lễ tân (`STAFF`) có thể bổ sung sau bằng cách gom một tập permission của Admin mà không thay đổi kiến trúc (quyết định #2).

## 2.2. Kết quả phân tích tác nhân

::tcap Bảng 2.2. Danh sách tác nhân
::widths 6,17,11,13,22,31
| Mã | Tác nhân | Vai trò | Bản chất | Nền tảng / Kênh | Mô tả |
|----|----------|---------|----------|-----------------|-------|
| A1 | Guest (Khách vãng lai) | Chính | Con người | Web (Landing) và màn hình chưa đăng nhập của Mobile App | Người chưa có tài khoản, tìm hiểu phòng gym và đăng ký trở thành Member |
| A0 | User *(trừu tượng)* | — | Con người | — | Tác nhân cha của A2, A3, A4; sở hữu các UC xác thực và hồ sơ chung |
| A2 | Member (Hội viên) | Chính | Con người | Mobile App; Kiosk (quét mặt) | Khách hàng đã đăng ký, sử dụng dịch vụ tập luyện |
| A3 | Trainer (PT) | Chính | Con người | Mobile App + Web (Trainer Portal) | Huấn luyện viên cá nhân, phụ trách một nhóm Member |
| A4 | Admin (Chủ phòng gym) | Chính | Con người | Web Admin + Kiosk | Quản trị toàn hệ thống, kiêm nghiệp vụ tại quầy |
| A5 | AI Service | Phụ | Hệ thống ngoài | API nội bộ backend → dịch vụ AI | Sinh nội dung gợi ý: bài tập, thực đơn, đọc phiếu InBody, so sánh ảnh |
| A6 | Payment Gateway | Phụ | Hệ thống ngoài | VNPay / MoMo (sandbox) | Xử lý thanh toán trực tuyến, gửi callback/IPN |
| A7 | Scheduler | Chính (của UC định kỳ) | Tác nhân thời gian | Backend job | Kích hoạt các tác vụ theo lịch |

![Hình 2.1. Sơ đồ tác nhân và quan hệ tổng quát hóa](uml/Actors_GymSystem.png)

### 2.2.1. Trách nhiệm và phạm vi quyền hạn

::tcap Bảng 2.3. Trách nhiệm và quyền hạn của tác nhân con người
::widths 13,20,67
| Tác nhân | Hạng mục | Nội dung |
|----------|----------|----------|
| A1 – Guest | Trách nhiệm | Xem giới thiệu phòng gym, gói tập, bảng giá, hồ sơ PT (FR-LAND-01 → 03); gửi yêu cầu tư vấn/tập thử (FR-LAND-04); tải app (FR-LAND-05); đăng ký tài khoản Member (FR-AUTH-01). |
| | Được phép | Chỉ đọc dữ liệu công khai: `MembershipPackage` đang hiển thị, hồ sơ công khai của Trainer, nội dung landing; tạo `ConsultationRequest`. |
| | Giới hạn | Không truy cập dữ liệu cá nhân nào. Sau khi đăng ký thành công, Guest trở thành Member. |
| A2 – Member | Trách nhiệm | Mua và gia hạn gói, thanh toán; đăng ký khuôn mặt và check-in; nhập chỉ số cơ thể, cân nặng hằng tuần, ảnh tiến trình; khai báo hồ sơ tập luyện/dinh dưỡng; thực hiện kế hoạch (ghi `WorkoutLog`, đổi bài); đặt lịch PT; nhắn tin với PT; xác nhận các đề xuất lịch/kế hoạch mới. |
| | Phạm vi dữ liệu | Chỉ dữ liệu của chính mình (row-level). |
| | Quyền đặc biệt | Toàn quyền với dữ liệu nhạy cảm của bản thân: rút đồng ý và xóa `FaceData` (FR-AUTH-09); bật/tắt chia sẻ từng `ProgressPhoto` với PT; xóa ảnh. |
| | Giới hạn | Không đổi kiểu lịch hệ thống đã chọn, trừ khi có ≥ 2 kiểu đồng hạng (BR-23). Không chọn mục tiêu yêu cầu PT khi chưa có PT (BR-24). Chat và đặt lịch PT chỉ khả dụng khi có `TrainerAssignment` hiệu lực hoặc còn buổi PT. |
| A3 – Trainer | Trách nhiệm | Thiết lập khung giờ rảnh, xác nhận/từ chối lịch hẹn, ghi nhận vắng mặt; soạn, chỉnh sửa và duyệt kế hoạch AI cho Member phụ trách (FR-PLAN-06, 07); xác nhận hoàn thành buổi PT; đăng bài tập mới vào thư viện (chờ Admin duyệt), theo dõi trạng thái và sửa bài bị từ chối; chat với Member. |
| | Phạm vi dữ liệu | Chỉ Member có `TrainerAssignment` còn hiệu lực với mình: hồ sơ tập luyện, chỉ số cơ thể, đánh giá thể trạng, `WorkoutLog`, chuyên cần, streak. |
| | Giới hạn | Chỉ xem `ProgressPhoto` Member chủ động chia sẻ; quyền xem mất khi phân công kết thúc. Không xếp buổi vào ngày nghỉ cố định (BR-25). Chọn bài chống chỉ định hoặc vượt mức va đập phải ghi lý do (BR-16, BR-28). Bài tập do Trainer đăng chỉ công khai sau khi Admin duyệt; chỉ sửa bài của mình khi bài chưa công khai (FR-EXE-08, BR-35). Tài khoản do Admin tạo, bắt buộc đổi mật khẩu lần đầu. |
| A4 – Admin | Trách nhiệm | Quản lý Member, Trainer, phân công PT; quản lý gói tập, khuyến mãi, thanh toán tại quầy, hoàn tiền; nhập CSV InBody; check-in thủ công; quản lý danh mục (bài tập, thiết bị, mục tiêu, kiểu lịch, hình tham chiếu % mỡ); đăng bài tập và duyệt bài tập do Trainer đăng; duyệt bảo lưu; theo dõi hội viên vắng tập và gửi thông báo động viên; cấu hình `SystemSetting`; xem báo cáo; xử lý báo cáo tin nhắn vi phạm. |
| | Phạm vi dữ liệu | Toàn bộ dữ liệu vận hành và tài chính. |
| | Giới hạn | Không xem `ProgressPhoto` (kể cả metadata); không xem hay xuất `FaceData`; chỉ đọc tin nhắn nằm trong `MessageReport`; không tham gia module PLAN. Thao tác nhạy cảm được ghi `AuditLog` (NFR-05). |

::tcap Bảng 2.4. Trách nhiệm và giới hạn của tác nhân hệ thống
::widths 16,42,42
| Tác nhân | Trách nhiệm | Giới hạn |
|----------|-------------|----------|
| A5 – AI Service | (1) Chọn `Exercise` cho từng buổi (FR-PLAN-03); (2) gợi ý `MealPlan` theo mức tư vấn (FR-PLAN-04); (3) điều chỉnh `MealPlan` theo `WeightLog` (FR-PLAN-05); (4) trích xuất chỉ số từ ảnh phiếu InBody (FR-BODY-07, mức C); (5) so sánh hai ảnh tiến trình và sinh nhận xét động viên (FR-BODY-14). | Không xác định kiểu lịch, số buổi, ngày tập (quyết định #8); không đánh giá thể trạng (BR-27). Chỉ tham chiếu `exerciseId` thuộc tập ứng viên backend cung cấp; đầu ra phải qua kiểm tra BR-18 (gồm thời lượng buổi). Chỉ nhận ảnh tiến trình khi Member chủ động yêu cầu so sánh và không lưu ảnh sau xử lý. |
| A6 – Payment Gateway | Nhận yêu cầu thanh toán, chuyển hướng Member sang trang thanh toán, gửi kết quả qua return URL và IPN. | Chỉ tương tác qua endpoint IPN có xác thực chữ ký; hệ thống xử lý idempotent (FR-PAY-08). Không truy cập dữ liệu ngoài thông tin giao dịch. |

::tcap Bảng 2.5. Tác vụ định kỳ của Scheduler (A7)
::widths 22,52,26
| Tần suất | Tác vụ | Yêu cầu liên quan |
|----------|--------|-------------------|
| Định kỳ (vài phút) | Hủy `Membership` `PENDING_PAYMENT` quá hạn | FR-PKG-09, BR-02 |
| Hằng ngày (đầu ngày) | Chuyển trạng thái `Membership` (`UPCOMING` → `ACTIVE`, `ACTIVE` → `EXPIRED`, kết thúc bảo lưu); nhắc gói sắp hết hạn; nhắc lịch hẹn PT | FR-PKG-07, FR-NOTI-01, 02 |
| Hằng ngày (cuối ngày) | Xác định trạng thái `WorkoutSession`, lùi lịch, gửi nhắc nhở 3 mức | FR-PLAN-11, 12; Phụ lục B, D của đặc tả |
| Đầu tuần | Sinh `WorkoutSession` theo lịch cố định; xử lý ngày nghỉ lễ; chốt streak tuần vừa qua; đánh giá BR-08 | BR-13, BR-15, FR-PLAN-22 |
| Theo mốc | Kích hoạt checkpoint giữa kỳ / cuối kỳ; nhắc chụp ảnh tiến trình sau 3 tuần | FR-PLAN-21, FR-BODY-14 |

### 2.2.2. Ma trận quyền theo module

Ký hiệu: **R** xem · **C** tạo · **U** sửa · **D** xóa/ẩn · **A** duyệt/xác nhận · **X** thực thi tự động · *(own)* chỉ dữ liệu của mình · *(asg)* chỉ Member mình phụ trách · PGW: Payment Gateway.

::tcap Bảng 2.6. Ma trận quyền tác nhân – module
::widths 12,9,17,16,17,8,8,13
| Module | Guest | Member | Trainer | Admin | AI | PGW | Scheduler |
|--------|-------|--------|---------|-------|----|------------|-----------|
| AUTH | C (đăng ký) | R/U *(own)*, C/D FaceData | R/U *(own)* | C/U/D Trainer, khóa tài khoản | | | |
| LAND | R, C (tư vấn) | | | C/U/D nội dung | | | |
| PKG | R | C, R *(own)*, C bảo lưu | | C/U/D gói, A bảo lưu | | | X |
| PAY | | C, R *(own)* | | C (tại quầy), R, hoàn tiền | | X (IPN) | |
| CHK | | C (mặt/QR), R *(own)* | | C (thủ công), R; R danh sách vắng tập | | | |
| BODY | | C/R *(own)*; ảnh: C/D/chia sẻ | R *(asg)*; ảnh: R nếu được chia sẻ | C (CSV), R; hình % mỡ | X (OCR, so sánh ảnh) | | X (nhắc ảnh) |
| PLAN | | C hồ sơ, R, A đề xuất, U (đổi bài, log) | C/U/A *(asg)* | | X | | X |
| APPT | | C/U/D *(own)* | C/U lịch rảnh, A lịch hẹn | | | | X |
| EXE | | R, C/D yêu thích | C (chờ duyệt), U/D bài của mình khi chưa công khai | C (công khai ngay), U/D, A (duyệt) | | | |
| CHAT | | C/R *(own)* | C/R *(asg)* | R (tin bị báo cáo), xử lý | | | |
| NOTI | | R *(own)* | R *(own)* | C (thông báo chung, động viên) | | | X |
| ADM | | | | Toàn quyền | | | |
| RPT | | | | R, xuất | | | |

::tcap Bảng 2.7. Ánh xạ tác nhân – Role (RBAC)
::widths 20,10,28,42
| Role (`Role.code`) | Tác nhân | Cách tạo tài khoản | Ví dụ nhóm permission |
|--------------------|----------|---------------------|-----------------------|
| `MEMBER` | A2 | Tự đăng ký + OTP | `plan:read:own`, `workout_log:write:own`, `progress_photo:manage:own` |
| `TRAINER` | A3 | Admin tạo, bắt buộc đổi mật khẩu lần đầu | `plan:write:assigned`, `plan:approve:assigned`, `appointment:confirm`, `exercise:create` |
| `ADMIN` | A4 | Khởi tạo sẵn (seed) | `checkin:manual`, `payment:refund`, `inbody:import`, `exercise:create`, `exercise:approve`, `member:absence:read`, `notification:motivation:send` |
| `STAFF` *(hướng phát triển)* | — | Admin tạo | Tập con của `ADMIN`: `checkin:manual`, `payment:counter`, `inbody:import` |

# Chương 3. Phân tích Use Case

## 3.1. Cơ sở phân tích

### 3.1.1. Mức độ chi tiết của Use Case

Use Case được xác định ở **mức mục tiêu người dùng** (user-goal level, theo Cockburn): mỗi Use Case là một việc tác nhân hoàn thành trọn vẹn trong một phiên làm việc và mang lại giá trị đo được. Từ nguyên tắc này rút ra ba quy ước:

- Các thao tác thêm/sửa/ẩn trên cùng một danh mục được gom thành một Use Case "Quản lý X", không tách riêng CRUD.
- Các bước kỹ thuật không phải Use Case. Ví dụ: làm mới phiên bằng refresh token là cơ chế bên trong UC-AUTH-03.
- Thông báo phát sinh theo sự kiện (FR-NOTI-03, 07) là hậu quả (side effect) của Use Case khác, được ghi trong hậu điều kiện. Riêng nhắc nhở định kỳ do Scheduler khởi xướng được tách thành Use Case riêng.

### 3.1.2. Quan hệ giữa các Use Case

::tcap Bảng 3.1. Các loại quan hệ Use Case được sử dụng
::widths 20,38,42
| Quan hệ | Ý nghĩa | Áp dụng trong hệ thống |
|---------|---------|------------------------|
| «include» | Use Case gốc luôn gọi Use Case con | Hành vi dùng chung bắt buộc: xác thực OTP, kiểm tra hiệu lực hội viên, đánh giá thể trạng |
| «extend» | Use Case mở rộng chỉ chèn vào khi thỏa điều kiện, tại một điểm mở rộng | Áp mã khuyến mãi, check-in QR khi nhận diện mặt thất bại, đổi mật khẩu lần đầu của Trainer |
| Tổng quát hóa tác nhân | Tác nhân con thừa hưởng Use Case của tác nhân cha | `User` → Member, Trainer, Admin |

### 3.1.3. Use Case do hệ thống khởi xướng

Các Use Case định kỳ có **Scheduler là tác nhân chính**. Nhờ vậy các luồng tự động như xử lý chuyên cần, lùi lịch vẫn được đặc tả đầy đủ (tiền/hậu điều kiện, ngoại lệ) như mọi Use Case khác. Đây là các luồng có nghiệp vụ phức tạp nhất của đề tài.

### 3.1.4. Tiêu chí chọn Use Case lõi

Một Use Case được chọn đặc tả chi tiết khi thỏa ít nhất 2 trong 4 tiêu chí: (a) chịu chi phối của nhiều quy tắc nghiệp vụ; (b) có tích hợp với tác nhân ngoài; (c) có rủi ro dữ liệu, tài chính hoặc liên quan quyền riêng tư; (d) là điểm khác biệt của đề tài. Áp dụng tiêu chí này, 12 Use Case được chọn đặc tả tại mục 3.4, trong đó bản 1.1 bổ sung 4 Use Case: đăng và duyệt bài tập (thỏa (a) và (c): chất lượng thư viện quyết định tập bài ứng viên của mọi kế hoạch), xem hội viên vắng tập và gửi động viên (thỏa (a) và (d): giữ chân hội viên là điểm khác biệt về vận hành).

## 3.2. Danh sách Use Case theo module

Quy ước mã `UC-<MODULE>-<STT>`; ký hiệu ★ đánh dấu Use Case lõi. Mức ưu tiên lấy theo mức cao nhất của các FR liên kết. Tổng cộng **96 Use Case** trong 13 module; mọi FR mức M đều được ánh xạ tới ít nhất một Use Case.

### 3.2.1. AUTH – Xác thực và Tài khoản

::tcap Bảng 3.2. Use Case module AUTH
::widths 15,33,14,10,20,8
| Mã | Use Case | Actor chính | Actor phụ | FR liên quan | Ưu tiên |
|----|----------|-------------|-----------|--------------|---------|
| UC-AUTH-01 | Đăng ký tài khoản | Guest | — | FR-AUTH-01 | M |
| UC-AUTH-02 | Đăng nhập | User | — | FR-AUTH-02 | M |
| UC-AUTH-03 | Đăng xuất | User | — | FR-AUTH-04 | M |
| UC-AUTH-04 | Khôi phục mật khẩu | User | — | FR-AUTH-05 | M |
| UC-AUTH-05 | Cập nhật hồ sơ cá nhân | User | — | FR-AUTH-06 | M |
| UC-AUTH-06 | Đổi mật khẩu | User | — | FR-AUTH-10 | S |
| UC-AUTH-07 | Đăng ký dữ liệu khuôn mặt | Member | — | FR-AUTH-07, 09 | M |
| UC-AUTH-08 | Xóa dữ liệu khuôn mặt | Member | — | FR-AUTH-09 | M |
| UC-AUTH-09 | Xác thực OTP («include») | — | — | FR-AUTH-01, 05 | M |

### 3.2.2. LAND – Landing Page

::tcap Bảng 3.3. Use Case module LAND
::widths 15,33,14,10,20,8
| Mã | Use Case | Actor chính | Actor phụ | FR liên quan | Ưu tiên |
|----|----------|-------------|-----------|--------------|---------|
| UC-LAND-01 | Xem thông tin phòng gym | Guest | — | FR-LAND-01, 05 | M |
| UC-LAND-02 | Xem gói tập và bảng giá | Guest | — | FR-LAND-02 | M |
| UC-LAND-03 | Xem hồ sơ huấn luyện viên | Guest | — | FR-LAND-03 | M |
| UC-LAND-04 | Gửi yêu cầu tư vấn / tập thử | Guest | — | FR-LAND-04 | S |

### 3.2.3. PKG – Gói tập và Hội viên

::tcap Bảng 3.4. Use Case module PKG
::widths 15,33,14,10,20,8
| Mã | Use Case | Actor chính | Actor phụ | FR liên quan | Ưu tiên |
|----|----------|-------------|-----------|--------------|---------|
| UC-PKG-01 | Xem danh sách gói tập | Member | — | FR-PKG-01 | M |
| UC-PKG-02 | Đăng ký gói tập | Member | — | FR-PKG-02, 05, 10 | M |
| UC-PKG-03 | Gia hạn gói tập | Member | — | FR-PKG-04, BR-01 | M |
| UC-PKG-04 | Xem gói hiện tại và lịch sử đăng ký | Member | — | FR-PKG-03 | M |
| UC-PKG-05 | Yêu cầu bảo lưu gói tập | Member | — | FR-PKG-06 | C |
| UC-PKG-06 | Duyệt yêu cầu bảo lưu | Admin | — | FR-ADM-04, BR-03 | C |
| UC-PKG-07 | Quản lý gói tập | Admin | — | FR-PKG-08 | M |
| UC-PKG-08 | Cập nhật trạng thái hội viên tự động | Scheduler | — | FR-PKG-07, 09, BR-02 | M |

### 3.2.4. PAY – Thanh toán

::tcap Bảng 3.5. Use Case module PAY
::widths 15,33,14,10,20,8
| Mã | Use Case | Actor chính | Actor phụ | FR liên quan | Ưu tiên |
|----|----------|-------------|-----------|--------------|---------|
| ★ UC-PAY-01 | Thanh toán trực tuyến | Member | Payment Gateway | FR-PAY-01, 02, 08 | M |
| UC-PAY-02 | Áp dụng mã khuyến mãi («extend») | Member | — | FR-PAY-07 | S |
| UC-PAY-03 | Xem lịch sử thanh toán và hóa đơn | Member | — | FR-PAY-03 | M |
| UC-PAY-04 | Ghi nhận thanh toán tại quầy | Admin | — | FR-PAY-04 | M |
| UC-PAY-05 | Tra cứu giao dịch | Admin | — | FR-PAY-05 | M |
| UC-PAY-06 | Hoàn tiền | Admin | — | FR-PAY-06 | C |

### 3.2.5. CHK – Check-in

::tcap Bảng 3.6. Use Case module CHK
::widths 15,33,14,10,20,8
| Mã | Use Case | Actor chính | Actor phụ | FR liên quan | Ưu tiên |
|----|----------|-------------|-----------|--------------|---------|
| ★ UC-CHK-01 | Check-in bằng khuôn mặt | Member | — | FR-CHK-01, 03, BR-07 | M |
| UC-CHK-02 | Check-in bằng mã QR («extend») | Member | — | FR-CHK-02 | S |
| UC-CHK-03 | Kiểm tra hiệu lực hội viên («include») | — | — | FR-CHK-03 | M |
| UC-CHK-04 | Xem lịch sử check-in | Member | — | FR-CHK-04 | M |
| UC-CHK-05 | Giám sát check-in thời gian thực | Admin | — | FR-CHK-05 | M |
| UC-CHK-06 | Check-in thủ công | Admin | — | FR-CHK-06, NFR-05 | S |
| ★ UC-CHK-07 | Xem danh sách hội viên vắng tập | Admin | — | FR-CHK-07, BR-36 | S |

### 3.2.6. BODY – Chỉ số cơ thể và Ảnh tiến trình

::tcap Bảng 3.7. Use Case module BODY
::widths 15,33,14,10,20,8
| Mã | Use Case | Actor chính | Actor phụ | FR liên quan | Ưu tiên |
|----|----------|-------------|-----------|--------------|---------|
| ★ UC-BODY-01 | Nhập dữ liệu InBody từ file CSV | Admin | — | FR-BODY-01, 02 | M |
| UC-BODY-02 | Nhập chỉ số cơ thể thủ công | Member | — | FR-BODY-03 | M |
| UC-BODY-03 | Ước lượng % mỡ bằng hình tham chiếu («extend») | Member | — | FR-BODY-11, BR-33 | S |
| UC-BODY-04 | Nhập chỉ số từ ảnh phiếu InBody | Member | AI Service | FR-BODY-07 | C |
| UC-BODY-05 | Ghi nhận cân nặng hằng tuần | Member | — | FR-BODY-04 | M |
| UC-BODY-06 | Xem lịch sử chỉ số và đánh giá thể trạng | Member, Trainer | — | FR-BODY-05, 06, 09 | M |
| UC-BODY-07 | Đánh giá thể trạng («include») | — | — | FR-BODY-08, 10; BR-27, 28, 31 → 34 | M |
| UC-BODY-08 | Quản lý ảnh tiến trình | Member | — | FR-BODY-12, 13 | S |
| ★ UC-BODY-09 | So sánh ảnh tiến trình bằng AI («extend») | Member | AI Service | FR-BODY-14 | S |
| UC-BODY-10 | Xem ảnh tiến trình được chia sẻ | Trainer | — | FR-BODY-13 | S |

### 3.2.7. PLAN – Kế hoạch tập luyện và dinh dưỡng

::tcap Bảng 3.8. Use Case module PLAN
::widths 15,33,14,10,20,8
| Mã | Use Case | Actor chính | Actor phụ | FR liên quan | Ưu tiên |
|----|----------|-------------|-----------|--------------|---------|
| UC-PLAN-01 | Khai báo hồ sơ tập luyện | Member | — | FR-PLAN-01, 19, 20 | M |
| UC-PLAN-02 | Khai báo hồ sơ dinh dưỡng | Member | — | FR-PLAN-02 | M |
| ★ UC-PLAN-03 | Tạo kế hoạch tập luyện | Member | AI Service | FR-PLAN-03, 07, 17, 18, 20, 21 | M |
| UC-PLAN-04 | Tạo kế hoạch dinh dưỡng | Member | AI Service | FR-PLAN-04, BR-34 | M |
| UC-PLAN-05 | Điều chỉnh thực đơn theo cân nặng | Scheduler | AI Service | FR-PLAN-05 | M |
| UC-PLAN-06 | Soạn kế hoạch cho Member | Trainer | — | FR-PLAN-06, BR-24 | M |
| ★ UC-PLAN-07 | Duyệt kế hoạch do AI gợi ý | Trainer | — | FR-PLAN-07 | M |
| UC-PLAN-08 | Xem kế hoạch tập luyện và dinh dưỡng | Member | — | FR-PLAN-08 | M |
| UC-PLAN-09 | Ghi nhận kết quả tập | Member | — | FR-PLAN-09, 10 | M |
| ★ UC-PLAN-10 | Đổi bài tập trong buổi | Member | — | FR-PLAN-16, BR-17, 20 | M |
| UC-PLAN-11 | Xác nhận hoàn thành buổi tập có PT | Trainer | — | FR-PLAN-13, FR-APPT-05 | S |
| ★ UC-PLAN-12 | Xử lý chuyên cần cuối ngày | Scheduler | — | FR-PLAN-11, 12; BR-09, 12 → 15 | M |
| UC-PLAN-13 | Sinh lịch tập tuần và chốt streak | Scheduler | — | BR-08, 13, 15, FR-PLAN-22 | M |
| UC-PLAN-14 | Phản hồi đề xuất lịch / kế hoạch mới | Member | — | FR-PLAN-12, BR-08, 31 | M |
| UC-PLAN-15 | Yêu cầu tạo kế hoạch mới | Member | — | FR-PLAN-14 | S |
| UC-PLAN-16 | Thực hiện checkpoint kế hoạch | Member | — | FR-PLAN-21 | S |
| UC-PLAN-17 | Xem chuyên cần và streak | Member | — | FR-CHK-04, FR-PLAN-22 | S |
| UC-PLAN-18 | Theo dõi Member phụ trách | Trainer | — | FR-PLAN-15 | M |

### 3.2.8. APPT – Lịch hẹn với PT

::tcap Bảng 3.9. Use Case module APPT
::widths 15,33,14,10,20,8
| Mã | Use Case | Actor chính | Actor phụ | FR liên quan | Ưu tiên |
|----|----------|-------------|-----------|--------------|---------|
| UC-APPT-01 | Thiết lập khung giờ rảnh | Trainer | — | FR-APPT-01 | M |
| UC-APPT-02 | Đặt lịch hẹn PT | Member | — | FR-APPT-02, 07 | M |
| UC-APPT-03 | Xác nhận / từ chối lịch hẹn | Trainer | — | FR-APPT-03 | M |
| UC-APPT-04 | Hủy / dời lịch hẹn | Member, Trainer | — | FR-APPT-04, BR-04 | M |
| UC-APPT-05 | Ghi nhận vắng mặt | Trainer | — | FR-APPT-05, 08 | S |
| UC-APPT-06 | Xem lịch hẹn | Member, Trainer | — | FR-APPT-06 | M |

### 3.2.9. EXE – Thư viện bài tập

::tcap Bảng 3.10. Use Case module EXE
::widths 15,33,14,10,20,8
| Mã | Use Case | Actor chính | Actor phụ | FR liên quan | Ưu tiên |
|----|----------|-------------|-----------|--------------|---------|
| UC-EXE-01 | Tra cứu bài tập và xem video | Member, Trainer | — | FR-EXE-01, 02 | M |
| UC-EXE-02 | Quản lý bài tập yêu thích | Member | — | FR-EXE-04 | S |
| ★ UC-EXE-03 | Đăng bài tập | Trainer, Admin | — | FR-EXE-03, 05 → 10, BR-35 | M |
| ★ UC-EXE-04 | Duyệt bài tập | Admin | — | FR-EXE-08, BR-35 | M |
| UC-EXE-05 | Quản lý bài tập đã đăng | Trainer, Admin | — | FR-EXE-03, 08, BR-19, BR-35 | M |

### 3.2.10. CHAT – Nhắn tin và NOTI – Thông báo

::tcap Bảng 3.11. Use Case module CHAT và NOTI
::widths 15,33,14,10,20,8
| Mã | Use Case | Actor chính | Actor phụ | FR liên quan | Ưu tiên |
|----|----------|-------------|-----------|--------------|---------|
| UC-CHAT-01 | Nhắn tin Member – PT | Member, Trainer | — | FR-CHAT-01 → 03 | M |
| UC-CHAT-02 | Báo cáo tin nhắn vi phạm | Member, Trainer | — | FR-CHAT-04 | C |
| UC-CHAT-03 | Xử lý báo cáo vi phạm | Admin | — | FR-CHAT-04 | C |
| UC-NOTI-01 | Xem danh sách thông báo | User | — | FR-NOTI-05 | M |
| UC-NOTI-02 | Gửi thông báo chung | Admin | — | FR-NOTI-04 | S |
| UC-NOTI-03 | Gửi nhắc nhở định kỳ | Scheduler | — | FR-NOTI-01, 02; nhắc checkpoint, nhắc ảnh | M |
| ★ UC-NOTI-04 | Gửi thông báo động viên («extend») | Admin | — | FR-NOTI-08, BR-37 | S |

### 3.2.11. ADM – Quản trị hệ thống và RPT – Báo cáo

::tcap Bảng 3.12. Use Case module ADM và RPT (Actor chính: Admin)
::widths 17,53,22,8
| Mã | Use Case | FR liên quan | Ưu tiên |
|----|----------|--------------|---------|
| UC-ADM-01 | Quản lý hội viên | FR-ADM-01 | M |
| UC-ADM-02 | Quản lý huấn luyện viên | FR-ADM-02, FR-AUTH-08 | M |
| UC-ADM-03 | Phân công huấn luyện viên | FR-ADM-03, FR-PKG-10, BR-06 | M |
| UC-ADM-04 | Quản lý nội dung landing page | FR-ADM-05 | S |
| UC-ADM-05 | Quản lý khuyến mãi | FR-ADM-06 | S |
| UC-ADM-06 | Xem nhật ký hệ thống | FR-ADM-07 | C |
| UC-ADM-07 | Quản lý danh mục thiết bị | FR-ADM-08 | M |
| UC-ADM-08 | Xử lý yêu cầu tư vấn | FR-ADM-09 | S |
| UC-ADM-09 | Cấu hình tham số hệ thống | FR-ADM-10 | S |
| UC-ADM-10 | Quản lý mục tiêu và kiểu lịch tập | FR-ADM-11, BR-26 | M |
| UC-ADM-11 | Quản lý hình tham chiếu % mỡ | FR-ADM-12 | C |
| UC-RPT-01 | Xem báo cáo doanh thu | FR-RPT-01 | M |
| UC-RPT-02 | Xem thống kê hội viên | FR-RPT-02 | M |
| UC-RPT-03 | Xem lưu lượng check-in | FR-RPT-03 | S |
| UC-RPT-04 | Xem hiệu suất huấn luyện viên | FR-RPT-04 | S |
| UC-RPT-05 | Xuất báo cáo («extend») | FR-RPT-05 | C |

## 3.3. Quan hệ «include» và «extend»

::tcap Bảng 3.13. Tổng hợp quan hệ «include» / «extend»
::widths 24,12,34,30
| Use Case gốc | Quan hệ | Use Case liên quan | Điều kiện / Điểm mở rộng |
|--------------|---------|--------------------|--------------------------|
| UC-AUTH-01, UC-AUTH-04 | «include» | UC-AUTH-09 Xác thực OTP | Luôn thực hiện |
| UC-AUTH-02 | ◄ «extend» | UC-AUTH-06 Đổi mật khẩu | Trainer đăng nhập lần đầu |
| UC-CHK-01, 02, 06 | «include» | UC-CHK-03 Kiểm tra hiệu lực hội viên | Luôn thực hiện |
| UC-CHK-01 | ◄ «extend» | UC-CHK-02 Check-in QR | Nhận diện khuôn mặt thất bại |
| UC-CHK-07 | ◄ «extend» | UC-NOTI-04 Gửi thông báo động viên | Admin chọn hội viên trong danh sách vắng tập |
| UC-PKG-02, UC-PKG-03 | ◄ «extend» | UC-PAY-01 Thanh toán trực tuyến | Member chọn thanh toán online |
| UC-PAY-01 | ◄ «extend» | UC-PAY-02 Áp dụng mã khuyến mãi | Member nhập mã |
| UC-BODY-01, 02, 04 | «include» | UC-BODY-07 Đánh giá thể trạng | Mỗi khi lưu `BodyMetric` |
| UC-BODY-02 | ◄ «extend» | UC-BODY-03 Ước lượng % mỡ bằng hình | Member chọn ước lượng |
| UC-BODY-08 | ◄ «extend» | UC-BODY-09 So sánh ảnh bằng AI | Có ảnh đối chiếu cách ≥ 3 tuần |
| UC-PLAN-15 | «include» | UC-PLAN-03 Tạo kế hoạch tập luyện | Luôn thực hiện |
| UC-RPT-01 → 04 | ◄ «extend» | UC-RPT-05 Xuất báo cáo | Admin chọn xuất file |

## 3.4. Đặc tả chi tiết các Use Case lõi

### 3.4.1. UC-CHK-01 – Check-in bằng khuôn mặt

::tcap Bảng 3.14. Đặc tả UC-CHK-01
::widths 24,76
| Mục | Nội dung |
|-----|----------|
| Actor chính | Member |
| Actor phụ | — (Face Service là thành phần nội bộ của backend) |
| Mô tả | Member xác thực danh tính bằng khuôn mặt tại Kiosk để vào phòng tập; dữ liệu `CheckIn` là căn cứ xác định chuyên cần của buổi tự tập. |
| Yêu cầu liên quan | FR-CHK-01, FR-CHK-03, FR-CHK-05, BR-07, BR-10, NFR-01, NFR-03 |
| Tiền điều kiện | (1) Kiosk đang hoạt động trong phiên đã được Admin đăng nhập. (2) Member đã đăng ký `FaceData` và đồng ý xử lý dữ liệu sinh trắc học. |
| Hậu điều kiện – thành công | Một bản ghi `CheckIn` (`method = FACE`) được tạo và hiển thị trên nhật ký check-in thời gian thực của Admin. |
| Hậu điều kiện – thất bại | Không tạo `CheckIn`; Kiosk hiển thị lý do từ chối. |

#### Luồng sự kiện chính

1. Member đứng trước webcam tại Kiosk.
2. Kiosk phát hiện đúng một khuôn mặt trong khung hình, chụp khung hình và gửi lên backend qua HTTPS.
3. Backend trích xuất vector đặc trưng (embedding), so khớp với tập `FaceData` và xác định được Member có độ tương đồng ≥ ngưỡng cấu hình. Ảnh gốc không được lưu.
4. Hệ thống thực hiện UC-CHK-03: Member có `Membership` ở trạng thái `ACTIVE` và tài khoản không bị khóa.
5. Hệ thống kiểm tra chống quét lặp: chưa có `CheckIn` của Member trong khoảng thời gian cấu hình (BR-07).
6. Hệ thống tạo `CheckIn`.
7. Kiosk hiển thị lời chào kèm tên Member, ngày hết hạn gói và buổi tập theo lịch hôm nay (nếu có). Tổng thời gian từ bước 2 đến bước 7 không quá 2 giây (NFR-01).
8. Nhật ký check-in của Admin được cập nhật theo thời gian thực.

#### Luồng thay thế và ngoại lệ

2a. Không phát hiện khuôn mặt hoặc có nhiều khuôn mặt: Kiosk hướng dẫn Member đứng một mình, đúng vị trí; quay lại bước 1.
3a. Không khớp với Member nào sau N lần thử: Kiosk đề nghị check-in bằng mã QR (UC-CHK-02, «extend») hoặc liên hệ quầy để check-in thủ công (UC-CHK-06).
3b. Kiểm tra liveness phát hiện dấu hiệu giả mạo (ảnh in, màn hình điện thoại): từ chối và ghi log cảnh báo.
4a. `Membership` hết hạn, đang bảo lưu, chưa đến ngày kích hoạt hoặc không tồn tại: từ chối, hiển thị lý do cụ thể và gợi ý gia hạn tại quầy (FR-CHK-03).
4b. Tài khoản bị khóa: từ chối, hiển thị "Vui lòng liên hệ quầy".
5a. Đã check-in trong khoảng chống lặp: hiển thị "Đã check-in lúc hh:mm", không tạo bản ghi mới.
E1. Mất kết nối tới server: Kiosk hiển thị lỗi kết nối và hướng dẫn liên hệ quầy để check-in thủ công.

### 3.4.2. UC-PAY-01 – Thanh toán trực tuyến

::tcap Bảng 3.15. Đặc tả UC-PAY-01
::widths 24,76
| Mục | Nội dung |
|-----|----------|
| Actor chính | Member |
| Actor phụ | Payment Gateway (VNPay / MoMo) |
| Mô tả | Member thanh toán `Membership` đang chờ thanh toán qua cổng thanh toán; hệ thống kích hoạt gói khi nhận được xác nhận hợp lệ từ cổng. |
| Yêu cầu liên quan | FR-PAY-01, 02, 07, 08, FR-PKG-10, BR-01, BR-02, Phụ lục A của đặc tả |
| Tiền điều kiện | Có `Membership` ở trạng thái `PENDING_PAYMENT` (tạo từ UC-PKG-02 hoặc UC-PKG-03), chưa quá thời hạn thanh toán. |
| Hậu điều kiện – thành công | (1) `Payment` chuyển `SUCCESS`. (2) `Membership` chuyển `ACTIVE`, hoặc `UPCOMING` nếu gia hạn nối tiếp (BR-01). (3) Nếu gói kèm PT: tạo `PTSessionBalance` và yêu cầu phân công PT cho Admin. (4) Member nhận hóa đơn và thông báo. |
| Hậu điều kiện – thất bại | `Payment` chuyển `FAILED`; `Membership` giữ `PENDING_PAYMENT` cho đến khi tự hủy theo BR-02. |

#### Luồng sự kiện chính

1. Member chọn phương thức thanh toán (VNPay hoặc MoMo).
2. Điểm mở rộng: Member nhập mã khuyến mãi (UC-PAY-02).
3. Hệ thống tạo `Payment` ở trạng thái `PENDING`, sinh mã tham chiếu giao dịch (`transactionRef`) duy nhất và tạo URL thanh toán có chữ ký.
4. Ứng dụng mở trang thanh toán của cổng; Member xác nhận thanh toán trên cổng.
5. Payment Gateway gửi IPN tới endpoint của backend.
6. Backend kiểm tra lần lượt: chữ ký hợp lệ; `transactionRef` tồn tại; số tiền khớp; `Payment` đang ở trạng thái `PENDING`.
7. Trong một transaction, backend cập nhật `Payment` → `SUCCESS`, kích hoạt `Membership` theo máy trạng thái và xử lý quyền lợi PT (nếu có).
8. Backend trả mã xác nhận cho Payment Gateway.
9. Cổng chuyển hướng Member về ứng dụng qua return URL; ứng dụng truy vấn trạng thái giao dịch, hiển thị kết quả và hóa đơn.

#### Luồng thay thế và ngoại lệ

2a. Mã khuyến mãi không hợp lệ, hết hạn hoặc hết lượt: báo lỗi và giữ giá gốc.
4a. Member hủy giao dịch trên cổng: IPN trả kết quả thất bại, `Payment` chuyển `FAILED`; Member có thể thanh toán lại khi `Membership` còn `PENDING_PAYMENT`.
6a. Chữ ký không hợp lệ hoặc số tiền không khớp: từ chối, ghi log cảnh báo bảo mật, không thay đổi trạng thái.
6b. IPN lặp lại (`Payment` đã `SUCCESS`): trả mã "đã xác nhận", không kích hoạt gói lần nữa (idempotent, FR-PAY-08).
6c. IPN thành công đến khi `Membership` đã bị hủy do quá hạn: ghi nhận `Payment` = `SUCCESS` kèm cờ cần hoàn tiền và thông báo Admin xử lý (UC-PAY-06).
9a. Return URL về trước khi IPN đến: ứng dụng hiển thị "Đang xử lý" và truy vấn lại định kỳ.
E1. Không nhận được IPN sau thời gian chờ: backend gọi API truy vấn giao dịch của cổng để đối soát trạng thái.

### 3.4.3. UC-BODY-01 – Nhập dữ liệu InBody từ file CSV

::tcap Bảng 3.16. Đặc tả UC-BODY-01
::widths 24,76
| Mục | Nội dung |
|-----|----------|
| Actor chính | Admin |
| Mô tả | Admin nhập file CSV xuất từ máy InBody; hệ thống ánh xạ từng dòng với Member, lưu chỉ số và đánh giá thể trạng cho từng bản ghi. |
| Yêu cầu liên quan | FR-BODY-01, 02, 08, 10, BR-27, 31, 33, 34, C-02 |
| Tiền điều kiện | Admin đã đăng nhập và có permission `inbody:import`. |
| Hậu điều kiện – thành công | (1) Mỗi dòng hợp lệ được lưu thành một `BodyMetric` (`source = INBODY_CSV`, `bodyFatMethod = INBODY`). (2) Mỗi `BodyMetric` có một `BodyAssessment` đi kèm. (3) Báo cáo import được lưu lại. |
| Hậu điều kiện – thất bại | Không có bản ghi nào được lưu. |

#### Luồng sự kiện chính

1. Admin chọn chức năng "Nhập dữ liệu InBody" và tải file CSV lên.
2. Hệ thống kiểm tra cấu trúc file: encoding và các cột bắt buộc (mã hội viên hoặc SĐT, ngày đo, cân nặng, chiều cao).
3. Hệ thống đọc từng dòng và ánh xạ với Member theo mã hội viên hoặc số điện thoại.
4. Hệ thống kiểm tra từng dòng: định dạng, miền giá trị, trùng bản ghi (cùng Member và cùng `measuredAt`).
5. Hệ thống hiển thị bản xem trước gồm số dòng hợp lệ và danh sách dòng lỗi kèm lý do.
6. Admin xác nhận nhập.
7. Hệ thống lưu `BodyMetric` cho các dòng hợp lệ trong một transaction; cột không có trong file được để trống; cột phân tích phân đoạn bị bỏ qua.
8. Với mỗi `BodyMetric` vừa lưu, hệ thống thực hiện UC-BODY-07 (đánh giá thể trạng).
9. Hệ thống thông báo cho các Member có chỉ số mới và cho phép Admin tải báo cáo kết quả.

#### Luồng thay thế và ngoại lệ

2a. Sai cấu trúc file (thiếu cột bắt buộc, sai encoding): từ chối toàn bộ file và báo lỗi.
3a. Dòng không khớp Member nào: đánh dấu lỗi trong bản xem trước; Admin có thể chọn Member thủ công cho dòng đó.
4a. Bản ghi trùng: bỏ qua và ghi vào báo cáo.
4b. Giá trị ngoài miền hợp lệ (cân nặng ≤ 0, % mỡ > 75…): đánh dấu lỗi.
6a. Admin hủy thao tác: không lưu gì.
8a. Đánh giá mới làm thay đổi `maxImpactLevel` so với kế hoạch `ACTIVE` của Member: gửi đề xuất tạo kế hoạch mới cho Member và Trainer phụ trách nếu có (BR-31).

### 3.4.4. UC-PLAN-03 – Tạo kế hoạch tập luyện

::tcap Bảng 3.17. Đặc tả UC-PLAN-03
::widths 24,76
| Mục | Nội dung |
|-----|----------|
| Actor chính | Member |
| Actor phụ | AI Service |
| Mô tả | Backend xác định kiểu lịch và lịch cố định bằng quy tắc; AI Service chọn bài tập cho từng buổi; backend kiểm tra đầu ra trước khi lưu kế hoạch. |
| Yêu cầu liên quan | FR-PLAN-03, 07, 17, 18, 20, 21; BR-05, 11, 16, 18, 21 → 25, 27, 28, 30; Phụ lục G của đặc tả |
| Tiền điều kiện | (1) Member có `Membership` ở trạng thái `ACTIVE`. (2) Có ít nhất một `BodyMetric` có cân nặng và chiều cao. (3) Đã khai báo `TrainingProfile` (UC-PLAN-01). |
| Hậu điều kiện – thành công | Tạo `WorkoutPlan` lưu `splitId`, `bodyAssessmentId`, chu kỳ và 2 `PlanCheckpoint`, kèm `WorkoutPlanSession` và `WorkoutPlanExercise`. Trạng thái là `ACTIVE` (Member không có PT) hoặc `PENDING_REVIEW` (Member có PT). |
| Hậu điều kiện – thất bại | Không lưu kế hoạch; kế hoạch hiện hành (nếu có) giữ nguyên. |

#### Luồng sự kiện chính

1. Member chọn "Tạo kế hoạch tập luyện".
2. Hệ thống kiểm tra tiền điều kiện và kiểm tra mục tiêu có yêu cầu PT hay không (BR-24).
3. Hệ thống tính `cap`, lọc các kiểu lịch ứng viên, xác định `N*` và giữ các kiểu lịch đạt `N*` (BR-21 → BR-23).
4. Chỉ còn một kiểu lịch đạt `N*`: hệ thống tự áp dụng kiểu đó.
5. Hệ thống xếp các buổi vào ngày rảnh theo BR-22 và xác định ngày nghỉ bổ sung (BR-25).
6. Hệ thống lấy `BodyAssessment` gần nhất, lập tập bài ứng viên thỏa BR-11, BR-16, BR-28 và danh sách nhóm cơ cần cải thiện.
7. Hệ thống gửi yêu cầu tới AI Service gồm: lịch cố định, nhóm cơ mục tiêu của từng buổi, tập bài ứng viên, trình độ, mục tiêu, `maxSessionMinutes` và bài tập yêu thích.
8. AI Service trả về danh sách bài cho từng buổi: `exerciseId`, `sets`, `repMin`, `repMax`, `restSeconds`, thứ tự trong buổi.
9. Backend kiểm tra kết quả: mã bài thuộc tập ứng viên (BR-18); độ phủ nhóm cơ cần cải thiện (BR-30); thời lượng ước lượng mỗi buổi ≤ `maxSessionMinutes` (FR-PLAN-20).
10. Hệ thống lưu `WorkoutPlan` cùng toàn bộ buổi, bài tập và checkpoint.
11. Member không có PT: kế hoạch chuyển `ACTIVE`, kế hoạch cũ chuyển `ARCHIVED` (BR-05); hệ thống hiển thị kế hoạch kèm tuyên bố miễn trừ (NFR-04) và sinh `WorkoutSession` cho các ngày tập còn lại của tuần, bắt đầu từ ngày kế tiếp.

#### Luồng thay thế và ngoại lệ

2a. Mục tiêu yêu cầu PT: hệ thống không gọi AI Service mà thông báo Trainer soạn kế hoạch (UC-PLAN-06); kết thúc Use Case.
2b. Thiếu `BodyMetric`: chuyển Member sang UC-BODY-02.
2c. Không có `Membership` `ACTIVE`: từ chối.
4a. Có từ 2 kiểu lịch trở lên đạt `N*`: hiển thị các phương án, kiểu ưu tiên cao nhất được đánh dấu "Đề xuất" và chọn sẵn; Member chọn một kiểu (FR-PLAN-18), tiếp tục bước 5.
6a. Chỉ số cơ thể quá hạn hiệu lực: hiển thị cảnh báo và gợi ý đo lại, nhưng vẫn tiếp tục (BR-27).
9a. Kết quả không đạt kiểm tra: yêu cầu AI Service sinh lại (quay lại bước 7), tối đa N lần; vượt quá thì báo lỗi và không lưu (BR-18).
11a. Member có PT: kế hoạch chuyển `PENDING_REVIEW` và Trainer được thông báo (FR-NOTI-07); kế hoạch cũ vẫn `ACTIVE` cho đến khi kế hoạch mới được duyệt.
E1. AI Service không phản hồi (timeout): báo lỗi và cho phép Member thử lại sau.

### 3.4.5. UC-PLAN-07 – Duyệt kế hoạch do AI gợi ý

::tcap Bảng 3.18. Đặc tả UC-PLAN-07
::widths 24,76
| Mục | Nội dung |
|-----|----------|
| Actor chính | Trainer |
| Mô tả | Trainer xem xét, điều chỉnh và duyệt kế hoạch do AI sinh cho Member mình phụ trách trước khi kế hoạch được áp dụng. |
| Yêu cầu liên quan | FR-PLAN-06, 07, BR-05, 16, 22, 25, 28 |
| Tiền điều kiện | (1) Trainer có `TrainerAssignment` còn hiệu lực với Member. (2) Có `WorkoutPlan` ở trạng thái `PENDING_REVIEW`. |
| Hậu điều kiện – thành công | Kế hoạch chuyển `ACTIVE` kèm người duyệt và thời điểm duyệt; kế hoạch cũ chuyển `ARCHIVED`; Member được thông báo. |
| Hậu điều kiện – từ chối | Kế hoạch chuyển `ARCHIVED` kèm lý do; Member được thông báo. |

#### Luồng sự kiện chính

1. Trainer mở danh sách kế hoạch chờ duyệt trên Trainer Portal (Web).
2. Trainer chọn một kế hoạch; hệ thống hiển thị hồ sơ tập luyện, đánh giá thể trạng, lịch cố định (ngày nghỉ cố định ở trạng thái khóa), bài tập từng buổi và thời lượng ước lượng mỗi buổi.
3. Trainer điều chỉnh nếu cần: thay bài; sửa set, rep, thời gian nghỉ; đổi ngày tập hoặc kiểu lịch.
4. Hệ thống kiểm tra từng thay đổi: BR-22, BR-25 là ràng buộc cứng (vi phạm thì chặn lưu); BR-16, BR-28 là cảnh báo (phải nhập `overrideReason` để giữ bài); vượt `maxSessionMinutes` chỉ cảnh báo.
5. Trainer chọn "Duyệt".
6. Hệ thống chuyển kế hoạch sang `ACTIVE`, chuyển kế hoạch cũ sang `ARCHIVED`, thông báo Member và sinh `WorkoutSession`.

#### Luồng thay thế và ngoại lệ

3a. Trainer đổi kiểu lịch: hệ thống xếp lại ngày tập theo BR-22; Trainer tự chọn bài cho các buổi mới hoặc yêu cầu AI gợi ý lại từng buổi.
4a. Thay đổi vi phạm ngày nghỉ cố định hoặc BR-22: không cho lưu và hiển thị lý do.
4b. Trainer chọn bài chống chỉ định hoặc vượt mức va đập: hệ thống cảnh báo; Trainer nhập lý do để giữ bài hoặc hủy thay đổi.
5a. Trainer chọn "Từ chối": nhập lý do; Trainer có thể soạn kế hoạch thay thế (UC-PLAN-06) hoặc Member yêu cầu sinh lại.
E1. `TrainerAssignment` hết hiệu lực khi kế hoạch còn chờ duyệt: kế hoạch được chuyển cho Member tự xác nhận áp dụng kèm tuyên bố miễn trừ.

### 3.4.6. UC-PLAN-10 – Đổi bài tập trong buổi

::tcap Bảng 3.19. Đặc tả UC-PLAN-10
::widths 24,76
| Mục | Nội dung |
|-----|----------|
| Actor chính | Member |
| Mô tả | Khi không thực hiện được bài gốc (thiết bị hỏng hoặc đang có người dùng), Member đổi sang bài có chung nhóm cơ chính; việc đổi chỉ áp dụng cho buổi tập đó. |
| Yêu cầu liên quan | FR-PLAN-16, FR-PLAN-10, BR-11, 16, 17, 20, 28, 31 |
| Tiền điều kiện | (1) Buổi tự tập hôm nay ở trạng thái `PLANNED`. (2) Bài cần đổi chưa có `WorkoutLog`. |
| Hậu điều kiện – thành công | `WorkoutSessionExercise` được cập nhật bài mới, `isSwapped = true`, `swapReason` (nếu có), vẫn giữ tham chiếu tới `WorkoutPlanExercise` gốc. `WorkoutPlan` không thay đổi. |

#### Luồng sự kiện chính

1. Member mở buổi tập hôm nay, chọn bài cần đổi và chọn "Đổi bài".
2. Hệ thống lập danh sách bài thay thế theo BR-17, dùng `BodyAssessment` mới nhất.
3. Hệ thống hiển thị danh sách đã sắp xếp, kèm nhóm cơ và video hướng dẫn từng bài.
4. Member chọn một bài; có thể chọn lý do đổi (không bắt buộc).
5. Hệ thống cập nhật bài trong buổi; bài mới kế thừa số set, khoảng rep và thời gian nghỉ của bài gốc (BR-20).
6. Hệ thống hiển thị buổi tập đã cập nhật; gợi ý tăng mức tạ cho bài mới tính theo lịch sử của chính bài đó.

#### Luồng thay thế và ngoại lệ

1a. Bài đã có `WorkoutLog`: không cho đổi.
1b. Buổi tập có PT: không cho Member đổi, hiển thị "Liên hệ PT để điều chỉnh".
2a. Không có bài thay thế phù hợp: thông báo cho Member; Member có thể bỏ qua bài này trong buổi.
A1. Khôi phục bài gốc: khi bài thay thế chưa có `WorkoutLog`, Member chọn "Khôi phục"; hệ thống đặt lại bài gốc và `isSwapped = false`.
A2. Đổi lần nữa: danh sách bài thay thế luôn được tính theo bài gốc, không theo bài đang thay thế, để tránh trôi dần sang nhóm cơ khác.

### 3.4.7. UC-PLAN-12 – Xử lý chuyên cần cuối ngày

::tcap Bảng 3.20. Đặc tả UC-PLAN-12
::widths 24,76
| Mục | Nội dung |
|-----|----------|
| Actor chính | Scheduler |
| Mô tả | Cuối mỗi ngày, hệ thống xác định trạng thái các buổi tập trong ngày, lùi lịch trong tuần khi Member bỏ lỡ buổi và gửi nhắc nhở theo 3 mức. |
| Yêu cầu liên quan | FR-PLAN-11, 12, FR-NOTI-06, 07, BR-04, 08 → 10, 12 → 15; Phụ lục B, D, E của đặc tả |
| Tiền điều kiện | Đã đến giờ chạy cấu hình (sau giờ đóng cửa). |
| Hậu điều kiện | (1) Mọi `WorkoutSession` có `scheduledDate` là hôm nay đã rời trạng thái `PLANNED` hoặc đã được lùi sang ngày khác. (2) `missedStreak` được cập nhật. (3) Các thông báo cần thiết đã được gửi. (4) Tác vụ được ghi log. |

#### Luồng sự kiện chính (lặp cho từng Member có `Membership` `ACTIVE`)

1. Scheduler kích hoạt tác vụ.
2. Hệ thống lấy các `WorkoutSession` ở trạng thái `PLANNED` có `scheduledDate` là hôm nay.
3. Với buổi tự tập: Member có `CheckIn` trong ngày → buổi chuyển `ATTENDED`, `missedStreak = 0` (BR-10).
4. Với buổi có PT: buổi đã được Trainer xác nhận trong ngày (UC-PLAN-11) thì đã ở trạng thái `ATTENDED`.
5. Hệ thống kiểm tra điều kiện nhắc mức 3 (7 ngày liên tiếp không có `CheckIn`), độc lập với lịch tập.
6. Hệ thống ghi log kết quả xử lý của Member.

#### Luồng thay thế và ngoại lệ

2a. Hôm nay không có buổi tập: chuyển sang bước 5.
3a. Buổi tự tập không có `CheckIn` và trong tuần còn ngày tập phía sau: lùi lịch theo Phụ lục D (buổi cũ `RESCHEDULED`, tạo buổi mới, buổi cuối tuần `SKIPPED`); `missedStreak` + 1; gửi nhắc mức 1 (kèm lịch tuần mới) hoặc mức 2 nếu `missedStreak` ≥ 2 (tối đa 1 lần/tuần, kèm đề xuất lịch mới nếu thỏa BR-08); thông báo Trainer phụ trách nếu có.
3b. Buổi tự tập không có `CheckIn` và không còn ngày tập phía sau: buổi chuyển `MISSED`, `missedStreak` + 1, gửi nhắc nhở như 3a (BR-13).
4a. Buổi có PT vẫn ở `PLANNED` (Trainer chưa xác nhận): buổi chuyển `MISSED`, xử lý theo BR-04, BR-14; `missedStreak` + 1.
5a. Thỏa điều kiện mức 3 và chưa gửi trong chuỗi hiện tại: gửi nhắc mức 3 kèm đề xuất tạo kế hoạch mới.
E1. Lỗi khi xử lý một Member: ghi log lỗi, tiếp tục với Member khác, thử lại ở lần chạy kế tiếp. Tác vụ idempotent: chỉ xử lý các buổi còn `PLANNED`.

### 3.4.8. UC-BODY-09 – So sánh ảnh tiến trình bằng AI

::tcap Bảng 3.21. Đặc tả UC-BODY-09
::widths 24,76
| Mục | Nội dung |
|-----|----------|
| Actor chính | Member |
| Actor phụ | AI Service |
| Mô tả | Sau mỗi 3 tuần, Member chụp ảnh mới; AI so sánh với ảnh trước đó và đưa ra nhận xét chủ yếu mang tính động viên về quá trình thay đổi. |
| Yêu cầu liên quan | FR-BODY-12 → 14, NFR-03, NFR-04 |
| Tiền điều kiện | (1) Member đã có ít nhất một `ProgressPhoto` chụp cách hiện tại ≥ 3 tuần, cùng góc chụp (`FRONT` / `SIDE` / `BACK`). (2) Member đã đồng ý gửi ảnh cho AI xử lý. |
| Hậu điều kiện – thành công | Một `PhotoComparison` được lưu (hai ảnh được so sánh, nội dung nhận xét, thời điểm tạo). Mặc định chỉ Member xem được; PT chỉ xem được khi cả hai ảnh đều đã được chia sẻ. |
| Ràng buộc quyền riêng tư | Ảnh lưu trong storage mã hóa, chỉ truy cập qua URL ký có thời hạn; AI Service không lưu ảnh sau khi xử lý; Admin không có permission nào với `ProgressPhoto` và `PhotoComparison`. |

#### Luồng sự kiện chính

1. Scheduler gửi nhắc chụp ảnh mới khi đã đủ 3 tuần kể từ ảnh gần nhất (UC-NOTI-03).
2. Member mở nhắc nhở, chụp hoặc tải ảnh lên và chọn góc chụp; hệ thống hiển thị hướng dẫn tư thế và ánh sáng.
3. Hệ thống lưu `ProgressPhoto` ở chế độ riêng tư (UC-BODY-08).
4. Hệ thống đề xuất ảnh đối chiếu (ảnh gần nhất cùng góc chụp, cách ≥ 3 tuần); Member xác nhận hoặc chọn ảnh khác.
5. Ở lần sử dụng đầu tiên, Member xác nhận đồng ý gửi ảnh cho AI phân tích.
6. Backend gửi hai ảnh cùng bối cảnh cho AI Service: mục tiêu tập luyện, thay đổi cân nặng và % mỡ (nếu có), chuyên cần và streak giữa hai thời điểm.
7. AI Service trả về nhận xét.
8. Backend kiểm tra nội dung nhận xét theo nguyên tắc ngôn từ trung tính, không gắn nhãn ngoại hình (NFR-04), lưu `PhotoComparison` và hiển thị hai ảnh cạnh nhau kèm nhận xét và tuyên bố miễn trừ.

#### Luồng thay thế và ngoại lệ

2a. Member bỏ qua nhắc nhở: hệ thống nhắc lại một lần sau 3 ngày.
4a. Chưa có ảnh đủ điều kiện đối chiếu: chỉ lưu ảnh, không so sánh.
5a. Member không đồng ý gửi ảnh cho AI: chỉ hiển thị hai ảnh cạnh nhau, không có nhận xét AI.
7a. Ảnh không hợp lệ (không có người, quá tối, sai góc): yêu cầu Member chụp lại.
E1. AI Service lỗi hoặc timeout: ảnh vẫn được lưu; Member có thể yêu cầu so sánh lại sau.

### 3.4.9. UC-EXE-03 – Đăng bài tập

::tcap Bảng 3.22. Đặc tả UC-EXE-03
::widths 24,76
| Mục | Nội dung |
|-----|----------|
| Actor chính | Trainer, Admin |
| Mô tả | Người đăng đưa một bài tập mới vào thư viện. Trainer là người đăng chủ yếu; bài của Trainer phải qua bước duyệt (UC-EXE-04) mới được công khai. Admin cũng được đăng bài và bài của Admin được công khai ngay. |
| Yêu cầu liên quan | FR-EXE-03, 05 → 10, BR-11, BR-35 |
| Tiền điều kiện | Người đăng đã đăng nhập với permission `exercise:create` (Trainer trên Trainer Portal, Admin trên Web Admin). |
| Hậu điều kiện – Trainer đăng | `Exercise` được lưu với `createdById` là Trainer và `status = PENDING_REVIEW` (gửi duyệt) hoặc `DRAFT` (lưu nháp). Khi gửi duyệt, Admin nhận thông báo có bài chờ duyệt. |
| Hậu điều kiện – Admin đăng | `Exercise` được lưu với `status = PUBLISHED`, `reviewedById` là chính Admin; bài xuất hiện ngay trong thư viện và tập bài ứng viên (BR-11). |
| Hậu điều kiện – thất bại | Không lưu bài tập. |

#### Luồng sự kiện chính

1. Người đăng chọn "Thêm bài tập".
2. Hệ thống hiển thị biểu mẫu; danh mục nhóm cơ, thiết bị và vùng cơ thể được lấy từ dữ liệu hệ thống (thiết bị đã gỡ khỏi danh mục không hiển thị).
3. Người đăng nhập tên, mô tả kỹ thuật, `category`, `mechanic`, `difficulty` và `impactLevel` (FR-EXE-10).
4. Người đăng gắn nhóm cơ chính và phụ (ít nhất một nhóm `PRIMARY`), thiết bị cần dùng (không gắn là bài bodyweight) và vùng chống chỉ định (FR-EXE-05 → 07).
5. Người đăng tải video lên hoặc gắn liên kết YouTube (FR-EXE-09).
6. Người đăng chọn "Gửi duyệt" (Trainer) hoặc "Đăng" (Admin).
7. Hệ thống kiểm tra trường bắt buộc, định dạng video và trùng tên với bài đã có.
8. Với Trainer: hệ thống lưu bài ở trạng thái `PENDING_REVIEW`, ghi `submittedAt` và thông báo Admin.
9. Với Admin: hệ thống lưu bài ở trạng thái `PUBLISHED`, ghi `reviewedById`, `reviewedAt`.
10. Hệ thống hiển thị bài vừa đăng kèm trạng thái hiện tại.

#### Luồng thay thế và ngoại lệ

6a. Trainer chọn "Lưu nháp": hệ thống lưu bài ở trạng thái `DRAFT`, chưa gửi Admin; Trainer tiếp tục soạn và gửi duyệt sau (UC-EXE-05).
7a. Thiếu trường bắt buộc hoặc chưa có nhóm cơ `PRIMARY`: báo lỗi tại trường tương ứng, không lưu.
7b. Tên trùng với bài đã có: cảnh báo kèm liên kết tới bài trùng; người đăng xác nhận vẫn đăng hoặc hủy.
7c. Video sai định dạng, vượt dung lượng hoặc liên kết YouTube không hợp lệ: báo lỗi, người đăng tải lại.
E1. Tải video bị gián đoạn: dữ liệu đã nhập được giữ lại, người đăng tải lại video.

### 3.4.10. UC-EXE-04 – Duyệt bài tập

::tcap Bảng 3.23. Đặc tả UC-EXE-04
::widths 24,76
| Mục | Nội dung |
|-----|----------|
| Actor chính | Admin |
| Mô tả | Admin xem xét bài tập do Trainer gửi duyệt và quyết định công khai hoặc trả lại kèm lý do, bảo đảm dữ liệu bài tập đúng trước khi được dùng để sinh kế hoạch. |
| Yêu cầu liên quan | FR-EXE-08, BR-11, BR-16, BR-28, BR-35 |
| Tiền điều kiện | (1) Có ít nhất một `Exercise` ở trạng thái `PENDING_REVIEW`. (2) Admin có permission `exercise:approve`. |
| Hậu điều kiện – duyệt | Bài chuyển `PUBLISHED`, lưu `reviewedById`, `reviewedAt`; Trainer nhận thông báo; bài xuất hiện trong thư viện và tập bài ứng viên. |
| Hậu điều kiện – từ chối | Bài trở về `DRAFT`, lưu `reviewNote`; Trainer nhận thông báo kèm lý do. |

#### Luồng sự kiện chính

1. Admin mở danh sách "Bài tập chờ duyệt", sắp xếp theo `submittedAt` (cũ nhất trước).
2. Admin chọn một bài; hệ thống hiển thị đầy đủ thông tin, video, người đăng và cảnh báo trùng tên (nếu có).
3. Admin đối chiếu kỹ thuật, nhóm cơ chính/phụ, thiết bị, vùng chống chỉ định và mức va đập. Đây là các thuộc tính đầu vào của BR-11, BR-16, BR-28 nên sai sót sẽ ảnh hưởng trực tiếp tới kế hoạch của Member.
4. Admin chọn "Duyệt".
5. Hệ thống chuyển bài sang `PUBLISHED`, lưu người duyệt và thời điểm duyệt.
6. Hệ thống thông báo Trainer rằng bài đã được công khai.

#### Luồng thay thế và ngoại lệ

3a. Admin chỉnh sửa nhỏ (chính tả, diễn đạt) trước khi duyệt; hệ thống lưu thay đổi cùng người sửa.
4a. Admin chọn "Từ chối": bắt buộc nhập lý do; hệ thống chuyển bài về `DRAFT`, lưu `reviewNote` và thông báo Trainer kèm lý do. Trainer sửa và gửi lại qua UC-EXE-05.
E1. Bài không còn ở trạng thái `PENDING_REVIEW` khi Admin thao tác (Trainer đã thu hồi): hệ thống báo bài đã thay đổi trạng thái và không cho duyệt.

### 3.4.11. UC-CHK-07 – Xem danh sách hội viên vắng tập

::tcap Bảng 3.24. Đặc tả UC-CHK-07
::widths 24,76
| Mục | Nội dung |
|-----|----------|
| Actor chính | Admin |
| Mô tả | Admin xem danh sách hội viên đang có gói hiệu lực nhưng đã vắng tập từ 7 hoặc từ 14 ngày, để chủ động động viên quay lại tập trước khi hội viên bỏ hẳn và không gia hạn. |
| Yêu cầu liên quan | FR-CHK-07, BR-09, BR-36, BR-37 |
| Tiền điều kiện | Admin đã đăng nhập Web Admin và có permission `member:absence:read`. |
| Hậu điều kiện | Danh sách được hiển thị theo ngưỡng đã chọn; không có dữ liệu nào bị thay đổi. |

#### Luồng sự kiện chính

1. Admin mở chức năng "Hội viên vắng tập".
2. Admin chọn ngưỡng: vắng từ 7 ngày (mặc định) hoặc vắng từ 14 ngày; có thể lọc thêm theo PT phụ trách hoặc gói tập.
3. Hệ thống tính số ngày vắng của từng Member có `Membership` `ACTIVE` theo BR-36.
4. Hệ thống trả về các Member có số ngày vắng ≥ ngưỡng, chia hai nhóm "Vắng 7–13 ngày" và "Vắng từ 14 ngày", sắp xếp theo số ngày vắng giảm dần.
5. Mỗi dòng hiển thị: họ tên, số điện thoại, lần check-in gần nhất, số ngày vắng, gói tập và ngày hết hạn, PT phụ trách, trạng thái nhắc tự động mức 3, lần động viên gần nhất (thời điểm, người gửi).
6. Admin xem chi tiết lịch sử check-in và chuyên cần của một Member nếu cần.
7. Điểm mở rộng: Admin chọn hội viên và gửi động viên (UC-NOTI-04).

#### Luồng thay thế và ngoại lệ

4a. Không có Member nào thỏa ngưỡng: hiển thị "Không có hội viên vắng tập từ N ngày".
5a. Member đã nhận động viên trong 7 ngày gần nhất (BR-37): dòng được đánh dấu và không chọn được để gửi.
A1. Member check-in trở lại: tự động rời khỏi danh sách ở lần tải kế tiếp.
A2. Gói của Member hết hạn hoặc chuyển bảo lưu: Member không còn thuộc danh sách (BR-36); việc nhắc gia hạn thuộc FR-NOTI-01.

### 3.4.12. UC-NOTI-04 – Gửi thông báo động viên

::tcap Bảng 3.25. Đặc tả UC-NOTI-04
::widths 24,76
| Mục | Nội dung |
|-----|----------|
| Actor chính | Admin |
| Mô tả | Từ danh sách hội viên vắng tập, Admin gửi thông báo động viên tới một hoặc nhiều Member, có thể báo kèm PT phụ trách. |
| Yêu cầu liên quan | FR-NOTI-08, BR-37, NFR-04 |
| Tiền điều kiện | Admin đang ở UC-CHK-07, có permission `notification:motivation:send` và đã chọn ít nhất một Member hợp lệ. |
| Hậu điều kiện – thành công | (1) Mỗi Member hợp lệ có một `Notification` (`type = MOTIVATION`, `senderId` là Admin) và nhận push notification. (2) PT phụ trách nhận thông báo nếu Admin chọn. (3) Cột "lần động viên gần nhất" trong danh sách được cập nhật. |

#### Luồng sự kiện chính

1. Admin chọn một hoặc nhiều Member trong danh sách và chọn "Gửi động viên".
2. Hệ thống đề xuất mẫu nội dung (`NotificationTemplate`) theo nhóm vắng: nhóm 7–13 ngày dùng lời nhắc nhẹ nhàng kèm lịch tập; nhóm từ 14 ngày dùng lời hỏi thăm, gợi ý điều chỉnh lịch hoặc tạo kế hoạch mới.
3. Admin chỉnh nội dung nếu cần; nội dung có thể dùng biến {tên hội viên}, {số ngày vắng}.
4. Admin chọn có báo cho PT phụ trách hay không.
5. Admin xem trước nội dung và xác nhận gửi.
6. Với từng Member, hệ thống kiểm tra BR-37, thay biến, tạo `Notification` và gửi push notification.
7. Hệ thống hiển thị kết quả: số Member đã gửi, số bị bỏ qua kèm lý do.

#### Luồng thay thế và ngoại lệ

3a. Nội dung trống hoặc vượt độ dài cho phép: báo lỗi, không gửi.
6a. Member đã nhận động viên trong 7 ngày (BR-37): bỏ qua Member đó và ghi lý do vào kết quả.
6b. Member tắt nhận push notification: thông báo chỉ được lưu trong app (UC-NOTI-01).
6c. Member không có PT phụ trách: bỏ qua bước báo PT.
E1. Dịch vụ push lỗi: thông báo vẫn được lưu trong app; hệ thống gửi lại push ở lần thử kế tiếp.

# Chương 4. Sơ đồ phân tích

## 4.1. Cơ sở phân tích

### 4.1.1. Tổ chức sơ đồ Use Case

Với 96 Use Case, một sơ đồ duy nhất sẽ không đọc được. Sơ đồ Use Case vì vậy được tổ chức theo hai mức:

- **Sơ đồ tổng quát:** mỗi module là một Use Case gộp, thể hiện tác nhân nào tham gia module nào (khớp ma trận tại Bảng 2.6).
- **Sơ đồ phân rã:** mỗi sơ đồ bao một hoặc hai module có liên hệ nghiệp vụ, thể hiện đầy đủ Use Case và các quan hệ «include» / «extend».

::tcap Bảng 4.1. Ký hiệu sử dụng trong sơ đồ Use Case
::widths 30,70
| Ký hiệu | Ý nghĩa |
|---------|---------|
| Đường liền (association) | Tác nhân tham gia Use Case |
| Mũi tên tam giác rỗng | Tổng quát hóa tác nhân (`Member`, `Trainer`, `Admin` → `User`) |
| Mũi tên nét đứt «include» | Use Case gốc luôn gọi Use Case con (chiều mũi tên: gốc → con) |
| Mũi tên nét đứt «extend» | Use Case mở rộng chèn vào Use Case gốc khi thỏa điều kiện (chiều mũi tên: mở rộng → gốc) |
| Khung chữ nhật | Ranh giới hệ thống / phân hệ |
| «system», «time», «abstract» | Stereotype của tác nhân hệ thống ngoài, tác nhân thời gian, tác nhân trừu tượng |

### 4.1.2. Lựa chọn luồng cho sơ đồ tuần tự và sơ đồ hoạt động

Năm luồng nghiệp vụ được biểu diễn chi tiết (bản 1.1 bổ sung hai luồng cuối). Mỗi luồng dùng loại sơ đồ phù hợp với bản chất của nó:

::tcap Bảng 4.2. Các luồng được biểu diễn chi tiết
::widths 24,18,58
| Luồng | Loại sơ đồ | Lý do lựa chọn |
|-------|-----------|----------------|
| UC-PLAN-03 Tạo kế hoạch tập luyện | Sequence | Phối hợp nhiều thành phần (quy tắc xếp lịch, đánh giá thể trạng, AI Service, bộ kiểm tra đầu ra) theo thứ tự chặt chẽ, có vòng lặp sinh lại và nhánh duyệt PT. |
| UC-PAY-01 Thanh toán trực tuyến | Sequence | Tích hợp hệ thống ngoài với hai kênh bất đồng bộ (IPN server-to-server và return URL), yêu cầu xác thực chữ ký và xử lý idempotent. |
| UC-PLAN-12 Xử lý chuyên cần cuối ngày | Activity | Không có nhiều đối tượng trao đổi thông điệp, nhưng có nhiều nhánh quyết định lồng nhau (buổi PT / tự tập, có / không check-in, còn / hết ngày tập) và vòng lặp theo Member. |
| UC-CHK-07 và UC-NOTI-04 Hội viên vắng tập, gửi động viên | Sequence | Thể hiện cách tính số ngày vắng từ dữ liệu `CheckIn` và việc kiểm tra giới hạn tần suất cho từng Member khi gửi hàng loạt. |
| UC-EXE-03 và UC-EXE-04 Đăng và duyệt bài tập | Activity (có làn) | Quy trình đi qua nhiều vai trò (người đăng, hệ thống, Admin duyệt) với vòng lặp từ chối – sửa – gửi lại; làn (swimlane) thể hiện rõ trách nhiệm của từng vai trò. |

### 4.1.3. Lớp phân tích trong sơ đồ tuần tự

Sơ đồ tuần tự sử dụng mẫu **Entity – Control – Boundary** (Jacobson) để giữ ở mức phân tích, chưa phụ thuộc công nghệ:

- **Boundary** (`:MobileApp`, `:WebAdmin`): giao diện tương tác với tác nhân.
- **Control** (`:WorkoutPlanService`, `:SplitSchedulingService`, `:BodyAssessmentService`, `:PlanValidator`, `:PaymentService`, `:MembershipService`, `:AttendanceService`, `:NotificationService`): điều phối nghiệp vụ, hiện thực các quy tắc BR.
- **Entity** (`:WorkoutPlan`…): dữ liệu nghiệp vụ bền vững.

Tên các lớp phân tích này được giữ nguyên khi chuyển sang Class Diagram chi tiết ở giai đoạn thiết kế, bảo đảm tính truy vết giữa phân tích và thiết kế.

## 4.2. Sơ đồ Use Case

![Hình 4.1. Sơ đồ Use Case tổng quát](uml/UC_TongQuat.png)

Sơ đồ tổng quát cho thấy Member và Admin là hai tác nhân có phạm vi rộng nhất, còn AI Service chỉ tham gia hai module BODY và PLAN. Scheduler khởi xướng các Use Case định kỳ của PKG, PLAN và NOTI.

![Hình 4.2. Sơ đồ Use Case phân rã – AUTH và LAND](uml/UC_AUTH_LAND.png)

Các Use Case xác thực được gắn với tác nhân trừu tượng `User` nên Member, Trainer và Admin cùng thừa hưởng. Xác thực OTP là hành vi bắt buộc dùng chung của đăng ký và khôi phục mật khẩu, nên được tách thành Use Case «include».

![Hình 4.3. Sơ đồ Use Case phân rã – PKG và PAY](uml/UC_PKG_PAY.png)

Thanh toán trực tuyến là Use Case «extend» của Đăng ký gói tập và Gia hạn gói tập, vì Member có thể thanh toán tại quầy thay vì thanh toán online.

![Hình 4.4. Sơ đồ Use Case phân rã – CHK](uml/UC_CHK.png)

Ba cách check-in (khuôn mặt, QR, thủ công) cùng «include» Kiểm tra hiệu lực hội viên, bảo đảm quy tắc FR-CHK-03 được áp dụng thống nhất trên mọi kênh. UC-CHK-07 dùng chính dữ liệu `CheckIn` để lập danh sách hội viên vắng tập; từ danh sách này Admin gửi động viên qua UC-NOTI-04, quan hệ «extend» vì việc gửi chỉ diễn ra khi Admin chọn hội viên.

![Hình 4.5. Sơ đồ Use Case phân rã – BODY](uml/UC_BODY.png)

Mọi con đường đưa chỉ số cơ thể vào hệ thống (CSV, nhập tay, đọc ảnh phiếu) đều «include» Đánh giá thể trạng, nên `BodyAssessment` luôn được cập nhật theo dữ liệu mới nhất.

![Hình 4.6. Sơ đồ Use Case phân rã – PLAN](uml/UC_PLAN.png)

Module PLAN có số Use Case lớn nhất và là nơi duy nhất có đủ bốn loại tác nhân: Member, Trainer, AI Service và Scheduler.

![Hình 4.7. Sơ đồ Use Case phân rã – APPT và EXE](uml/UC_APPT_EXE.png)

Trong EXE, Trainer và Admin cùng tham gia UC-EXE-03 Đăng bài tập, nhưng chỉ Admin có UC-EXE-04 Duyệt bài tập. Hai Use Case không nối bằng «include» hay «extend» vì việc duyệt là một phiên làm việc riêng của Admin, diễn ra sau và độc lập với phiên đăng bài của Trainer.

![Hình 4.8. Sơ đồ Use Case phân rã – CHAT và NOTI](uml/UC_CHAT_NOTI.png)

![Hình 4.9. Sơ đồ Use Case phân rã – ADM và RPT](uml/UC_ADM_RPT.png)

\landscape

## 4.3. Sơ đồ tuần tự

### 4.3.1. UC-PLAN-03 – Tạo kế hoạch tập luyện

![Hình 4.10 (a). Sơ đồ tuần tự UC-PLAN-03 – phần 1: xác định lịch cố định](uml/SEQ_UC_PLAN_03.png 0.86)

![Hình 4.10 (b). Sơ đồ tuần tự UC-PLAN-03 – phần 2: chọn bài và lưu kế hoạch](uml/SEQ_UC_PLAN_03_001.png)

\portrait

Điểm thiết kế quan trọng của luồng tạo kế hoạch (Hình 4.10) là **phân tách trách nhiệm giữa quy tắc và AI**. Ở phần 1, `SplitSchedulingService` xác định kiểu lịch và cách xếp ngày bằng quy tắc tất định (bước 6 – 15), sau đó backend lọc tập bài ứng viên theo đánh giá thể trạng (bước 16 – 18). Ở phần 2, AI Service chỉ chọn bài trong tập ứng viên đã lọc, và mọi đầu ra đều đi qua `PlanValidator` trước khi được lưu; vòng lặp sinh lại có giới hạn số lần theo BR-18, nên hệ thống không phụ thuộc hoàn toàn vào độ tin cậy của AI. Fragment `break` ở phần 1 thể hiện việc kết thúc luồng sớm khi mục tiêu yêu cầu PT soạn kế hoạch (BR-24).

### 4.3.2. UC-PAY-01 – Thanh toán trực tuyến

Sơ đồ tách ba giai đoạn: khởi tạo giao dịch (phần 1), nhận IPN server-to-server và trở về ứng dụng (phần 2). Trạng thái `Payment` chỉ được thay đổi bởi IPN đã xác thực chữ ký, không bởi return URL, vì return URL đi qua thiết bị người dùng và có thể bị giả mạo. Nhánh "IPN lặp" bảo đảm tính idempotent (FR-PAY-08); nhánh "Membership đã CANCELLED" xử lý trường hợp tiền về sau khi gói đã tự hủy theo BR-02.

![Hình 4.11 (a). Sơ đồ tuần tự UC-PAY-01 – phần 1: khởi tạo giao dịch](uml/SEQ_UC_PAY_01.png)

![Hình 4.11 (b). Sơ đồ tuần tự UC-PAY-01 – phần 2: IPN và trở về ứng dụng](uml/SEQ_UC_PAY_01_001.png)

### 4.3.3. UC-CHK-07 và UC-NOTI-04 – Hội viên vắng tập và gửi động viên

Sơ đồ gồm hai phiên liên tiếp của Admin. Ở phiên xem danh sách, `AttendanceService` tính số ngày vắng theo BR-36 ngay khi truy vấn thay vì lưu sẵn, vì giá trị này thay đổi mỗi ngày và mỗi lần check-in; danh sách vì vậy luôn phản ánh đúng dữ liệu `CheckIn` mới nhất. Ở phiên gửi động viên, `NotificationService` kiểm tra BR-37 riêng cho từng Member trong vòng lặp, nên một lần gửi hàng loạt vẫn không làm Member nào nhận quá một thông báo động viên trong 7 ngày; kết quả trả về nêu rõ Member nào bị bỏ qua và vì sao.

![Hình 4.12. Sơ đồ tuần tự UC-CHK-07 và UC-NOTI-04](uml/SEQ_UC_CHK_07.png)

## 4.4. Sơ đồ hoạt động

### 4.4.1. UC-PLAN-12 – Xử lý chuyên cần cuối ngày

![Hình 4.13. Sơ đồ hoạt động UC-PLAN-12 Xử lý chuyên cần cuối ngày](uml/ACT_UC_PLAN_12.png)

Sơ đồ thể hiện thuật toán lùi lịch trong tuần (Phụ lục D của đặc tả) như một khối con, cùng cơ chế nhắc nhở 3 mức. Hai nhánh bỏ lỡ (buổi PT và buổi tự tập) hội tụ về một điểm cập nhật `missedStreak` duy nhất, bảo đảm bộ đếm được xử lý thống nhất theo BR-09. Bước kiểm tra mức 3 đặt ngoài khối xử lý buổi tập, nên vẫn chạy cả với Member không có lịch tập hôm nay.

### 4.4.2. UC-EXE-03 và UC-EXE-04 – Đăng và duyệt bài tập

Sơ đồ dùng ba làn: người đăng (Trainer hoặc Admin), hệ thống và Admin trong vai trò người duyệt. Ngay sau bước kiểm tra dữ liệu, luồng tách theo vai trò người đăng: bài của Admin được công khai ngay, còn bài của Trainer đi vào vòng lặp gửi duyệt – xem xét – từ chối – sửa cho tới khi được duyệt (BR-35). Hai nhánh hội tụ tại một điểm kết thúc chung, nơi bài được đưa vào thư viện và tập bài ứng viên, nên chỉ có một con đường để bài tập trở thành dữ liệu đầu vào của kế hoạch.

\landscape

![Hình 4.14. Sơ đồ hoạt động UC-EXE-03 và UC-EXE-04 Đăng và duyệt bài tập](uml/ACT_UC_EXE_03_04.png)

\portrait

# Phụ lục A. Mã nguồn PlantUML

Toàn bộ sơ đồ trong tài liệu được viết bằng PlantUML để có thể chỉnh sửa và tái tạo. Khối định dạng tại mục A.1 là tùy chọn: chèn vào vị trí dòng chú thích `' Khối định dạng` của mỗi sơ đồ để có cùng giao diện như trong tài liệu; bỏ qua khối này sơ đồ vẫn hiển thị đúng nội dung.

## A.1. Khối định dạng dùng chung

```
skinparam defaultFontName "DejaVu Sans"
skinparam defaultFontSize 12
skinparam shadowing false
skinparam dpi 200
skinparam ArrowColor #333333
skinparam packageStyle rectangle
skinparam usecase {
  BackgroundColor #F3F7FD
  BorderColor #2F5496
}
skinparam actor {
  BorderColor #222222
  BackgroundColor #FFFFFF
}
skinparam rectangle {
  BorderColor #2F5496
}
skinparam note {
  BackgroundColor #FFFDE7
  BorderColor #999999
}
```

## A.2. Sơ đồ tác nhân (Hình 2.1)

```
@startuml Actors_GymSystem
' Khối định dạng: xem Phụ lục A.1 (tùy chọn)
title Sơ đồ tác nhân – Hệ thống quản lý phòng gym

package "Tác nhân con người" {
  actor "Guest\n(Khách vãng lai)" as Guest
  actor "User\n(Người dùng đã xác thực)" as User <<abstract>>
  actor "Member\n(Hội viên)" as Member
  actor "Trainer\n(Huấn luyện viên)" as Trainer
  actor "Admin\n(Chủ phòng gym)" as Admin
}

package "Tác nhân hệ thống ngoài" {
  actor "AI Service" as AI <<system>>
  actor "Payment Gateway\n(VNPay / MoMo)" as PGW <<system>>
}

package "Tác nhân thời gian" {
  actor "Scheduler" as SCH <<time>>
}

Member  -up-|> User
Trainer -up-|> User
Admin   -up-|> User
Guest -[hidden]right- User
AI -[hidden]down- PGW
PGW -[hidden]down- SCH

note top of User
  Sở hữu các Use Case chung:
  đăng nhập, đăng xuất,
  khôi phục mật khẩu,
  cập nhật hồ sơ, xem thông báo
end note

note bottom of Guest
  Sau khi đăng ký thành công
  trở thành Member
end note

note bottom of SCH
  Kích hoạt UC định kỳ: trạng thái gói,
  chuyên cần, lùi lịch, streak tuần,
  checkpoint, nhắc nhở
end note
@enduml
```

## A.3. Sơ đồ Use Case tổng quát (Hình 4.1)

```
@startuml UC_TongQuat
' Khối định dạng: xem Phụ lục A.1 (tùy chọn)
left to right direction
title Sơ đồ Use Case tổng quát – Hệ thống quản lý phòng gym

actor "Guest" as Guest
actor "User" as User <<abstract>>
actor "Member" as Member
actor "Trainer" as Trainer
actor "Admin" as Admin

actor "AI Service" as AI <<system>>
actor "Payment Gateway" as PGW <<system>>
actor "Scheduler" as SCH <<time>>

Member -|> User
Trainer -|> User
Admin -|> User

rectangle "Hệ thống quản lý phòng gym" {
  usecase "Xác thực và quản lý tài khoản\n(AUTH)" as M_AUTH
  usecase "Xem thông tin phòng gym\n(LAND)" as M_LAND
  usecase "Đăng ký và quản lý gói tập\n(PKG)" as M_PKG
  usecase "Thanh toán\n(PAY)" as M_PAY
  usecase "Check-in\n(CHK)" as M_CHK
  usecase "Chỉ số cơ thể và ảnh tiến trình\n(BODY)" as M_BODY
  usecase "Kế hoạch tập luyện và dinh dưỡng\n(PLAN)" as M_PLAN
  usecase "Lịch hẹn với PT\n(APPT)" as M_APPT
  usecase "Thư viện bài tập\n(EXE)" as M_EXE
  usecase "Nhắn tin Member – PT\n(CHAT)" as M_CHAT
  usecase "Thông báo\n(NOTI)" as M_NOTI
  usecase "Quản trị hệ thống\n(ADM)" as M_ADM
  usecase "Báo cáo thống kê\n(RPT)" as M_RPT
}

Guest -- M_LAND
Guest -- M_AUTH
User -- M_AUTH
User -- M_NOTI

Member -- M_PKG
Member -- M_PAY
Member -- M_CHK
Member -- M_BODY
Member -- M_PLAN
Member -- M_APPT
Member -- M_EXE
Member -- M_CHAT

Trainer -- M_BODY
Trainer -- M_PLAN
Trainer -- M_APPT
Trainer -- M_EXE
Trainer -- M_CHAT

Admin -- M_PKG
Admin -- M_PAY
Admin -- M_CHK
Admin -- M_BODY
Admin -- M_EXE
Admin -- M_CHAT
Admin -- M_ADM
Admin -- M_RPT

M_PAY -- PGW
M_BODY -- AI
M_PLAN -- AI
M_PKG -- SCH
M_PLAN -- SCH
M_NOTI -- SCH
@enduml
```

## A.4. Sơ đồ Use Case AUTH và LAND (Hình 4.2)

```
@startuml UC_AUTH_LAND
' Khối định dạng: xem Phụ lục A.1 (tùy chọn)
left to right direction
title Sơ đồ Use Case phân rã – AUTH và LAND

actor "Guest" as Guest
actor "User" as User <<abstract>>
actor "Member" as Member
actor "Trainer" as Trainer
actor "Admin" as Admin
Member -|> User
Trainer -|> User
Admin -|> User

rectangle "LAND – Landing Page" {
  usecase "UC-LAND-01\nXem thông tin phòng gym" as LAND01
  usecase "UC-LAND-02\nXem gói tập và bảng giá" as LAND02
  usecase "UC-LAND-03\nXem hồ sơ huấn luyện viên" as LAND03
  usecase "UC-LAND-04\nGửi yêu cầu tư vấn / tập thử" as LAND04
}

rectangle "AUTH – Xác thực và Tài khoản" {
  usecase "UC-AUTH-01\nĐăng ký tài khoản" as AUTH01
  usecase "UC-AUTH-02\nĐăng nhập" as AUTH02
  usecase "UC-AUTH-03\nĐăng xuất" as AUTH03
  usecase "UC-AUTH-04\nKhôi phục mật khẩu" as AUTH04
  usecase "UC-AUTH-05\nCập nhật hồ sơ cá nhân" as AUTH05
  usecase "UC-AUTH-06\nĐổi mật khẩu" as AUTH06
  usecase "UC-AUTH-07\nĐăng ký dữ liệu khuôn mặt" as AUTH07
  usecase "UC-AUTH-08\nXóa dữ liệu khuôn mặt" as AUTH08
  usecase "UC-AUTH-09\nXác thực OTP" as AUTH09
}

Guest -- LAND01
Guest -- LAND02
Guest -- LAND03
Guest -- LAND04
Guest -- AUTH01

User -- AUTH02
User -- AUTH03
User -- AUTH04
User -- AUTH05
User -- AUTH06

Member -- AUTH07
Member -- AUTH08

AUTH01 ..> AUTH09 : <<include>>
AUTH04 ..> AUTH09 : <<include>>
AUTH06 ..> AUTH02 : <<extend>>

note "Điều kiện extend: Trainer\nđăng nhập lần đầu (FR-AUTH-10)" as N1
AUTH06 .. N1
@enduml
```

## A.5. Sơ đồ Use Case PKG và PAY (Hình 4.3)

```
@startuml UC_PKG_PAY
' Khối định dạng: xem Phụ lục A.1 (tùy chọn)
left to right direction
title Sơ đồ Use Case phân rã – PKG và PAY

actor "Member" as Member
actor "Admin" as Admin
actor "Payment Gateway" as PGW <<system>>
actor "Scheduler" as SCH <<time>>

rectangle "PKG – Gói tập và Hội viên" {
  usecase "UC-PKG-01\nXem danh sách gói tập" as PKG01
  usecase "UC-PKG-02\nĐăng ký gói tập" as PKG02
  usecase "UC-PKG-03\nGia hạn gói tập" as PKG03
  usecase "UC-PKG-04\nXem gói hiện tại\nvà lịch sử đăng ký" as PKG04
  usecase "UC-PKG-05\nYêu cầu bảo lưu gói tập" as PKG05
  usecase "UC-PKG-06\nDuyệt yêu cầu bảo lưu" as PKG06
  usecase "UC-PKG-07\nQuản lý gói tập" as PKG07
  usecase "UC-PKG-08\nCập nhật trạng thái\nhội viên tự động" as PKG08
}

rectangle "PAY – Thanh toán" {
  usecase "UC-PAY-01\nThanh toán trực tuyến" as PAY01
  usecase "UC-PAY-02\nÁp dụng mã khuyến mãi" as PAY02
  usecase "UC-PAY-03\nXem lịch sử thanh toán\nvà hóa đơn" as PAY03
  usecase "UC-PAY-04\nGhi nhận thanh toán tại quầy" as PAY04
  usecase "UC-PAY-05\nTra cứu giao dịch" as PAY05
  usecase "UC-PAY-06\nHoàn tiền" as PAY06
}

Member -- PKG01
Member -- PKG02
Member -- PKG03
Member -- PKG04
Member -- PKG05
Member -- PAY01
Member -- PAY03

Admin -- PKG06
Admin -- PKG07
Admin -- PAY04
Admin -- PAY05
Admin -- PAY06

PAY01 -- PGW
PKG08 -- SCH

PAY01 ..> PKG02 : <<extend>>
PAY01 ..> PKG03 : <<extend>>
PAY02 ..> PAY01 : <<extend>>
@enduml
```

## A.6. Sơ đồ Use Case CHK (Hình 4.4)

```
@startuml UC_CHK
' Khối định dạng: xem Phụ lục A.1 (tùy chọn)
left to right direction
title Sơ đồ Use Case phân rã – CHK (Check-in và theo dõi vắng tập)

actor "Member" as Member
actor "Admin" as Admin

rectangle "CHK – Check-in" {
  usecase "UC-CHK-01\nCheck-in bằng khuôn mặt" as CHK01
  usecase "UC-CHK-02\nCheck-in bằng mã QR" as CHK02
  usecase "UC-CHK-03\nKiểm tra hiệu lực hội viên" as CHK03
  usecase "UC-CHK-04\nXem lịch sử check-in" as CHK04
  usecase "UC-CHK-05\nGiám sát check-in\nthời gian thực" as CHK05
  usecase "UC-CHK-06\nCheck-in thủ công" as CHK06
  usecase "UC-CHK-07\nXem danh sách\nhội viên vắng tập" as CHK07
}

rectangle "NOTI – Thông báo (liên quan)" {
  usecase "UC-NOTI-04\nGửi thông báo động viên" as NOTI04
}

Member -- CHK01
Member -- CHK02
Member -- CHK04
CHK05 -- Admin
CHK06 -- Admin
CHK07 -- Admin
Admin -- NOTI04

CHK01 ..> CHK03 : <<include>>
CHK02 ..> CHK03 : <<include>>
CHK06 ..> CHK03 : <<include>>
CHK02 ..> CHK01 : <<extend>>
NOTI04 ..> CHK07 : <<extend>>

note right of CHK02
  Điểm mở rộng: nhận diện
  khuôn mặt thất bại
end note

note right of NOTI04
  Điểm mở rộng: Admin chọn hội viên
  trong danh sách vắng ≥ 7 / ≥ 14 ngày
end note
@enduml
```

## A.7. Sơ đồ Use Case BODY (Hình 4.5)

```
@startuml UC_BODY
' Khối định dạng: xem Phụ lục A.1 (tùy chọn)
left to right direction
title Sơ đồ Use Case phân rã – BODY (Chỉ số cơ thể và Ảnh tiến trình)

actor "Member" as Member
actor "Trainer" as Trainer
actor "Admin" as Admin
actor "AI Service" as AI <<system>>

rectangle "BODY – Chỉ số cơ thể và Ảnh tiến trình" {
  usecase "UC-BODY-01\nNhập dữ liệu InBody\ntừ file CSV" as BODY01
  usecase "UC-BODY-02\nNhập chỉ số cơ thể thủ công" as BODY02
  usecase "UC-BODY-03\nƯớc lượng % mỡ\nbằng hình tham chiếu" as BODY03
  usecase "UC-BODY-04\nNhập chỉ số từ ảnh\nphiếu InBody" as BODY04
  usecase "UC-BODY-05\nGhi nhận cân nặng hằng tuần" as BODY05
  usecase "UC-BODY-06\nXem lịch sử chỉ số\nvà đánh giá thể trạng" as BODY06
  usecase "UC-BODY-07\nĐánh giá thể trạng" as BODY07
  usecase "UC-BODY-08\nQuản lý ảnh tiến trình" as BODY08
  usecase "UC-BODY-09\nSo sánh ảnh tiến trình\nbằng AI" as BODY09
  usecase "UC-BODY-10\nXem ảnh tiến trình\nđược chia sẻ" as BODY10
}

Member -- BODY02
Member -- BODY03
Member -- BODY04
Member -- BODY05
Member -- BODY06
Member -- BODY08
Member -- BODY09
Trainer -- BODY06
Trainer -- BODY10
Admin -- BODY01

BODY04 -- AI
BODY09 -- AI

BODY01 ..> BODY07 : <<include>>
BODY02 ..> BODY07 : <<include>>
BODY04 ..> BODY07 : <<include>>
BODY03 ..> BODY02 : <<extend>>
BODY09 ..> BODY08 : <<extend>>
@enduml
```

## A.8. Sơ đồ Use Case PLAN (Hình 4.6)

```
@startuml UC_PLAN
' Khối định dạng: xem Phụ lục A.1 (tùy chọn)
left to right direction
title Sơ đồ Use Case phân rã – PLAN (Kế hoạch tập luyện và dinh dưỡng)

actor "Member" as Member
actor "Trainer" as Trainer
actor "AI Service" as AI <<system>>
actor "Scheduler" as SCH <<time>>

rectangle "PLAN – Kế hoạch tập luyện và dinh dưỡng" {
  usecase "UC-PLAN-01\nKhai báo hồ sơ tập luyện" as PLAN01
  usecase "UC-PLAN-02\nKhai báo hồ sơ dinh dưỡng" as PLAN02
  usecase "UC-PLAN-03\nTạo kế hoạch tập luyện" as PLAN03
  usecase "UC-PLAN-04\nTạo kế hoạch dinh dưỡng" as PLAN04
  usecase "UC-PLAN-05\nĐiều chỉnh thực đơn\ntheo cân nặng" as PLAN05
  usecase "UC-PLAN-06\nSoạn kế hoạch cho Member" as PLAN06
  usecase "UC-PLAN-07\nDuyệt kế hoạch do AI gợi ý" as PLAN07
  usecase "UC-PLAN-08\nXem kế hoạch tập luyện\nvà dinh dưỡng" as PLAN08
  usecase "UC-PLAN-09\nGhi nhận kết quả tập" as PLAN09
  usecase "UC-PLAN-10\nĐổi bài tập trong buổi" as PLAN10
  usecase "UC-PLAN-11\nXác nhận hoàn thành\nbuổi tập có PT" as PLAN11
  usecase "UC-PLAN-12\nXử lý chuyên cần cuối ngày" as PLAN12
  usecase "UC-PLAN-13\nSinh lịch tập tuần\nvà chốt streak" as PLAN13
  usecase "UC-PLAN-14\nPhản hồi đề xuất\nlịch / kế hoạch mới" as PLAN14
  usecase "UC-PLAN-15\nYêu cầu tạo kế hoạch mới" as PLAN15
  usecase "UC-PLAN-16\nThực hiện checkpoint\nkế hoạch" as PLAN16
  usecase "UC-PLAN-17\nXem chuyên cần và streak" as PLAN17
  usecase "UC-PLAN-18\nTheo dõi Member phụ trách" as PLAN18
}

Member -- PLAN01
Member -- PLAN02
Member -- PLAN03
Member -- PLAN04
Member -- PLAN08
Member -- PLAN09
Member -- PLAN10
Member -- PLAN14
Member -- PLAN15
Member -- PLAN16
Member -- PLAN17

Trainer -- PLAN06
Trainer -- PLAN07
Trainer -- PLAN11
Trainer -- PLAN18

PLAN03 -- AI
PLAN04 -- AI
PLAN05 -- AI

PLAN05 -- SCH
PLAN12 -- SCH
PLAN13 -- SCH

PLAN15 ..> PLAN03 : <<include>>
@enduml
```

## A.9. Sơ đồ Use Case APPT và EXE (Hình 4.7)

```
@startuml UC_APPT_EXE
' Khối định dạng: xem Phụ lục A.1 (tùy chọn)
left to right direction
title Sơ đồ Use Case phân rã – APPT và EXE

actor "Member" as Member
actor "Trainer" as Trainer
actor "Admin" as Admin

rectangle "APPT – Lịch hẹn với PT" {
  usecase "UC-APPT-01\nThiết lập khung giờ rảnh" as APPT01
  usecase "UC-APPT-02\nĐặt lịch hẹn PT" as APPT02
  usecase "UC-APPT-03\nXác nhận / từ chối lịch hẹn" as APPT03
  usecase "UC-APPT-04\nHủy / dời lịch hẹn" as APPT04
  usecase "UC-APPT-05\nGhi nhận vắng mặt" as APPT05
  usecase "UC-APPT-06\nXem lịch hẹn" as APPT06
}

rectangle "EXE – Thư viện bài tập" {
  usecase "UC-EXE-01\nTra cứu bài tập\nvà xem video" as EXE01
  usecase "UC-EXE-02\nQuản lý bài tập yêu thích" as EXE02
  usecase "UC-EXE-03\nĐăng bài tập" as EXE03
  usecase "UC-EXE-04\nDuyệt bài tập" as EXE04
  usecase "UC-EXE-05\nQuản lý bài tập đã đăng" as EXE05
}

Member -- APPT02
Member -- APPT04
Member -- APPT06
Member -- EXE01
Member -- EXE02

APPT01 -- Trainer
APPT03 -- Trainer
APPT04 -- Trainer
APPT05 -- Trainer
APPT06 -- Trainer
EXE01 -- Trainer
EXE03 -- Trainer
EXE05 -- Trainer

EXE03 -- Admin
EXE04 -- Admin
EXE05 -- Admin

note bottom of EXE04
  Bài do Trainer đăng ở trạng thái
  PENDING_REVIEW, chỉ công khai sau
  khi Admin duyệt; bài do Admin đăng
  được công khai ngay (BR-35)
end note
@enduml
```

## A.10. Sơ đồ Use Case CHAT và NOTI (Hình 4.8)

```
@startuml UC_CHAT_NOTI
' Khối định dạng: xem Phụ lục A.1 (tùy chọn)
left to right direction
title Sơ đồ Use Case phân rã – CHAT và NOTI

actor "User" as User <<abstract>>
actor "Member" as Member
actor "Trainer" as Trainer
actor "Admin" as Admin
actor "Scheduler" as SCH <<time>>

rectangle "CHAT – Nhắn tin" {
  usecase "UC-CHAT-01\nNhắn tin Member – PT" as CHAT01
  usecase "UC-CHAT-02\nBáo cáo tin nhắn vi phạm" as CHAT02
  usecase "UC-CHAT-03\nXử lý báo cáo vi phạm" as CHAT03
}

rectangle "NOTI – Thông báo" {
  usecase "UC-NOTI-01\nXem danh sách thông báo" as NOTI01
  usecase "UC-NOTI-02\nGửi thông báo chung" as NOTI02
  usecase "UC-NOTI-03\nGửi nhắc nhở định kỳ" as NOTI03
  usecase "UC-NOTI-04\nGửi thông báo động viên" as NOTI04
}

Member -- CHAT01
Member -- CHAT02
Trainer -- CHAT01
Trainer -- CHAT02
User -- NOTI01

CHAT03 -- Admin
NOTI02 -- Admin
NOTI04 -- Admin
NOTI03 -- SCH
@enduml
```

## A.11. Sơ đồ Use Case ADM và RPT (Hình 4.9)

```
@startuml UC_ADM_RPT
' Khối định dạng: xem Phụ lục A.1 (tùy chọn)
left to right direction
title Sơ đồ Use Case phân rã – ADM và RPT

actor "Admin" as Admin

rectangle "ADM – Quản trị hệ thống" {
  usecase "UC-ADM-01\nQuản lý hội viên" as ADM01
  usecase "UC-ADM-02\nQuản lý huấn luyện viên" as ADM02
  usecase "UC-ADM-03\nPhân công huấn luyện viên" as ADM03
  usecase "UC-ADM-04\nQuản lý nội dung landing page" as ADM04
  usecase "UC-ADM-05\nQuản lý khuyến mãi" as ADM05
  usecase "UC-ADM-06\nXem nhật ký hệ thống" as ADM06
  usecase "UC-ADM-07\nQuản lý danh mục thiết bị" as ADM07
  usecase "UC-ADM-08\nXử lý yêu cầu tư vấn" as ADM08
  usecase "UC-ADM-09\nCấu hình tham số hệ thống" as ADM09
  usecase "UC-ADM-10\nQuản lý mục tiêu\nvà kiểu lịch tập" as ADM10
  usecase "UC-ADM-11\nQuản lý hình tham chiếu % mỡ" as ADM11
}

rectangle "RPT – Báo cáo thống kê" {
  usecase "UC-RPT-01\nXem báo cáo doanh thu" as RPT01
  usecase "UC-RPT-02\nXem thống kê hội viên" as RPT02
  usecase "UC-RPT-03\nXem lưu lượng check-in" as RPT03
  usecase "UC-RPT-04\nXem hiệu suất\nhuấn luyện viên" as RPT04
  usecase "UC-RPT-05\nXuất báo cáo" as RPT05
}

Admin -- ADM01
Admin -- ADM02
Admin -- ADM03
Admin -- ADM04
Admin -- ADM05
Admin -- ADM06
Admin -- ADM07
Admin -- ADM08
Admin -- ADM09
Admin -- ADM10
Admin -- ADM11
Admin -- RPT01
Admin -- RPT02
Admin -- RPT03
Admin -- RPT04

RPT05 ..> RPT01 : <<extend>>
RPT05 ..> RPT02 : <<extend>>
RPT05 ..> RPT03 : <<extend>>
RPT05 ..> RPT04 : <<extend>>
@enduml
```

## A.12. Sơ đồ tuần tự UC-PLAN-03 (Hình 4.10)

```
@startuml SEQ_UC_PLAN_03
' Khối định dạng: xem Phụ lục A.1 (tùy chọn)
skinparam sequenceMessageAlign left
skinparam maxMessageSize 170
skinparam sequence {
  LifeLineBorderColor #555555
  ParticipantBorderColor #2F5496
  ParticipantBackgroundColor #F3F7FD
}
autonumber
title Sơ đồ tuần tự – UC-PLAN-03 Tạo kế hoạch tập luyện (phần 1: xác định lịch cố định)

actor "Member" as M
boundary ":MobileApp" as UI
control ":WorkoutPlanService" as WPS
control ":SplitSchedulingService" as SSS
control ":BodyAssessmentService" as BAS
control ":PlanValidator" as PV
participant "AI Service" as AI <<system>>
control ":NotificationService" as NS
entity ":WorkoutPlan" as WP

M -> UI : Chọn "Tạo kế hoạch tập luyện"
UI -> WPS : createWorkoutPlan(memberId)
activate WPS
WPS -> WPS : Kiểm tra tiền điều kiện\n(Membership ACTIVE, BodyMetric,\nTrainingProfile)

break Mục tiêu có requiresTrainer = true (BR-24)
  WPS -> NS : notifyTrainerToCompose(memberId)
  WPS --> UI : "Kế hoạch sẽ do PT soạn"
end

WPS -> SSS : determineSplitOptions(trainingProfile)
activate SSS
SSS -> SSS : Tính cap, lọc kiểu lịch ứng viên,\nxác định N* (BR-21 → BR-23)
SSS --> WPS : List<SplitOption>
deactivate SSS

opt Có từ 2 kiểu lịch đạt N* (FR-PLAN-18)
  WPS --> UI : Danh sách phương án\n(kiểu ưu tiên cao nhất = "Đề xuất")
  UI --> M : Hiển thị phương án
  M -> UI : Chọn kiểu lịch
  UI -> WPS : confirmSplit(splitId)
end

WPS -> SSS : arrangeSessions(splitId, availableDays)
activate SSS
SSS -> SSS : Xếp buổi vào ngày rảnh (BR-22),\nxác định ngày nghỉ bổ sung (BR-25)
SSS --> WPS : List<WorkoutPlanSession>
deactivate SSS

WPS -> BAS : getLatestAssessment(memberId)
BAS --> WPS : BodyAssessment (maxImpactLevel)
WPS -> WPS : Lập tập bài ứng viên\n(BR-11, BR-16, BR-28)

newpage Sơ đồ tuần tự – UC-PLAN-03 Tạo kế hoạch tập luyện (phần 2: chọn bài và lưu kế hoạch)

loop Tối đa N lần, đến khi kết quả hợp lệ (BR-18)
  WPS -> AI : selectExercises(sessions, candidates,\nfocusMuscleGroups, level, goal, maxSessionMinutes)
  activate AI
  AI --> WPS : Bài tập theo từng buổi\n(exerciseId, sets, repMin, repMax, restSeconds)
  deactivate AI
  WPS -> PV : validate(result)
  PV -> PV : Mã bài thuộc tập ứng viên (BR-18)\nĐộ phủ nhóm cơ cần cải thiện (BR-30)\nThời lượng ≤ maxSessionMinutes (FR-PLAN-20)
  PV --> WPS : ValidationResult
end

alt Kết quả hợp lệ
  WPS -> WP ** : create(splitId, bodyAssessmentId, cycle)
  WPS -> WP : Lưu WorkoutPlanSession, WorkoutPlanExercise,\nPlanCheckpoint (giữa kỳ, cuối kỳ)
  alt Member có PT (FR-PLAN-07)
    WPS -> WP : status = PENDING_REVIEW
    WPS -> NS : notifyTrainerPlanPendingReview(planId)
    WPS --> UI : "Kế hoạch đang chờ PT duyệt"
  else Member không có PT
    WPS -> WP : status = ACTIVE;\nkế hoạch cũ → ARCHIVED (BR-05)
    WPS -> WPS : Sinh WorkoutSession cho các\nngày tập còn lại của tuần
    WPS --> UI : Kế hoạch + tuyên bố miễn trừ (NFR-04)
  end
else Vượt quá số lần sinh lại
  WPS --> UI : Báo lỗi, không lưu kế hoạch
end
deactivate WPS
UI --> M : Hiển thị kết quả
@enduml
```

## A.13. Sơ đồ tuần tự UC-PAY-01 (Hình 4.11)

```
@startuml SEQ_UC_PAY_01
' Khối định dạng: xem Phụ lục A.1 (tùy chọn)
skinparam sequenceMessageAlign left
skinparam maxMessageSize 170
skinparam sequence {
  LifeLineBorderColor #555555
  ParticipantBorderColor #2F5496
  ParticipantBackgroundColor #F3F7FD
}
autonumber
title Sơ đồ tuần tự – UC-PAY-01 Thanh toán trực tuyến (phần 1: khởi tạo giao dịch)

actor "Member" as M
boundary ":MobileApp" as UI
control ":PaymentService" as PS
control ":MembershipService" as MS
control ":NotificationService" as NS
participant "Payment Gateway\n(VNPay / MoMo)" as PGW <<system>>

== Khởi tạo giao dịch ==
M -> UI : Chọn phương thức thanh toán
UI -> PS : createPayment(membershipId, method, promotionCode?)
activate PS
opt Có mã khuyến mãi (UC-PAY-02)
  PS -> PS : validatePromotion(code) và tính lại số tiền
end
PS -> PS : Tạo Payment (PENDING), sinh transactionRef,\nký URL thanh toán
PS --> UI : paymentUrl
deactivate PS
UI -> PGW : Chuyển hướng tới trang thanh toán
M -> PGW : Xác nhận thanh toán

newpage Sơ đồ tuần tự – UC-PAY-01 Thanh toán trực tuyến (phần 2: IPN và trở về ứng dụng)

== Thông báo kết quả (IPN – server-to-server) ==
PGW -> PS : IPN(transactionRef, amount, responseCode, signature)
activate PS
PS -> PS : verifySignature()

alt Chữ ký sai hoặc số tiền không khớp
  PS -> PS : Ghi log cảnh báo bảo mật
  PS --> PGW : Mã lỗi (không đổi trạng thái)
else Payment đã ở trạng thái SUCCESS (IPN lặp)
  PS --> PGW : "Đã xác nhận" (idempotent – FR-PAY-08)
else Giao dịch thành công
  PS -> PS : Payment = SUCCESS (trong transaction)
  PS -> MS : activateMembership(membershipId)
  activate MS
  alt Membership đã CANCELLED do quá hạn
    MS --> PS : Không kích hoạt được
    PS -> PS : Đánh dấu cần hoàn tiền
    PS -> NS : notifyAdminRefundRequired(paymentId)
  else Membership còn PENDING_PAYMENT
    MS -> MS : ACTIVE hoặc UPCOMING (BR-01)
    MS -> MS : Tạo PTSessionBalance nếu gói kèm PT
    MS --> PS : OK
    PS -> NS : sendInvoice(memberId, paymentId)
  end
  deactivate MS
  PS --> PGW : Mã xác nhận thành công
else Giao dịch thất bại / bị hủy
  PS -> PS : Payment = FAILED
  PS --> PGW : Mã xác nhận
end
deactivate PS

== Trở về ứng dụng ==
PGW -> UI : Chuyển hướng về returnUrl
UI -> PS : getPaymentStatus(transactionRef)
PS --> UI : Trạng thái giao dịch
opt Trạng thái còn PENDING (IPN chưa đến)
  UI -> UI : Hiển thị "Đang xử lý", truy vấn lại định kỳ
end
UI --> M : Kết quả thanh toán và hóa đơn
@enduml
```

## A.14. Sơ đồ tuần tự UC-CHK-07 và UC-NOTI-04 (Hình 4.12)

```
@startuml SEQ_UC_CHK_07
' Khối định dạng: xem Phụ lục A.1 (tùy chọn)
skinparam sequenceMessageAlign left
skinparam maxMessageSize 190
skinparam sequence {
  LifeLineBorderColor #555555
  ParticipantBorderColor #2F5496
  ParticipantBackgroundColor #F3F7FD
}
autonumber
title Sơ đồ tuần tự – UC-CHK-07 Xem danh sách hội viên vắng tập và UC-NOTI-04 Gửi thông báo động viên

actor "Admin" as A
boundary ":WebAdmin" as UI
control ":AttendanceService" as AS
control ":NotificationService" as NS
actor "Member" as M
actor "Trainer" as T

== Xem danh sách hội viên vắng tập (UC-CHK-07) ==
A -> UI : Mở "Hội viên vắng tập",\nchọn ngưỡng 7 hoặc 14 ngày
UI -> AS : getAbsentMembers(threshold, filters)
activate AS
AS -> AS : Lấy các Member có Membership ACTIVE
AS -> AS : daysAbsent = số ngày mở cửa từ lần CheckIn\ngần nhất (hoặc startDate) đến hôm nay (BR-36)
AS -> AS : Giữ daysAbsent ≥ threshold,\nphân nhóm 7–13 ngày / từ 14 ngày
AS -> AS : Gắn PT phụ trách, hạn gói, nhắc mức 3,\nlần động viên gần nhất (BR-37)
AS --> UI : List<AbsentMemberView>
deactivate AS
UI --> A : Danh sách sắp xếp theo số ngày vắng giảm dần

== Gửi thông báo động viên (UC-NOTI-04, «extend») ==
A -> UI : Chọn hội viên, chọn mẫu theo nhóm vắng,\nchỉnh nội dung, chọn có báo PT hay không
UI -> NS : sendMotivation(memberIds, templateId,\ncontent, notifyTrainer)
activate NS
loop Mỗi Member được chọn
  alt Đã nhận động viên trong 7 ngày gần nhất (BR-37)
    NS -> NS : Bỏ qua, ghi lý do vào kết quả
  else Hợp lệ
    NS -> NS : Thay biến {tên}, {số ngày vắng};\ntạo Notification (type = MOTIVATION, senderId)
    NS -> M : Push notification và thông báo trong app
    opt notifyTrainer = true và Member có PT
      NS -> T : Thông báo PT phụ trách để nhắn tin động viên
    end
  end
end
NS --> UI : Kết quả: số đã gửi, số bị bỏ qua kèm lý do
deactivate NS
UI --> A : Hiển thị kết quả gửi
@enduml
```

## A.15. Sơ đồ hoạt động UC-PLAN-12 (Hình 4.13)

```
@startuml ACT_UC_PLAN_12
' Khối định dạng: xem Phụ lục A.1 (tùy chọn)
skinparam activity {
  BackgroundColor #F3F7FD
  BorderColor #2F5496
  DiamondBackgroundColor #FFFFFF
  DiamondBorderColor #2F5496
}
title Sơ đồ hoạt động – UC-PLAN-12 Xử lý chuyên cần cuối ngày

start
:Scheduler kích hoạt tác vụ cuối ngày;
while (Còn Member có Membership ACTIVE\nchưa xử lý?) is (còn)
  :Lấy WorkoutSession PLANNED\ncó scheduledDate = hôm nay;
  if (Hôm nay có buổi tập?) then (có)
    if (Buổi tập có PT?) then (có)
      if (Trainer đã xác nhận hoàn thành?) then (có)
        :status = ATTENDED\nmissedStreak = 0;
      else (không)
        :status = MISSED (BR-14)\nTrừ buổi PT theo BR-04;
      endif
    else (không)
      if (Member có CheckIn trong ngày?) then (có)
        :status = ATTENDED\nmissedStreak = 0;
      else (không)
        partition "Lùi lịch trong tuần (Phụ lục D)" {
          :Lập danh sách ngày tập D:\nsau hôm nay, đến hết Chủ nhật,\ncó buổi tự tập PLANNED, phòng gym mở cửa;
          if (D rỗng?) then (có)
            :status = MISSED (BR-13);
          else (không)
            :Buổi cũ: status = RESCHEDULED\nTạo buổi mới S' (rescheduledFromId);
            :Lùi lần lượt các buổi sang\nngày tập kế tiếp trong D;
            :Buổi tự tập cuối tuần: status = SKIPPED;
          endif
        }
      endif
    endif
    if (Buổi tập bị bỏ lỡ?) then (có)
      :missedStreak + 1;
      if (missedStreak >= 2?) then (có)
        :Nhắc mức 2 (tối đa 1 lần/tuần)\n+ đề xuất lịch mới nếu thỏa BR-08;
      else (không)
        :Nhắc mức 1 kèm lịch tuần đã cập nhật;
      endif
      :Thông báo Trainer phụ trách (nếu có);
    endif
  endif
  if (7 ngày liên tiếp không CheckIn\nvà chưa gửi mức 3 trong chuỗi này?) then (có)
    :Nhắc mức 3 + đề xuất tạo kế hoạch mới;
  endif
  :Ghi log kết quả xử lý của Member;
endwhile (hết)
stop

note right
  Tác vụ idempotent: chỉ xét các buổi
  còn PLANNED, nên chạy lại không
  gây xử lý trùng. Lỗi ở một Member
  được ghi log và không chặn Member khác.
end note
@enduml
```

## A.16. Sơ đồ hoạt động UC-EXE-03 và UC-EXE-04 (Hình 4.14)

```
@startuml ACT_UC_EXE_03_04
' Khối định dạng: xem Phụ lục A.1 (tùy chọn)
skinparam activity {
  BackgroundColor #F3F7FD
  BorderColor #2F5496
  DiamondBackgroundColor #FFFFFF
  DiamondBorderColor #2F5496
}
skinparam swimlaneWidth 300
title Sơ đồ hoạt động – UC-EXE-03 Đăng bài tập và UC-EXE-04 Duyệt bài tập

|Người đăng (Trainer / Admin)|
start
:Soạn bài tập mới: tên, mô tả kỹ thuật,
category, mechanic, difficulty, impactLevel;
:Gắn nhóm cơ PRIMARY / SECONDARY, thiết bị,
vùng chống chỉ định; tải video hoặc
gắn liên kết YouTube;
|Hệ thống|
:Kiểm tra trường bắt buộc, video,
cảnh báo trùng tên;
if (Người đăng là Admin?) then (có)
  :status = PUBLISHED
  reviewedBy = người đăng;
else (Trainer)
  :status = DRAFT;
  repeat
    |Người đăng (Trainer / Admin)|
    :Trainer chọn "Gửi duyệt";
    |Hệ thống|
    :status = PENDING_REVIEW
    submittedAt = thời điểm gửi;
    :Thông báo Admin có bài chờ duyệt;
    |Admin (người duyệt)|
    :Xem bài, video; đối chiếu nhóm cơ,
    thiết bị, chống chỉ định, mức va đập;
    if (Đạt yêu cầu?) then (duyệt)
      |Hệ thống|
      :status = PUBLISHED
      reviewedBy, reviewedAt;
      :Thông báo Trainer: bài đã công khai;
    else (từ chối)
      |Admin (người duyệt)|
      :Nhập lý do từ chối (bắt buộc);
      |Hệ thống|
      :status = DRAFT, lưu reviewNote;
      :Thông báo Trainer kèm lý do;
      |Người đăng (Trainer / Admin)|
      :Trainer sửa bài theo lý do
      (UC-EXE-05);
    endif
    |Hệ thống|
  repeat while (Bài bị từ chối?) is (có)
  ->không;
endif
|Hệ thống|
:Bài hiển thị trong thư viện (FR-EXE-01)
và được dùng cho kế hoạch mới (BR-11);
stop
@enduml
```

