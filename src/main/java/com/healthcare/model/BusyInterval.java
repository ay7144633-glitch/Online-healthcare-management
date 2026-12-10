package com.healthcare.model;

import java.time.LocalDateTime;

/** Represents a clinician's occupied appointment interval without exposing patient details. */
public record BusyInterval(long doctorId, LocalDateTime startsAt, LocalDateTime endsAt) {
    public BusyInterval {
        if (doctorId <= 0 || startsAt == null || endsAt == null || !endsAt.isAfter(startsAt)) {
            throw new IllegalArgumentException("A busy interval must have a doctor and a positive time range.");
        }
    }
}
