package com.gym.config;

import static com.gym.config.SettingValueType.DECIMAL;
import static com.gym.config.SettingValueType.INT;
import static com.gym.config.SettingValueType.STRING;
import static com.gym.config.SettingValueType.TIME;

/** Khóa trong bảng {@code system_setting}; ý nghĩa ở cột {@code description}. Có kiểm thử so khớp hai bên. */
public enum SettingKey {
    GYM_NAME("gym.name", STRING),
    GYM_OPEN_TIME("gym.open_time", TIME),
    GYM_CLOSE_TIME("gym.close_time", TIME),
    PAYMENT_PENDING_TIMEOUT_MINUTES("payment.pending_timeout_minutes", INT),
    MEMBERSHIP_EXPIRY_REMINDER_DAYS("membership.expiry_reminder_days", INT),
    CHECKIN_DEDUP_MINUTES("checkin.dedup_minutes", INT),
    FACE_MAX_ATTEMPTS("face.max_attempts", INT),
    FACE_SIMILARITY_THRESHOLD("face.similarity_threshold", DECIMAL),
    FACE_SPOOF_THRESHOLD("face.spoof_threshold", DECIMAL),
    APPOINTMENT_CANCEL_BEFORE_HOURS("appointment.cancel_before_hours", INT),
    APPOINTMENT_SLOT_MINUTES("appointment.slot_minutes", INT),
    APPOINTMENT_AUTO_COMPLETE_HOURS("appointment.auto_complete_hours", INT),
    APPOINTMENT_REMINDER_HOURS("appointment.reminder_hours", INT),
    ATTENDANCE_LOW_RATIO("attendance.low_ratio", DECIMAL),
    ATTENDANCE_ABSENT_DAYS_TIER1("attendance.absent_days_tier1", INT),
    ATTENDANCE_ABSENT_DAYS_TIER2("attendance.absent_days_tier2", INT),
    MOTIVATION_MIN_INTERVAL_DAYS("motivation.min_interval_days", INT),
    PLAN_MAX_SESSIONS_BEGINNER("plan.max_sessions.beginner", INT),
    PLAN_MAX_SESSIONS_INTERMEDIATE("plan.max_sessions.intermediate", INT),
    PLAN_MAX_SESSIONS_ADVANCED("plan.max_sessions.advanced", INT),
    PLAN_AI_MAX_RETRIES("plan.ai_max_retries", INT),
    PLAN_CYCLE_WEEKS("plan.cycle_weeks", INT),
    PLAN_DRAFT_TTL_HOURS("plan.draft_ttl_hours", INT),
    PLAN_PROPOSAL_TTL_DAYS("plan.proposal_ttl_days", INT),
    PLAN_GENERATIONS_PER_DAY("plan.generations_per_day", INT),
    BODY_METRIC_VALID_DAYS("body.metric_valid_days", INT),
    BODY_BMI_MODERATE("body.bmi_moderate", DECIMAL),
    BODY_BMI_HIGH("body.bmi_high", DECIMAL),
    BODY_FAT_HIGH_MALE("body.fat_high_male", DECIMAL),
    BODY_FAT_HIGH_FEMALE("body.fat_high_female", DECIMAL),
    BODY_VISCERAL_HIGH("body.visceral_high", DECIMAL),
    BODY_SMM_LOW_PERCENT("body.smm_low_percent", DECIMAL);

    private final String key;
    private final SettingValueType type;

    SettingKey(String key, SettingValueType type) {
        this.key = key;
        this.type = type;
    }

    public String key() {
        return key;
    }

    public SettingValueType type() {
        return type;
    }
}
