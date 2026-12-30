package com.gym.exercise;

/** Mức va đập, từ nhẹ tới mạnh. */
public enum ImpactLevel {
    LOW,
    MODERATE,
    HIGH;

    public ImpactLevel stricter(ImpactLevel other) {
        return compareTo(other) <= 0 ? this : other;
    }
}
