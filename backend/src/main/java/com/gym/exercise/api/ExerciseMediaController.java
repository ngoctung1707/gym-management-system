package com.gym.exercise.api;

import com.gym.config.EndpointPermission;
import com.gym.config.FileStorage;
import com.gym.exercise.application.ExerciseMediaService;
import java.io.IOException;
import java.io.InputStream;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
class ExerciseMediaController {

    private final ExerciseMediaService media;

    ExerciseMediaController(ExerciseMediaService media) {
        this.media = media;
    }

    @PostMapping(path = ExerciseMediaServletConfiguration.PATH, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @EndpointPermission(ExerciseCaller.CREATE)
    StoredFileResponse uploadExerciseMedia(@RequestParam MultipartFile file) throws IOException {
        try (InputStream content = file.getInputStream()) {
            String path = media.save(content, file.getSize());
            return new StoredFileResponse(path, FileStorage.urlOf(path));
        }
    }

    /** Schema {@code StoredFile}. */
    record StoredFileResponse(String path, String url) {
    }
}
