package com.airline.sql;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.airline.security.JwtService;
import com.airline.security.UserPrincipal;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:airline-sql-workspace-tests;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver", "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "security.jwt.secret-base64=VGhpc0lzQVN1ZmZpY2llbnRseUxvbmdEZW1vU2VjcmV0S2V5Rm9ySFRlc3Rpbmc="
})
@AutoConfigureMockMvc
class SqlWorkspaceIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private JwtService jwt;
    private String adminToken;
    private String customerToken;

    @BeforeEach
    void createTokens() {
        adminToken = jwt.issue(new UserPrincipal(701L, "SQL Admin", "sql-admin@example.test", "ADMIN"));
        customerToken = jwt.issue(new UserPrincipal(702L, "SQL Customer", "sql-customer@example.test", "CUSTOMER"));
    }

    @Test
    void adminCanExecuteASelectAndReceivesStructuredResults() throws Exception {
        mvc.perform(post("/api/admin/sql/execute")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sql\":\"SELECT ? AS chosen_value\",\"parameters\":[42]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.columns.length()").value(1))
                .andExpect(jsonPath("$.rows[0][0]").value(42))
                .andExpect(jsonPath("$.rowCount").value(1))
                .andExpect(jsonPath("$.truncated").value(false));
    }

    @Test
    void rejectsCustomerAccessAndUnsafeStatements() throws Exception {
        mvc.perform(post("/api/admin/sql/execute")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sql\":\"SELECT 1\",\"parameters\":[]}"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/admin/sql/execute")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sql\":\"DELETE FROM booking\",\"parameters\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void capsResultsAtTwoHundredRows() throws Exception {
        String query = IntStream.rangeClosed(1, 201)
                .mapToObj(value -> "SELECT " + value + " AS demo_result")
                .collect(Collectors.joining(" UNION ALL "));
        String body = "{\"sql\":\"" + query + "\",\"parameters\":[]}";

        var response = mvc.perform(post("/api/admin/sql/execute")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn().getResponse();
        assertEquals(200, response.getStatus(), response.getContentAsString());
        assertTrue(response.getContentAsString().contains("\"rowCount\":200"), response.getContentAsString());
        assertTrue(response.getContentAsString().contains("\"truncated\":true"), response.getContentAsString());
    }
}
