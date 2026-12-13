package com.airline.repository;

import java.util.Optional;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.airline.entity.Passenger;

public interface PassengerRepository
        extends JpaRepository<Passenger, Long> {

    Optional<Passenger> findFirstByPassportNumberIgnoreCase(String passportNumber);

    @Query("select distinct p from Passenger p join p.emailAddresses email where lower(email) = lower(:email)")
    List<Passenger> findAllByEmailAddressIgnoreCase(@Param("email") String email);
}
