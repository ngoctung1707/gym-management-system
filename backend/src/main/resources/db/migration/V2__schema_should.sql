-- =====================================================================
-- V2 – Bổ sung cho phạm vi SHOULD. Chạy cùng V1 ngay từ đợt 0 để số thứ tự
-- migration liền mạch; mã nguồn dùng các bảng này ở đợt 3 (riêng
-- landing_content dùng từ đợt 2 cho UC-LAND-01)
-- =====================================================================

-- UC-PAY-02, UC-ADM-05
CREATE TABLE promotion (
  id                bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  code              varchar(40) NOT NULL UNIQUE,
  discount_type     varchar(10) NOT NULL CHECK (discount_type IN ('PERCENT','AMOUNT')),
  discount_value    bigint NOT NULL CHECK (discount_value > 0),
  min_duration_days integer NOT NULL DEFAULT 0,
  starts_on         date NOT NULL,
  ends_on           date NOT NULL,
  usage_limit       integer CHECK (usage_limit > 0),
  used_count        integer NOT NULL DEFAULT 0,
  is_active         boolean NOT NULL DEFAULT true,
  CONSTRAINT ck_promotion_dates CHECK (ends_on >= starts_on),
  CONSTRAINT ck_promotion_percent CHECK (discount_type <> 'PERCENT' OR discount_value <= 100),
  CONSTRAINT ck_promotion_usage CHECK (usage_limit IS NULL OR used_count <= usage_limit)
);
CREATE TABLE promotion_redemption (
  id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  promotion_id    bigint NOT NULL REFERENCES promotion(id),
  payment_id      bigint NOT NULL UNIQUE REFERENCES payment(id),
  discount_amount bigint NOT NULL CHECK (discount_amount > 0),
  redeemed_at     timestamptz NOT NULL DEFAULT now()
);

-- UC-BODY-03
CREATE TABLE body_fat_reference (
  id                     bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  gender                 varchar(10) NOT NULL CHECK (gender IN ('MALE','FEMALE')),
  representative_percent numeric(4,1) NOT NULL,
  min_percent            numeric(4,1),
  max_percent            numeric(4,1),
  image_path             varchar(255) NOT NULL,
  display_order          smallint NOT NULL,
  is_active              boolean NOT NULL DEFAULT true,
  UNIQUE (gender, display_order)
);
ALTER TABLE body_metric ADD COLUMN body_fat_reference_id bigint REFERENCES body_fat_reference(id);

-- UC-EXE-02
CREATE TABLE favorite_exercise (
  member_id   bigint NOT NULL REFERENCES member(id),
  exercise_id bigint NOT NULL REFERENCES exercise(id),
  created_at  timestamptz NOT NULL DEFAULT now(),
  PRIMARY KEY (member_id, exercise_id)
);

-- UC-PLAN-16
CREATE TABLE plan_checkpoint (
  id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  plan_id      bigint NOT NULL REFERENCES workout_plan(id) ON DELETE CASCADE,
  type         varchar(10) NOT NULL CHECK (type IN ('MID','END')),
  due_date     date NOT NULL,
  status       varchar(15) NOT NULL DEFAULT 'UPCOMING' CHECK (status IN ('UPCOMING','OPEN','COMPLETED')),
  summary      jsonb,
  completed_at timestamptz,
  UNIQUE (plan_id, type)
);

-- UC-PLAN-17: mỗi dòng là kết quả đã chốt của một tuần (BR-45)
CREATE TABLE weekly_streak (
  id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  member_id        bigint NOT NULL REFERENCES member(id),
  week_start       date NOT NULL CHECK (extract(isodow FROM week_start) = 1),
  counted_sessions smallint NOT NULL,
  required_count   smallint NOT NULL,
  attended_count   smallint NOT NULL,
  result           varchar(10) NOT NULL CHECK (result IN ('ACHIEVED','NEUTRAL','BROKEN')),
  streak_after     integer NOT NULL CHECK (streak_after >= 0),
  UNIQUE (member_id, week_start)
);

-- UC-NOTI-04
CREATE TABLE notification_template (
  id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  type         varchar(40) NOT NULL,
  absence_tier smallint CHECK (absence_tier IN (1,2)),
  name         varchar(80) NOT NULL,
  title        varchar(160) NOT NULL,
  body         varchar(1000) NOT NULL,
  is_active    boolean NOT NULL DEFAULT true
);
CREATE INDEX ix_notification_motivation ON notification(user_id, created_at DESC) WHERE type = 'MOTIVATION';  -- BR-37

-- UC-LAND-04, UC-ADM-08
CREATE TABLE consultation_request (
  id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  full_name      varchar(120) NOT NULL,
  phone          varchar(20) NOT NULL,
  preferred_time varchar(60),
  message        varchar(500),
  status         varchar(15) NOT NULL DEFAULT 'NEW' CHECK (status IN ('NEW','SCHEDULED','DONE','CANCELLED')),
  handled_by_id  bigint REFERENCES app_user(id),
  handled_note   varchar(500),
  created_at     timestamptz NOT NULL DEFAULT now()
);

-- UC-ADM-04
CREATE TABLE landing_content (
  section_key   varchar(40) PRIMARY KEY,
  content       jsonb NOT NULL,
  updated_by_id bigint REFERENCES app_user(id),
  updated_at    timestamptz NOT NULL DEFAULT now()
);
