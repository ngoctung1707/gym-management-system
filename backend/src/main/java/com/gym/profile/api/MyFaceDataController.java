package com.gym.profile.api;

import com.gym.config.EndpointPermission;
import com.gym.identity.CurrentUser;
import com.gym.profile.application.FaceEnrollmentService;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/me/face-data")
class MyFaceDataController {

    private static final String MANAGE = "face_data:manage:own";

    private final FaceEnrollmentService faces;

    MyFaceDataController(FaceEnrollmentService faces) {
        this.faces = faces;
    }

    @GetMapping
    @EndpointPermission(MANAGE)
    FaceDataStatusResponse getFaceDataStatus(@AuthenticationPrincipal CurrentUser current) {
        return FaceDataStatusResponse.of(faces.status(current.userId()));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @EndpointPermission(MANAGE)
    FaceDataStatusResponse enrollFace(
            @AuthenticationPrincipal CurrentUser current,
            @RequestParam @Size(min = 3, max = 3, message = "Cần đúng 3 ảnh") List<MultipartFile> images,
            @RequestParam boolean consentAccepted)
            throws IOException {
        List<byte[]> contents = new ArrayList<>();
        for (MultipartFile image : images) {
            contents.add(image.getBytes());
        }
        return FaceDataStatusResponse.of(faces.enroll(current.userId(), contents, consentAccepted));
    }
}
