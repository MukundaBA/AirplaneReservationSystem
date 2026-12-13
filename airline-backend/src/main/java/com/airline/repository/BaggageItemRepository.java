package com.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.airline.entity.BaggageItem;
import com.airline.entity.BaggageItemId;

public interface BaggageItemRepository
        extends JpaRepository<BaggageItem, BaggageItemId> {
}