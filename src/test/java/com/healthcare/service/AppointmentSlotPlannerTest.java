package com.healthcare.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.healthcare.model.AppointmentSlot;
import com.healthcare.model.Availability;
import com.healthcare.model.BusyInterval;

class AppointmentSlotPlannerTest {
    private final AppointmentSlotPlanner planner = new AppointmentSlotPlanner();
    private final LocalDateTime start = LocalDateTime.of(2026, 12, 11, 9, 0);

    @Test
    void suggestsChronologicalOpenTimesAndSkipsExistingBookings() {
        Availability window = new Availability(1, 7, start, start.plusHours(2), "Dr. Example", "Family medicine");
        BusyInterval booked = new BusyInterval(7, start, start.plusMinutes(30));

        List<AppointmentSlot> slots = planner.suggest(List.of(window), List.of(booked),
                start.minusHours(1), start.plusHours(2), 30, 5);

        assertEquals(List.of(start.plusMinutes(30), start.plusMinutes(45), start.plusHours(1),
                start.plusHours(1).plusMinutes(15), start.plusHours(1).plusMinutes(30)),
                slots.stream().map(AppointmentSlot::startsAt).toList());
    }

    @Test
    void roundsCurrentTimeUpToNextQuarterHourAndRespectsWindowEnd() {
        Availability window = new Availability(1, 7, start, start.plusHours(1), "Dr. Example", null);

        List<AppointmentSlot> slots = planner.suggest(List.of(window), List.of(),
                start.plusMinutes(10), start.plusHours(1), 30, 10);

        assertEquals(List.of(start.plusMinutes(15), start.plusMinutes(30)),
                slots.stream().map(AppointmentSlot::startsAt).toList());
    }

    @Test
    void bookingsForAnotherDoctorDoNotBlockTheSlot() {
        Availability window = new Availability(1, 7, start, start.plusHours(1), "Dr. Example", null);
        BusyInterval otherDoctorBooking = new BusyInterval(8, start, start.plusMinutes(30));

        List<AppointmentSlot> slots = planner.suggest(List.of(window), List.of(otherDoctorBooking),
                start, start.plusHours(1), 30, 10);

        assertEquals(start, slots.get(0).startsAt());
    }

    @Test
    void removesDuplicateSuggestionsFromOverlappingAvailabilityWindows() {
        Availability first = new Availability(1, 7, start, start.plusHours(1), "Dr. Example", null);
        Availability overlapping = new Availability(2, 7, start.plusMinutes(15),
                start.plusHours(1).plusMinutes(15), "Dr. Example", null);

        List<AppointmentSlot> slots = planner.suggest(List.of(first, overlapping), List.of(),
                start, start.plusHours(1), 30, 10);

        assertEquals(3, slots.size());
        assertEquals(List.of(start, start.plusMinutes(15), start.plusMinutes(30)),
                slots.stream().map(AppointmentSlot::startsAt).toList());
    }

    @Test
    void rejectsInvalidSuggestionRangesAndLimits() {
        assertThrows(IllegalArgumentException.class, () -> planner.suggest(List.of(), List.of(),
                start, start, 30, 5));
        assertThrows(IllegalArgumentException.class, () -> planner.suggest(List.of(), List.of(),
                start, start.plusDays(1), 5, 5));
        assertThrows(IllegalArgumentException.class, () -> planner.suggest(List.of(), List.of(),
                start, start.plusDays(1), 30, 21));
    }
}
