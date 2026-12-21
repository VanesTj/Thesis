
package com.company.controller;

import com.company.service.MainApplicationService;
import com.company.soapStubs.dto.ExperimentPaperRequest;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/experiment-paper")
public class ExperimentPaperRestController {

    private final MainApplicationService mainApplicationService;

    public ExperimentPaperRestController(
            MainApplicationService mainApplicationService) {
        this.mainApplicationService = mainApplicationService;
    }

    @PostMapping(
            value = "/analyze",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<Map<String, Object>> analyze(
            @RequestBody ExperimentPaperRequest request) {

        if (request == null
                || request.getNama() == null
                || request.getNama().trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        Map<String, Object> response =
                mainApplicationService.responseRest(request);

        return ResponseEntity.ok(response);
    }
}
