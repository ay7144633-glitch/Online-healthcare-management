package com.healthcare.model;

import java.time.LocalDateTime;

/** Represents a bookable appointment suggestion for one clinician. */
public record AppointmentSlot(long doctorId, String doctorName, String specialty, LocalDateTime startsAt) {
}
