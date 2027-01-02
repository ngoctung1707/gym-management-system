package com.gym.profile;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Phần của module {@code profile} cho module khác gọi. */
public interface ProfileApi {

    /** Trống khi tài khoản không phải hội viên. */
    Optional<Long> findMemberId(long userId);

    Optional<MemberInfo> findMember(long memberId);

    /** Theo {@code memberId}. */
    Map<Long, MemberContact> findContacts(Collection<Long> memberIds);

    /**
     * Khóa dòng {@code member} tới hết transaction của nơi gọi, để các thao tác trên cùng một hội viên chạy lần lượt. Thứ
     * tự khóa chung của hệ thống ở 01 mục 9: {@code payment}, {@code member}, {@code membership}, {@code trainer},
     * {@code app_user}.
     */
    void lockMember(long memberId);

    /** Trống khi tài khoản không phải huấn luyện viên. */
    Optional<Long> findTrainerId(long userId);

    Optional<TrainerInfo> findTrainer(long trainerId);

    /**
     * Khóa dòng {@code trainer} tới hết transaction của nơi gọi: nhận thêm học viên và khóa tài khoản của một huấn luyện
     * viên chạy lần lượt.
     */
    Optional<TrainerInfo> lockTrainer(long trainerId);

    /** Huấn luyện viên không bị khóa, kể cả người không hiện công khai. */
    List<TrainerInfo> activeTrainers();

    /** Tên huấn luyện viên đang phụ trách hội viên này. */
    Optional<String> currentTrainerName(long memberId);

    /**
     * Ghi việc hội viên xác nhận lưu ý an toàn trước khi áp dụng kế hoạch (NFR-04). Mỗi lần áp dụng một dòng.
     *
     * @param docVersion phiên bản của câu đã hiện
     */
    void recordPlanDisclaimer(long memberId, String docVersion);

    /**
     * Nhận ra hội viên trong ảnh. Gọi Face Service nên không gọi khi đang mở transaction. Ảnh không được lưu.
     *
     * @throws com.gym.config.BusinessException {@code FACE_SERVICE_UNAVAILABLE}
     */
    FaceIdentification identifyFace(byte[] image);

    /** Hỏi thẳng Face Service, chờ tối đa khoảng 2 giây. Không gọi khi đang mở transaction. */
    boolean isFaceServiceUp();
}
