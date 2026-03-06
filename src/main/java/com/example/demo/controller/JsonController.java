package com.example.demo.controller;

import com.example.demo.service.ClassGeneratorService;
import com.example.demo.service.CsvService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class JsonController {
    private final CsvService csvService;
    private final ClassGeneratorService classGeneratorService;
    private final Logger logger = LoggerFactory.getLogger(JsonController.class);

    public JsonController(CsvService csvService, ClassGeneratorService classGeneratorService) {
        this.csvService = csvService;
        this.classGeneratorService = classGeneratorService;
    }

    @PostMapping(path = "/submit", consumes = "application/json")
    public ResponseEntity<?> receiveJson(@RequestBody Map<String, Object> payload) {
        try {
            csvService.save(payload);
            String generated = classGeneratorService.generateFromPayload(payload);
            logger.info("Generated class: {}", generated);
            return ResponseEntity.ok(Map.of("status", "ok", "generatedClass", generated));
        } catch (Exception e) {
            logger.error("Error processing payload", e);
            return ResponseEntity.status(500).body(Map.of("status", "error", "message", e.getMessage()));
        }
    }
}
