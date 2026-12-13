package com.airline.config;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Hibernate adds the new nullable columns from the entity mappings. This small
 * compatibility step also makes the existing ticket seat foreign key nullable
 * so cancellations can retain ticket history while releasing the seat.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class BookingSchemaUpgrade implements ApplicationRunner {

    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;

    public BookingSchemaUpgrade(DataSource dataSource, JdbcTemplate jdbcTemplate) {
        this.dataSource = dataSource;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            if (!"MySQL".equalsIgnoreCase(connection.getMetaData().getDatabaseProductName())) return;
            try (ResultSet columns = connection.getMetaData().getColumns(
                    connection.getCatalog(), null, "ticket", "seat_id")) {
                if (!columns.next() || "YES".equalsIgnoreCase(columns.getString("IS_NULLABLE"))) return;
            }
        }
        // `seat_id` maps to a Java Long, which is a signed BIGINT in the existing schema.
        jdbcTemplate.execute("ALTER TABLE `ticket` MODIFY COLUMN `seat_id` BIGINT NULL");
    }
}
