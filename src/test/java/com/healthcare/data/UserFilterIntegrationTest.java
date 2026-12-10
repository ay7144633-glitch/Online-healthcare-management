package com.healthcare.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import com.healthcare.model.User;

/** Verifies administrator account search, role, and activation filters against MySQL. */
@EnabledIfEnvironmentVariable(named = "DB_INTEGRATION_TESTS", matches = "true")
class UserFilterIntegrationTest {
    private static final String TEST_PASSWORD = "integration-test-password";

    private final UserRepository users = new UserRepository();

    @Test
    void filtersAccountsByNameEmailRoleAndStatus() throws SQLException {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        String activePatientEmail = "filter-active-" + suffix + "@integration.local";
        String inactiveDoctorEmail = "filter-inactive-" + suffix + "@integration.local";

        Database.initialize();
        try {
            users.createUser("Filter Patient " + suffix, activePatientEmail, TEST_PASSWORD, "PATIENT", null);
            users.createUser("Filter Doctor " + suffix, inactiveDoctorEmail, TEST_PASSWORD, "DOCTOR", "Testing");
            User doctor = users.authenticate(inactiveDoctorEmail, TEST_PASSWORD);
            users.setActive(doctor.id(), false);

            assertEquals(2, users.listAll(null, null, null).stream()
                    .filter(user -> user.email().endsWith(suffix + "@integration.local"))
                    .count());
            assertTrue(users.listAll("FILTER PATIENT " + suffix, "ALL", "ALL").stream()
                    .anyMatch(user -> user.email().equals(activePatientEmail)));
            assertTrue(users.listAll(suffix, "PATIENT", "ACTIVE").stream()
                    .anyMatch(user -> user.email().equals(activePatientEmail)));
            assertTrue(users.listAll(inactiveDoctorEmail, "DOCTOR", "INACTIVE").stream()
                    .anyMatch(user -> user.email().equals(inactiveDoctorEmail)));
            assertFalse(users.listAll(suffix, "DOCTOR", "ACTIVE").stream()
                    .anyMatch(user -> user.email().equals(inactiveDoctorEmail)));
        } finally {
            deleteTestAccounts(activePatientEmail, inactiveDoctorEmail);
        }
    }

    @Test
    void rejectsUnknownRoleAndStatusFiltersBeforeDatabaseAccess() {
        assertThrows(IllegalArgumentException.class, () -> users.listAll("", "NURSE", "ALL"));
        assertThrows(IllegalArgumentException.class, () -> users.listAll("", "ALL", "DISABLED"));
    }

    private void deleteTestAccounts(String... emails) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM users WHERE email IN (?, ?)")) {
            statement.setString(1, emails[0]);
            statement.setString(2, emails[1]);
            statement.executeUpdate();
        }
    }
}
