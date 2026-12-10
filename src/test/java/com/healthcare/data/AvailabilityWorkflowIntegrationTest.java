package com.healthcare.data;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import com.healthcare.model.Availability;
import com.healthcare.model.User;

/** Verifies that doctors can only remove their own availability windows. */
@EnabledIfEnvironmentVariable(named = "DB_INTEGRATION_TESTS", matches = "true")
class AvailabilityWorkflowIntegrationTest {
    private static final String TEST_PASSWORD = "integration-test-password";

    private final UserRepository users = new UserRepository();
    private final AvailabilityRepository availability = new AvailabilityRepository();

    @Test
    void onlyTheOwningDoctorCanDeleteAnAvailabilityWindow() throws SQLException {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        String ownerEmail = "availability-owner-" + suffix + "@integration.local";
        String otherEmail = "availability-other-" + suffix + "@integration.local";

        Database.initialize();
        try {
            users.createUser("Availability Owner", ownerEmail, TEST_PASSWORD, "DOCTOR", "Testing");
            users.createUser("Other Doctor", otherEmail, TEST_PASSWORD, "DOCTOR", "Testing");

            User owner = users.authenticate(ownerEmail, TEST_PASSWORD);
            User otherDoctor = users.authenticate(otherEmail, TEST_PASSWORD);
            assertNotNull(owner);
            assertNotNull(otherDoctor);

            LocalDateTime from = LocalDateTime.now().plusDays(2).withSecond(0).withNano(0);
            availability.add(owner, from, from.plusHours(1));

            Availability window = availability.listFor(owner).stream()
                    .filter(block -> block.availableFrom().equals(from))
                    .findFirst()
                    .orElseThrow();

            assertThrows(IllegalArgumentException.class,
                    () -> availability.delete(otherDoctor, window.id()));
            assertTrue(availability.listFor(owner).stream()
                    .anyMatch(block -> block.id() == window.id()));

            availability.delete(owner, window.id());
            assertFalse(availability.listFor(owner).stream()
                    .anyMatch(block -> block.id() == window.id()));
        } finally {
            deleteTestAccounts(ownerEmail, otherEmail);
        }
    }

    private void deleteTestAccounts(String ownerEmail, String otherEmail) throws SQLException {
        try (Connection connection = Database.getConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM doctor_availability WHERE doctor_id IN "
                            + "(SELECT id FROM users WHERE email IN (?, ?))")) {
                statement.setString(1, ownerEmail);
                statement.setString(2, otherEmail);
                statement.executeUpdate();
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM users WHERE email IN (?, ?)")) {
                statement.setString(1, ownerEmail);
                statement.setString(2, otherEmail);
                statement.executeUpdate();
            }
        }
    }
}