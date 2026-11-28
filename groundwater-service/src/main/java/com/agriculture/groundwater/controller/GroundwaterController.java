package com.agriculture.groundwater.controller;

import com.agriculture.groundwater.service.GroundwaterDataService;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/groundwater")
@Validated
public class GroundwaterController {
    private final GroundwaterDataService dataService;
    public GroundwaterController(GroundwaterDataService dataService) { this.dataService = dataService; }

    @GetMapping("/readings")
    public JsonNode readings(@RequestParam(required = false) String state,
                             @RequestParam(required = false) String district,
                             @RequestParam(defaultValue = "100") @Min(1) @Max(500) int limit) {
        return dataService.search(state, district, limit);
    }

    @GetMapping("/source")
    public JsonNode sourceInfo() {
        return dataService.search(null, null, 1).path("result");
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> handleConstraintViolation(ConstraintViolationException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "status", HttpStatus.BAD_REQUEST.value(),
                "error", "Bad Request",
                "message", ex.getMessage()
        ));
    }
}
