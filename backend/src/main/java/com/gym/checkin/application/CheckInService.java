package com.gym.checkin.application;

import com.gym.checkin.CheckInMethod;
import com.gym.checkin.RejectionReason;
import com.gym.checkin.TodaySessionProvider;
import com.gym.checkin.application.CheckInRecorder.Outcome;
import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.config.GymCalendar;
import com.gym.config.SettingKey;
import com.gym.config.SettingService;
import com.gym.membership.MembershipInfo;
import com.gym.profile.FaceIdentification;
import com.gym.profile.ProfileApi;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

/** Check-in tại Kiosk (UC-CHK-01, UC-CHK-03). Không mở transaction ở đây vì có gọi Face Service. */
@Service
public class CheckInService {

    private final CheckInRecorder recorder;
    private final ProfileApi profiles;
    private final ObjectProvider<TodaySessionProvider> todaySessions;
    private final SettingService settings;
    private final GymCalendar calendar;
    private final Clock clock;

    CheckInService(
            CheckInRecorder recorder,
            ProfileApi profiles,
            ObjectProvider<TodaySessionProvider> todaySessions,
            SettingService settings,
            GymCalendar calendar,
            Clock clock) {
        this.recorder = recorder;
        this.profiles = profiles;
        this.todaySessions = todaySessions;
        this.settings = settings;
        this.calendar = calendar;
        this.clock = clock;
    }

    public KioskState state() {
        return new KioskState(
                settings.getString(SettingKey.GYM_NAME),
                settings.getTime(SettingKey.GYM_OPEN_TIME),
                settings.getTime(SettingKey.GYM_CLOSE_TIME),
                !calendar.isClosed(calendar.today()),
                profiles.isFaceServiceUp(),
                settings.getInt(SettingKey.FACE_MAX_ATTEMPTS),
                clock.instant());
    }

    public KioskCheckIn checkInByFace(long kioskDeviceId, byte[] image) {
        if (image.length == 0) {
            throw new BusinessException(ErrorCode.FILE_INVALID);
        }
        FaceIdentification face = profiles.identifyFace(image);
        Outcome outcome = switch (face.result()) {
            // Không ghi nhật ký: chưa có lượt check-in nào, và reason_code không có hai trường hợp này.
            case IMAGE_INVALID -> throw new BusinessException(ErrorCode.FILE_INVALID);
            case NO_FACE, MULTIPLE_FACES -> throw new BusinessException(
                    ErrorCode.FACE_NOT_DETECTED, null, Map.of("faceCount", face.faceCount()));
            case NOT_RECOGNIZED ->
                recorder.rejectUnknown(CheckInMethod.FACE, kioskDeviceId, RejectionReason.NOT_RECOGNIZED);
            case SPOOF_SUSPECTED ->
                recorder.rejectUnknown(CheckInMethod.FACE, kioskDeviceId, RejectionReason.SPOOF_SUSPECTED);
            case MATCHED ->
                recorder.record(face.memberId(), CheckInMethod.FACE, kioskDeviceId, face.similarity());
        };
        if (outcome.rejection() != null) {
            throw new BusinessException(outcome.rejection().errorCode());
        }
        return resultOf(outcome);
    }

    private KioskCheckIn resultOf(Outcome outcome) {
        LocalDate today = calendar.today();
        MembershipInfo membership = outcome.membership();
        TodaySessionProvider provider = todaySessions.getIfAvailable();
        return new KioskCheckIn(
                outcome.alreadyCheckedIn(),
                outcome.checkedInAt(),
                outcome.member().fullName(),
                membership.membershipPackage().name(),
                membership.endDate(),
                (int) ChronoUnit.DAYS.between(today, membership.endDate()),
                provider == null ? null : provider.todaySession(outcome.member().memberId(), today).orElse(null));
    }
}
