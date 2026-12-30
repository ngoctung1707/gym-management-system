package com.gym.profile;

/**
 * Kết quả nhận ra một người từ một khung hình.
 *
 * @param memberId chỉ có khi {@link Result#MATCHED}
 * @param similarity độ tương đồng với người được nhận ra, chỉ có khi {@link Result#MATCHED}
 * @param faceCount số khuôn mặt trong ảnh
 */
public record FaceIdentification(Result result, Long memberId, Double similarity, int faceCount) {

    public enum Result {
        MATCHED,
        NOT_RECOGNIZED,
        SPOOF_SUSPECTED,
        NO_FACE,
        MULTIPLE_FACES,
        IMAGE_INVALID
    }
}
