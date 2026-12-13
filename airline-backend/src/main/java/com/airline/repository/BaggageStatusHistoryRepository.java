package com.airline.repository;

import java.util.List;
import com.airline.entity.BaggageStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BaggageStatusHistoryRepository extends JpaRepository<BaggageStatusHistory, Long> {
    List<BaggageStatusHistory> findByBaggage_BaggageIdOrderByUpdatedAtAscHistoryIdAsc(Long baggageId);
    boolean existsByBaggage_BaggageId(Long baggageId);
    long countByBaggage_BaggageId(Long baggageId);
}
