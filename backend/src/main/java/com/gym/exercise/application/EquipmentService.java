package com.gym.exercise.application;

import com.gym.exercise.domain.Equipment;
import com.gym.exercise.domain.EquipmentRepository;
import com.gym.exercise.domain.EquipmentRepository.Usage;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Danh mục thiết bị của phòng gym. Thêm, sửa, gỡ làm ở T2-13. */
@Service
public class EquipmentService {

    private final EquipmentRepository equipment;

    EquipmentService(EquipmentRepository equipment) {
        this.equipment = equipment;
    }

    /** Thiết bị còn trong danh mục, theo tên. */
    @Transactional(readOnly = true)
    public List<EquipmentView> list() {
        Map<Long, Long> usage = equipment.countPublishedExercises().stream()
                .collect(Collectors.toMap(Usage::getEquipmentId, Usage::getExercises));
        Collator vietnamese = Collator.getInstance(Locale.of("vi"));
        return equipment.findByDeletedAtIsNull().stream()
                .sorted(Comparator.comparing(Equipment::name, vietnamese))
                .map(item -> new EquipmentView(
                        item.id(),
                        item.name(),
                        item.description(),
                        item.imagePath(),
                        usage.getOrDefault(item.id(), 0L)))
                .toList();
    }

    /** @param exerciseCount số bài đã công khai dùng thiết bị này */
    public record EquipmentView(long id, String name, String description, String imagePath, long exerciseCount) {
    }
}
