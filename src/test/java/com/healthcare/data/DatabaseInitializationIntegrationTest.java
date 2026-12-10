package com.healthcare.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/** Verifies that startup creates analytics indexes and can be repeated safely. */
@EnabledIfEnvironmentVariable(named = "DB_INTEGRATION_TESTS", matches = "true")
class DatabaseInitializationIntegrationTest {
    @Test
    void createsAnalyticsIndexesIdempotently() throws SQLException {
        Database.initialize();
        Database.initialize();

        assertIndexExists("users", "idx_users_created_at", "created_at");
        assertIndexExists("appointments", "idx_appointments_appointment_at", "appointment_at");
    }

    private void assertIndexExists(String table, String index, String column) throws SQLException {
        String sql = "SELECT COUNT(*) FROM information_schema.statistics "
                + "WHERE table_schema = DATABASE() AND table_name = ? AND index_name = ? AND column_name = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, table);
            statement.setString(2, index);
            statement.setString(3, column);
            try (ResultSet results = statement.executeQuery()) {
                results.next();
                assertEquals(1, results.getInt(1), "Expected index " + index + " on " + table + "." + column);
            }
        }
    }
}
