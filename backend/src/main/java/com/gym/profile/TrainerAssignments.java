package com.gym.profile;

import java.util.Map;
import java.util.Optional;

/**
 * Do module {@code appointment} cài đặt: hồ sơ cần biết ai đang phụ trách ai, nhưng {@code profile} không được phụ thuộc
 * {@code appointment}. Chỉ tính phân công còn hiệu lực hôm nay, kể cả khi tác vụ chuyển ngày chưa chạy.
 *
 * <p>Lớp cài đặt không được gọi {@link ProfileApi}, để tránh vòng phụ thuộc giữa các bean.
 */
public interface TrainerAssignments {

    /** Id huấn luyện viên đang phụ trách hội viên này. */
    Optional<Long> currentTrainer(long memberId);

    /** Số học viên theo id huấn luyện viên; người chưa có học viên thì không có dòng. */
    Map<Long, Integer> memberCounts();

    int memberCount(long trainerId);
}
