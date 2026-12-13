package com.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.airline.entity.BaggageItem;
import com.airline.entity.BaggageItemId;
import java.util.List;

public interface BaggageItemRepository
        extends JpaRepository<BaggageItem, BaggageItemId> {
    List<BaggageItem> findByBaggage_BaggageId(Long baggageId);
    long countByBaggage_BaggageId(Long baggageId);
}
