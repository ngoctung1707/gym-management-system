package com.gym.exercise.api;

import com.gym.config.EndpointPermission;
import com.gym.config.FileStorage;
import com.gym.exercise.application.EquipmentService;
import com.gym.exercise.application.EquipmentService.EquipmentView;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class EquipmentController {

    private final EquipmentService equipment;

    EquipmentController(EquipmentService equipment) {
        this.equipment = equipment;
    }

    @GetMapping("/api/equipment")
    @EndpointPermission(EndpointPermission.AUTH)
    List<EquipmentResponse> listEquipment() {
        return equipment.list().stream().map(EquipmentResponse::of).toList();
    }

    record EquipmentResponse(long id, String name, String description, String imageUrl, long exerciseCount) {

        static EquipmentResponse of(EquipmentView view) {
            return new EquipmentResponse(
                    view.id(),
                    view.name(),
                    view.description(),
                    FileStorage.urlOf(view.imagePath()),
                    view.exerciseCount());
        }
    }
}
