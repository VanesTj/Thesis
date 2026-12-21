package com.company.soapStubs.dto;

import lombok.Data;

@Data
public class OcrBatchExperimentRequest {
    private String imageDirectory;
    private String groundTruthDirectory;
}