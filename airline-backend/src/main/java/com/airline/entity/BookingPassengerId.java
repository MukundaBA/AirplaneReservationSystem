
package com.airline.entity;

import java.io.Serializable;
import java.util.Objects;

public class BookingPassengerId implements Serializable {

    public Long booking;
    public Long passenger;

    public BookingPassengerId() {}

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof BookingPassengerId)) return false;

        BookingPassengerId other = (BookingPassengerId) obj;

        return Objects.equals(booking, other.booking)
            && Objects.equals(passenger, other.passenger);
    }

    @Override
    public int hashCode() {
        return Objects.hash(booking, passenger);
    }
}
