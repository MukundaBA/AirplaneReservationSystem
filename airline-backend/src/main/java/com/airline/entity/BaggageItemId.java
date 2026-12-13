
package com.airline.entity;

import java.io.Serializable;
import java.util.Objects;

public class BaggageItemId implements Serializable {

    public Long baggage;
    public Integer baggageSequence;

    public BaggageItemId() {}

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof BaggageItemId)) return false;

        BaggageItemId other = (BaggageItemId) obj;

        return Objects.equals(baggage, other.baggage)
            && Objects.equals(
                baggageSequence,
                other.baggageSequence
            );
    }

    @Override
    public int hashCode() {
        return Objects.hash(baggage, baggageSequence);
    }
}
