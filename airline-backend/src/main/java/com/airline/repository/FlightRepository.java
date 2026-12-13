package com.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.airline.entity.Flight;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FlightRepository
        extends JpaRepository<Flight, Long> {

    long countByAircraft_AircraftId(Long aircraftId);
    long countByDepartureAirport_AirportId(Long airportId);
    long countByArrivalAirport_AirportId(Long airportId);
    long countByDepartureTerminal_TerminalId(Long terminalId);
    long countByArrivalTerminal_TerminalId(Long terminalId);

    @Query("select upper(f.flightStatus), count(f) from Flight f where f.departureDatetime >= :from and f.departureDatetime < :to group by upper(f.flightStatus)")
    List<Object[]> analyticsStatusCounts(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select f.flightId, f.flightNumber, concat(concat(f.departureAirport.airportCode, '-'), f.arrivalAirport.airportCode), upper(f.flightStatus), f.departureDatetime, f.aircraft.aircraftId, f.aircraft.registrationNumber, f.aircraft.aircraftModel, f.aircraft.seatingCapacity from Flight f where f.departureDatetime >= :from and f.departureDatetime < :to order by f.departureDatetime")
    List<Object[]> analyticsFlightRows(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select f.aircraft.aircraftId, f.aircraft.registrationNumber, f.aircraft.aircraftModel, count(f) from Flight f where f.departureDatetime >= :from and f.departureDatetime < :to group by f.aircraft.aircraftId, f.aircraft.registrationNumber, f.aircraft.aircraftModel order by count(f) desc")
    List<Object[]> analyticsAircraftUtilization(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    List<Flight> findByDepartureDatetimeGreaterThanEqualAndDepartureDatetimeLessThanOrderByDepartureDatetimeAsc(
            LocalDateTime from, LocalDateTime to, Pageable pageable);
}
