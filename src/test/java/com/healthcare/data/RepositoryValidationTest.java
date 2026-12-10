package com.healthcare.data;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.healthcare.model.User;

/** Verifies repository input rules without requiring a database connection. */
class RepositoryValidationTest {
    private final AppointmentRepository appointments = new AppointmentRepository();
    private final AvailabilityRepository availability = new AvailabilityRepository();
    private final FeedbackRepository feedback = new FeedbackRepository();
    private final MedicalRecordRepository records = new MedicalRecordRepository();
    private final PatientHistoryRepository patientHistory = new PatientHistoryRepository();
    private final User doctor = new User(1, "Test Doctor", "doctor@example.test", "DOCTOR", "Testing", true);
    private final User patient = new User(2, "Test Patient", "patient@example.test", "PATIENT", null, true);

    @Test
    void rejectsInvalidAppointmentInputsBeforeConnectingToDatabase() {
        LocalDateTime future = LocalDateTime.now().plusDays(1);

        assertThrows(IllegalArgumentException.class,
                () -> appointments.book(patient.id(), doctor.id(), null, "Routine checkup", 30));
        assertThrows(IllegalArgumentException.class,
                () -> appointments.book(patient.id(), doctor.id(), future, " ", 30));
        assertThrows(IllegalArgumentException.class,
                () -> appointments.reschedule(patient, 1, null));
        assertThrows(IllegalArgumentException.class,
                () -> appointments.listBusyIntervals(future, future));
    }

    @Test
    void rejectsIncompleteOrInvalidAvailabilityWindows() {
        LocalDateTime future = LocalDateTime.now().plusDays(1);

        assertThrows(IllegalArgumentException.class, () -> availability.add(doctor, null, future));
        assertThrows(IllegalArgumentException.class,
                () -> availability.add(doctor, future, future.plusMinutes(29)));
        assertThrows(IllegalArgumentException.class,
                () -> availability.add(doctor, future, future.minusMinutes(30)));
    }

    @Test
    void rejectsBlankOrOversizedMedicalRecords() {
        assertThrows(IllegalArgumentException.class, () -> records.add(doctor, 1, " ", "Visit notes"));
        assertThrows(IllegalArgumentException.class,
                () -> records.update(doctor, 1, "x".repeat(256), "Visit notes"));
        assertThrows(IllegalArgumentException.class,
                () -> records.add(doctor, 1, "Diagnosis", "x".repeat(10_001)));
    }

    @Test
    void rejectsInvalidFeedbackBeforeConnectingToDatabase() {
        assertThrows(IllegalArgumentException.class, () -> feedback.add(patient, 1, 0, null));
        assertThrows(IllegalArgumentException.class,
                () -> feedback.add(patient, 1, 5, "x".repeat(1001)));
    }

    @Test
    void rejectsMissingPatientHistoryFields() {
        assertThrows(IllegalArgumentException.class, () -> patientHistory.add(patient, null, "Details"));
        assertThrows(IllegalArgumentException.class, () -> patientHistory.add(patient, "Title", null));
    }
}
