package com.example.demo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.ResponseEntity;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class IntegrationTest {
    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    @Test
    void postAndCheckCsv() throws Exception {
        Map<String, Object> payload = Map.of(
                "name", "JUnitUser",
                "email", "junit@example.com",
                "age", 99,
                "notes", "integration test"
        );

        ResponseEntity<Map> resp = rest.postForEntity("http://localhost:" + port + "/submit", payload, Map.class);
        assertEquals(200, resp.getStatusCodeValue(), "POST /submit should return 200");

        Path csv = Path.of("data", "database.csv");
        for (int i = 0; i < 50 && !Files.exists(csv); i++) Thread.sleep(100);
        assertTrue(Files.exists(csv), "CSV file should exist after POST");

        String content = Files.readString(csv);
        assertTrue(content.contains("name"), "CSV header should contain 'name'");
        assertTrue(content.contains("JUnitUser"), "CSV should contain posted name");
        assertTrue(content.contains("junit@example.com"), "CSV should contain posted email");
    }
}
