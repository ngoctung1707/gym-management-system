package com.gym.plan.domain;

import java.util.List;

/** Một kiểu lịch đã xếp vào ngày rảnh. Kiểu đầu tiên theo thứ tự ưu tiên là kiểu đề xuất. */
public record SplitOption(SplitCatalog.Split split, boolean recommended, List<PlacedSession> sessions) {

    public SplitOption {
        sessions = List.copyOf(sessions);
    }
}
