package com.gym.exercise.application;

import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.config.FileCategory;
import com.gym.config.FileStorage;
import com.gym.exercise.domain.MediaKind;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.SequenceInputStream;
import org.springframework.stereotype.Service;

/** Nhận ảnh, video của bài tập. */
@Service
public class ExerciseMediaService {

    private final FileStorage files;

    ExerciseMediaService(FileStorage files) {
        this.files = files;
    }

    /**
     * @return đường dẫn trong kho tệp
     * @throws BusinessException {@code FILE_INVALID} khi không phải JPEG, PNG, MP4 hoặc quá dung lượng của loại đó
     */
    public String save(InputStream content, long size) throws IOException {
        byte[] header = content.readNBytes(MediaKind.HEADER_LENGTH);
        MediaKind kind = MediaKind.of(header)
                .filter(found -> size <= found.maxBytes())
                .orElseThrow(() -> new BusinessException(ErrorCode.FILE_INVALID));
        return files.save(
                FileCategory.EXERCISES,
                kind.extension(),
                new SequenceInputStream(new ByteArrayInputStream(header), content));
    }
}
