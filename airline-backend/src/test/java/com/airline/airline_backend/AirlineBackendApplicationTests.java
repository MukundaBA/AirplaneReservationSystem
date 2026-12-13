package com.airline.airline_backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"security.jwt.secret-base64=VGhpc0lzQVN1ZmZpY2llbnRseUxvbmdEZW1vU2VjcmV0S2V5Rm9ySFRlc3Rpbmc=",
		"spring.datasource.url=jdbc:h2:mem:airline-context-tests;DB_CLOSE_DELAY=-1;MODE=MySQL",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.jpa.show-sql=false"
})
class AirlineBackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
