package com.studentfeedback;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class LiveWebServerIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void staticFrontendPagesShouldBeServedOverHttp() {
        String[] pages = {
            "/index.html",
            "/pages/student-login.html",
            "/pages/student-register.html",
            "/pages/teacher-login.html",
            "/pages/teacher-register.html",
            "/pages/admin-login.html",
            "/pages/student-dashboard.html",
            "/pages/teacher-dashboard.html",
            "/pages/admin-dashboard.html",
            "/css/styles.css",
            "/js/env-config.js",
            "/js/config.js",
            "/js/api.js",
            "/js/login.js",
            "/js/register.js"
        };
        for (String path : pages) {
            ResponseEntity<String> res = restTemplate.getForEntity(path, String.class);
            assertThat(res.getStatusCode()).as("GET %s", path).isEqualTo(HttpStatus.OK);
            assertThat(res.getBody()).isNotBlank();
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void fullHttpAuthAndRoleDashboardFlowShouldWork() {
        ResponseEntity<Map> loginRes = restTemplate.postForEntity(
            "/api/auth/login",
            Map.of("userId", "ADM001", "password", "Admin@123", "role", "ADMIN"),
            Map.class
        );
        assertThat(loginRes.getStatusCode()).isEqualTo(HttpStatus.OK);
        String token = (String) loginRes.getBody().get("token");
        assertThat(token).isNotBlank();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        ResponseEntity<Map> dashRes = restTemplate.exchange(
            "/api/admin/dashboard",
            HttpMethod.GET,
            new HttpEntity<>(headers),
            Map.class
        );
        assertThat(dashRes.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(((Number) dashRes.getBody().get("totalStudents")).intValue()).isGreaterThanOrEqualTo(5);
        assertThat(((Number) dashRes.getBody().get("totalTeachers")).intValue()).isGreaterThanOrEqualTo(4);
        assertThat(((Number) dashRes.getBody().get("totalSubjects")).intValue()).isGreaterThanOrEqualTo(6);
    }
}
