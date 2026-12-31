package com.gym.plan.domain;

/** @param dayOfWeek 1 = thứ Hai … 7 = Chủ nhật */
public record PlacedSession(int dayOfWeek, SplitCatalog.Template template) {
}
