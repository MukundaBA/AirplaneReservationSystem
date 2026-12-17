package com.airline.sql;

import static com.airline.sql.SqlWorkspaceDtos.*;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.airline.repository.AircraftRepository;
import com.airline.repository.AirportRepository;
import com.airline.repository.FlightRepository;
import com.airline.repository.PassengerRepository;

@Service
public class SqlWorkspaceService {
    private static final int HARD_ROW_LIMIT = 200;
    private static final int LOOKUP_LIMIT = 500;
    private static final int MAX_PARAMETERS = 100;
    private static final int MAX_COLUMNS = 100;
    private static final int MAX_CELL_CHARS = 8_192;
    private static final int MAX_RESULT_CHARS = 2_000_000;

    private final JdbcTemplate jdbc;
    private final SqlReadOnlyValidator validator;
    private final AirportRepository airports;
    private final PassengerRepository passengers;
    private final FlightRepository flights;
    private final AircraftRepository aircraft;
    private final int timeoutSeconds;
    private final int maxRows;

    public SqlWorkspaceService(
            @Qualifier("sqlWorkspaceJdbcTemplate") JdbcTemplate jdbc,
            SqlReadOnlyValidator validator,
            AirportRepository airports,
            PassengerRepository passengers,
            FlightRepository flights,
            AircraftRepository aircraft,
            @Value("${sql.workspace.query-timeout-seconds:8}") int timeoutSeconds,
            @Value("${sql.workspace.max-rows:200}") int configuredRows) {
        this.jdbc = jdbc;
        this.validator = validator;
        this.airports = airports;
        this.passengers = passengers;
        this.flights = flights;
        this.aircraft = aircraft;
        this.timeoutSeconds = Math.max(1, timeoutSeconds);
        this.maxRows = Math.max(1, Math.min(HARD_ROW_LIMIT, configuredRows));
    }

    public OptionsResponse options() {
        var airportOptions = airports.findAll(PageRequest.of(0, LOOKUP_LIMIT, Sort.by("airportCode")))
                .map(a -> new AirportOption(a.airportId, a.airportCode, a.city)).getContent();
        var passengerOptions = passengers.findAll(PageRequest.of(0, LOOKUP_LIMIT, Sort.by("passengerId")))
                .map(p -> new PassengerOption(p.passengerId, displayName(p.firstName, p.middleName, p.lastName)))
                .getContent();
        var flightOptions = flights.findAll(PageRequest.of(0, LOOKUP_LIMIT, Sort.by("departureDatetime")))
                .map(f -> new FlightOption(
                        f.flightId,
                        f.flightNumber,
                        airportCode(f.departureAirport) + " → " + airportCode(f.arrivalAirport),
                        f.departureDatetime == null ? "" : f.departureDatetime.toString()))
                .getContent();
        List<String> models = aircraft.findAll(PageRequest.of(0, LOOKUP_LIMIT, Sort.by("aircraftModel")))
                .map(a -> a.aircraftModel)
                .getContent().stream().filter(Objects::nonNull).distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();
        return new OptionsResponse(airportOptions, passengerOptions, flightOptions, models);
    }

    public ExecuteResponse execute(ExecuteRequest request) {
        String sql = request.sql().trim();
        validator.validate(sql);
        List<Object> parameters = convertParameters(request.parameters());
        long started = System.nanoTime();
        try {
            QueryRows result = jdbc.query(connection -> {
                connection.setReadOnly(true);
                PreparedStatement statement = connection.prepareStatement(sql);
                statement.setMaxRows(maxRows + 1);
                statement.setQueryTimeout(timeoutSeconds);
                statement.setFetchSize(maxRows + 1);
                for (int i = 0; i < parameters.size(); i++) statement.setObject(i + 1, parameters.get(i));
                return statement;
            }, this::readRows);
            long duration = (System.nanoTime() - started) / 1_000_000;
            boolean rowLimitHit = result.rows().size() > maxRows;
            List<List<Object>> visibleRows = rowLimitHit ? result.rows().subList(0, maxRows) : result.rows();
            return new ExecuteResponse(
                    result.columns(),
                    List.copyOf(visibleRows),
                    visibleRows.size(),
                    duration,
                    rowLimitHit || result.truncated());
        } catch (QueryTimeoutException exception) {
            throw new ResponseStatusException(HttpStatus.REQUEST_TIMEOUT,
                    "The query exceeded the configured time limit. Narrow the query and try again.");
        } catch (DataAccessException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The query could not be executed. Check SQL syntax, column names, and parameter count.");
        }
    }

    private QueryRows readRows(ResultSet resultSet) throws java.sql.SQLException {
        ResultSetMetaData metadata = resultSet.getMetaData();
        int columnCount = metadata.getColumnCount();
        if (columnCount > MAX_COLUMNS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Results are limited to 100 columns.");
        }
        List<String> columns = new ArrayList<>(columnCount);
        for (int column = 1; column <= columnCount; column++) {
            String label = metadata.getColumnLabel(column);
            if (isSensitiveColumn(label)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Credential and secret columns are not available in query results.");
            }
            columns.add(label);
        }

        List<List<Object>> rows = new ArrayList<>();
        int resultChars = 0;
        boolean truncated = false;
        while (resultSet.next()) {
            List<Object> row = new ArrayList<>(columnCount);
            boolean stopAfterRow = false;
            for (int column = 1; column <= columnCount; column++) {
                Object value = toJsonValue(resultSet.getObject(column));
                if (value instanceof String text) {
                    if (text.length() > MAX_CELL_CHARS) {
                        value = text.substring(0, MAX_CELL_CHARS);
                        truncated = true;
                    }
                    resultChars += ((String) value).length();
                    if (resultChars > MAX_RESULT_CHARS) {
                        truncated = true;
                        value = "[result truncated]";
                        stopAfterRow = true;
                    }
                }
                row.add(value);
            }
            rows.add(Collections.unmodifiableList(new ArrayList<>(row)));
            if (stopAfterRow) return new QueryRows(columns, rows, true);
            if (rows.size() > maxRows) break;
        }
        return new QueryRows(columns, rows, truncated);
    }

    private List<Object> convertParameters(List<Object> rawParameters) {
        if (rawParameters == null || rawParameters.isEmpty()) return List.of();
        if (rawParameters.size() > MAX_PARAMETERS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At most 100 bound parameters are allowed.");
        }
        List<Object> values = new ArrayList<>(rawParameters.size());
        for (var parameter : rawParameters) {
            if (parameter == null || parameter instanceof String || parameter instanceof Number || parameter instanceof Boolean) values.add(parameter);
            else throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Bound parameters must be strings, numbers, booleans, or null.");
        }
        return values;
    }

    private Object toJsonValue(Object value) {
        if (value instanceof Timestamp timestamp) return timestamp.toLocalDateTime().toString();
        if (value instanceof java.sql.Date date) return date.toLocalDate().toString();
        if (value instanceof java.sql.Time time) return time.toLocalTime().toString();
        if (value instanceof byte[] bytes) return java.util.Base64.getEncoder().encodeToString(bytes);
        return value;
    }

    private boolean isSensitiveColumn(String label) {
        String value = label == null ? "" : label.toLowerCase(Locale.ROOT);
        return List.of("password", "password_hash", "passwordhash", "passwd", "secret", "jwt_secret",
                "access_token", "refresh_token", "private_key", "api_key").contains(value);
    }

    private String displayName(String first, String middle, String last) {
        return java.util.stream.Stream.of(first, middle, last).filter(Objects::nonNull)
                .map(String::trim).filter(value -> !value.isEmpty()).reduce((a, b) -> a + " " + b).orElse("Passenger");
    }

    private String airportCode(com.airline.entity.Airport airport) {
        return airport == null || airport.airportCode == null ? "?" : airport.airportCode;
    }

    private record QueryRows(List<String> columns, List<List<Object>> rows, boolean truncated) {}
}
