package com.airline.sql;

import java.util.List;

import jakarta.validation.constraints.NotBlank;

public final class SqlWorkspaceDtos {
    private SqlWorkspaceDtos() {}

    public record ExecuteRequest(@NotBlank String sql, List<Object> parameters) {}

    public record ExecuteResponse(
            List<String> columns,
            List<List<Object>> rows,
            int rowCount,
            long durationMs,
            boolean truncated) {}

    public record AirportOption(Long airportId, String airportCode, String city) {}
    public record PassengerOption(Long passengerId, String displayName) {}
    public record FlightOption(Long flightId, String flightNumber, String route, String departureDatetime) {}

    public record OptionsResponse(
            List<AirportOption> airports,
            List<PassengerOption> passengers,
            List<FlightOption> flights,
            List<String> aircraftModels) {}
}
