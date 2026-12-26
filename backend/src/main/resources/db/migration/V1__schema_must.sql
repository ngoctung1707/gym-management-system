-- =====================================================================
-- V1 – Lược đồ cho phạm vi MUST. Hệ thống quản lý phòng gym (baseline v1.6)
-- PostgreSQL 16+ với pgvector, btree_gist
-- Quy ước: bảng = tên thực thể dạng snake_case; tiền = VND, số nguyên;
-- mốc thời gian = timestamptz (UTC); ngày nghiệp vụ = date theo Asia/Ho_Chi_Minh
-- Thứ trong tuần theo ISO: 1 = thứ Hai … 7 = Chủ nhật
-- =====================================================================
CREATE EXTENSION IF NOT EXISTS vector;
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- ---------------------------------------------------------------- AUTH
CREATE TABLE role (
  id    bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  code  varchar(30) NOT NULL UNIQUE,
  name  varchar(100) NOT NULL
);
CREATE TABLE permission (
  id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  code        varchar(80) NOT NULL UNIQUE,
  description varchar(255)
);
CREATE TABLE role_permission (
  role_id       bigint NOT NULL REFERENCES role(id),
  permission_id bigint NOT NULL REFERENCES permission(id),
  PRIMARY KEY (role_id, permission_id)
);

-- Thực thể User (tên bảng tránh từ khóa "user")
CREATE TABLE app_user (
  id                   bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  role_id              bigint NOT NULL REFERENCES role(id),
  full_name            varchar(120) NOT NULL,
  email                varchar(160) UNIQUE,
  phone                varchar(20) UNIQUE,
  password_hash        varchar(100),
  avatar_path          varchar(255),
  status               varchar(30) NOT NULL DEFAULT 'PENDING_VERIFICATION'
                       CHECK (status IN ('PENDING_VERIFICATION','ACTIVE','LOCKED','NO_LOGIN')),
  must_change_password boolean NOT NULL DEFAULT false,
  last_login_at        timestamptz,
  created_at           timestamptz NOT NULL DEFAULT now(),
  updated_at           timestamptz NOT NULL DEFAULT now(),
  -- Hội viên 16–17 tuổi do quầy quản lý: NO_LOGIN, không có email/mật khẩu (BR-49)
  CONSTRAINT ck_app_user_credentials CHECK (
    (status = 'NO_LOGIN' AND password_hash IS NULL)
    OR (status <> 'NO_LOGIN' AND email IS NOT NULL AND password_hash IS NOT NULL))
);
CREATE INDEX ix_app_user_role ON app_user(role_id);

CREATE TABLE refresh_token (
  id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  user_id        bigint NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
  token_hash     varchar(64) NOT NULL UNIQUE,
  family_id      uuid NOT NULL,
  device_name    varchar(120),
  expires_at     timestamptz NOT NULL,
  revoked_at     timestamptz,
  created_at     timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX ix_refresh_token_user ON refresh_token(user_id);
CREATE INDEX ix_refresh_token_family ON refresh_token(family_id);

CREATE TABLE otp_code (
  id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  email       varchar(160) NOT NULL,
  purpose     varchar(30) NOT NULL CHECK (purpose IN ('REGISTER','RESET_PASSWORD')),
  code_hash   varchar(64) NOT NULL,
  attempts    smallint NOT NULL DEFAULT 0,
  expires_at  timestamptz NOT NULL,
  consumed_at timestamptz,
  created_at  timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX ix_otp_code_lookup ON otp_code(email, purpose, created_at DESC);

CREATE TABLE device_token (
  id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  user_id      bigint NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
  token        varchar(255) NOT NULL UNIQUE,
  platform     varchar(20) NOT NULL CHECK (platform IN ('ANDROID','IOS')),
  last_seen_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX ix_device_token_user ON device_token(user_id);

-- ------------------------------------------------------------- PROFILE
CREATE TABLE member (
  id                bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  user_id           bigint NOT NULL UNIQUE REFERENCES app_user(id),
  member_code       varchar(20) NOT NULL UNIQUE,
  gender            varchar(10) NOT NULL CHECK (gender IN ('MALE','FEMALE')),
  date_of_birth     date NOT NULL,
  guardian_name     varchar(120),
  guardian_phone    varchar(20),
  guardian_relation varchar(40),
  qr_secret         varchar(64) NOT NULL,
  created_by_id     bigint REFERENCES app_user(id),
  created_at        timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE trainer (
  id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  user_id          bigint NOT NULL UNIQUE REFERENCES app_user(id),
  bio              text,
  specialties      varchar(255),
  certificates     text,
  experience_years smallint CHECK (experience_years >= 0),
  max_members      smallint NOT NULL DEFAULT 20 CHECK (max_members > 0),
  is_public        boolean NOT NULL DEFAULT true
);

CREATE TABLE consent_record (
  id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  member_id   bigint NOT NULL REFERENCES member(id),
  type        varchar(30) NOT NULL CHECK (type IN ('BIOMETRIC','GUARDIAN','PLAN_DISCLAIMER')),
  granted_by  varchar(20) NOT NULL CHECK (granted_by IN ('MEMBER','GUARDIAN')),
  doc_version varchar(20) NOT NULL,
  granted_at  timestamptz NOT NULL DEFAULT now(),
  revoked_at  timestamptz
);
CREATE INDEX ix_consent_member ON consent_record(member_id, type);

-- NFR-03: chỉ lưu vector đặc trưng, không lưu ảnh
CREATE TABLE face_data (
  id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  member_id     bigint NOT NULL REFERENCES member(id) ON DELETE CASCADE,
  sample_no     smallint NOT NULL CHECK (sample_no BETWEEN 1 AND 5),
  embedding     vector(512) NOT NULL,
  model_name    varchar(60) NOT NULL,
  quality_score real,
  created_at    timestamptz NOT NULL DEFAULT now(),
  UNIQUE (member_id, sample_no)
);

-- ------------------------------------------------------------- CONFIG
CREATE TABLE system_setting (
  key           varchar(80) PRIMARY KEY,
  value         varchar(255) NOT NULL,
  value_type    varchar(20) NOT NULL CHECK (value_type IN ('INT','DECIMAL','STRING','BOOLEAN','TIME')),
  description   varchar(255) NOT NULL,
  updated_by_id bigint REFERENCES app_user(id),
  updated_at    timestamptz NOT NULL DEFAULT now()
);
CREATE TABLE gym_closure (
  id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  closed_on     date NOT NULL UNIQUE,
  reason        varchar(255) NOT NULL,
  created_by_id bigint REFERENCES app_user(id)
);
CREATE TABLE audit_log (
  id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  actor_id    bigint REFERENCES app_user(id),
  action      varchar(60) NOT NULL,
  target_type varchar(60) NOT NULL,
  target_id   bigint,
  detail      jsonb,
  created_at  timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX ix_audit_log_time ON audit_log(created_at DESC);

-- Nhật ký tác vụ định kỳ: mỗi tác vụ chạy xong một lần cho một ngày nghiệp vụ
CREATE TABLE job_run (
  id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  job_name        varchar(60) NOT NULL,
  business_date   date NOT NULL,
  status          varchar(20) NOT NULL CHECK (status IN ('RUNNING','SUCCEEDED','PARTIAL','FAILED')),
  processed_count integer NOT NULL DEFAULT 0,
  failed_count    integer NOT NULL DEFAULT 0,
  started_at      timestamptz NOT NULL DEFAULT now(),
  finished_at     timestamptz,
  UNIQUE (job_name, business_date)
);

-- --------------------------------------------------------------- PKG
CREATE TABLE membership_package (
  id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  name             varchar(120) NOT NULL,
  description      text,
  duration_days    integer NOT NULL CHECK (duration_days > 0),
  price            bigint NOT NULL CHECK (price >= 0),
  pt_session_count integer NOT NULL DEFAULT 0 CHECK (pt_session_count >= 0),
  max_freeze_days  integer NOT NULL DEFAULT 0 CHECK (max_freeze_days >= 0),
  status           varchar(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','HIDDEN')),
  created_at       timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE membership (
  id                   bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  member_id            bigint NOT NULL REFERENCES member(id),
  package_id           bigint NOT NULL REFERENCES membership_package(id),
  previous_id          bigint REFERENCES membership(id),
  preferred_trainer_id bigint REFERENCES trainer(id),
  status               varchar(20) NOT NULL
                       CHECK (status IN ('PENDING_PAYMENT','UPCOMING','ACTIVE','PAUSED','EXPIRED','CANCELLED')),
  price                bigint NOT NULL CHECK (price >= 0),
  start_date           date NOT NULL,
  end_date             date NOT NULL,              -- ngày cuối còn hiệu lực
  payment_deadline     timestamptz,
  activated_at         timestamptz,
  cancelled_at         timestamptz,
  cancel_reason        varchar(255),
  created_by_id        bigint REFERENCES app_user(id),
  created_at           timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT ck_membership_dates CHECK (end_date >= start_date)
);
-- BR-43: tối đa một gói đang dùng, một gói nối tiếp, một gói chờ thanh toán
CREATE UNIQUE INDEX ux_membership_current  ON membership(member_id) WHERE status IN ('ACTIVE','PAUSED');
CREATE UNIQUE INDEX ux_membership_upcoming ON membership(member_id) WHERE status = 'UPCOMING';
CREATE UNIQUE INDEX ux_membership_pending  ON membership(member_id) WHERE status = 'PENDING_PAYMENT';
CREATE INDEX ix_membership_status_end ON membership(status, end_date);

CREATE TABLE pt_session_balance (
  id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  membership_id bigint NOT NULL UNIQUE REFERENCES membership(id),
  total         integer NOT NULL CHECK (total > 0),
  used          integer NOT NULL DEFAULT 0 CHECK (used >= 0),
  reserved      integer NOT NULL DEFAULT 0 CHECK (reserved >= 0),
  version       integer NOT NULL DEFAULT 0,       -- khóa lạc quan
  CONSTRAINT ck_pt_balance CHECK (used + reserved <= total)   -- BR-44
);

-- --------------------------------------------------------------- PAY
CREATE TABLE payment (
  id                     bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  membership_id          bigint NOT NULL REFERENCES membership(id),
  transaction_ref        varchar(40) NOT NULL UNIQUE,
  method                 varchar(20) NOT NULL CHECK (method IN ('VNPAY','CASH','BANK_TRANSFER')),
  status                 varchar(20) NOT NULL CHECK (status IN ('PENDING','SUCCESS','FAILED','REFUNDED')),
  amount                 bigint NOT NULL CHECK (amount >= 0),
  refund_required        boolean NOT NULL DEFAULT false,
  gateway_transaction_no varchar(60),
  gateway_payload        jsonb,
  recorded_by_id         bigint REFERENCES app_user(id),
  expires_at             timestamptz,
  paid_at                timestamptz,
  created_at             timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT ck_payment_counter CHECK (method = 'VNPAY' OR recorded_by_id IS NOT NULL)
);
-- FR-PAY-08: một gói chỉ được thanh toán hợp lệ một lần; khoản thừa phải có cờ hoàn tiền
CREATE UNIQUE INDEX ux_payment_success ON payment(membership_id) WHERE status = 'SUCCESS' AND NOT refund_required;
CREATE INDEX ix_payment_membership ON payment(membership_id);
CREATE INDEX ix_payment_paid_at ON payment(paid_at) WHERE status = 'SUCCESS';

-- --------------------------------------------------------------- CHK
CREATE TABLE kiosk_device (
  id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  name         varchar(80) NOT NULL,
  api_key_hash varchar(64) NOT NULL UNIQUE,
  is_active    boolean NOT NULL DEFAULT true,
  last_seen_at timestamptz
);
CREATE TABLE check_in (
  id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  member_id       bigint NOT NULL REFERENCES member(id),
  membership_id   bigint NOT NULL REFERENCES membership(id),
  method          varchar(10) NOT NULL CHECK (method IN ('FACE','QR','MANUAL')),
  checked_in_at   timestamptz NOT NULL,
  business_date   date NOT NULL,
  kiosk_device_id bigint REFERENCES kiosk_device(id),
  similarity      real,
  recorded_by_id  bigint REFERENCES app_user(id),
  reason          varchar(255),
  CONSTRAINT ck_check_in_manual CHECK (method <> 'MANUAL' OR (recorded_by_id IS NOT NULL AND reason IS NOT NULL))
);
CREATE INDEX ix_check_in_member_date ON check_in(member_id, business_date DESC);
CREATE INDEX ix_check_in_time ON check_in(checked_in_at DESC);

CREATE TABLE check_in_rejection (
  id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  member_id       bigint REFERENCES member(id),
  kiosk_device_id bigint REFERENCES kiosk_device(id),
  method          varchar(10) NOT NULL CHECK (method IN ('FACE','QR','MANUAL')),
  reason_code     varchar(30) NOT NULL
                  CHECK (reason_code IN ('NOT_RECOGNIZED','SPOOF_SUSPECTED','INVALID_QR','NO_MEMBERSHIP',
                                         'MEMBERSHIP_EXPIRED','MEMBERSHIP_PAUSED','MEMBERSHIP_UPCOMING','ACCOUNT_LOCKED')),
  occurred_at     timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX ix_check_in_rejection_time ON check_in_rejection(occurred_at DESC);

-- -------------------------------------------------------------- BODY
CREATE TABLE inbody_import_batch (
  id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  file_name      varchar(255) NOT NULL,
  status         varchar(20) NOT NULL CHECK (status IN ('PREVIEW','COMPLETED','CANCELLED')),
  total_rows     integer NOT NULL DEFAULT 0,
  imported_rows  integer NOT NULL DEFAULT 0,
  error_rows     integer NOT NULL DEFAULT 0,
  report         jsonb NOT NULL DEFAULT '[]',     -- kết quả kiểm tra từng dòng
  imported_by_id bigint NOT NULL REFERENCES app_user(id),
  created_at     timestamptz NOT NULL DEFAULT now(),
  completed_at   timestamptz
);
CREATE TABLE body_metric (
  id                                  bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  member_id                           bigint NOT NULL REFERENCES member(id),
  source                              varchar(20) NOT NULL CHECK (source IN ('INBODY_CSV','MANUAL','OCR')),
  measured_at                         timestamptz NOT NULL,
  weight_kg                           numeric(5,2) NOT NULL CHECK (weight_kg BETWEEN 20 AND 400),
  height_cm                           numeric(5,1) NOT NULL CHECK (height_cm BETWEEN 100 AND 250),
  body_fat_percent                    numeric(4,1) CHECK (body_fat_percent BETWEEN 1 AND 75),
  body_fat_method                     varchar(20) CHECK (body_fat_method IN ('INBODY','DEVICE','VISUAL_ESTIMATE')),
  skeletal_muscle_mass_kg             numeric(5,2) CHECK (skeletal_muscle_mass_kg > 0),
  skeletal_muscle_percent_of_standard numeric(5,1) CHECK (skeletal_muscle_percent_of_standard > 0),
  visceral_fat_level                  numeric(4,1) CHECK (visceral_fat_level >= 0),
  bmr_kcal                            integer CHECK (bmr_kcal BETWEEN 500 AND 5000),
  import_batch_id                     bigint REFERENCES inbody_import_batch(id),
  created_at                          timestamptz NOT NULL DEFAULT now(),
  UNIQUE (member_id, measured_at),
  CONSTRAINT ck_body_fat_method CHECK ((body_fat_percent IS NULL) = (body_fat_method IS NULL))
);
CREATE TABLE weight_log (
  id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  member_id  bigint NOT NULL REFERENCES member(id),
  logged_on  date NOT NULL,
  weight_kg  numeric(5,2) NOT NULL CHECK (weight_kg BETWEEN 20 AND 400),
  UNIQUE (member_id, logged_on)
);
CREATE TABLE body_assessment (
  id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  member_id        bigint NOT NULL REFERENCES member(id),
  body_metric_id   bigint NOT NULL UNIQUE REFERENCES body_metric(id),
  max_impact_level varchar(10) NOT NULL CHECK (max_impact_level IN ('LOW','MODERATE','HIGH')),
  assessed_at      timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX ix_body_assessment_member ON body_assessment(member_id, assessed_at DESC);
CREATE TABLE body_assessment_finding (
  id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  assessment_id   bigint NOT NULL REFERENCES body_assessment(id) ON DELETE CASCADE,
  type            varchar(30) NOT NULL CHECK (type IN ('HIGH_BMI','HIGH_BODY_FAT','HIGH_VISCERAL_FAT','LOW_MUSCLE_MASS')),
  measured_value  numeric(6,2) NOT NULL,
  threshold_value numeric(6,2) NOT NULL,
  basis           varchar(10) NOT NULL CHECK (basis IN ('MEASURED','ESTIMATED')),
  measured_at     timestamptz NOT NULL,
  UNIQUE (assessment_id, type)
);

-- --------------------------------------------------------------- EXE
CREATE TABLE muscle_group (
  id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  code       varchar(20) NOT NULL UNIQUE,
  name       varchar(60) NOT NULL,
  sort_order smallint NOT NULL
);
CREATE TABLE equipment (
  id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  name        varchar(120) NOT NULL,
  description text,
  image_path  varchar(255),
  deleted_at  timestamptz                          -- xóa mềm, BR-19
);
CREATE UNIQUE INDEX ux_equipment_name ON equipment(lower(name)) WHERE deleted_at IS NULL;

CREATE TABLE exercise (
  id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  name             varchar(160) NOT NULL,
  name_vi          varchar(160) NOT NULL,
  instructions     text NOT NULL,
  category         varchar(20) NOT NULL CHECK (category IN ('STRENGTH','CARDIO','HYBRID','RECOVERY')),
  mechanic         varchar(20) CHECK (mechanic IN ('COMPOUND','ISOLATION')),
  difficulty       varchar(20) NOT NULL CHECK (difficulty IN ('BEGINNER','INTERMEDIATE','ADVANCED')),
  impact_level     varchar(10) NOT NULL CHECK (impact_level IN ('LOW','MODERATE','HIGH')),
  measurement_type varchar(10) NOT NULL DEFAULT 'REPS' CHECK (measurement_type IN ('REPS','DURATION')),
  per_side         boolean NOT NULL DEFAULT false,
  image_path       varchar(255),
  video_source     varchar(10) CHECK (video_source IN ('UPLOAD','YOUTUBE')),
  video_url        varchar(500),
  status           varchar(20) NOT NULL CHECK (status IN ('DRAFT','PENDING_REVIEW','PUBLISHED','ARCHIVED')),
  created_by_id    bigint NOT NULL REFERENCES app_user(id),
  submitted_at     timestamptz,
  reviewed_by_id   bigint REFERENCES app_user(id),
  reviewed_at      timestamptz,
  review_note      text,
  created_at       timestamptz NOT NULL DEFAULT now(),
  updated_at       timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT ck_exercise_video CHECK ((video_source IS NULL) = (video_url IS NULL)),
  CONSTRAINT ck_exercise_published CHECK (status NOT IN ('PUBLISHED','ARCHIVED') OR reviewed_by_id IS NOT NULL)
);
CREATE INDEX ix_exercise_status ON exercise(status);
CREATE TABLE exercise_muscle_group (
  exercise_id     bigint NOT NULL REFERENCES exercise(id) ON DELETE CASCADE,
  muscle_group_id bigint NOT NULL REFERENCES muscle_group(id),
  role            varchar(10) NOT NULL CHECK (role IN ('PRIMARY','SECONDARY')),
  PRIMARY KEY (exercise_id, muscle_group_id)
);
CREATE INDEX ix_exercise_muscle_role ON exercise_muscle_group(muscle_group_id, role);
CREATE TABLE exercise_contraindication (
  exercise_id bigint NOT NULL REFERENCES exercise(id) ON DELETE CASCADE,
  body_region varchar(20) NOT NULL
              CHECK (body_region IN ('NECK','SHOULDER','ELBOW','WRIST','LOWER_BACK','HIP','KNEE','ANKLE')),
  PRIMARY KEY (exercise_id, body_region)
);
CREATE TABLE exercise_equipment (
  exercise_id  bigint NOT NULL REFERENCES exercise(id) ON DELETE CASCADE,
  equipment_id bigint NOT NULL REFERENCES equipment(id),
  PRIMARY KEY (exercise_id, equipment_id)
);

-- -------------------------------------------------------------- APPT
CREATE TABLE trainer_assignment (
  id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  member_id      bigint NOT NULL REFERENCES member(id),
  trainer_id     bigint NOT NULL REFERENCES trainer(id),
  membership_id  bigint NOT NULL REFERENCES membership(id),
  status         varchar(20) NOT NULL CHECK (status IN ('SCHEDULED','ACTIVE','ENDED')),
  start_date     date NOT NULL,
  end_date       date NOT NULL,
  assigned_by_id bigint NOT NULL REFERENCES app_user(id),
  created_at     timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT ck_assignment_dates CHECK (end_date >= start_date)
);
CREATE UNIQUE INDEX ux_assignment_active ON trainer_assignment(member_id) WHERE status = 'ACTIVE';  -- BR-06
CREATE INDEX ix_assignment_trainer ON trainer_assignment(trainer_id, status);

-- Khung giờ lặp hằng tuần (day_of_week) hoặc ngoại lệ theo ngày (specific_date)
CREATE TABLE trainer_schedule (
  id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  trainer_id    bigint NOT NULL REFERENCES trainer(id),
  day_of_week   smallint CHECK (day_of_week BETWEEN 1 AND 7),
  specific_date date,
  start_time    time NOT NULL,
  end_time      time NOT NULL,
  is_available  boolean NOT NULL DEFAULT true,
  CONSTRAINT ck_schedule_kind CHECK ((day_of_week IS NULL) <> (specific_date IS NULL)),
  CONSTRAINT ck_schedule_time CHECK (end_time > start_time)
);
CREATE INDEX ix_trainer_schedule ON trainer_schedule(trainer_id, day_of_week, specific_date);

CREATE TABLE appointment (
  id                    bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  member_id             bigint NOT NULL REFERENCES member(id),
  trainer_id            bigint NOT NULL REFERENCES trainer(id),
  pt_session_balance_id bigint NOT NULL REFERENCES pt_session_balance(id),
  starts_at             timestamptz NOT NULL,
  ends_at               timestamptz NOT NULL,
  status                varchar(20) NOT NULL
                        CHECK (status IN ('REQUESTED','CONFIRMED','REJECTED','EXPIRED','CANCELLED','LATE_CANCELLED','COMPLETED','NO_SHOW')),
  member_note           varchar(500),
  trainer_note          text,
  reason                varchar(255),              -- lý do từ chối / hủy
  cancelled_by_id       bigint REFERENCES app_user(id),
  rescheduled_from_id   bigint REFERENCES appointment(id),
  closed_by             varchar(10) CHECK (closed_by IN ('TRAINER','SYSTEM')),   -- BR-38
  closed_at             timestamptz,
  created_at            timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT ck_appointment_time CHECK (ends_at > starts_at),
  -- Chặn trùng lịch của PT và của Member ngay ở CSDL
  CONSTRAINT ex_appointment_trainer EXCLUDE USING gist
    (trainer_id WITH =, tstzrange(starts_at, ends_at) WITH &&) WHERE (status IN ('REQUESTED','CONFIRMED')),
  CONSTRAINT ex_appointment_member EXCLUDE USING gist
    (member_id WITH =, tstzrange(starts_at, ends_at) WITH &&) WHERE (status IN ('REQUESTED','CONFIRMED'))
);
CREATE INDEX ix_appointment_status_time ON appointment(status, starts_at);

-- ---------------------------------------------------- PLAN – danh mục
CREATE TABLE training_goal (
  id                 bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  code               varchar(30) NOT NULL UNIQUE,
  name               varchar(80) NOT NULL,
  description        varchar(255),
  requires_trainer   boolean NOT NULL DEFAULT false,
  kcal_adjust_percent smallint NOT NULL DEFAULT 0 CHECK (kcal_adjust_percent BETWEEN -25 AND 20),   -- BR-47
  protein_g_per_kg   numeric(3,1) NOT NULL DEFAULT 1.6 CHECK (protein_g_per_kg BETWEEN 0.8 AND 2.2),
  weekly_change_min_percent numeric(4,2) NOT NULL DEFAULT -0.25,                                    -- BR-48
  weekly_change_max_percent numeric(4,2) NOT NULL DEFAULT 0.25,
  is_active          boolean NOT NULL DEFAULT true,
  sort_order         smallint NOT NULL DEFAULT 0,
  CONSTRAINT ck_goal_weekly CHECK (weekly_change_min_percent <= weekly_change_max_percent)
);
CREATE TABLE workout_split (
  id                     bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  code                   varchar(30) NOT NULL UNIQUE,
  name                   varchar(80) NOT NULL,
  description            varchar(255),
  allowed_session_counts integer[] NOT NULL CHECK (cardinality(allowed_session_counts) >= 1
                                                   AND 1 <= ALL (allowed_session_counts) AND 7 >= ALL (allowed_session_counts)),
  min_level              varchar(20) NOT NULL CHECK (min_level IN ('BEGINNER','INTERMEDIATE','ADVANCED')),
  max_level              varchar(20) NOT NULL CHECK (max_level IN ('BEGINNER','INTERMEDIATE','ADVANCED')),
  is_active              boolean NOT NULL DEFAULT true
);
CREATE TABLE goal_split (
  goal_id  bigint NOT NULL REFERENCES training_goal(id) ON DELETE CASCADE,
  split_id bigint NOT NULL REFERENCES workout_split(id) ON DELETE CASCADE,
  priority smallint NOT NULL CHECK (priority >= 1),
  PRIMARY KEY (goal_id, split_id),
  UNIQUE (goal_id, priority)                       -- BR-26(3)
);
CREATE TABLE split_session_template (
  id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  split_id    bigint NOT NULL REFERENCES workout_split(id) ON DELETE CASCADE,
  cycle_order smallint NOT NULL CHECK (cycle_order >= 1),
  code        varchar(30) NOT NULL,
  name        varchar(80) NOT NULL,
  category    varchar(20) NOT NULL DEFAULT 'STRENGTH'      -- loại bài của buổi, dùng để lọc bài ứng viên (BR-53)
              CHECK (category IN ('STRENGTH','CARDIO','HYBRID','RECOVERY')),
  UNIQUE (split_id, cycle_order)
);
CREATE TABLE split_template_muscle_group (
  template_id     bigint NOT NULL REFERENCES split_session_template(id) ON DELETE CASCADE,
  muscle_group_id bigint NOT NULL REFERENCES muscle_group(id),
  PRIMARY KEY (template_id, muscle_group_id)
);
CREATE TABLE food_group (
  id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  code          varchar(40) NOT NULL UNIQUE,
  name          varchar(80) NOT NULL,
  examples      varchar(255) NOT NULL,
  allergen_tags varchar(30)[] NOT NULL DEFAULT '{}',
  cost_level    varchar(10) NOT NULL DEFAULT 'LOW' CHECK (cost_level IN ('LOW','MEDIUM','HIGH')),   -- so với NutritionProfile.budgetLevel
  is_active     boolean NOT NULL DEFAULT true
);

-- ----------------------------------------------------- PLAN – dữ liệu
CREATE TABLE training_profile (
  id                  bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  member_id           bigint NOT NULL UNIQUE REFERENCES member(id),
  goal_id             bigint NOT NULL REFERENCES training_goal(id),
  level               varchar(20) NOT NULL CHECK (level IN ('BEGINNER','INTERMEDIATE','ADVANCED')),
  available_days      integer[] NOT NULL CHECK (cardinality(available_days) BETWEEN 1 AND 7
                                                AND 1 <= ALL (available_days) AND 7 >= ALL (available_days)),
  max_session_minutes smallint NOT NULL CHECK (max_session_minutes BETWEEN 20 AND 180),
  injured_regions     varchar(20)[] NOT NULL DEFAULT '{}'
                      CHECK (injured_regions <@ ARRAY['NECK','SHOULDER','ELBOW','WRIST','LOWER_BACK','HIP','KNEE','ANKLE']::varchar[]),
  note                varchar(500),
  updated_at          timestamptz NOT NULL DEFAULT now()
);
-- TrainingProfile.focusMuscleGroups
CREATE TABLE training_profile_focus_muscle (
  profile_id      bigint NOT NULL REFERENCES training_profile(id) ON DELETE CASCADE,
  muscle_group_id bigint NOT NULL REFERENCES muscle_group(id),
  PRIMARY KEY (profile_id, muscle_group_id)
);
CREATE TABLE nutrition_profile (
  id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  member_id      bigint NOT NULL UNIQUE REFERENCES member(id),
  budget_level   varchar(10) NOT NULL CHECK (budget_level IN ('LOW','MEDIUM','HIGH')),
  favorite_foods varchar(500),
  allergies      varchar(30)[] NOT NULL DEFAULT '{}',
  updated_at     timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE workout_plan (
  id                  bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  member_id           bigint NOT NULL REFERENCES member(id),
  goal_id             bigint NOT NULL REFERENCES training_goal(id),
  split_id            bigint NOT NULL REFERENCES workout_split(id),
  body_assessment_id  bigint REFERENCES body_assessment(id),
  level               varchar(20) NOT NULL CHECK (level IN ('BEGINNER','INTERMEDIATE','ADVANCED')),
  available_days      integer[] NOT NULL,          -- ảnh chụp lúc tạo kế hoạch
  max_session_minutes smallint NOT NULL,
  status              varchar(20) NOT NULL CHECK (status IN ('DRAFT','PENDING_REVIEW','ACTIVE','ARCHIVED')),
  generated_by        varchar(10) NOT NULL CHECK (generated_by IN ('AI','RULE','TRAINER')),
  created_by_id       bigint NOT NULL REFERENCES app_user(id),
  reviewed_by_id      bigint REFERENCES app_user(id),
  reviewed_at         timestamptz,
  reject_reason       varchar(500),
  start_date          date,
  end_date            date,
  missed_streak       integer NOT NULL DEFAULT 0 CHECK (missed_streak >= 0),
  created_at          timestamptz NOT NULL DEFAULT now(),
  archived_at         timestamptz,
  CONSTRAINT ck_plan_active_dates CHECK (status <> 'ACTIVE' OR (start_date IS NOT NULL AND end_date > start_date))
);
CREATE UNIQUE INDEX ux_workout_plan_active  ON workout_plan(member_id) WHERE status = 'ACTIVE';          -- BR-05
CREATE UNIQUE INDEX ux_workout_plan_pending ON workout_plan(member_id) WHERE status = 'PENDING_REVIEW';
CREATE TABLE workout_plan_session (
  id                bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  plan_id           bigint NOT NULL REFERENCES workout_plan(id) ON DELETE CASCADE,
  template_id       bigint NOT NULL REFERENCES split_session_template(id),
  session_order     smallint NOT NULL CHECK (session_order >= 1),
  day_of_week       smallint NOT NULL CHECK (day_of_week BETWEEN 1 AND 7),
  estimated_minutes smallint NOT NULL,
  UNIQUE (plan_id, session_order),
  UNIQUE (plan_id, day_of_week)
);
CREATE TABLE workout_plan_exercise (
  id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  plan_session_id  bigint NOT NULL REFERENCES workout_plan_session(id) ON DELETE CASCADE,
  exercise_id      bigint NOT NULL REFERENCES exercise(id),
  order_in_session smallint NOT NULL CHECK (order_in_session >= 1),
  sets             smallint NOT NULL CHECK (sets BETWEEN 1 AND 10),
  rep_min          smallint,
  rep_max          smallint,
  duration_seconds integer,
  rest_seconds     smallint NOT NULL CHECK (rest_seconds BETWEEN 0 AND 600),
  override_reason  varchar(255),                   -- BR-16, BR-28
  UNIQUE (plan_session_id, exercise_id),
  UNIQUE (plan_session_id, order_in_session),
  CONSTRAINT ck_plan_exercise_target CHECK (
    (duration_seconds IS NULL AND rep_min BETWEEN 1 AND 100 AND rep_max BETWEEN rep_min AND 100)
    OR (duration_seconds BETWEEN 5 AND 7200 AND rep_min IS NULL AND rep_max IS NULL))
);

CREATE TABLE workout_session (
  id                  bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  member_id           bigint NOT NULL REFERENCES member(id),
  plan_id             bigint NOT NULL REFERENCES workout_plan(id),
  plan_session_id     bigint NOT NULL REFERENCES workout_plan_session(id),
  week_start          date NOT NULL CHECK (extract(isodow FROM week_start) = 1),
  original_date       date NOT NULL,
  scheduled_date      date NOT NULL,
  status              varchar(20) NOT NULL DEFAULT 'PLANNED'
                      CHECK (status IN ('PLANNED','ATTENDED','RESCHEDULED','MISSED','SKIPPED')),
  status_reason       varchar(30) CHECK (status_reason IN ('MISSED_SHIFT','HOLIDAY','PLAN_REPLACED','MEMBERSHIP_INACTIVE')),
  session_type        varchar(20) NOT NULL DEFAULT 'SELF' CHECK (session_type IN ('SELF','WITH_TRAINER')),
  appointment_id      bigint REFERENCES appointment(id),
  rescheduled_from_id bigint REFERENCES workout_session(id),
  started_at          timestamptz,
  finished_at         timestamptz,
  perceived_effort    varchar(10) CHECK (perceived_effort IN ('EASY','MODERATE','HARD')),
  CONSTRAINT ck_session_trainer CHECK ((session_type = 'WITH_TRAINER') = (appointment_id IS NOT NULL)),
  CONSTRAINT ck_session_week CHECK (scheduled_date BETWEEN week_start AND week_start + 6),
  -- Mỗi ngày tối đa một buổi PLANNED. DEFERRABLE để lùi cả chuỗi buổi trong một transaction (BR-12)
  CONSTRAINT ex_session_one_per_day EXCLUDE USING gist
    (member_id WITH =, scheduled_date WITH =) WHERE (status = 'PLANNED') DEFERRABLE INITIALLY DEFERRED
);
-- Sinh lịch tuần chạy lại không tạo trùng (BR-13)
CREATE UNIQUE INDEX ux_session_generated ON workout_session(plan_session_id, week_start) WHERE rescheduled_from_id IS NULL;
CREATE UNIQUE INDEX ux_session_appointment ON workout_session(appointment_id) WHERE appointment_id IS NOT NULL AND status IN ('PLANNED','ATTENDED','MISSED');
CREATE INDEX ix_session_due ON workout_session(scheduled_date) WHERE status = 'PLANNED';
CREATE INDEX ix_session_member_week ON workout_session(member_id, week_start);

CREATE TABLE workout_session_exercise (
  id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  session_id       bigint NOT NULL REFERENCES workout_session(id) ON DELETE CASCADE,
  plan_exercise_id bigint NOT NULL REFERENCES workout_plan_exercise(id),
  exercise_id      bigint NOT NULL REFERENCES exercise(id),      -- bài thực tế sẽ tập
  is_swapped       boolean NOT NULL DEFAULT false,
  swap_reason      varchar(20) CHECK (swap_reason IN ('EQUIPMENT_BROKEN','EQUIPMENT_BUSY','PERSONAL','OTHER')),
  UNIQUE (session_id, plan_exercise_id),
  UNIQUE (session_id, exercise_id),                 -- BR-17: không trùng bài trong buổi
  CONSTRAINT ck_swap_reason CHECK (is_swapped OR swap_reason IS NULL)
);
CREATE TABLE workout_log (
  id                  bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  session_exercise_id bigint NOT NULL REFERENCES workout_session_exercise(id) ON DELETE CASCADE,
  set_no              smallint NOT NULL CHECK (set_no BETWEEN 1 AND 20),
  weight_kg           numeric(5,2) CHECK (weight_kg >= 0),
  reps                smallint CHECK (reps BETWEEN 0 AND 200),
  duration_seconds    integer CHECK (duration_seconds BETWEEN 1 AND 7200),
  logged_at           timestamptz NOT NULL DEFAULT now(),
  UNIQUE (session_exercise_id, set_no),
  CONSTRAINT ck_log_value CHECK ((reps IS NULL) <> (duration_seconds IS NULL))
);

CREATE TABLE meal_plan (
  id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  member_id      bigint NOT NULL REFERENCES member(id),
  previous_id    bigint REFERENCES meal_plan(id),
  status         varchar(20) NOT NULL CHECK (status IN ('DRAFT','ACTIVE','ARCHIVED')),
  generated_by   varchar(10) NOT NULL CHECK (generated_by IN ('AI','RULE','TRAINER')),
  bmr_kcal       integer NOT NULL CHECK (bmr_kcal > 0),
  bmr_source     varchar(10) NOT NULL CHECK (bmr_source IN ('INBODY','FORMULA')),
  tdee_kcal      integer NOT NULL CHECK (tdee_kcal >= bmr_kcal),
  target_kcal    integer NOT NULL CHECK (target_kcal > 0),
  protein_g      integer NOT NULL CHECK (protein_g >= 0),
  carb_g         integer NOT NULL CHECK (carb_g >= 0),
  fat_g          integer NOT NULL CHECK (fat_g >= 0),
  note           text,
  effective_from date NOT NULL,
  created_by_id  bigint REFERENCES app_user(id),
  created_at     timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT ck_meal_floor CHECK (target_kcal >= bmr_kcal)       -- BR-47
);
CREATE UNIQUE INDEX ux_meal_plan_active ON meal_plan(member_id) WHERE status = 'ACTIVE';  -- BR-05
-- MealPlan.recommendedGroups / limitedGroups
CREATE TABLE meal_plan_food_group (
  meal_plan_id  bigint NOT NULL REFERENCES meal_plan(id) ON DELETE CASCADE,
  food_group_id bigint NOT NULL REFERENCES food_group(id),
  advice        varchar(15) NOT NULL CHECK (advice IN ('RECOMMENDED','LIMITED')),
  reason        varchar(255),
  PRIMARY KEY (meal_plan_id, food_group_id)
);

-- Yêu cầu sinh kế hoạch chạy nền; đồng thời là nhật ký gọi AI
CREATE TABLE plan_generation (
  id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  member_id       bigint NOT NULL REFERENCES member(id),
  type            varchar(10) NOT NULL CHECK (type IN ('WORKOUT','MEAL')),
  status          varchar(20) NOT NULL CHECK (status IN ('QUEUED','RUNNING','SUCCEEDED','FAILED')),
  split_id        bigint REFERENCES workout_split(id),
  workout_plan_id bigint REFERENCES workout_plan(id),
  meal_plan_id    bigint REFERENCES meal_plan(id),
  provider        varchar(30),
  model           varchar(60),
  attempts        smallint NOT NULL DEFAULT 0,
  error_code      varchar(40),
  error_detail    text,
  created_at      timestamptz NOT NULL DEFAULT now(),
  finished_at     timestamptz
);
CREATE UNIQUE INDEX ux_plan_generation_running ON plan_generation(member_id, type) WHERE status IN ('QUEUED','RUNNING');

CREATE TABLE plan_proposal (
  id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  member_id    bigint NOT NULL REFERENCES member(id),
  plan_id      bigint REFERENCES workout_plan(id),
  type         varchar(30) NOT NULL CHECK (type IN ('REDUCE_SCHEDULE','INACTIVE_RESTART','IMPACT_CHANGED','CYCLE_END')),
  status       varchar(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','ACCEPTED','DECLINED','EXPIRED')),
  payload      jsonb NOT NULL DEFAULT '{}',
  expires_at   timestamptz NOT NULL,
  responded_at timestamptz,
  created_at   timestamptz NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX ux_plan_proposal_pending ON plan_proposal(member_id, type) WHERE status = 'PENDING';

-- --------------------------------------------------------- CHAT, NOTI
CREATE TABLE conversation (
  id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  member_id       bigint NOT NULL REFERENCES member(id),
  trainer_id      bigint NOT NULL REFERENCES trainer(id),
  last_message_at timestamptz,
  UNIQUE (member_id, trainer_id)
);
CREATE TABLE message (
  id                bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  conversation_id   bigint NOT NULL REFERENCES conversation(id),
  sender_id         bigint NOT NULL REFERENCES app_user(id),
  client_message_id uuid NOT NULL,                 -- chống gửi trùng khi mạng chập chờn
  type              varchar(10) NOT NULL CHECK (type IN ('TEXT','IMAGE')),
  content           text,
  image_path        varchar(255),
  sent_at           timestamptz NOT NULL DEFAULT now(),
  read_at           timestamptz,
  UNIQUE (conversation_id, client_message_id),
  CONSTRAINT ck_message_body CHECK ((type = 'TEXT' AND content IS NOT NULL) OR (type = 'IMAGE' AND image_path IS NOT NULL))
);
CREATE INDEX ix_message_conversation ON message(conversation_id, id DESC);

-- Vừa là hộp thư trong ứng dụng, vừa là hàng đợi gửi push
CREATE TABLE notification (
  id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  user_id       bigint NOT NULL REFERENCES app_user(id),
  sender_id     bigint REFERENCES app_user(id),
  type          varchar(40) NOT NULL,
  title         varchar(160) NOT NULL,
  body          varchar(1000) NOT NULL,
  data          jsonb NOT NULL DEFAULT '{}',
  dedup_key     varchar(120) UNIQUE,               -- VD: MEMBERSHIP_EXPIRING:15:2026-12-31
  push_status   varchar(15) NOT NULL DEFAULT 'PENDING' CHECK (push_status IN ('PENDING','SENT','FAILED','NOT_REQUIRED')),
  push_attempts smallint NOT NULL DEFAULT 0,
  read_at       timestamptz,
  created_at    timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX ix_notification_user ON notification(user_id, id DESC);
CREATE INDEX ix_notification_push ON notification(id) WHERE push_status = 'PENDING';
