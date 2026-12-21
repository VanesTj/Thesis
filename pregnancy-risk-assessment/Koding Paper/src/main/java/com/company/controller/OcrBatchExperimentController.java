package com.company.controller;

import com.company.soapStubs.dto.OcrBatchExperimentRequest;
import com.company.soapStubs.dto.OcrBatchExperimentResponse;
import com.company.service.OcrBatchExperimentService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ocr-experiment")
@RequiredArgsConstructor
public class OcrBatchExperimentController {

    private final OcrBatchExperimentService experimentService;

    @PostMapping("/evaluate-batch")
    public OcrBatchExperimentResponse evaluateBatch(
            @RequestBody OcrBatchExperimentRequest request) {

        return experimentService.evaluateBatch(request);
    }
}