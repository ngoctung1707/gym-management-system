package com.gym.config;

import java.util.List;
import java.util.function.Function;

/** Mẫu trả về của mọi endpoint có phân trang. */
public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {

    public PageResponse(List<T> items, int page, int size, long totalItems) {
        this(items, page, size, totalItems, (int) ((totalItems + size - 1) / size));
    }

    public <R> PageResponse<R> map(Function<T, R> mapper) {
        return new PageResponse<>(items.stream().map(mapper).toList(), page, size, totalItems, totalPages);
    }
}
