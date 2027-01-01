# 05 – Thuật toán và ca kiểm thử

**Căn cứ:** baseline v1.6, đặc tả v1.4 (Phụ lục B, D, G, H, I) · **Ngày:** 26/12/2026

---

# PHẦN A – PHÂN TÍCH LÝ THUYẾT

## 1. Cách dùng tài liệu

| Thành phần | Vai trò |
|---|---|
| Tài liệu này | Giải thích quy tắc, thứ tự bước, các điểm dễ làm sai |
| `tham-chieu/thuat_toan.py` | Bản chạy được, dùng để sinh đáp án. Khi lời văn và bản này khác nhau thì theo bản này |
| `ca-kiem-thu/*.json` | 127 ca, mỗi ca có `dauVao` và `ketQua`. Đặt tại `backend/src/test/resources/ca-kiem-thu/`; viết kiểm thử tham số hóa đọc trực tiếp các file này |

Các lớp thuật toán là Java thuần: không Spring, không đọc giờ hệ thống, không truy vấn CSDL (01, mục 6). Không sửa `ketQua` để kiểm thử qua. Nếu cho rằng đáp án sai thì dừng và báo lại.

Đáp án của các ví dụ trong Phụ lục D, G, I được viết tay từ đặc tả rồi so với bản tham chiếu, tất cả đều khớp. Các ca còn lại lấy từ kết quả chạy bản tham chiếu.

**Quy ước chung**

- Thứ trong tuần: 1 = thứ Hai … 7 = Chủ nhật. Tuần nghiệp vụ bắt đầu thứ Hai, giờ `Asia/Ho_Chi_Minh`.
- Làm tròn nửa lên (`RoundingMode.HALF_UP`), dùng `BigDecimal` cho cân nặng, calo.
- Mọi so sánh ngưỡng đều nói rõ `≥` hay `>` ở từng mục; lấy đúng dấu đó.

## 2. Quy tắc bổ sung khi thiết kế thuật toán [ĐX]

Viết chi tiết tới mức chạy được thì lộ ra sáu chỗ đặc tả chưa nói. Đã thêm vào baseline, mục 6.

| Mã | Chỗ thiếu | Quy tắc |
|---|---|---|
| BR-51 | Member đặt lịch PT cho tuần sau trước khi lịch tuần đó được sinh; và ngày nghỉ lễ rơi vào ngày có lịch PT | Khi sinh lịch tuần, ngày đã có `Appointment` `CONFIRMED` thì tạo buổi `WITH_TRAINER` ngay. Khi Admin khai báo ngày nghỉ: hủy lịch PT trong ngày, không trừ buổi; buổi trở về `SELF` rồi mới lùi theo BR-15. Nhiều ngày nghỉ trong một tuần thì xử lý từ ngày muộn về ngày sớm, để các buổi đầu tuần được giữ |
| BR-52 | Người mới có thể được xếp bài khó như kéo tạ đòn từ sàn | Khi hệ thống tự chọn bài, `BEGINNER` không nhận bài `ADVANCED`. Trainer vẫn chọn được |
| BR-53 | Kiểu lịch Toàn thân và Dẻo dai có cùng nhóm cơ, nên lọc theo nhóm cơ không phân biệt được buổi tạ với buổi giãn cơ | Thêm `SplitSessionTemplate.category`. Bài tự chọn phải đúng loại buổi, **mọi** nhóm cơ chính của bài nằm trong nhóm cơ của buổi (nhờ đó BR-22 đúng cả ở mức bài tập), mỗi buổi 3–10 bài |
| BR-54 | Trainer dời lịch thì ai xác nhận | Bên còn lại xác nhận. Người đề nghị là `cancelledById` của lịch cũ |
| BR-55 | Buổi dưới 30 phút thường không đủ 3 bài | Ứng dụng cho chọn từ 30 phút. Chạy thử 21.780 tổ hợp mục tiêu, trình độ, chấn thương, mức va đập, nhóm cơ ưu tiên với 30, 45, 60, 90 phút: bộ quy tắc tạo được buổi hợp lệ ở mọi trường hợp, trừ 144 tổ hợp thuộc BR-56. Với 20 phút thì thất bại ở 3.513 trên 5.445 tổ hợp |
| BR-56 | Người đau vai chọn kiểu lịch mỗi buổi một nhóm cơ: buổi Ngực, buổi Vai còn dưới 3 bài an toàn | Sau khi có danh sách kiểu lịch đạt `N*`, `WorkoutPlanService` bỏ kiểu có buổi nào dưới 3 bài ứng viên, miễn là còn ít nhất một kiểu khác |

---

# PHẦN B – ĐẦU RA KỸ THUẬT

## 3. Chọn kiểu lịch và xếp ngày – `SplitSchedulingService`

BR-21 → BR-26, Phụ lục G.

```
determineSplitOptions(goal, level, availableDays, capOverride?):
  nếu goal.requiresTrainer: trả về requiresTrainer = true
  cap = min(số ngày rảnh, số buổi tối đa theo trình độ, capOverride nếu có)
  với mỗi kiểu lịch của goal có level trong [minLevel, maxLevel]:
      n = giá trị lớn nhất trong allowedSessionCounts, n ≤ cap, mà arrangeSessions xếp được
  giữ các kiểu đạt n lớn nhất, sắp theo priority; kiểu đầu tiên là "Đề xuất"

arrangeSessions(split, n, availableDays):
  chuỗi buổi = n buổi mẫu lấy vòng theo cycleOrder
  duyệt mọi tổ hợp n ngày; loại tổ hợp có hai buổi liền kề chung nhóm cơ
  chọn tổ hợp có khoảng cách lớn nhất giữa hai ngày tập là nhỏ nhất;
  bằng nhau thì lấy dãy ngày nhỏ hơn theo thứ tự từ điển
```

Dễ sai:

- Khoảng cách tính **theo vòng tuần**: từ Chủ nhật sang thứ Hai là 1 ngày. Với `n = 1` khoảng cách là 7.
- Hai buổi chung nhóm cơ chỉ bị cấm khi liền kề, không cấm khi cách một ngày.
- `CatalogService` gọi `validateCatalog` mỗi khi Admin lưu; vi phạm thì trả `CATALOG_RULE_VIOLATION`, không lưu.

## 4. Lùi lịch trong tuần – `WeekShiftCalculator`

BR-12 → BR-15, BR-40, Phụ lục D.

```
shift(sessions, missed, closures, reason, nextMonday):     # reason: MISSED_SHIFT | HOLIDAY
  chain = các buổi SELF, PLANNED, sau ngày missed, trong tuần, phòng mở cửa (tăng dần theo ngày)
  nếu chain rỗng: không lùi
  buổi mới S' (từ missed) nhận ngày chain[0]; chain[i] nhận ngày chain[i+1]; chain cuối bị bỏ
  nếu kết quả có hai buổi liền ngày chung nhóm cơ (xét cả buổi PT và buổi đã tập): không lùi
  nếu buổi Chủ nhật chung nhóm cơ với nextMonday: không lùi

  Khi lùi được:   missed → RESCHEDULED(reason), chain cuối → SKIPPED(reason)
  Khi không lùi:  reason = MISSED_SHIFT → missed thành MISSED
                  reason = HOLIDAY      → missed thành SKIPPED(HOLIDAY)
```

Dễ sai:

- `nextMonday` là nhóm cơ của buổi thứ Hai tuần sau, rỗng khi không có buổi, phòng nghỉ hoặc hết kế hoạch. Thiếu bước này thì lịch Trên – Dưới tập thứ 2, 4, 6, Chủ nhật lỡ buổi thứ Hai sẽ thành Chủ nhật Trên, thứ Hai lại Trên. Với danh mục khởi tạo, 102 trong 581 lần lùi được bị chặn vì lý do này.
- Buổi mới `S'` lấy bài từ `WorkoutPlanExercise`, không mang theo bài đã đổi.
- `originalDate` của mọi buổi giữ nguyên, chỉ `scheduledDate` đổi.
- Ghi toàn bộ thay đổi trong một transaction. Ràng buộc một buổi mỗi ngày chỉ kiểm tra lúc commit.
- Một buổi có thể bị lỡ nhiều lần trong tuần, tạo chuỗi `rescheduledFromId` dài hơn một.

## 5. Chuyên cần cuối ngày – `AttendanceService.closeDay(date)`

Chạy 23:00, mỗi Member một transaction.

```
với mỗi Member có Membership ACTIVE:
  s = buổi PLANNED có scheduledDate = date
  nếu s là SELF:
      có CheckIn trong ngày → ATTENDED
      không có             → WeekShiftCalculator.shift(…, MISSED_SHIFT), lưu kết quả
  nếu s là WITH_TRAINER (Trainer chưa xác nhận, BR-38):
      có CheckIn → ATTENDED, không có → MISSED; Appointment giữ CONFIRMED, nhắc Trainer
  missedStreak = tính lại từ các buổi của kế hoạch
  nếu hôm nay lỡ buổi: gửi nhắc theo reminderLevel
  nếu mức 2 và evaluateLowAttendance trả về cap: tạo PlanProposal REDUCE_SCHEDULE
  nếu daysAbsent(asOf = date) ≥ 7: gửi nhắc mức 3, tạo PlanProposal INACTIVE_RESTART
```

| Đại lượng | Định nghĩa |
|---|---|
| `missedStreak` | Đếm lại từ đầu mỗi lần: `ATTENDED` đưa về 0; `MISSED` và `RESCHEDULED(MISSED_SHIFT)` cộng 1; còn lại bỏ qua. Nhờ tính lại, PT xác nhận muộn trong 24 giờ không làm lệch bộ đếm |
| `daysAbsent(asOf)` | Số ngày mở cửa **sau** mốc đến hết `asOf`. Mốc = ngày muộn hơn giữa check-in gần nhất và `startDate` của gói hiện tại. Tác vụ dùng hôm nay, màn Admin dùng hôm qua |
| Số buổi tính trong tuần | Mỗi buổi **gốc** (`rescheduledFromId` rỗng) tính một lần, theo kết quả ở cuối chuỗi lùi lịch. Bỏ các buổi kết thúc bằng `SKIPPED` vì nghỉ lễ, đổi kế hoạch, gói hết hiệu lực |
| Tuần đạt (BR-45) | Số buổi tập ≥ max(1, số buổi tính − 1). Không có buổi nào để tính thì tuần trung tính |
| Chuyên cần thấp (BR-08) | Hai tuần đã chốt gần nhất, tỉ lệ **<** 0,6. `cap` mới = max(1, làm tròn lên của số buổi tập ÷ 2). Chạy lại mục 3 với `cap` này; số buổi không đổi thì không đề xuất |

Khóa chống gửi trùng (`notification.dedup_key`): mức 1 `MISS1:{sessionId}`; mức 2 `MISS2:{memberId}:{weekStart}`; mức 3 `ABSENT:{memberId}:{ngày mốc}`.

Sinh lịch tuần (`generateWeek`) chạy 00:15 thứ Hai và ngay khi kế hoạch được áp dụng, bỏ các ngày trước `startDate` và sau `endDate`. Chạy lại không tạo trùng nhờ `ux_session_generated`. Phần tính toán nằm ở `WeekScheduleGenerator`, cũng nhận `nextMonday` như mục 4.

- Chỉ sinh từ hôm nay trở đi. Tuần đã sinh thì không làm gì.
- Bỏ buổi rơi vào ngày không còn trong `availableDays` hiện tại: hội viên vừa bỏ ngày đó mà chưa tạo kế hoạch mới (BR-25).
- Bỏ buổi ở ngày đầu tiên được sinh khi trùng nhóm cơ với buổi liền trước còn `PLANNED` hoặc đã `ATTENDED`, ví dụ buổi hôm nay của kế hoạch cũ (BR-22).
- Buổi bị bỏ không được tạo ra, nên không tính là lỡ.
- `original_date` tính theo thứ của buổi mẫu. Buổi thay thế vì vậy mang ngày gốc của buổi bị lỡ, không phải ngày đã lùi.

### 5.1. Hồ sơ tập đổi khi đang có kế hoạch – `PlanImpactCalculator` (BR-25)

Xét theo thứ tự, dừng ở dòng đầu tiên đúng:

| `planImpact` | Khi |
|---|---|
| `NONE` | Không có kế hoạch `ACTIVE` |
| `NEW_PLAN_NEEDED` | Đổi mục tiêu hoặc trình độ; có buổi dài hơn thời lượng mới; có bài chống chỉ định với vùng chấn thương mới |
| `NONE` | Ngày rảnh giống ảnh chụp `available_days` của kế hoạch |
| `NEW_PLAN_NEEDED` | Chạy lại mục 3 (kèm BR-56) với ngày mới: số buổi `N*` khác, hoặc kiểu lịch hiện tại không còn trong danh sách |
| `DAYS_CHANGED_NEXT_WEEK` | Dãy ngày xếp được khác. Đổi `day_of_week` của buổi mẫu và ảnh chụp; tuần này giữ nguyên, tuần sau đã sinh thì sinh lại |
| `NONE` | Dãy ngày không đổi. Cập nhật ảnh chụp |

**Kế hoạch PT đã duyệt** (`reviewed_by_id` có giá trị). Lúc PT lưu và lúc duyệt đều chụp lại `available_days`, `max_session_minutes`, `injured_regions` theo hồ sơ khi đó. Bảng trên đổi ba chỗ, để không báo lại điều PT đã cố ý chọn:

- Buổi dài hơn thời lượng mới chỉ tính khi hội viên giảm thời lượng so với ảnh chụp.
- Bài PT giữ có lý do (`override_reason`) chỉ tính khi chống chỉ định với vùng chưa có trong `injured_regions`.
- Kiểu lịch và số buổi vẫn hợp lệ, mọi ngày tập vẫn còn rảnh thì là `NONE`, không tự dời ngày PT xếp. Có ngày không còn rảnh thì theo bảng trên.

Khi áp dụng bản nháp cũng so bằng hàm này: khác `NONE`, hoặc có bài nay chống chỉ định, vượt mức va đập, đã ẩn hay thiếu thiết bị, hoặc nháp quá `plan.draft_ttl_hours`, thì trả `PLAN_OUTDATED`.

## 6. Đánh giá thể trạng – `BodyAssessmentService`

Phụ lục I.2, BR-27, 28, 33. Phần phân đoạn đã bỏ.

| Điều kiện | Phát hiện | Mức va đập tối đa | Mục tiêu gợi ý |
|---|---|---|---|
| BMI ≥ 30 | `HIGH_BMI` | `LOW` | Giảm mỡ |
| % mỡ ≥ 25 (nam) / 32 (nữ) và BMI ≥ 25 | `HIGH_BODY_FAT` | `MODERATE` | Giảm mỡ, Tái cấu trúc |
| % mỡ ≥ ngưỡng và BMI < 25 | `HIGH_BODY_FAT` | không đổi | Tái cấu trúc |
| Mỡ nội tạng ≥ 10 | `HIGH_VISCERAL_FAT` | không đổi | Giảm mỡ, Sức bền |
| Khối cơ xương < 90 % chuẩn | `LOW_MUSCLE_MASS` | không đổi | Tăng cơ, Tái cấu trúc |

- BMI so sánh bằng giá trị chưa làm tròn; chỉ làm tròn khi hiển thị.
- Chọn % mỡ: InBody mới nhất còn hạn → thiết bị khác mới nhất còn hạn → giá trị mới nhất bất kỳ. Còn hạn là cách hôm nay không quá 90 ngày.
- Chỉ số khác lấy từ bản ghi mới nhất có chỉ số đó.
- BMI lấy từ lần đo có thời điểm đo mới nhất, kể cả khi vừa nhập bù một lần đo cũ.
- Mục tiêu gợi ý là hợp của các phát hiện, không lặp, chỉ gồm mục tiêu đang dùng.
- `suggestMeasure` đúng khi một lần đo được dùng đã quá hạn hoặc có phát hiện từ số ước lượng. Tính lại theo ngày đang xem; phát hiện, BMI và mức va đập giữ như lúc lưu.
- Đánh giá hiện tại của một Member là bản ghi có `id` lớn nhất, không xét `assessed_at`: đồng hồ demo có thể lùi.
- Hai lần lưu của cùng một Member chạy lần lượt nhờ khóa dòng `member`.
- Lưu xong mà `maxImpactLevel` khác với đánh giá của kế hoạch `ACTIVE` thì tạo `PlanProposal` `IMPACT_CHANGED` (T2-08, qua `ImpactChangeHandler`).

## 7. Sinh kế hoạch tập

### 7.1. Lọc bài ứng viên – `CandidateFilter`

| Điều kiện | Tự sinh kế hoạch | Bài thay thế | Trainer soạn |
|---|---|---|---|
| `PUBLISHED`, thiết bị còn trong danh mục (BR-11) | Bắt buộc | Bắt buộc | Bắt buộc |
| Không chống chỉ định với vùng chấn thương (BR-16) | Bắt buộc | Bắt buộc | Cảnh báo, cần lý do |
| `impactLevel` ≤ mức tối đa (BR-28) | Bắt buộc | Bắt buộc | Cảnh báo, cần lý do |
| Đúng loại buổi, nhóm cơ chính nằm trọn trong buổi (BR-53) | Bắt buộc | Không xét | Không xét |
| Không giao bài `ADVANCED` cho `BEGINNER` (BR-52) | Bắt buộc | Không xét | Không xét |

**Trainer soạn, sửa và duyệt** dùng chung `TrainerPlanChecker`, luôn so với hồ sơ hiện tại. Danh sách chờ duyệt và màn duyệt lấy cảnh báo từ cùng hàm này.

| Mức | Mã | Khi |
|---|---|---|
| `BLOCKING` | `REST_DAY_LOCKED` | Buổi rơi vào ngày nghỉ cố định |
| `BLOCKING` | `RECOVERY_CONFLICT` | Hai buổi mẫu chung nhóm cơ ở hai ngày liền kề, tính cả Chủ nhật – thứ Hai (BR-22) |
| `BLOCKING` | `EXERCISE_UNAVAILABLE` | Bài không còn `PUBLISHED` hoặc thiếu thiết bị |
| `NEEDS_REASON`, ghi lý do thì thành `WARNING` | `CONTRAINDICATED`, `IMPACT_TOO_HIGH` | Bài chống chỉ định, hoặc vượt mức va đập |
| `WARNING` | `DURATION_EXCEEDED`, `EXERCISE_COUNT`, `MUSCLE_OVERLAP` | Buổi quá thời lượng; ngoài 3–10 bài; bài PT thêm làm trùng nhóm cơ chính ở hai ngày liền kề |
| `WARNING` | `PROFILE_CHANGED`, `MEASUREMENT_STALE` | Đổi mục tiêu, trình độ sau khi gửi; chỉ số quá hạn |

Loại buổi → loại bài: `STRENGTH` nhận `STRENGTH`, `HYBRID`; `CARDIO` nhận `CARDIO`, `HYBRID`; `RECOVERY` chỉ nhận `RECOVERY`; `HYBRID` nhận cả ba loại trừ `RECOVERY`.

### 7.2. Ước lượng thời lượng – `SessionDurationEstimator` (BR-41)

`phút = làm tròn((300 + Σ [60 + sets × (thời gian thực hiện + restSeconds)]) ÷ 60)`, trong đó thời gian thực hiện = `durationSeconds`, hoặc 4 × `repMax`; nhân đôi nếu `perSide`. So với giới hạn bằng số phút **đã làm tròn**, để khớp con số người dùng nhìn thấy.

### 7.3. Gọi AI – `AiPlanPort.selectExercises`

Dữ liệu gửi đi (không có định danh, chỉ số cơ thể, chấn thương):

```json
{
  "goal": "FAT_LOSS", "level": "BEGINNER", "maxSessionMinutes": 45,
  "focusMuscles": ["GLUTES"], "favoriteExerciseIds": [12],
  "sessions": [{
    "order": 1, "name": "Toàn thân A", "muscles": ["CHEST", "BACK"],
    "candidates": [{"id": 3, "name": "Goblet Squat", "primary": ["QUADS", "GLUTES"],
                    "mechanic": "COMPOUND", "difficulty": "BEGINNER", "measurement": "REPS", "perSide": false}]
  }]
}
```

Schema đầu ra, truyền vào chế độ xuất JSON có cấu trúc của Gemini:

```json
{
  "type": "object", "required": ["sessions"],
  "properties": {"sessions": {"type": "array", "items": {
    "type": "object", "required": ["order", "exercises"],
    "properties": {
      "order": {"type": "integer"},
      "exercises": {"type": "array", "items": {
        "type": "object", "required": ["exerciseId", "sets", "restSeconds"],
        "properties": {
          "exerciseId": {"type": "integer"}, "sets": {"type": "integer"},
          "repMin": {"type": "integer"}, "repMax": {"type": "integer"},
          "durationSeconds": {"type": "integer"}, "restSeconds": {"type": "integer"}
        }}}
    }}}}
}
```

Chỉ dẫn hệ thống:

> Bạn chọn bài tập cho các buổi tập đã có lịch sẵn. Chỉ dùng `id` có trong `candidates` của đúng buổi đó. Mỗi buổi 3–10 bài, không trùng bài trong buổi; hạn chế lặp bài giữa các buổi. Bài `measurement = REPS` trả `repMin`, `repMax`; bài `DURATION` trả `durationSeconds`. Ưu tiên bài có nhóm cơ trong `focusMuscles` và xếp sớm trong buổi, bài phức hợp trước bài đơn khớp. Thời lượng một buổi = 5 phút + tổng của [1 phút + số hiệp × (thời gian thực hiện + nghỉ)], thời gian thực hiện = 4 giây × repMax, nhân đôi nếu `perSide`; không vượt `maxSessionMinutes`. Chỉ trả JSON.

Lần gọi lại kèm danh sách mã lỗi của lần trước, ví dụ `DURATION_EXCEEDED` ở buổi 2, trong trường `previousErrors`: mỗi phần tử có `code` và, nếu có, `session`, `exerciseId`, `muscle`.

### 7.4. Kiểm tra đầu ra – `PlanValidator`

| Mã | Điều kiện lỗi |
|---|---|
| `SESSION_COUNT_MISMATCH` | Số buổi khác lịch cố định. Dừng, không xét tiếp |
| `EXERCISE_NOT_ALLOWED` | Mã bài không thuộc tập ứng viên của **buổi đó** |
| `INVALID_TARGET` | Bài theo số lần thiếu `repMin`/`repMax` hoặc có `durationSeconds`; bài tính giờ thiếu `durationSeconds` hoặc có `repMin` hay `repMax`, dù chỉ một; ngoài miền giá trị của CSDL |
| `DUPLICATE_EXERCISE`, `EXERCISE_COUNT` | Trùng bài; ít hơn 3 hoặc nhiều hơn 10 bài |
| `DURATION_EXCEEDED` | Vượt `maxSessionMinutes` |
| `FOCUS_NOT_COVERED` | Nhóm cơ cần cải thiện có buổi phù hợp và có bài ứng viên, nhưng cả tuần không có bài `PRIMARY` nào |

### 7.5. Bộ quy tắc dự phòng – `RuleBasedExerciseSelector` (BR-46)

Với từng buổi theo thứ tự:

1. Sắp nhóm cơ: nhóm cần cải thiện chưa được tập trong tuần → nhóm cần cải thiện khác → còn lại theo thứ tự đùi trước, lưng, ngực, đùi sau, mông, vai, bụng, tay sau, tay trước, bắp chân, tim mạch.
2. Vòng 1: mỗi nhóm cơ chưa có bài chính thì thêm một bài. Vòng 2: lặp lại, thêm bài đến khi hết thời gian hoặc đủ 10 bài.
3. Trong một nhóm cơ, chọn bài theo thứ tự: ít dùng trong tuần → yêu thích → phức hợp → độ khó gần trình độ → `id` nhỏ. Bài làm quá thời lượng thì thử bài kế.
4. Chưa đủ 3 bài thì làm lại từ đầu với tối đa 2 hiệp mỗi bài, dừng ngay khi đủ 3 bài. Vẫn không đủ: `NOT_ENOUGH_EXERCISES` nếu ứng viên ít hơn 3, còn lại `CANNOT_FIT_DURATION`.
5. Thứ tự trong buổi: bài của nhóm cần cải thiện trước, rồi bài phức hợp, rồi bài đơn khớp.

Số hiệp, số lần, nghỉ [ĐX]:

| Mục tiêu | Bài phức hợp | Bài đơn khớp |
|---|---|---|
| Tăng sức mạnh | 4 × 4–6, nghỉ 180 s | 3 × 8–10, nghỉ 90 s |
| Tăng cơ | 4 × 6–10, nghỉ 120 s | 3 × 10–12, nghỉ 75 s |
| Tái cấu trúc cơ thể | 3 × 8–10, nghỉ 90 s | 3 × 10–12, nghỉ 60 s |
| Giảm mỡ | 3 × 8–12, nghỉ 75 s | 3 × 12–15, nghỉ 60 s |
| Duy trì | 3 × 8–12, nghỉ 75 s | 2 × 10–15, nghỉ 60 s |
| Sức bền & khỏe khoắn | 3 × 12–15, nghỉ 45 s | 2 × 15–20, nghỉ 45 s |
| Dẻo dai & phục hồi | 2 × 8–10, nghỉ 30 s | 2 × 8–10, nghỉ 30 s |

Người mới bớt một hiệp, tối thiểu 2. Bài tính giờ theo loại bài: `RECOVERY` 2 × 30 giây, nghỉ 15 giây; `CARDIO` 1 lượt, chia đều thời gian cho 3 bài, 5–15 phút mỗi bài, nghỉ 60 giây; `STRENGTH`, `HYBRID` (Plank, Wall Sit, Battle Rope Wave…) 3 hiệp × 20/40/60 giây theo trình độ, nghỉ 45 giây. Mục tiêu Thi đấu do PT soạn, không có trong bảng: bộ quy tắc báo lỗi.

Căn cứ: khuyến nghị ACSM 2009 cho người khỏe mạnh (sức mạnh 1–6 RM, nghỉ 3–5 phút; phì đại chủ yếu 6–12 RM, nghỉ 1–2 phút). Bản cập nhật 2026 của ACSM nhấn mạnh tập đều đặn hơn là công thức chi tiết. Con số trong bảng là lựa chọn thiết kế, cần huấn luyện viên xác nhận.

### 7.6. Trạng thái yêu cầu sinh kế hoạch

`QUEUED → RUNNING → SUCCEEDED | FAILED`. Mỗi lần gọi tối đa 20 giây, cả lượt tối đa 45 giây. `errorCode` khi `FAILED`: `NOT_ENOUGH_EXERCISES`, `CANNOT_FIT_DURATION` (màn MB-08x), `INTERNAL_ERROR`.

## 8. Đổi bài và gợi ý mức tạ

**`SubstituteFinder`** (BR-17, BR-20). Lọc: điều kiện ở cột "Bài thay thế" mục 7.1, trùng ít nhất một nhóm cơ chính với bài **gốc**, chưa có trong buổi, và cùng `measurementType`. Điều kiện cuối là bổ sung: bài mới kế thừa số hiệp và số lần, nên bài tính lần không đổi sang bài tính giờ được. Sắp theo thứ tự:

1. Cùng `category` **và** cùng `mechanic` với bài gốc
2. Bài yêu thích
3. Đã từng tập
4. Độ khó gần trình độ Member
5. Số nhóm cơ trùng, tính cả cơ phụ, nhiều hơn trước
6. `id` nhỏ hơn

**Gợi ý mức tạ** (FR-PLAN-10). Xét lần gần nhất có tập bài này, chỉ các hiệp ở mức tạ cao nhất: mọi hiệp đạt `repMax` và ít nhất một hiệp vượt `repMax` thì gợi ý mức tạ mới = làm tròn lên bội số 2,5 kg của (mức cũ × 1,02). ACSM khuyên tăng 2–10 % khi vượt mục tiêu một đến hai lần; với mức tạ dưới 25 kg, bước 2,5 kg có thể lớn hơn 10 %, nên giao diện ghi là gợi ý và cho giữ mức cũ. Có hiệp không ghi mức tạ hoặc ghi 0 kg thì không gợi ý.

## 9. Dinh dưỡng – `NutritionCalculator`

BR-47, BR-48. Hệ số theo mục tiêu lấy từ `training_goal`.

```
BMR    = InBody còn hạn, hoặc Mifflin–St Jeor làm tròn
TDEE   = tròn(BMR × 1,375 | 1,55 | 1,725)        # ≤ 2 | 3–5 | 6 buổi/tuần của kế hoạch ACTIVE; chưa có kế hoạch: 1,375
sàn    = max(BMR, 1.500 nam | 1.200 nữ)
calo   = max(tròn(max(TDEE × (1 + %), TDEE − 500)), sàn)
đạm    = tròn(g/kg × cân nặng);  BMI ≥ 30 thì dùng cân nặng 25 × (chiều cao m)²
béo    = tròn(calo × 25 % ÷ 9)
bột    = tròn((calo × 75 % − đạm × 4) ÷ 4)        # tính từ 25 % calo, không từ số gam béo đã làm tròn
```

**Chỉnh hằng tuần** (00:15 thứ Hai): lấy các lần cân trong 14 ngày gần nhất, cần hai lần cách nhau từ 6 ngày. `%/tuần = (cuối − đầu) ÷ đầu × 100 ÷ số ngày × 7`. Nhỏ hơn cận dưới của mục tiêu thì cộng 150 kcal, lớn hơn cận trên thì trừ 150, giới hạn trong [sàn; TDEE × 1,2]. Calo không đổi thì không tạo `MealPlan` mới. Bỏ qua mục tiêu Thi đấu và kế hoạch do Trainer lập.

**Nhóm thực phẩm.** AI nhận danh mục đã bỏ nhóm gây dị ứng và nhóm có `costLevel` cao hơn ngân sách, trả về tối đa 7 mã nên ăn và 4 mã nên hạn chế, kèm lý do ngắn. Mã lạ thì bỏ kết quả và dùng bảng dự phòng dưới đây (lấy 7 mã đầu còn hợp lệ).

| Mục tiêu | Nên ăn, theo thứ tự ưu tiên | Nên hạn chế |
|---|---|---|
| Giảm mỡ | `LEAFY_GREENS`, `OTHER_VEGETABLES`, `LEAN_POULTRY`, `WHITE_FISH`, `TOFU_SOY`, `EGGS`, `WHOLE_GRAINS`, `TUBERS`, `FRUITS`, `LEGUMES` | `SUGARY_DRINKS`, `SWEETS`, `FRIED_FOODS`, `ALCOHOL` |
| Tăng cơ | `LEAN_POULTRY`, `EGGS`, `LEAN_BEEF`, `OILY_FISH`, `WHITE_RICE_NOODLES`, `TUBERS`, `LOW_FAT_DAIRY`, `LEGUMES`, `LEAFY_GREENS`, `FRUITS` | `ALCOHOL`, `SUGARY_DRINKS`, `PROCESSED_MEAT`, `FRIED_FOODS` |
| Tái cấu trúc cơ thể | `LEAN_POULTRY`, `EGGS`, `WHITE_FISH`, `TOFU_SOY`, `WHOLE_GRAINS`, `LEAFY_GREENS`, `OTHER_VEGETABLES`, `FRUITS`, `LEGUMES`, `LOW_FAT_DAIRY` | `SUGARY_DRINKS`, `SWEETS`, `ALCOHOL`, `FRIED_FOODS` |
| Tăng sức mạnh | `LEAN_POULTRY`, `LEAN_PORK`, `EGGS`, `WHITE_RICE_NOODLES`, `TUBERS`, `OILY_FISH`, `LEAFY_GREENS`, `FRUITS`, `LEGUMES`, `LOW_FAT_DAIRY` | `ALCOHOL`, `SUGARY_DRINKS`, `PROCESSED_MEAT`, `FRIED_FOODS` |
| Sức bền & khỏe khoắn | `WHOLE_GRAINS`, `TUBERS`, `FRUITS`, `WHITE_RICE_NOODLES`, `LEAN_POULTRY`, `OILY_FISH`, `LEAFY_GREENS`, `LEGUMES`, `EGGS`, `OTHER_VEGETABLES` | `ALCOHOL`, `FRIED_FOODS`, `PROCESSED_MEAT`, `SUGARY_DRINKS` |
| Dẻo dai & phục hồi | `LEAFY_GREENS`, `OTHER_VEGETABLES`, `FRUITS`, `OILY_FISH`, `TOFU_SOY`, `WHOLE_GRAINS`, `LEGUMES`, `EGGS`, `LEAN_POULTRY`, `HEALTHY_OILS` | `PROCESSED_MEAT`, `ALCOHOL`, `SUGARY_DRINKS`, `SALTY_FOODS` |
| Duy trì | `LEAFY_GREENS`, `OTHER_VEGETABLES`, `FRUITS`, `LEAN_POULTRY`, `WHITE_FISH`, `WHOLE_GRAINS`, `EGGS`, `LEGUMES`, `TOFU_SOY`, `LOW_FAT_DAIRY` | `SUGARY_DRINKS`, `SWEETS`, `PROCESSED_MEAT`, `ALCOHOL` |

## 10. Gói tập, lịch PT

- **Ngày hiệu lực** (`membershipDates`): tính lại **lúc thanh toán thành công**, không dùng ngày ước tính lúc đăng ký. Gói hiện tại còn hạn đến hết hôm nay thì gói mới bắt đầu ngày mai và ở trạng thái `UPCOMING`. `endDate = startDate + durationDays − 1`.
- **Khung giờ trống** (`freeSlots`): giờ rảnh hằng tuần, cộng ngoại lệ thêm giờ, trừ ngoại lệ bận, trừ lịch `REQUESTED` và `CONFIRMED`, trừ ngày nghỉ lễ. Khung chia từ đầu mỗi khoảng, chỉ giữ khung bắt đầu **sau** giờ hiện tại và không sau ngày hết hạn gói.
- **Hủy lịch** (`cancel`): Member hủy khi còn **từ đủ** 12 giờ thì không trừ buổi. Trainer hủy lúc nào cũng không trừ.
- **Số buổi PT**: `REQUESTED` → `reserved + 1`; hủy đúng hạn, từ chối, hết hạn chờ → `reserved − 1`; hoàn thành, vắng, hủy muộn → `reserved − 1`, `used + 1`.

## 11. Thanh toán VNPay và mã QR

**Chữ ký.** Sắp tham số theo tên, bỏ tham số rỗng, `vnp_SecureHash`, `vnp_SecureHashType`; mã hóa URL cả tên và giá trị (khoảng trắng thành `+`), nối bằng `&`, HMAC-SHA512 với khóa bí mật. `vnp_Amount` = số tiền × 100. Ca kiểm thử dùng khóa giả. Khi có tài khoản sandbox, đối chiếu lại với tài liệu VNPay cấp kèm.

**Quyết định khi nhận IPN**, xét theo thứ tự:

| Điều kiện | `RspCode` | Việc làm |
|---|---|---|
| Sai chữ ký | 97 | Ghi log cảnh báo, không đổi gì |
| Không có `transactionRef` | 01 | Không đổi gì |
| Sai số tiền | 04 | Ghi log cảnh báo |
| `Payment` đã `SUCCESS` hoặc `REFUNDED` | 02 | Không đổi gì |
| Cổng báo chưa xong (`vnp_TransactionStatus = 01`) | 00 | Giữ `PENDING`, đối soát hỏi tiếp |
| Cổng báo thất bại | 00 | `PENDING → FAILED` (đã `FAILED` thì trả 02) |
| Thành công, `Membership` còn `PENDING_PAYMENT` | 00 | `SUCCESS` và kích hoạt gói |
| Thành công, `Membership` ở trạng thái khác | 00 | `SUCCESS`, `refundRequired = true`, báo Admin |
| Lỗi ngoài dự kiến | 99 | Hoàn tác transaction, VNPay sẽ gửi lại |

`FAILED` không phải trạng thái cuối: VNPay báo thành công muộn thì vẫn xét như `PENDING`. Chỉ coi là **thành công** khi cả `vnp_ResponseCode` và `vnp_TransactionStatus` bằng `00`. Trạng thái `04`, `07` (khách có thể đã bị trừ tiền) là thất bại kèm cảnh báo và `AuditLog`.

**Đối soát chủ động** (`querydr`) dùng chung bảng này, thêm các quy tắc:

- Mọi mốc theo giờ thật. Hỏi khi `PENDING` quá 5 phút **hoặc** link đã hết hạn; ứng dụng đang mở `getMyPayment` thì hỏi từ giây thứ 30. Hai lần hỏi cách nhau ít nhất 30 giây, `vnp_RequestId` mới mỗi lần.
- Link hết hạn trước gói 90 giây. Gói còn dưới 2,5 phút thì không tạo giao dịch nữa.
- `vnp_ResponseCode = 00` chỉ nghĩa là hỏi được; đã trả tiền hay chưa nằm ở `vnp_TransactionStatus`.
- Chưa trả (`01`) hoặc không có giao dịch (`91`): sau khi link hết hạn 3 phút mới chuyển `FAILED`.
- Lỗi khi hỏi (`94`, `97`, `99`, quá thời gian, sai chữ ký): giữ `PENDING`, hỏi lại sau. Link hết hạn đủ 60 phút mà vẫn không hỏi được thì chuyển `FAILED`, ghi log cảnh báo và `AuditLog` `PAYMENT_UNVERIFIED` để Admin tra trên trang quản lý của VNPay; IPN đến muộn vẫn xét theo bảng trên.

**Mã QR** (đợt 3): `GYM1.{mã hội viên}.{khung}.{16 ký tự đầu của HMAC-SHA256 dạng hex}`, khung = giây Unix ÷ 30. Chấp nhận lệch một khung.

## 12. Nhập CSV InBody

Cột nhận diện theo tên, không phân biệt hoa thường và dấu cách; bảng ánh xạ đặt trong `application.yml` để sửa khi có file thật.

| Trường | Tên cột chấp nhận | Bắt buộc | Miền giá trị |
|---|---|---|---|
| Mã hội viên / SĐT | `ID`, `Member ID`, `Phone`, `Mã hội viên`, `SĐT` | Có | Khớp `member_code` hoặc `phone` sau khi bỏ dấu cách, dấu gạch; `+84` đổi thành `0` |
| Ngày đo | `Test Date / Time`, `Date`, `Ngày đo` | Có | `yyyy.MM.dd HH:mm`, `yyyy-MM-dd HH:mm`, `dd/MM/yyyy HH:mm`; thiếu giờ lấy 00:00; không ở tương lai |
| Cân nặng (kg) | `Weight`, `Cân nặng` | Có | 20–400 |
| Chiều cao (cm) | `Height`, `Chiều cao` | Có | 100–250 |
| % mỡ | `PBF`, `Percent Body Fat`, `% mỡ` | Không | 1–75 |
| Khối cơ xương (kg) | `SMM`, `Skeletal Muscle Mass` | Không | > 0 |
| % khối cơ xương so với chuẩn | `SMM %`, `SMM (% of standard)` | Không | > 0 |
| Mỡ nội tạng | `Visceral Fat Level`, `VFL` | Không | ≥ 0 |
| BMR (kcal) | `BMR`, `Basal Metabolic Rate` | Không | 500–5.000 |

File UTF-8 (có hoặc không có BOM), dấu phân cách `,` hoặc `;`, tối đa 5 MB và 2.000 dòng. Kết quả từng dòng: `VALID`, `NO_MEMBER`, `DUPLICATE` (cùng Member, cùng thời điểm, tính cả trùng trong file), `NOT_APP_ELIGIBLE` (16–17 tuổi), `INVALID`. Các tên cột trên là phỏng đoán theo dòng máy phổ biến, **phải kiểm lại với file thật** của phòng gym.

## 13. Danh sách ca kiểm thử

| File | Nhóm | Lớp chịu trách nhiệm | Số ca |
|---|---|---|---|
| `01-chon-kieu-lich.json` | `determineSplitOptions` | SplitSchedulingService | 9 |
| `01-chon-kieu-lich.json` | `validateCatalog` | SplitCatalogValidator, CatalogService gọi (BR-26) | 3 |
| `02-lui-lich.json` | `shift` | WeekShiftCalculator | 7 |
| `02-lui-lich.json` | `generateWeek` | WeekScheduleGenerator, WorkoutSessionService gọi | 3 |
| `03-chuyen-can.json` | `daysAbsent` | AttendanceService | 5 |
| `03-chuyen-can.json` | `missedStreak` | AttendanceService | 3 |
| `03-chuyen-can.json` | `reminderLevel` | AttendanceService | 4 |
| `03-chuyen-can.json` | `weekTally` | AttendanceService | 3 |
| `03-chuyen-can.json` | `weeklyStreak` | AttendanceService | 4 |
| `03-chuyen-can.json` | `evaluateLowAttendance` | AttendanceService | 4 |
| `04-danh-gia-the-trang.json` | `assess` | BodyAssessmentService | 10 |
| `05-chon-bai.json` | `estimateMinutes` | SessionDurationEstimator | 1 |
| `05-chon-bai.json` | `validate` | PlanValidator | 11 |
| `05-chon-bai.json` | `ruleSelect` | RuleBasedExerciseSelector, CandidateFilter | 5 |
| `05-chon-bai.json` | `substitutes` | SubstituteFinder | 4 |
| `05-chon-bai.json` | `suggestWeight` | WeightSuggestion, WorkoutSessionService gọi | 5 |
| `06-dinh-duong.json` | `ruleSelectFoods` | NutritionService | 3 |
| `06-dinh-duong.json` | `calculate` | NutritionCalculator | 6 |
| `06-dinh-duong.json` | `weeklyChange` | NutritionCalculator | 3 |
| `06-dinh-duong.json` | `adjustTarget` | NutritionCalculator | 6 |
| `07-goi-lich-thanh-toan.json` | `membershipDates` | MembershipService | 4 |
| `07-goi-lich-thanh-toan.json` | `freeSlots` | AppointmentService | 6 |
| `07-goi-lich-thanh-toan.json` | `cancel` | AppointmentService | 5 |
| `07-goi-lich-thanh-toan.json` | `vnpaySign` | VnpayGateway | 1 |
| `07-goi-lich-thanh-toan.json` | `ipnDecision` | PaymentService | 7 |
| `07-goi-lich-thanh-toan.json` | `qrToken` | CheckInService (đợt 3) | 1 |
| `07-goi-lich-thanh-toan.json` | `qrValid` | CheckInService (đợt 3) | 4 |

`bai-tap.json` là danh mục bài tập của `V3__seed_catalog.sql` dưới dạng JSON, dùng làm đầu vào cho `ruleSelect`, `validate`, `substitutes`. Trong ca kiểm thử, bài tập được gọi bằng tên tiếng Anh.

Ngoài các ca này, mỗi module cần kiểm thử tích hợp với PostgreSQL thật (Testcontainers) cho: IPN gửi hai lần đồng thời, hai người đặt cùng khung giờ, quét mặt hai lần liên tiếp, tác vụ cuối ngày chạy lại hai lần.
