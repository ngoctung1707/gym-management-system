package com.gymtest.api;

import com.gymtest.TimeSample;
import java.util.List;

/** Mẫu vi phạm: lớp trong {@code api} trả thẳng entity. */
class EntityLeakController {

    TimeSample one() {
        return null;
    }

    List<TimeSample> many() {
        return List.of();
    }
}
