package com.gym.profile.domain;

/**
 * Đặc trưng của một khuôn mặt. Chỉ dùng trong module {@code profile}, không đưa ra API, log hay module khác (01 mục 10).
 *
 * @param vector 512 số, độ dài vector bằng 1
 * @param modelName hai vector của hai mô hình khác nhau không so được với nhau
 */
public record FaceTemplate(float[] vector, String modelName, Double quality) {

    @Override
    public String toString() {
        return "FaceTemplate[]";
    }
}
