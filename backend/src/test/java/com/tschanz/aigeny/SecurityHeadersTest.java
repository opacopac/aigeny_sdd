package com.tschanz.aigeny;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.ResponseEntity;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SecurityHeadersTest {

    @Autowired
    private TestRestTemplate rest;

    @Test
    void indexPageCarriesStrictCsp() {
        ResponseEntity<String> response = rest.getForEntity("/", String.class);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        String csp = response.getHeaders().getFirst("Content-Security-Policy");
        assertThat(csp).contains("default-src 'none'", "script-src 'self'", "connect-src 'self'")
                .doesNotContain("unsafe-inline", "unsafe-eval");
        assertThat(response.getHeaders().getFirst("X-Content-Type-Options")).isEqualTo("nosniff");
    }

    @Test
    void apiResponsesCarryCspToo() {
        ResponseEntity<String> response = rest.getForEntity("/api/chat", String.class);

        assertThat(response.getHeaders().getFirst("Content-Security-Policy")).isEqualTo(SecurityHeadersFilter.CSP);
    }
}
