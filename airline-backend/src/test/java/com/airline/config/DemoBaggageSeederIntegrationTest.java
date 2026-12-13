package com.airline.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.airline.entity.Baggage;
import com.airline.repository.BaggageRepository;
import com.airline.repository.BaggageStatusHistoryRepository;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:airline-demo-seed-tests;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "security.jwt.secret-base64=VGhpc0lzQVN1ZmZpY2llbnRseUxvbmdEZW1vU2VjcmV0S2V5Rm9ySFRlc3Rpbmc="
})
@ActiveProfiles("demo")
class DemoBaggageSeederIntegrationTest {
    @Autowired private DemoDataSeeder seeder;
    @Autowired private BaggageRepository baggage;
    @Autowired private BaggageStatusHistoryRepository history;

    @Test
    void demoBaggageTagsAndInitialTrackingHistorySeedRepeatably() throws Exception {
        long count=baggage.count();
        long historyCount=history.count();
        assertTrue(count>0);
        assertTrue(historyCount>=count);
        List<Baggage> records=baggage.findAll();
        assertTrue(records.stream().allMatch(record -> record.baggageTag!=null && !record.baggageTag.isBlank()));
        assertTrue(records.stream().allMatch(record -> record.excessFeeAmount!=null));
        Set<String> tags=records.stream().map(record -> record.baggageTag).collect(Collectors.toSet());
        assertEquals(count,tags.size());

        seeder.run(new DefaultApplicationArguments(new String[0]));

        assertEquals(count,baggage.count());
        assertEquals(historyCount,history.count());
        assertFalse(baggage.findAll().stream().anyMatch(record -> record.baggageTag==null));
    }
}
