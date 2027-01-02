# 02 – Mô hình lớp

**Căn cứ:** baseline v1.6, `01-kien-truc.md`, `03-co-so-du-lieu.dbml` · **Ngày:** 26/12/2026

---

# PHẦN A – PHÂN TÍCH LÝ THUYẾT

## 1. Nguyên tắc

- **Một tên cho mọi nơi.** Tên lớp trong tài liệu này trùng tên thực thể ở Use Case và tên bảng ở CSDL. Tên lớp và toàn bộ thuộc tính trong Hình 2.1 → 2.5 đã được so khớp tự động với lược đồ, không có sai lệch.
- **Quy tắc nằm gần dữ liệu.** Chuyển trạng thái và bất biến của một thực thể nằm trong chính lớp đó. Quy tắc liên quan nhiều thực thể nằm ở lớp thuật toán hoặc service.
- **Quan hệ hợp thành** (hình thoi đặc) nghĩa là phần con không tồn tại độc lập. Quan hệ giữa hai module chỉ giữ bằng mã định danh, không ánh xạ JPA trực tiếp.

## 2. Vì sao Member và Trainer không kế thừa User

Ở phân tích, `User` là tác nhân cha của Member, Trainer, Admin. Khi thiết kế, quan hệ này chuyển thành **liên kết 1–1**: `User` giữ thông tin đăng nhập, `Member` và `Trainer` giữ hồ sơ nghiệp vụ. Ba lý do:

1. Vai trò là dữ liệu (`Role`), thêm vai trò lễ tân không phải thêm lớp con.
2. Hội viên 16–17 tuổi có hồ sơ nhưng không được đăng nhập: chỉ cần `User.status = NO_LOGIN`.
3. `Admin` không có thuộc tính riêng nên không cần lớp hay bảng riêng.

---

# PHẦN B – ĐẦU RA KỸ THUẬT

## 3. Lớp miền

### 3.1. Tài khoản, hội viên, gói tập, thanh toán (Hình 2.1)

```plantuml
@startuml CLS_01_Account_Membership
title Lớp miền – Tài khoản, hội viên, gói tập, thanh toán
hide empty members
class User {
  fullName : String
  email : String
  phone : String
  passwordHash : String
  status : UserStatus
  mustChangePassword : boolean
  --
  canLogin() : boolean
}
class Role { 
  code : String 
}
class Permission { 
  code : String 
}
class Member {
  memberCode : String
  gender : Gender
  dateOfBirth : LocalDate
  guardianName : String
  guardianPhone : String
  qrSecret : String
  --
  ageOn(date) : int
  isAppEligible(date) : boolean
}
class Trainer {
  bio : String
  specialties : String
  maxMembers : int
  isPublic : boolean
}
class ConsentRecord {
  type : ConsentType
  grantedBy : ConsentGrantor
  grantedAt : Instant
  revokedAt : Instant
}
class FaceData {
  sampleNo : int
  embedding : float[512]
  modelName : String
}
class MembershipPackage {
  name : String
  durationDays : int
  price : long
  ptSessionCount : int
  status : PackageStatus
  --
  includesTrainer() : boolean
}
class Membership {
  status : MembershipStatus
  price : long
  startDate : LocalDate
  endDate : LocalDate
  paymentDeadline : Instant
  --
  activate(today)
  expire()
  cancel(reason)
  shiftDates(days)
}
class PTSessionBalance {
  total : int
  used : int
  reserved : int
  version : int
  --
  available() : int
  reserve()
  release()
  consume()
}
class Payment {
  transactionRef : String
  method : PaymentMethod
  status : PaymentStatus
  amount : long
  refundRequired : boolean
  paidAt : Instant
  --
  markSuccess(gatewayNo, at)
  markFailed()
}
User "*" --> "1" Role
Role "*" -- "*" Permission
Member "1" --> "1" User
Trainer "1" --> "1" User
Member "1" *-- "0..5" FaceData
Member "1" *-- "*" ConsentRecord
Member "1" -- "*" Membership
Membership "*" --> "1" MembershipPackage
Membership "0..1" --> "0..1" Membership : previous
Membership "*" --> "0..1" Trainer : preferredTrainer
Membership "1" *-- "0..1" PTSessionBalance
Membership "1" -- "*" Payment
@enduml
```

### 3.2. Check-in và chỉ số cơ thể (Hình 2.2)

```plantuml
@startuml CLS_02_CheckIn_Body
title Lớp miền – Check-in và chỉ số cơ thể
hide empty members
class Member
class Membership
class KioskDevice {
  name : String
  apiKeyHash : String
  isActive : boolean
}
class CheckIn {
  method : CheckInMethod
  checkedInAt : Instant
  businessDate : LocalDate
  similarity : float
  reason : String
}
class CheckInRejection {
  method : CheckInMethod
  reasonCode : RejectionReason
  occurredAt : Instant
}
class InBodyImportBatch {
  fileName : String
  status : ImportStatus
  totalRows : int
  importedRows : int
  errorRows : int
  report : List<ImportRow>
}
class BodyMetric {
  source : MetricSource
  measuredAt : Instant
  weightKg : BigDecimal
  heightCm : BigDecimal
  bodyFatPercent : BigDecimal
  bodyFatMethod : BodyFatMethod
  skeletalMuscleMassKg : BigDecimal
  skeletalMusclePercentOfStandard : BigDecimal
  visceralFatLevel : BigDecimal
  bmrKcal : Integer
  --
  bmi() : BigDecimal
}
class WeightLog {
  loggedOn : LocalDate
  weightKg : BigDecimal
}
class BodyAssessment {
  maxImpactLevel : ImpactLevel
  assessedAt : Instant
}
class BodyAssessmentFinding {
  type : FindingType
  measuredValue : BigDecimal
  thresholdValue : BigDecimal
  basis : FindingBasis
  measuredAt : Instant
}
class BodyFatReference <<Should>> {
  gender : Gender
  representativePercent : BigDecimal
  imagePath : String
}
Member "1" -- "*" CheckIn
Member "0..1" -- "*" CheckInRejection
CheckIn "*" --> "1" Membership
CheckIn "*" --> "0..1" KioskDevice
CheckInRejection "*" --> "0..1" KioskDevice
Member "1" -- "*" BodyMetric
Member "1" -- "*" WeightLog
InBodyImportBatch "0..1" -- "*" BodyMetric
BodyMetric "1" -- "1" BodyAssessment
BodyAssessment "1" *-- "*" BodyAssessmentFinding
BodyMetric "*" --> "0..1" BodyFatReference
@enduml
```

### 3.3. Thư viện bài tập và danh mục kế hoạch (Hình 2.3)

```plantuml
@startuml CLS_03_Exercise_Catalog
title Lớp miền – Thư viện bài tập và danh mục kế hoạch
hide empty members
class Exercise {
  name : String
  nameVi : String
  instructions : String
  category : ExerciseCategory
  mechanic : Mechanic
  difficulty : Level
  impactLevel : ImpactLevel
  measurementType : MeasurementType
  perSide : boolean
  videoSource : VideoSource
  videoUrl : String
  status : ExerciseStatus
  submittedAt : Instant
  reviewedAt : Instant
  reviewNote : String
  --
  submit()
  approve(reviewer)
  reject(reviewer, note)
  archive()
  primaryMuscles() : Set<MuscleGroup>
}
class ExerciseMuscleGroup { 
  role : MuscleRole 
}
class ExerciseContraindication { 
  bodyRegion : BodyRegion 
}
class MuscleGroup {
  code : String
  name : String
}
class Equipment {
  name : String
  deletedAt : Instant
}
class TrainingGoal {
  code : String
  requiresTrainer : boolean
  kcalAdjustPercent : int
  proteinGPerKg : BigDecimal
  weeklyChangeMinPercent : BigDecimal
  weeklyChangeMaxPercent : BigDecimal
}
class WorkoutSplit {
  code : String
  allowedSessionCounts : List<Integer>
  minLevel : Level
  maxLevel : Level
  --
  accepts(level) : boolean
  sessionSequence(n) : List<SplitSessionTemplate>
}
class GoalSplit { 
  priority : int 
}
class SplitSessionTemplate {
  cycleOrder : int
  code : String
  name : String
  category : ExerciseCategory
  --
  sharesMuscleWith(other) : boolean
}
class FoodGroup {
  code : String
  name : String
  allergenTags : Set<String>
  costLevel : BudgetLevel
}
class Member
class FavoriteExercise <<Should>>
Exercise "1" *-- "1..*" ExerciseMuscleGroup
ExerciseMuscleGroup "*" --> "1" MuscleGroup
Exercise "1" *-- "*" ExerciseContraindication
Exercise "*" -- "*" Equipment : cần dùng
TrainingGoal "1" *-- "*" GoalSplit
GoalSplit "*" --> "1" WorkoutSplit
WorkoutSplit "1" *-- "1..*" SplitSessionTemplate
SplitSessionTemplate "*" -- "1..*" MuscleGroup : nhóm cơ chính
Member "1" -- "*" FavoriteExercise
FavoriteExercise "*" --> "1" Exercise
@enduml
```

### 3.4. Kế hoạch tập luyện và dinh dưỡng (Hình 2.4)

```plantuml
@startuml CLS_04_Plan
title Lớp miền – Kế hoạch tập luyện và dinh dưỡng
hide empty members
class Member
class TrainingProfile {
  level : Level
  availableDays : Set<DayOfWeek>
  maxSessionMinutes : int
  injuredRegions : Set<BodyRegion>
}
class NutritionProfile {
  budgetLevel : BudgetLevel
  favoriteFoods : String
  allergies : Set<String>
}
class WorkoutPlan {
  level : Level
  availableDays : Set<DayOfWeek>
  maxSessionMinutes : int
  injuredRegions : Set<BodyRegion>
  status : PlanStatus
  statusChangedAt : Instant
  generatedBy : PlanSource
  rejectReason : String
  startDate : LocalDate
  endDate : LocalDate
  missedStreak : int
  --
  submitForReview()
  returnToDraft()
  edit(sessions, minutes, preferences)
  activate(start, weeks)
  approve(reviewer, preferences, start, weeks)
  moveTrainingDays(days, availableDays)
  reject(trainer, reason)
  archive()
}
class WorkoutPlanSession {
  sessionOrder : int
  dayOfWeek : DayOfWeek
  estimatedMinutes : int
}
class WorkoutPlanExercise {
  orderInSession : int
  sets : int
  repMin : Integer
  repMax : Integer
  durationSeconds : Integer
  restSeconds : int
  overrideReason : String
}
class WorkoutSession {
  weekStart : LocalDate
  originalDate : LocalDate
  scheduledDate : LocalDate
  status : SessionStatus
  statusReason : SessionStatusReason
  sessionType : SessionType
  startedAt : Instant
  finishedAt : Instant
  perceivedEffort : Effort
  --
  attachAppointment(appointment)
  detachAppointment()
  markAttended()
  markMissed()
  skip(reason)
}
class WorkoutSessionExercise {
  isSwapped : boolean
  swapReason : SwapReason
  --
  swapTo(exercise, reason)
  restore()
}
class WorkoutLog {
  setNo : int
  weightKg : BigDecimal
  reps : Integer
  durationSeconds : Integer
}
class MealPlan {
  status : MealPlanStatus
  bmrKcal : int
  bmrSource : BmrSource
  tdeeKcal : int
  targetKcal : int
  proteinG : int
  carbG : int
  fatG : int
  effectiveFrom : LocalDate
}
class MealPlanFoodGroup { 
  advice : FoodAdvice 
}
class PlanGeneration {
  type : GenerationType
  status : GenerationStatus
  model : String
  attempts : int
  errorCode : String
}
class PlanProposal {
  type : ProposalType
  status : ProposalStatus
  payload : Map
  expiresAt : Instant
}
class PlanCheckpoint <<Should>> {
  type : CheckpointType
  dueDate : LocalDate
  status : CheckpointStatus
}
class WeeklyStreak <<Should>> {
  weekStart : LocalDate
  requiredCount : int
  attendedCount : int
  result : StreakResult
  streakAfter : int
}
class Appointment
class Exercise
class BodyAssessment
class FoodGroup
class TrainingGoal
class WorkoutSplit
class SplitSessionTemplate
class MuscleGroup
Member "1" -- "0..1" TrainingProfile
Member "1" -- "0..1" NutritionProfile
TrainingProfile "*" --> "1" TrainingGoal
TrainingProfile "*" --> "*" MuscleGroup : focusMuscleGroups
Member "1" -- "*" WorkoutPlan
WorkoutPlan "*" --> "1" WorkoutSplit
WorkoutPlan "*" --> "1" TrainingGoal
WorkoutPlan "*" --> "0..1" BodyAssessment
WorkoutPlan "1" *-- "1..7" WorkoutPlanSession
WorkoutPlanSession "*" --> "1" SplitSessionTemplate
WorkoutPlanSession "1" *-- "1..*" WorkoutPlanExercise
WorkoutPlanExercise "*" --> "1" Exercise
WorkoutPlanSession "1" -- "*" WorkoutSession
WorkoutSession "0..1" --> "0..1" WorkoutSession : rescheduledFrom
WorkoutSession "0..1" --> "0..1" Appointment
WorkoutSession "1" *-- "1..*" WorkoutSessionExercise
WorkoutSessionExercise "*" --> "1" WorkoutPlanExercise : bài gốc
WorkoutSessionExercise "*" --> "1" Exercise : bài thực tế
WorkoutSessionExercise "1" *-- "*" WorkoutLog
Member "1" -- "*" MealPlan
MealPlan "1" *-- "*" MealPlanFoodGroup
MealPlanFoodGroup "*" --> "1" FoodGroup
Member "1" -- "*" PlanGeneration
PlanGeneration "0..1" --> "0..1" WorkoutPlan
PlanGeneration "0..1" --> "0..1" MealPlan
Member "1" -- "*" PlanProposal
WorkoutPlan "1" *-- "0..2" PlanCheckpoint
Member "1" -- "*" WeeklyStreak
@enduml
```

Hai tầng cần phân biệt khi hiện thực: `WorkoutPlanSession` và `WorkoutPlanExercise` là **mẫu một tuần**, chỉ đổi `dayOfWeek` khi hội viên đổi ngày rảnh mà kiểu lịch và số buổi vẫn như cũ (BR-25), áp dụng từ tuần sau; `WorkoutSession` và `WorkoutSessionExercise` là **buổi thật của từng tuần**, chịu lùi lịch, đổi bài, gắn lịch PT.

### 3.5. Phân công PT, lịch hẹn, nhắn tin, thông báo (Hình 2.5)

```plantuml
@startuml CLS_05_Trainer_Chat_Noti
title Lớp miền – Phân công PT, lịch hẹn, nhắn tin, thông báo
hide empty members
class Member
class Trainer
class Membership
class User
class PTSessionBalance
class TrainerAssignment {
  status : AssignmentStatus
  startDate : LocalDate
  endDate : LocalDate
}
class TrainerSchedule {
  dayOfWeek : Integer
  specificDate : LocalDate
  startTime : LocalTime
  endTime : LocalTime
  isAvailable : boolean
}
class Appointment {
  startsAt : Instant
  endsAt : Instant
  status : AppointmentStatus
  memberNote : String
  trainerNote : String
  reason : String
  closedBy : ClosedBy
  --
  confirm()
  reject(reason)
  cancel(user, now, limitHours)
  complete(by)
  markNoShow(by)
}
class Conversation { 
  lastMessageAt : Instant 
}
class Message {
  clientMessageId : UUID
  type : MessageType
  content : String
  imagePath : String
  sentAt : Instant
  readAt : Instant
}
class Notification {
  type : NotificationType
  title : String
  body : String
  dedupKey : String
  pushStatus : PushStatus
  readAt : Instant
}
class NotificationTemplate <<Should>> {
  type : NotificationType
  absenceTier : Integer
  title : String
  body : String
}
TrainerAssignment "*" --> "1" Member
TrainerAssignment "*" --> "1" Trainer
TrainerAssignment "*" --> "1" Membership
Trainer "1" *-- "*" TrainerSchedule
Appointment "*" --> "1" Member
Appointment "*" --> "1" Trainer
Appointment "*" --> "1" PTSessionBalance
Appointment "0..1" --> "0..1" Appointment : rescheduledFrom
Conversation "*" --> "1" Member
Conversation "*" --> "1" Trainer
Conversation "1" *-- "*" Message
Message "*" --> "1" User : sender
Notification "*" --> "1" User : người nhận
Notification "*" --> "0..1" User : sender
@enduml
```

### 3.6. Lớp không đưa vào sơ đồ

| Lớp | Lý do |
|---|---|
| `SystemSetting`, `GymClosure`, `AuditLog`, `JobRun` | Bảng độc lập của module `config` và `job` |
| `RefreshToken`, `OtpCode`, `DeviceToken` | Chi tiết kỹ thuật của `identity`, liên kết n–1 với `User` (riêng `OtpCode` theo email) |
| `Promotion`, `PromotionRedemption`, `ConsultationRequest`, `LandingContent` | Mức Should, làm ở đợt 3 |

Bốn quan hệ nhiều–nhiều không có lớp riêng, ánh xạ bằng bảng nối: `role_permission`, `exercise_equipment`, `split_template_muscle_group`, `training_profile_focus_muscle`.

## 4. Lớp dịch vụ

### 4.1. Module plan (Hình 2.6)

```plantuml
@startuml CLS_06_Plan_Services
title Lớp dịch vụ – module plan
hide empty members
class TrainingProfileService <<Service>> {
  save(userId, preferences)
}
class PlanGenerationService <<Service>> {
  splitOptions(userId)
  request(userId, splitId)
}
class PlanImpactCalculator <<Domain>> {
  compare(current, wishes, options) : Change
}
class WorkoutPlanService <<Service>> {
  apply(userId, planId, disclaimerAccepted)
  approve(trainerId, planId)
  reject(trainerId, planId, reason)
}
class PlanGenerationWorker <<Service>> {
  run(generationId)
}
class WorkoutSessionService <<Service>> {
  generateWeek(planId, weekStart)
  swapExercise(memberId, sessionExerciseId, exerciseId, reason)
  logSet(memberId, sessionExerciseId, set)
}
class AttendanceService <<Service>> {
  closeDay(date)
  daysAbsent(memberId, asOf) : int
}
class NutritionService <<Service>> {
  createMealPlan(memberId)
  adjustWeekly(memberId, weekStart)
}
class SplitSchedulingService <<Domain>> {
  determineSplitOptions(profile, catalog, cap) : List<SplitOption>
  arrangeSessions(split, n, availableDays) : List<PlacedSession>
}
class WeekShiftCalculator <<Domain>> {
  shift(week, missedSession, closures, reason, nextMondayMuscles) : ShiftResult
}
class WeekScheduleGenerator <<Domain>> {
  generate(plan, week, closures, appointments, nextMondayMuscles) : List<GeneratedSession>
}
class SplitCatalogValidator <<Domain>> {
  validate(catalog) : List<CatalogViolation>
}
class WeightSuggestion <<Domain>> {
  suggest(lastSets, repMax) : BigDecimal
}
class CandidateFilter <<Domain>> {
  filter(exercises, profile, maxImpact) : List<Exercise>
}
class PlanValidator <<Domain>> {
  validate(selection, candidates, profile) : ValidationResult
}
class TrainerPlanService <<Service>> {
  check(member, split, sessions) : PlanCheck
  update(plan, split, sessions)
  approve(plan, comment)
  reject(plan, reason)
}
class TrainerPlanChecker <<Domain>> {
  check(sessions, limits, exercises) : Result
}
class SessionDurationEstimator <<Domain>> {
  estimateMinutes(exercises) : int
}
class SubstituteFinder <<Domain>> {
  rank(original, candidates, history) : List<Exercise>
}
class NutritionCalculator <<Domain>> {
  calculate(input) : NutritionTarget
}
interface AiPlanPort <<Port>> {
  selectExercises(request) : ExerciseSelection
  selectFoodGroups(request) : FoodSelection
}
class GeminiAiPlanAdapter <<Adapter>>
class RuleBasedExerciseSelector <<Domain>> {
  select(request) : ExerciseSelection
}
PlanGenerationService ..> PlanGenerationWorker : sau commit
PlanGenerationService --> SplitSchedulingService
TrainingProfileService --> PlanImpactCalculator
WorkoutPlanService --> PlanImpactCalculator
TrainingProfileService --> WorkoutSessionService
WorkoutPlanService --> WorkoutSessionService
PlanGenerationWorker --> SplitSchedulingService
PlanGenerationWorker --> CandidateFilter
PlanGenerationWorker --> AiPlanPort
PlanGenerationWorker --> RuleBasedExerciseSelector
PlanGenerationWorker --> PlanValidator
PlanValidator --> SessionDurationEstimator
TrainerPlanService --> TrainerPlanChecker
TrainerPlanService --> WorkoutSessionService
TrainerPlanChecker --> SessionDurationEstimator
AttendanceService --> WeekShiftCalculator
WeekScheduleGenerator --> WeekShiftCalculator
AttendanceService --> WorkoutSessionService
WorkoutSessionService --> SubstituteFinder
WorkoutSessionService --> WeekScheduleGenerator
WorkoutSessionService --> WeightSuggestion
SubstituteFinder --> CandidateFilter
NutritionService --> NutritionCalculator
NutritionService --> AiPlanPort
GeminiAiPlanAdapter ..|> AiPlanPort
@enduml
```

Các lớp nhãn «Domain» là Java thuần, phải có kiểm thử đơn vị trước khi nối vào service.

### 4.2. Đối chiếu với lớp Control ở giai đoạn phân tích

| Lớp Control trong phân tích | Lớp thiết kế | Thay đổi |
|---|---|---|
| `WorkoutPlanService` | `PlanGenerationService` + `PlanGenerationWorker` + `WorkoutPlanService` | Tách phần gửi yêu cầu và phần chạy nền khỏi việc xem, áp dụng, duyệt |
| `SplitSchedulingService` | `SplitSchedulingService` | Giữ nguyên |
| `BodyAssessmentService` | `BodyAssessmentService` | Giữ nguyên |
| `PlanValidator` | `PlanValidator` + `SessionDurationEstimator` | Tách phần tính thời lượng để màn soạn kế hoạch của PT dùng chung |
| `PaymentService` | `PaymentService` + `VnpayGateway` | Tách phần ký và gọi VNPay |
| `MembershipService` | `MembershipService` | Giữ nguyên |
| `AttendanceService` | `AttendanceService` + `WeekShiftCalculator`; danh sách vắng tập ở `AbsentMemberQuery` | Tách thuật toán và phần truy vấn |
| `NotificationService` | `NotificationService` + `PushDispatcher` | Tách phần gửi push |

## 5. Kiểu liệt kê

| Kiểu | Giá trị |
|---|---|
| `UserStatus` | `PENDING_VERIFICATION`, `ACTIVE`, `LOCKED`, `NO_LOGIN` |
| `Gender` | `MALE`, `FEMALE` |
| `ConsentType` | `BIOMETRIC`, `GUARDIAN`, `PLAN_DISCLAIMER` |
| `ConsentGrantor` | `MEMBER`, `GUARDIAN` |
| `PackageStatus` | `ACTIVE`, `HIDDEN` |
| `MembershipStatus` | `PENDING_PAYMENT`, `UPCOMING`, `ACTIVE`, `PAUSED`, `EXPIRED`, `CANCELLED` |
| `PaymentMethod` | `VNPAY`, `CASH`, `BANK_TRANSFER` |
| `PaymentStatus` | `PENDING`, `SUCCESS`, `FAILED`, `REFUNDED` |
| `CheckInMethod` | `FACE`, `QR`, `MANUAL` |
| `RejectionReason` | `NOT_RECOGNIZED`, `SPOOF_SUSPECTED`, `INVALID_QR`, `NO_MEMBERSHIP`, `MEMBERSHIP_EXPIRED`, `MEMBERSHIP_PAUSED`, `MEMBERSHIP_UPCOMING`, `ACCOUNT_LOCKED` |
| `ImportStatus` | `PREVIEW`, `COMPLETED`, `CANCELLED` |
| `MetricSource` | `INBODY_CSV`, `MANUAL`, `OCR` |
| `BodyFatMethod` | `INBODY`, `DEVICE`, `VISUAL_ESTIMATE` |
| `FindingType` | `HIGH_BMI`, `HIGH_BODY_FAT`, `HIGH_VISCERAL_FAT`, `LOW_MUSCLE_MASS` |
| `FindingBasis` | `MEASURED`, `ESTIMATED` |
| `ImpactLevel` | `LOW`, `MODERATE`, `HIGH` |
| `Level` | `BEGINNER`, `INTERMEDIATE`, `ADVANCED` |
| `ExerciseCategory` | `STRENGTH`, `CARDIO`, `HYBRID`, `RECOVERY` |
| `Mechanic` | `COMPOUND`, `ISOLATION` |
| `MeasurementType` | `REPS`, `DURATION` |
| `VideoSource` | `UPLOAD`, `YOUTUBE` |
| `ExerciseStatus` | `DRAFT`, `PENDING_REVIEW`, `PUBLISHED`, `ARCHIVED` |
| `MuscleRole` | `PRIMARY`, `SECONDARY` |
| `BodyRegion` | `NECK`, `SHOULDER`, `ELBOW`, `WRIST`, `LOWER_BACK`, `HIP`, `KNEE`, `ANKLE` |
| `BudgetLevel` | `LOW`, `MEDIUM`, `HIGH` |
| `PlanStatus` | `DRAFT`, `PENDING_REVIEW`, `ACTIVE`, `ARCHIVED` |
| `PlanSource` | `AI`, `RULE`, `TRAINER` |
| `SessionStatus` | `PLANNED`, `ATTENDED`, `RESCHEDULED`, `MISSED`, `SKIPPED` |
| `SessionStatusReason` | `MISSED_SHIFT`, `HOLIDAY`, `PLAN_REPLACED`, `MEMBERSHIP_INACTIVE` |
| `SessionType` | `SELF`, `WITH_TRAINER` |
| `Effort` | `EASY`, `MODERATE`, `HARD` |
| `SwapReason` | `EQUIPMENT_BROKEN`, `EQUIPMENT_BUSY`, `PERSONAL`, `OTHER` |
| `MealPlanStatus` | `DRAFT`, `ACTIVE`, `ARCHIVED` |
| `BmrSource` | `INBODY`, `FORMULA` |
| `FoodAdvice` | `RECOMMENDED`, `LIMITED` |
| `GenerationType` | `WORKOUT`, `MEAL` |
| `GenerationStatus` | `QUEUED`, `RUNNING`, `SUCCEEDED`, `FAILED` |
| `ProposalType` | `REDUCE_SCHEDULE`, `INACTIVE_RESTART`, `IMPACT_CHANGED`, `CYCLE_END` |
| `ProposalStatus` | `PENDING`, `ACCEPTED`, `DECLINED`, `EXPIRED` |
| `AssignmentStatus` | `SCHEDULED`, `ACTIVE`, `ENDED` |
| `AppointmentStatus` | `REQUESTED`, `CONFIRMED`, `REJECTED`, `EXPIRED`, `CANCELLED`, `LATE_CANCELLED`, `COMPLETED`, `NO_SHOW` |
| `ClosedBy` | `TRAINER`, `SYSTEM` |
| `MessageType` | `TEXT`, `IMAGE` |
| `PushStatus` | `PENDING`, `SENT`, `FAILED`, `NOT_REQUIRED` |
| `CheckpointType` | `MID`, `END` |
| `CheckpointStatus` | `UPCOMING`, `OPEN`, `COMPLETED` |
| `StreakResult` | `ACHIEVED`, `NEUTRAL`, `BROKEN` |
| `NotificationType` | Không ràng buộc ở CSDL để dễ thêm loại mới; danh sách theo bảng sự kiện ở `01-kien-truc.md` mục 5 và `MOTIVATION` |

## 6. Máy trạng thái

| Thực thể | Nơi định nghĩa | Phương thức chuyển trạng thái |
|---|---|---|
| `Membership` | Đặc tả v1.4, Phụ lục A; thêm `UPCOMING → CANCELLED` khi hoàn tiền | `activate`, `expire`, `cancel` |
| `Payment`, `Appointment`, `WorkoutPlan` | Baseline v1.6, mục 7.4 | Như Hình 2.1, 2.4, 2.5 |
| `WorkoutSession` | Đặc tả v1.4, Phụ lục E; thêm điều chỉnh theo xác nhận muộn của PT (BR-38) | `markAttended`, `markMissed`, `skip`; lùi lịch qua `WeekShiftCalculator` |
| `Exercise` | Đặc tả v1.4, Phụ lục F | `submit`, `approve`, `reject`, `archive` |

Gọi phương thức chuyển trạng thái sai thời điểm phải ném `IllegalStateTransitionException`, API trả mã 409.

## 7. Bất biến và nơi bảo vệ

| Bất biến | Trong mã nguồn | Trong CSDL |
|---|---|---|
| Mỗi Member tối đa một gói đang dùng, một gói nối tiếp, một gói chờ trả tiền | `MembershipService` | `ux_membership_current`, `_upcoming`, `_pending` |
| Mỗi gói chỉ có một khoản thanh toán hợp lệ | `Payment.markSuccess` | `ux_payment_success` |
| Mỗi Member tối đa một kế hoạch tập, một kế hoạch ăn đang áp dụng | `WorkoutPlan.apply` | `ux_workout_plan_active`, `ux_meal_plan_active` |
| Mỗi Member tối đa một PT phụ trách | `TrainerAssignmentService` | `ux_assignment_active` |
| Mỗi ngày tối đa một buổi `PLANNED` | `WeekShiftCalculator` | `ex_session_one_per_day` |
| PT và Member không trùng giờ hẹn | `AppointmentService` | `ex_appointment_trainer`, `ex_appointment_member` |
| Không đặt quá số buổi PT | `PTSessionBalance.reserve` | `ck_pt_balance` |
| Buổi PT luôn có lịch hẹn | `WorkoutSession.attachAppointment` | `ck_session_trainer` |
| Hội viên không đăng nhập thì không có mật khẩu | `User.canLogin` | `ck_app_user_credentials` |
| Không hai buổi cùng nhóm cơ ở hai ngày liền kề (BR-22) | `SplitSchedulingService`, BR-40 | Không, chỉ kiểm tra bằng mã nguồn |
| Calo mục tiêu không thấp hơn BMR | `NutritionCalculator` | `ck_meal_floor` |
