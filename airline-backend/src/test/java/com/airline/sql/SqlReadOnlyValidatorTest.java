package com.airline.sql;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class SqlReadOnlyValidatorTest {
    private final SqlReadOnlyValidator validator = new SqlReadOnlyValidator();

    @Test
    void acceptsSelectJoinsAggregatesAndSubqueriesOnMappedTables() {
        assertDoesNotThrow(() -> validator.validate("""
                SELECT f.flight_number, COALESCE(s.seat_number, t.seat_number_snapshot)
                FROM ticket t
                JOIN flight f ON f.flight_id = t.flight_id
                LEFT JOIN seat s ON s.seat_id = t.seat_id
                WHERE t.ticket_status IS NULL OR UPPER(t.ticket_status) <> 'CANCELLED'
                GROUP BY f.flight_number, s.seat_number, t.seat_number_snapshot
                HAVING COUNT(t.ticket_id) > ?
                ORDER BY f.flight_number
                """));
        assertDoesNotThrow(() -> validator.validate("""
                SELECT p.passenger_id FROM passenger p
                WHERE NOT EXISTS (SELECT 1 FROM booking_passenger bp WHERE bp.passenger_id = p.passenger_id)
                """));
        assertDoesNotThrow(() -> validator.validate("SELECT 1 AS value UNION ALL SELECT 2 AS value"));
    }

    @Test
    void rejectsMutationStatementsAndMultipleStatements() {
        assertRejected("INSERT INTO booking (pnr_code) VALUES ('x')");
        assertRejected("UPDATE booking SET booking_status = 'x'");
        assertRejected("DELETE FROM booking");
        assertRejected("DROP TABLE booking");
        assertRejected("SELECT 1; SELECT 2");
    }

    @Test
    void rejectsOutputLockingSystemSchemaAndCredentialReads() {
        assertRejected("SELECT * INTO OUTFILE '/tmp/out.csv' FROM flight");
        assertRejected("SELECT * FROM flight FOR UPDATE");
        assertRejected("SELECT * FROM information_schema.tables");
        assertRejected("SELECT password_hash FROM app_user");
        assertRejected("SELECT * FROM another_schema.flight");
    }

    @Test
    void rejectsUnsafeOrUnapprovedFunctionsIncludingCommentObfuscation() {
        assertRejected("SELECT SLEEP(10)");
        assertRejected("SELECT LOAD_FILE('/etc/passwd')");
        assertRejected("SELECT airline_db.GET_LOCK('x', 1)");
        assertRejected("SELECT 1 /*! UNION SELECT 2 */");
    }

    private void assertRejected(String sql) {
        assertThrows(ResponseStatusException.class, () -> validator.validate(sql), sql);
    }
}
