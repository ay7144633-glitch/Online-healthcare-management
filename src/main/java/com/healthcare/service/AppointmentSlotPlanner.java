package com.healthcare.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.healthcare.model.AppointmentSlot;
import com.healthcare.model.Availability;
import com.healthcare.model.BusyInterval;

/** Suggests near-term appointment starts from published availability and existing bookings. */
public final class AppointmentSlotPlanner {
    private static final int SLOT_INCREMENT_MINUTES = 15;
    private static final int MAX_SUGGESTIONS = 20;

    public List<AppointmentSlot> suggest(List<Availability> windows, List<BusyInterval> busyIntervals,
            LocalDateTime earliestStart, LocalDateTime horizonEnd, int durationMinutes, int limit) {
        if (windows == null || busyIntervals == null || earliestStart == null || horizonEnd == null
                || !horizonEnd.isAfter(earliestStart) || durationMinutes < 10 || durationMinutes > 180
                || limit < 1 || limit > MAX_SUGGESTIONS) {
            throw new IllegalArgumentException("Choose a valid booking window, duration, and suggestion limit.");
        }

        Map<Long, List<BusyInterval>> intervalsByDoctor = new HashMap<>();
        for (BusyInterval interval : busyIntervals) {
            if (interval == null) {
                throw new IllegalArgumentException("Busy intervals cannot contain null entries.");
            }
            intervalsByDoctor.computeIfAbsent(interval.doctorId(), ignored -> new ArrayList<>()).add(interval);
        }

        Set<AppointmentSlot> uniqueSlots = new HashSet<>();
        for (Availability window : windows) {
            if (window == null || window.doctorId() <= 0 || window.availableFrom() == null
                    || window.availableTo() == null || !window.availableTo().isAfter(window.availableFrom())) {
                throw new IllegalArgumentException("Availability windows must have a clinician and positive time range.");
            }

            LocalDateTime candidate = nextQuarterHour(max(window.availableFrom(), earliestStart));
            while (!candidate.isAfter(horizonEnd)) {
                LocalDateTime slotStart = candidate;
                LocalDateTime slotEnd = candidate.plusMinutes(durationMinutes);
                if (slotEnd.isAfter(window.availableTo()) || slotEnd.isAfter(horizonEnd)) {
                    break;
                }
                boolean conflicts = intervalsByDoctor.getOrDefault(window.doctorId(), List.of()).stream()
                        .anyMatch(interval -> slotStart.isBefore(interval.endsAt())
                                && slotEnd.isAfter(interval.startsAt()));
                if (!conflicts) {
                    uniqueSlots.add(new AppointmentSlot(window.doctorId(), window.doctorName(),
                            window.specialty(), candidate));
                }
                candidate = candidate.plusMinutes(SLOT_INCREMENT_MINUTES);
            }
        }

        return uniqueSlots.stream()
                .sorted(Comparator.comparing(AppointmentSlot::startsAt)
                        .thenComparing(AppointmentSlot::doctorName))
                .limit(limit)
                .toList();
    }

    private LocalDateTime nextQuarterHour(LocalDateTime value) {
        LocalDateTime minute = value.withSecond(0).withNano(0);
        if (value.getSecond() != 0 || value.getNano() != 0) {
            minute = minute.plusMinutes(1);
        }
        int remainder = minute.getMinute() % SLOT_INCREMENT_MINUTES;
        return remainder == 0 ? minute : minute.plusMinutes(SLOT_INCREMENT_MINUTES - remainder);
    }

    private LocalDateTime max(LocalDateTime first, LocalDateTime second) {
        return first.isAfter(second) ? first : second;
    }
}
