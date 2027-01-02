# 01 – Kiến trúc hệ thống, công nghệ và phân lớp

**Đề tài:** Xây dựng hệ thống quản lý phòng gym · **Căn cứ:** baseline v1.6 · **Ngày:** 26/12/2026

---

# PHẦN A – PHÂN TÍCH LÝ THUYẾT

## 1. Các yếu tố quyết định kiến trúc

| Yếu tố | Ảnh hưởng tới thiết kế |
|---|---|
| Một người phát triển, dưới 2 tuần | Ít thành phần triển khai nhất có thể; ưu tiên công nghệ đã quen |
| Quy tắc nghiệp vụ dày (xếp lịch, lùi lịch, buổi PT) | Tách thuật toán thành lớp Java thuần, kiểm thử được mà không cần CSDL |
| Nhiều quy tắc "mỗi Member tối đa một…" | Dùng ràng buộc của PostgreSQL làm lớp chặn cuối, không chỉ dựa vào mã nguồn |
| Check-in không quá 2 giây (NFR-01) | Face Service nằm cùng máy, chỉ trả vector; so khớp trong CSDL |
| AI chậm và không chắc chắn | Sinh kế hoạch chạy nền, có bộ quy tắc dự phòng (BR-46) |
| Quy mô nhỏ: vài trăm hội viên, một phòng gym | Một máy chủ, một tiến trình backend; không cần Redis hay hàng đợi thông điệp |
| Phải trình diễn được các luồng theo thời gian | Mọi nơi đọc giờ qua một `Clock` chung, đổi được ngày ở môi trường demo |

## 2. Quyết định kiến trúc

| # | Quyết định | Phương án bị loại | Lý do | Cái giá phải trả |
|---|---|---|---|---|
| KT-01 | Backend **nguyên khối chia module** | Microservices | Kích hoạt gói, trừ buổi PT, gắn buổi tập cần chung một transaction; chỉ có một người làm | Không mở rộng riêng từng phần; ranh giới module phải giữ bằng kiểm thử |
| KT-02 | **PostgreSQL + pgvector** cho cả nghiệp vụ và vector khuôn mặt | CSDL vector riêng | Ít hơn 2.000 vector, quét tuần tự là đủ: thử với 1.500 vector 512 chiều hết khoảng 4 ms | Nếu lên hàng trăm nghìn khuôn mặt thì phải thêm chỉ mục gần đúng |
| KT-03 | **Face Service tách riêng**, không trạng thái, không truy cập CSDL | Nhúng mô hình vào Java | Thư viện InsightFace viết bằng Python; dễ thay mô hình | Thêm một container |
| KT-04 | **Sự kiện trong tiến trình**, xử lý ngay trong transaction; push gửi sau từ bảng `notification` | RabbitMQ, Kafka | Không mất thông báo khi tiến trình dừng giữa chừng, không cần thêm hạ tầng | Không dùng được khi tách service |
| KT-05 | Sinh kế hoạch **chạy nền**, ứng dụng hỏi trạng thái mỗi 2 giây | Gọi đồng bộ | Gemini có thể mất hàng chục giây khi phải sinh lại; tránh giữ kết nối và transaction | Thêm bảng `plan_generation` |
| KT-06 | AI nằm sau giao diện **`AiPlanPort`** | Gọi thẳng SDK trong service | Đổi nhà cung cấp hoặc chuyển sang bộ quy tắc mà không sửa nghiệp vụ | Thêm một lớp trung gian |
| KT-07 | Kho tệp là **thư mục trên máy**, sau giao diện `FileStorage` | MinIO, S3 | Chỉ có ảnh đại diện, ảnh chat, ảnh và video bài tập | Khi lên nhiều máy chủ phải đổi sang kho đối tượng |
| KT-08 | Một ứng dụng Flutter và một ứng dụng Next.js, chia theo vai trò | Mỗi vai trò một ứng dụng | Dùng chung đăng nhập, thành phần giao diện, lớp gọi API | Phải kiểm soát điều hướng theo vai trò; quyền thật vẫn kiểm tra ở backend |

---

# PHẦN B – ĐẦU RA KỸ THUẬT

## 3. Công nghệ và phiên bản

Chọn nhánh còn được hỗ trợ tại thời điểm 12/2026. Khi khởi tạo dự án, lấy bản vá mới nhất trong nhánh ghi ở bảng.

| Thành phần | Công nghệ | Ghi chú |
|---|---|---|
| Backend | Java 21, **Spring Boot 4.1.x**, Spring Security, Spring Data JPA, Flyway, Maven | Không chọn 3.5 vì đã hết hỗ trợ mã nguồn mở từ 30/06/2026. Bản 4.2 mới ra 19/11/2026, thư viện ngoài có thể chưa theo kịp; 4.1 còn hỗ trợ đến 31/07/2027 |
| Kiểm tra ranh giới module | Spring Modulith nhánh 2.x hoặc ArchUnit | Chọn bản tương thích Spring Boot 4.1 |
| Tài liệu API | springdoc-openapi | Dùng bản hỗ trợ Spring Boot 4 |
| CSDL | **PostgreSQL 16 trở lên**, pgvector 0.8, btree_gist | Ảnh Docker `pgvector/pgvector:0.8.7-pg16`. Lược đồ đã chạy thử trên bản 16 |
| Web | **Next.js 16.x** (App Router), TypeScript, Tailwind CSS, shadcn/ui, TanStack Query | Next.js 15 đã hết hạn hỗ trợ theo chính sách |
| Thành phần giao diện web | radix-ui, class-variance-authority, clsx, tailwind-merge, lucide-react | Bộ thư viện nền của shadcn/ui, khóa đúng phiên bản, người dùng đã duyệt (27/12/2026). Màu và kiểu chữ khai báo một lần trong `web/src/app/tokens.css` và `mobile/lib/core/theme/app_tokens.dart`, theo tên biến Figma |
| Check-in và thời gian thực trên web | `@mediapipe/tasks-vision` 1.4.0, `@stomp/stompjs` 7.5.0 | Phát hiện khuôn mặt ở Kiosk; nối `/ws`. Người dùng đã duyệt (12/2026). MediaPipe có gửi số liệu sử dụng về Google nên Kiosk chạy dưới `Content-Security-Policy` riêng, xem mục 10 |
| Mobile | **Flutter 3.50.x**, Riverpod, go_router, dio, flutter_secure_storage, firebase_messaging, flutter_localizations, camera | Bản trình diễn chạy Android. `flutter_localizations` (có sẵn trong Flutter SDK, người dùng đã duyệt 27/12/2026) để chữ có sẵn của Flutter là tiếng Việt; bản dịch của Material lấy từ `GlobalMaterialLocalizations` trong `material_ui`, không lấy lớp cùng tên trong `flutter_localizations`. iOS cần máy Mac để đóng gói nên chưa kiểm thử (NFR-06) |
| Sinh mã từ `04-api.yaml` | openapi-typescript, yaml (gói npm trong `web/`), swagger_parser (gói Dart trong `mobile/`) | Chỉ dùng lúc phát triển, qua `scripts/gen-api.sh`; không có trong bản chạy. `yaml` còn dùng trong kiểm thử web |
| Face Service | Python 3.12, FastAPI, InsightFace `buffalo_l`, onnxruntime (CPU) | Vector 512 chiều. **Mô hình chỉ được phép dùng cho nghiên cứu phi thương mại**: hợp lệ cho đồ án, muốn kinh doanh thật phải mua giấy phép hoặc đổi mô hình |
| AI | Gemini API, đầu ra JSON theo schema | Tên mô hình để trong cấu hình `GEMINI_MODEL`, không ghi cứng. Đến 10/2026 tài liệu Google khuyên dùng `gemini-3.8-flash` hoặc `gemini-3.5-flash-lite` cho dự án mới; các bản 2.5 đã có lịch dừng |
| Thời gian thực | WebSocket + STOMP, broker trong tiến trình | Chat, nhật ký check-in. Backend dùng `spring-boot-starter-websocket` |
| Đóng gói | Docker Compose, công cụ tunnel (cloudflared hoặc ngrok) | |

Nơi kiểm tra lại phiên bản trước khi khởi tạo: spring.io/projects/spring-boot, nextjs.org/support-policy, docs.flutter.dev/release, ai.google.dev/gemini-api/docs/models. Giấy phép mô hình khuôn mặt: github.com/deepinsight/insightface.

## 4. Sơ đồ container

```plantuml
@startuml ARC_01_Container
left to right direction
title Kiến trúc tổng thể – sơ đồ container
actor "Member (từ 18 tuổi)\nTrainer" as U
actor "Admin, Trainer\nGuest" as W
actor "Hội viên tại quầy\n(gồm 16–17 tuổi)" as K
rectangle "Laptop chạy Docker Compose" {
  component "Web App\nNext.js" as WEB
  component "Backend\nSpring Boot (nguyên khối chia module)" as BE
  component "Face Service\nPython FastAPI, InsightFace" as FACE
  database "PostgreSQL\n+ pgvector" as DB
  folder "Kho tệp\n(volume)" as FS
}
component "Mobile App\nFlutter" as APP
cloud "Dịch vụ ngoài" {
  component "VNPay sandbox" as VNP
  component "Gemini API" as AI
  component "Firebase Cloud\nMessaging" as FCM
  component "SMTP" as MAIL
}
U --> APP
W --> WEB : Landing, Trainer Portal, Admin
K --> WEB : Kiosk (webcam)
APP --> BE : REST, WebSocket\nqua tunnel HTTPS
WEB --> BE : REST, WebSocket
BE --> FACE : HTTP nội bộ\n(ảnh vào, vector ra)
BE --> DB : JDBC
BE --> FS
BE --> VNP : URL thanh toán, truy vấn
VNP ..> BE : IPN qua tunnel
BE --> AI : Chọn bài, nhóm thực phẩm
BE --> FCM
BE --> MAIL : OTP, mật khẩu tạm
@enduml
```

- **Face Service không mở cổng ra ngoài** mạng nội bộ của Docker.
- Web gọi backend qua cùng tên miền (Next.js chuyển tiếp `/api`), nên cookie phiên không phải đi qua tên miền khác.

## 5. Module backend

```plantuml
@startuml ARC_02_Modules
title Phụ thuộc giữa các module backend (mũi tên: module gọi → module được gọi)
skinparam componentStyle rectangle
together {
  [job] 
  [report]
  [notification]
}
together {
  [plan]
  [chat]
  [landing]
}
together {
  [appointment]
  [checkin]
  [payment]
  [body]
}
together {
  [membership]
  [exercise]
}
[profile]
[identity]
[config]
[job] --> [plan]
[job] --> [appointment]
[job] --> [payment]
[job] --> [membership]
[job] --> [body]
[report] --> [plan]
[report] --> [checkin]
[report] --> [payment]
[report] --> [membership]
[report] --> [appointment]
[notification] ..> [plan] : lắng nghe\nsự kiện
[notification] ..> [appointment] : sự kiện
[notification] ..> [payment] : sự kiện
[notification] ..> [chat] : sự kiện
[plan] --> [appointment]
[plan] --> [checkin]
[plan] --> [body]
[plan] --> [exercise]
[plan] --> [membership]
[chat] --> [appointment]
[landing] --> [membership]
[appointment] --> [membership]
[checkin] --> [membership]
[payment] --> [membership]
[body] --> [profile]
[body] --> [exercise]
[membership] --> [profile]
[exercise] --> [identity]
[profile] --> [identity]
[identity] --> [config]
@enduml
```

Các mũi tên đều đi xuống, không có vòng. Mọi module được dùng `config`, `identity`, `profile` ; `notification` còn nghe sự kiện của `membership` và `exercise` (không vẽ hết để dễ đọc).

| Module | Mã phân tích | Trách nhiệm | Dịch vụ chính |
|---|---|---|---|
| `config` | ADM | Tham số, ngày nghỉ lễ, nhật ký thao tác, `Clock`, kho tệp, lỗi chung | `SettingService`, `GymCalendar`, `AuditService` |
| `identity` | AUTH | Đăng nhập, token, OTP, vai trò và quyền | `AuthService`, `OtpService`, `TokenService` |
| `profile` | AUTH, ADM | Hồ sơ Member, Trainer, người giám hộ, đồng ý, khuôn mặt | `MemberService`, `TrainerService`, `FaceEnrollmentService`, `FaceMatcher` |
| `membership` | PKG | Gói tập, vòng đời `Membership`, số buổi PT | `MembershipService`, `PackageService`, `MembershipLifecycle` |
| `payment` | PAY | VNPay, thu tại quầy, đối soát | `PaymentService`, `VnpayGateway` |
| `checkin` | CHK | Kiosk, QR, thủ công, chống quét lặp | `CheckInService` (nhận ra ai), `CheckInRecorder` (xét gói và ghi, dùng chung cho mọi cách check-in) |
| `body` | BODY | CSV InBody, chỉ số, đánh giá thể trạng | `BodyMetricService`, `InBodyImportService`, `BodyAssessmentService` |
| `exercise` | EXE | Bài tập, thiết bị, quy trình duyệt | `ExerciseService`, `EquipmentService` |
| `appointment` | APPT, ADM | Phân công PT, khung giờ, lịch hẹn | `TrainerAssignmentService`, `AppointmentService` |
| `plan` | PLAN | Hồ sơ tập, danh mục mục tiêu và kiểu lịch, kế hoạch, buổi tập, chuyên cần, dinh dưỡng | `PlanGenerationService`, `WorkoutPlanService`, `WorkoutSessionService`, `AttendanceService`, `NutritionService`, `CatalogService` |
| `chat` | CHAT | Hội thoại, tin nhắn | `ChatService` |
| `notification` | NOTI | Hộp thư, gửi push, tin động viên | `NotificationService`, `PushDispatcher` |
| `report` | RPT, CHK-07 | Truy vấn tổng hợp, danh sách vắng tập; chỉ đọc | `ReportQueryService`, `AbsentMemberQuery` |
| `landing` | LAND | Dữ liệu công khai, yêu cầu tư vấn | `LandingService` |
| `job` | Scheduler (A7) | Gọi các tác vụ theo lịch, ghi `job_run` | `JobRunner` |

**Các chỗ đảo chiều phụ thuộc:**

- Kiosk cần hiện "buổi tập hôm nay", nhưng `checkin` không được phụ thuộc `plan`. Vì vậy `checkin` khai báo giao diện `TodaySessionProvider`, `plan` cài đặt.
- Kênh WebSocket: module có kênh khai báo một bean `TopicPermission` (tên kênh, permission); `identity` xác thực kết nối và chặn kênh không được khai báo, không biết module nào đang dùng.
- `appointment` không biết tới `plan`. Khi lịch hẹn đổi trạng thái, nó phát sự kiện; `plan` lắng nghe và cập nhật buổi tập trong cùng transaction (BR-39).
- `profile` cần số học viên và PT hiện tại (danh sách PT, khóa PT, `Me`, tên PT ở thẻ gói) nhưng không được phụ thuộc `appointment`: `profile` khai báo `TrainerAssignments`, `appointment` cài đặt. Lớp cài đặt không gọi `ProfileApi`, để tránh vòng bean.
- `Me` do `identity` trả, nhưng hồ sơ nằm ở `profile`: `identity` khai báo `MemberProfiles`, `TrainerProfiles`, `profile` cài đặt. Các lớp cài đặt không gọi `IdentityApi`.
- Gợi ý PT cần mục tiêu và ngày rảnh của hội viên: `appointment` khai báo `TrainingAvailability`, `plan` cài đặt, đọc từ hồ sơ tập. Chưa khai hồ sơ thì không có gợi ý theo ngày rảnh.
- Đánh giá thể trạng cần tên mục tiêu gợi ý, và khi mức va đập đổi thì phải có đề xuất kế hoạch mới (BR-31), nhưng `body` không được phụ thuộc `plan`. `body` khai báo `GoalCatalog` và `ImpactChangeHandler`, `plan` cài đặt. `ImpactChangeHandler` được gọi trong cùng transaction lưu chỉ số vì phản hồi cần `proposalCreated`; lớp cài đặt có ở T2-08, trước đó luôn là `false`.

- `plan` đọc bài tập qua `ExerciseApi`: bài đã đăng để chọn, bài theo mã để hiển thị kể cả khi đã ẩn.
- Mức va đập (`ImpactLevel`), trình độ (`Level`), vùng cơ thể (`BodyRegion`) thuộc `exercise`; `body` dùng `ImpactLevel` khi tính mức va đập tối đa nên phụ thuộc `exercise`.

**Sự kiện giữa các module**

| Sự kiện | Phát từ | Người nghe |
|---|---|---|
| `MembershipActivated`, `MembershipEnded` | membership | plan (BR-42), appointment (kết thúc phân công), notification |
| `PaymentSucceeded`, `RefundRequired` | payment | notification |
| `CheckInRecorded`, `CheckInRejected` | checkin | nhật ký Admin (WebSocket) |
| `TrainerAssignmentEnded` | appointment | plan: kế hoạch đang chờ PT cũ duyệt về nháp, cùng transaction. Phát ở cả ba chỗ kết thúc phân công: đổi PT, hết gói, quá ngày |
| `AppointmentRequested` | appointment | notification |
| `AppointmentConfirmed` / `Cancelled` / `Completed` / `NoShow` | appointment | plan, notification |
| `PlanPendingReview`, `PlanReviewed`, `WeekRescheduled`, `ProposalCreated` | plan | notification |
| `ExerciseSubmitted`, `ExerciseReviewed` | exercise | notification |
| `MessageSent` | chat | notification |

## 6. Phân lớp trong một module

```plantuml
@startuml ARC_03_Layers
title Phân lớp bên trong một module
skinparam packageStyle rectangle
package "api" {
  [Controller]
  [Request / Response DTO]
}
package "application" {
  [Service (ca sử dụng, transaction)]
  [Event listener]
}
package "domain" {
  [Entity, Enum]
  [Thuật toán, quy tắc (Java thuần)]
  [Repository (interface)]
  [Port (interface)]
}
package "infrastructure" {
  [Spring Data JPA]
  [Adapter: Gemini, VNPay, FCM, Face]
}
[Controller] --> [Service (ca sử dụng, transaction)]
[Controller] --> [Request / Response DTO]
[Event listener] --> [Service (ca sử dụng, transaction)]
[Service (ca sử dụng, transaction)] --> [Entity, Enum]
[Service (ca sử dụng, transaction)] --> [Thuật toán, quy tắc (Java thuần)]
[Service (ca sử dụng, transaction)] --> [Repository (interface)]
[Service (ca sử dụng, transaction)] --> [Port (interface)]
[Spring Data JPA] ..|> [Repository (interface)]
[Adapter: Gemini, VNPay, FCM, Face] ..|> [Port (interface)]
@enduml
```

```
com.gym.<module>
├── api              Controller, DTO, kiểm tra dữ liệu vào
├── application      Service (ranh giới transaction), listener sự kiện
├── domain           Entity, enum, thuật toán thuần, interface repository và port
├── infrastructure   Cài đặt JPA, adapter gọi hệ thống ngoài
└── <Module>Api.java Giao diện công khai duy nhất cho module khác
```

Quy tắc bắt buộc:

1. Phụ thuộc đi một chiều: `api → application → domain ← infrastructure`.
2. Module khác chỉ gọi qua `<Module>Api` và các lớp sự kiện; không dùng chung repository hay entity. Ngoại lệ: `config` không có `ConfigApi`, module khác gọi thẳng `SettingService`, `GymCalendar`, `AuditService`, `FileStorage` ở gói gốc `com.gym.config`.
3. Lớp thuật toán trong `domain` không có annotation Spring, không đọc giờ hệ thống, không truy vấn CSDL. Dữ liệu và ngày được truyền vào.
4. Entity kiêm luôn mô hình miền và ánh xạ JPA. Đây là lựa chọn thực dụng để giảm số lớp phải viết; không trả entity ra ngoài API.
5. Chuyển trạng thái chỉ qua phương thức của entity (VD: `membership.activate(today)`), không gán `status` trực tiếp.

## 7. Cấu trúc kho mã và ứng dụng phía người dùng

```
gym-system/
├── CLAUDE.md
├── docs/            Bộ tài liệu thiết kế này
├── backend/         Spring Boot
├── web/             Next.js
├── mobile/          Flutter
├── face-service/    FastAPI
└── docker-compose.yml, .env.example
```

| Khu vực web | Đường dẫn | Ai dùng |
|---|---|---|
| Landing | `/` | Guest, dựng sẵn phía server |
| Đăng nhập | `/login` | Trainer, Admin |
| Trainer Portal | `/trainer/**` | Trainer |
| Web Admin | `/admin/**` | Admin |
| Kiosk | `/kiosk` | Thiết bị quầy, dùng khóa kiosk, không có phiên Admin |

Mobile chia theo tính năng: `lib/features/<tính_năng>/{data,domain,presentation}`; sau đăng nhập, `go_router` tách hai nhánh `/member/**` và `/trainer/**` theo vai trò.

**Face Service** có ba endpoint: `POST /embed` (một ảnh → số khuôn mặt, vector, chất lượng, điểm giả mạo), `POST /enroll-check` (kiểm tra 3 ảnh cùng một người), `GET /health`. Không ghi ảnh hay vector ra đĩa hoặc log.

- **Dữ liệu vào:** JSON, ảnh JPEG hoặc PNG dạng base64, mỗi ảnh tối đa 8 MB: `/embed` nhận `{"image"}`, `/enroll-check` nhận `{"images"}` đúng 3 ảnh. Không dùng multipart vì thư viện nhận tệp ghi tạm ảnh trên 1 MB ra đĩa.
- **Kết quả từng ảnh:** `status` là `OK`, `NO_FACE`, `MULTIPLE_FACES` hoặc `IMAGE_INVALID`, kèm `faceCount`, `embedding` (512 số, độ dài vector bằng 1), `quality` (0–1), `lowQuality`, `spoofScore`. Chỉ `OK` mới có `embedding`. Cả bốn trường hợp đều trả HTTP 200; 400, 413, 500 là lỗi gọi hoặc lỗi hệ thống, chỉ có `code`.
- **`/enroll-check`** trả thêm `minSimilarity`, độ tương đồng của cặp kém giống nhất. Backend so với `face.similarity_threshold`, Face Service không giữ ngưỡng này.
- **`spoofScore` luôn là `null`** vì chưa có mô hình chống giả mạo.
- **Cô lập:** mô hình tải lúc build, container chỉ đọc, nằm trong mạng Docker nội bộ không có đường ra Internet.

## 8. Các luồng chính

### 8.1. Check-in khuôn mặt

```plantuml
@startuml SEQ_01_CheckIn
title UC-CHK-01 Check-in bằng khuôn mặt (mức thiết kế)
autonumber
boundary "Kiosk\n(Next.js)" as K
control "KioskCheckIn\nController" as C
control "CheckInService" as S
participant "Face Service" as F
control "MembershipService" as M
database "PostgreSQL" as DB
K -> K : Chọn người đứng trước, đợi đứng yên,\ncắt quanh khuôn mặt (JPEG, cạnh dài tối đa 640 px)
K -> C : POST /api/kiosk/check-ins/face\n(X-Kiosk-Key, ảnh)
C -> S : checkInByFace(image, kioskId)
S -> F : POST /embed (ảnh)
F --> S : embedding[512], số khuôn mặt,\nchất lượng, điểm giả mạo
S -> DB : Tìm FaceData gần nhất\n(khoảng cách cosine)
alt Không đạt ngưỡng hoặc nghi giả mạo
  S -> DB : INSERT check_in_rejection
  S --> K : 422 NOT_RECOGNIZED / SPOOF_SUSPECTED
else Nhận ra Member
  S -> DB : Khóa dòng member
  S -> M : lockStanding(memberId)\n(chuyển ngày nếu tác vụ chưa chạy, khóa gói)
  alt Không có gói ACTIVE hoặc tài khoản bị khóa
    S -> DB : INSERT check_in_rejection
    S --> K : 422 kèm mã lý do
  else Hợp lệ
    S -> DB : Tìm check-in trong khoảng\nchống lặp (BR-07)
    alt Đã check-in gần đây
      S --> K : 200 alreadyCheckedIn = true
    else
      S -> DB : INSERT check_in
      S --> K : 200 tên, hạn gói, buổi tập hôm nay
      S -> S : Phát sự kiện CheckInRecorded\n→ cập nhật nhật ký Admin (WebSocket)
    end
  end
end
@enduml
```

**Chọn khuôn mặt ở Kiosk.** Mặt lớn nhất phải cao ít nhất 17% khung hình và gấp 1,5 lần mặt thứ hai thì là người đang check-in; ảnh gửi đi chỉ gồm vùng quanh mặt đó. Hai mặt gần bằng nhau thì hiện "Mời từng người một", không gửi ảnh. Mô hình của MediaPipe báo khung của mặt nhỏ to hơn thật gần gấp đôi, nên mỗi mặt được phát hiện lại trong vùng cắt quanh nó rồi mới so chiều cao. Face Service vẫn thấy nhiều mặt (`FACE_NOT_DETECTED`, `faceCount > 1`) thì cũng mời từng người một và không tính vào `maxFaceAttempts`.

**Sau mỗi kết quả cuối** (vào được, đã check-in, bị từ chối, hết lượt thử), khung hình phải trống 0,6 giây thì Kiosk mới nhận lượt mới. Không có quy tắc này, người bị từ chối còn đứng đó sẽ bị quét và ghi `check_in_rejection` liên tục.

**Ghi lượt bị từ chối.** Kết quả từ chối được trả về từ transaction, sau khi lưu xong mới ném lỗi; ném trong transaction thì dòng `check_in_rejection` cũng bị hủy. Gọi Face Service và so khớp nằm ngoài transaction.

Phân bổ 2 giây của NFR-01 (mục tiêu thiết kế, phải đo lại trên máy demo): chụp và gửi ảnh 300 ms, tính vector 1.000 ms, so khớp và ghi CSDL 200 ms, hiển thị 200 ms, còn dư 300 ms.

### 8.2. Tạo kế hoạch tập

```plantuml
@startuml SEQ_02_PlanGeneration
title UC-PLAN-03 Tạo kế hoạch tập (mức thiết kế, chạy nền)
autonumber
boundary "Mobile App" as A
control "WorkoutPlan\nController" as C
control "PlanGeneration\nService" as S
control "SplitScheduling\nService" as SS
control "PlanGeneration\nWorker" as W
control "AiPlanPort\n(Gemini)" as G
control "RuleBased\nExerciseSelector" as R
control "PlanValidator" as V
control "WorkoutPlan\nService" as P
database "PostgreSQL" as DB
A -> C : GET /me/workout-plans/split-options
C -> SS : determineSplitOptions(profile)
SS --> A : Danh sách kiểu lịch đạt N*
A -> C : POST /me/workout-plans/generations {splitId}
C -> S : request(userId, splitId)
S -> DB : INSERT plan_generation (QUEUED)
S --> A : 202 {generationId}
S ->> W : Sau khi commit
activate W
W -> SS : arrangeSessions(split, availableDays)
W -> DB : Đọc BodyAssessment, lọc bài ứng viên\n(BR-11, 16, 28)
note over W, G : Không mở transaction trong lúc gọi Gemini
loop Tối đa plan.ai_max_retries lần
  W -> G : selectExercises(buổi, bài ứng viên)
  G --> W : JSON theo schema
  W -> V : validate(kết quả)
end
opt Gemini lỗi hoặc không đạt (BR-46)
  W -> R : select(buổi, bài ứng viên)
  W -> V : validate(kết quả)
end
W -> DB : Một transaction: lưu WorkoutPlan (DRAFT),\nplan_generation = SUCCEEDED
deactivate W
loop Mỗi 2 giây
  A -> C : GET /me/plan-generations/{id}
end
A -> C : POST /me/workout-plans/{id}/apply
C -> P : apply(userId, planId)
P --> A : ACTIVE hoặc PENDING_REVIEW (có PT)
@enduml
```

- Mỗi lần gọi Gemini chờ tối đa 20 giây, tổng cả lượt sinh tối đa 45 giây, sau đó chuyển sang bộ quy tắc.
- Hạn của mọi lần gọi AI cộng lại là 40 giây (`gym.plan.ai-timeout`), để dành 5 giây cho bộ quy tắc và việc lưu. `plan.ai_max_retries` là **tổng** số lần gọi. AI không trả lời được thì sang bộ quy tắc ngay, không gọi lại.
- Kế hoạch được soạn trên một nhóm 4 luồng khai báo riêng, vì có WebSocket thì Spring Boot không tạo `applicationTaskExecutor`. Cuộc gọi AI chạy trên luồng ảo không giới hạn: chung một nhóm có hạn thì luồng chờ và luồng được chờ sẽ chờ nhau mãi.
- Khi backend khởi động lại, các yêu cầu còn `QUEUED` hoặc `RUNNING` chuyển `FAILED` để Member thử lại được. Việc này xong trước khi máy chủ web nhận yêu cầu.
- `plan_generation.error_detail` chỉ giữ mã lý do (`AI_TIMEOUT`, `AI_UNAVAILABLE`, `AI_ERROR`, `AI_REJECTED:…`) hoặc tên lớp lỗi, không giữ nội dung gửi, nhận.
- Dữ liệu gửi đi chỉ gồm mục tiêu, trình độ, nhóm cơ và mã bài tập. Không có định danh, chỉ số cơ thể hay chấn thương.

### 8.3. Lịch hẹn PT

```plantuml
@startuml SEQ_03_Appointment
title Lịch hẹn PT và buổi tập (BR-38, BR-39, BR-44)
autonumber
actor Member as M
actor Trainer as T
control "AppointmentService" as AS
control "PTSessionBalance" as B
control "WorkoutSessionService" as WS
control "NotificationService" as N
M -> AS : book(slot)
AS -> B : reserve() – khóa lạc quan
AS -> AS : Lưu Appointment (REQUESTED)\nCSDL chặn trùng giờ
AS ->> N : AppointmentRequested
T -> AS : confirm(appointmentId)
AS -> WS : AppointmentConfirmed (cùng transaction)
WS -> WS : Có buổi SELF PLANNED trong ngày?\nCó: chuyển WITH_TRAINER, gắn appointmentId
AS ->> N : Báo Member
alt Trainer xác nhận hoàn thành trong 24 giờ
  T -> AS : complete(appointmentId, note)
  AS -> B : consume() (reserved − 1, used + 1)
  AS -> WS : AppointmentCompleted → buổi ATTENDED
else Trainer ghi vắng mặt
  T -> AS : markNoShow(appointmentId)
  AS -> B : consume()
  AS -> WS : AppointmentNoShow → buổi MISSED
else Quá 24 giờ không ai xác nhận
  AS -> AS : Tác vụ định kỳ kết luận theo CheckIn
  AS -> B : consume()
end
@enduml
```

### 8.4. Tác vụ định kỳ

| Giờ (Việt Nam) | Tác vụ, theo đúng thứ tự | Quy tắc |
|---|---|---|
| Mỗi phút | Hủy gói quá hạn thanh toán; đối soát VNPay với giao dịch `PENDING` quá 5 phút hoặc có link đã hết hạn (mốc theo giờ thật) | BR-02, UC-PAY-01 E1 |
| Mỗi 5 giây | Gửi push từ `notification` (tối đa 3 lần thử) | FR-NOTI |
| Mỗi 15 phút | Lịch hẹn: hết hạn chờ xác nhận, tự kết luận sau 24 giờ, nhắc trước giờ hẹn | BR-38 |
| 00:05 hằng ngày | Chuyển trạng thái gói → phân công PT → lưu trữ bản nháp kế hoạch quá hạn → nhắc gói sắp hết hạn | FR-PKG-07 |
| 00:15 thứ Hai | Chốt streak tuần trước *(S)* → sinh lịch tuần (BR-51) → xử lý ngày lễ → đánh giá BR-08 → điều chỉnh calo | BR-08, 13, 15, 45, 48 |
| 23:00 hằng ngày | Chốt chuyên cần: `AttendanceService.closeDay(date)` | UC-PLAN-12 |

Tên từng tác vụ dùng trong mã: xem phần mô tả đầu file `04-api.yaml`. Mỗi tác vụ theo ngày ghi `job_run (job_name, business_date)`. Khi khởi động, `JobRunner` chạy bù những ngày bị lỡ do máy tắt, theo đúng thứ tự ngày. Ở môi trường demo có endpoint cho Admin đổi ngày hệ thống và chạy tác vụ của ngày bất kỳ; endpoint này không tồn tại ở cấu hình thường. Cũng ở môi trường demo, tác vụ theo ngày không tự chạy và không chạy bù, để tua giờ xong Admin còn chạy được từng ngày.

## 9. Transaction và xử lý đồng thời

**Thứ tự khóa chung: `payment` → `member` → khóa đăng ký khuôn mặt → `membership` → `trainer` → `app_user`.** Mọi thao tác đổi trạng thái gói (đăng ký, kích hoạt, hủy, quá hạn, chuyển ngày) đọc `member_id` không khóa, khóa dòng `member` bằng `ProfileApi.lockMember`, rồi mới khóa và đọc `membership` để xét trạng thái. Đi ngược thứ tự này có thể gây khóa chéo.

| Tình huống | Cách xử lý |
|---|---|
| VNPay gửi IPN trùng hoặc gửi cùng lúc với đối soát | Khóa dòng `payment` (`SELECT … FOR UPDATE`), xét trạng thái rồi mới đổi; chỉ mục `ux_payment_success` chặn lần cuối |
| Đăng ký, trả tiền, hủy và chuyển ngày cùng lúc trên một hội viên | Khóa dòng `member` nên chạy lần lượt; `ux_membership_current`, `ux_membership_upcoming`, `ux_membership_pending` chặn lần cuối |
| Gói nối tiếp bắt đầu đúng ngày gói cũ hết hạn | Ghi `EXPIRED` xuống CSDL (flush) trước khi ghi `ACTIVE`, vì chỉ mục duy nhất kiểm tra ngay từng câu lệnh |
| Hai người đặt cùng một giờ PT | Ràng buộc `ex_appointment_trainer`; backend đổi lỗi CSDL thành mã `SLOT_TAKEN` |
| Member đặt nhiều lịch cùng lúc khi chỉ còn một buổi | Khóa lạc quan ở `pt_session_balance.version` và `CHECK used + reserved <= total` |
| Quét mặt hai lần liên tiếp | Khóa dòng `member` khi kiểm tra BR-07 |
| Một hội viên lưu hai lần đo cùng lúc | Khóa dòng `member` trước khi ghi, nhờ vậy đánh giá sau luôn thấy số của lần trước. Trùng thời điểm đo (tính tới phút) thì trả `DUPLICATE_MEASUREMENT` |
| Hai tài khoản cùng lúc đăng ký một khuôn mặt | `pg_advisory_xact_lock` chung cho mọi lần đăng ký khuôn mặt, lấy sau khi khóa `member`, rồi mới tìm khuôn mặt trùng và ghi. Người đến sau nhận `FACE_ALREADY_REGISTERED` |
| Bấm tạo kế hoạch hai lần | Khóa dòng `member` rồi mới tìm yêu cầu chưa xong; người đến sau nhận `GENERATION_IN_PROGRESS` kèm mã yêu cầu đang chạy. `ux_plan_generation_running` chặn lần cuối |
| Áp dụng kế hoạch hai lần, hoặc cùng lúc với tác vụ dọn nháp | Khóa dòng `member` rồi mới đọc kế hoạch. Kế hoạch cũ ghi `ARCHIVED` xuống CSDL (flush) trước khi kế hoạch mới thành `ACTIVE`, vì `ux_workout_plan_active` kiểm tra từng câu lệnh |
| PT duyệt hai lần, hoặc cùng lúc Admin đổi PT | Khóa dòng `member` rồi mới đọc phân công và kế hoạch. Duyệt trước thì kế hoạch chạy; đổi PT trước thì PT cũ nhận 404 |
| PT thay hoặc đảo bài trong một buổi | Xóa bài cũ xuống CSDL (flush) rồi mới thêm bài mới, vì ràng buộc trùng bài, trùng thứ tự kiểm tra từng câu lệnh |
| Đổi ngày rảnh làm hai buổi mẫu tạm trùng thứ | V6 đổi ràng buộc `UNIQUE (plan_id, day_of_week)` thành kiểm tra khi kết thúc transaction |
| Lùi lịch làm hai buổi tạm trùng ngày | Ràng buộc `ex_session_one_per_day` chỉ kiểm tra khi kết thúc transaction |
| Tác vụ cuối ngày lỗi ở một Member | Mỗi Member một transaction riêng; ghi lỗi, đi tiếp, `job_run = PARTIAL` |
| Hai giao dịch cho một gói cùng được trả | Khóa `payment` rồi `member`, xét gói sau khi khóa: khoản đến sau vẫn `SUCCESS` nhưng `refund_required`, không chạm `ux_payment_success` |
| Hai hội viên cùng giành chỗ cuối của một PT; phân công cùng lúc với khóa PT | Khóa dòng `trainer` rồi mới đếm học viên và xét trạng thái. Không bao giờ còn PT bị khóa mà có học viên |
| Đổi PT | Ghi phân công cũ `ENDED` xuống CSDL (flush) trước khi thêm dòng `ACTIVE`, vì `ux_assignment_active` kiểm tra từng câu lệnh |
| Khóa tài khoản cùng lúc với đăng nhập | Cả hai khóa dòng `app_user` trước khi đọc trạng thái, nên phiên vừa mở cũng bị thu hồi |
| Gửi mật khẩu tạm | Gửi email trước, ngoài transaction, rồi mới ghi. Gửi hỏng thì chưa có gì được lưu. Khi ghi phải khóa `app_user` và xét lại `must_change_password` |
| Gọi dịch vụ ngoài | Không gọi VNPay, Gemini, FCM, SMTP bên trong transaction. Đối soát: giành lượt hỏi, đóng transaction, hỏi VNPay, rồi mới khóa `payment` và xét lại trạng thái |

## 10. Bảo mật và quyền riêng tư

- **Phiên đăng nhập:** access token JWT 15 phút; refresh token 30 ngày, chỉ lưu bản băm, xoay vòng mỗi lần dùng. Web giữ refresh token trong cookie `HttpOnly`, `Secure`, `SameSite=Lax`, `Path=/api/auth`; mobile dùng kho bảo mật của hệ điều hành. Access token chỉ chứa id người dùng và id chuỗi phiên; quyền, trạng thái tài khoản và phiên đọc lại từ CSDL ở mỗi yêu cầu, nên khóa tài khoản, đăng xuất, đổi mật khẩu có hiệu lực ngay.
- **Dùng lại refresh token:** token đã xoay vòng mà bị dùng lại thì thu hồi cả chuỗi. Riêng trong 10 giây kể từ lúc xoay vòng, nếu chuỗi còn token hiệu lực thì cấp token mới trong cùng chuỗi, để hai thẻ trình duyệt làm mới cùng lúc không bị đăng xuất. Sau đăng xuất, đổi mật khẩu hoặc khóa tài khoản thì không áp dụng khoảng này. Đổi mật khẩu thu hồi mọi chuỗi của tài khoản, cả chuỗi hiện tại, rồi cấp chuỗi mới cho thiết bị đang dùng, để không sót nhánh do kẻ trộm token tạo ra trong 10 giây. Phản hồi 401 của `refreshSession` không xóa cookie.
- **Giờ của phiên:** hạn của access token, mọi cột của `refresh_token` và giới hạn đăng nhập tính theo giờ thật (`RealTime`), không theo `Clock`, để tua giờ demo không làm mất phiên. `last_login_at` vẫn theo `Clock`.
- **Mã OTP:** mọi cột của `otp_code`, khoảng cách 60 giây và giới hạn 24 giờ cũng theo giờ thật, vì người nhận đọc email theo giờ thật. Tuổi khi đăng ký vẫn theo `Clock`. CSDL chỉ lưu bản băm của mã.
- **Tài khoản chờ xác thực không giữ chỗ:** đăng ký trùng email hoặc SĐT với tài khoản `PENDING_VERIFICATION` thì xóa tài khoản đó rồi tạo mới, trong cùng một transaction có khóa dòng. Tài khoản ở trạng thái khác không bao giờ bị xóa theo cách này, vẫn trả 409.
- **Rủi ro còn lại khi đăng ký:** người lạ đăng ký bằng email của người khác, chủ email lại nhập mã vào ứng dụng hoặc đưa mã cho người đó, thì tài khoản mang mật khẩu của người lạ. Thư chứa mã có câu nhắc bỏ qua và không đưa mã cho ai nếu không đăng ký; câu này chỉ giảm bớt rủi ro.
- **Khóa Kiosk:** `/api/kiosk/**` chỉ nhận header `X-Kiosk-Key`, CSDL chỉ lưu bản băm. Quyền `kiosk:checkin` cấp cho thiết bị, không thuộc vai trò nào và không có trong bảng `permission`.
- **Phân quyền hai lớp:** permission ở endpoint, rồi kiểm tra quyền sở hữu dữ liệu ở service (Member chỉ thấy dữ liệu của mình, Trainer chỉ thấy Member đang được phân công).
- **Độ tuổi:** backend tính tuổi từ ngày sinh. Tài khoản `NO_LOGIN` không cấp token, không vào được luồng AI (BR-49, 50).
- **Khuôn mặt:** phải có `ConsentRecord` loại `BIOMETRIC` trước khi lưu. Rút đồng ý thì xóa cứng `face_data` ngay trong transaction. Không API nào trả vector ra ngoài.
- **Ảnh khuôn mặt không chạm đĩa:** ngưỡng ghi tạm của multipart bằng cỡ tệp tối đa (8 MB) nên ảnh được nhận luôn nằm trong bộ nhớ, có kiểm thử. Trên điện thoại, thư viện camera ghi ảnh ra bộ nhớ đệm của ứng dụng: đọc xong xóa ngay, ứng dụng dọn lại mỗi lần mở. Khi không nhận ra, log chỉ có con số độ tương đồng.
- **Video bài tập đi đường riêng:** `/api/exercise-media` do một `DispatcherServlet` thứ hai nhận, tối đa 100 MB và ghi tạm ra đĩa; giới hạn 8 MB của mọi đường khác giữ nguyên. Bộ lọc bảo mật vẫn chạy trước nên người không có quyền bị chặn trước khi tệp được ghi. Next.js cắt phần chuyển tiếp ở 10 MB nếu không đặt `experimental.proxyClientMaxBodySize`.
- **Một khuôn mặt, một tài khoản:** ảnh khớp với người khác thì từ chối `FACE_ALREADY_REGISTERED` và ghi `audit_log`.
- **Chưa chống giả mạo:** `spoofScore` luôn `null`, nên giơ ảnh hội viên trước Kiosk vẫn check-in được, và ai có ảnh của người khác cũng đăng ký được khuôn mặt đó vào tài khoản của mình nếu người kia chưa đăng ký.
- **Trang Kiosk:** `Content-Security-Policy` của `/kiosk/**` chỉ cho nối tới chính web (`connect-src 'self'`, `img-src 'self' blob: data:`). Quy tắc gắn với tài liệu được tải, nên lối vào từ khu vực khác phải tải lại cả trang. Yêu cầu của Kiosk chỉ mang `X-Kiosk-Key`, không gửi cookie hay access token của người đăng nhập trên máy đó.
- **WebSocket:** `/ws` xác thực access token ở khung CONNECT, xét permission của từng kênh khi SUBSCRIBE, từ chối SEND. Trước mỗi tin gửi đi, phiên và quyền được đọc lại từ CSDL; không còn được nghe thì đóng kết nối.
- **IPN:** kiểm tra chữ ký HMAC-SHA512, mã giao dịch, số tiền trước khi đổi trạng thái.
- **QR check-in:** mã = mã hội viên + khung thời gian 30 giây + HMAC bằng `qr_secret`. Điện thoại tự tính nên dùng được khi mất mạng; server chấp nhận lệch một khung *(S)*.
- **Giới hạn tần suất:** đăng nhập, gửi OTP, sinh kế hoạch. Đăng nhập đếm theo tài khoản, tính chung với đoán sai mật khẩu hiện tại khi đổi mật khẩu (email và SĐT chung một bộ đếm, định danh không tồn tại cũng bị đếm), không theo IP vì mọi yêu cầu từ web đều đi qua Next.js. Gửi OTP đếm theo email: cách nhau 60 giây, tối đa 10 mã trong 24 giờ; mã gửi hỏng không tính vào 60 giây nhưng vẫn tính vào 10 mã.
- **Khóa bí mật** nằm trong `.env`, không đưa lên Git.

Hội viên từ 16 tuổi, dữ liệu khuôn mặt và chỉ số cơ thể đều thuộc phạm vi Luật Bảo vệ dữ liệu cá nhân 91/2025/QH15, hiệu lực từ 01/01/2026. Nếu đưa vào vận hành thật, phòng gym cần người có chuyên môn pháp lý rà lại mẫu đồng ý; tài liệu này không thay thế tư vấn pháp lý.

## 11. Triển khai

```plantuml
@startuml ARC_04_Deployment
title Triển khai khi bảo vệ
node "Laptop" {
  node "Docker Compose" {
    artifact "web :3000" as W
    artifact "backend :8080" as B
    artifact "face-service :8000\n(chỉ mạng nội bộ)" as F
    database "postgres :5432" as D
    artifact "tunnel\n(HTTPS công khai)" as T
  }
  component "Trình duyệt Kiosk\nlocalhost:3000/kiosk" as K
  component "Webcam" as C
}
node "Điện thoại Android" {
  artifact "Mobile App" as M
}
cloud "Internet" {
  component "VNPay sandbox" as V
}
C -- K
K --> W
W --> B
B --> F
B --> D
T --> W
M --> T : HTTPS
V --> T : IPN
@enduml
```

- Webcam chỉ hoạt động trên `localhost` hoặc HTTPS, nên Kiosk mở tại chính laptop.
- Tunnel trỏ vào web (`ngrok http 3000`), web chuyển tiếp `/api` sang backend. Một tên miền dùng cho cả IPN, API của Mobile App và trang `/payment/return` mà VNPay đưa khách quay về.
- Địa chỉ tunnel miễn phí thường đổi sau mỗi lần chạy, phải cập nhật lại URL IPN ở VNPay. Phương án dự phòng: backend tự truy vấn kết quả giao dịch sau 5 phút, hoặc ngay khi ứng dụng quay về từ trang thanh toán.
- Chuẩn bị sẵn điểm phát Wi-Fi từ điện thoại phòng khi mạng hội trường chặn tunnel.

## 12. Xử lý lỗi và theo dõi

- Lỗi API theo chuẩn Problem Details (RFC 9457), thêm trường `code` để ứng dụng chọn câu chữ tiếng Việt.
- Mỗi yêu cầu có `traceId` ghi trong log và trả về khi lỗi. Không ghi mật khẩu, token, vector, nội dung chat.
- `/actuator/health` gồm trạng thái CSDL và Face Service. Face Service hỏng thì Kiosk chuyển sang hướng dẫn check-in thủ công, phần còn lại vẫn chạy.

## 13. Khi hệ thống lớn lên

| Dấu hiệu | Thay đổi |
|---|---|
| Nhiều phòng gym | Thêm thực thể chi nhánh vào `membership`, `check_in`, `equipment` |
| Chạy từ hai backend trở lên | Broker ngoài cho WebSocket, khóa phân tán cho tác vụ định kỳ, kho đối tượng cho tệp |
| Hàng trăm nghìn vector khuôn mặt | Chỉ mục HNSW của pgvector |
| Có vai trò lễ tân | Thêm role `STAFF` và gán permission, không đổi kiến trúc |
