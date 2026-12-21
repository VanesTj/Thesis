package com.company.soapStubs.dto;


import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class OcrBatchExperimentResponse {

    private int totalImages;
    private int successfulImages;
    private int failedImages;

    private EvaluationResult withoutPreprocessing;
    private EvaluationResult withPreprocessing;

    private List<ImageResult> details;

    @Data
    @Builder
    public static class EvaluationResult {
        private double cer;
        private double wer;
        private double precision;
        private double recall;
        private double f1;
    }

    @Data
    @Builder
    public static class ImageResult {
        private String filename;
        private String groundTruth;
        private String ocrWithoutPreprocessing;
        private String ocrWithPreprocessing;
        private EvaluationResult withoutPreprocessing;
        private EvaluationResult withPreprocessing;
        private String error;
    }
}