package com.tschanz.aigeny;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AigenyApplicationTest {

    @Autowired
    TestRestTemplate rest;

    @Test
    void servesIndexPageAtRoot() {
        ResponseEntity<String> response = rest.getForEntity("/", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getContentType().isCompatibleWith(MediaType.TEXT_HTML)).isTrue();
        assertThat(response.getBody()).contains("<title>AIgeny</title>");
    }

    @Test
    void servesCompiledFrontendScript() {
        ResponseEntity<String> response = rest.getForEntity("/js/main.js", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void unknownPathIsNotFoundNotServerError() {
        assertThat(rest.getForEntity("/nope", String.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
