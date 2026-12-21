package com.company.controller;

import com.company.service.RagBatchExperimentService;
import com.company.service.RagExperimentService;
import com.company.soapStubs.dto.ExperimentPaperRequest;
import com.company.soapStubs.dto.RagExperimentResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/rag-experiment")
public class RagExperimentController {

    @Autowired
    private RagExperimentService ragExperimentService;
    @Autowired
    private RagBatchExperimentService ragBatchExperimentService;

    @PostMapping("/run")
    public ResponseEntity<?> runExperiment(
            @RequestBody ExperimentPaperRequest request) {

        try {

            if (request == null
                    || request.getNama() == null
                    || request.getNama().trim().isEmpty()) {

                return ResponseEntity.badRequest().body(
                        "Path gambar tidak boleh kosong."
                );
            }

            RagExperimentResponse result =
                    ragExperimentService.runExperiment(
                            request.getNama()
                    );

            return ResponseEntity.ok(result);

        } catch (Exception e) {

            e.printStackTrace();

            return ResponseEntity.internalServerError().body(
                    "Eksperimen gagal: " + e.getMessage()
            );
        }
    }
    // =========================================================
    // BATCH PROPOSED RAG (ENDPOINT BARU)
    // =========================================================

    @PostMapping("/run-batch")
    public ResponseEntity<?> runBatchExperiment(
            @RequestBody ExperimentPaperRequest request) {

        try {

            if (request == null
                    || request.getNama() == null
                    || request.getNama().trim().isEmpty()) {

                return ResponseEntity.badRequest().body(
                        "Path folder tidak boleh kosong."
                );
            }

            Map<String, Object> result =
                    ragBatchExperimentService.runBatchExperiment(
                            request.getNama()
                    );

            return ResponseEntity.ok(result);

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest().body(
                    e.getMessage()
            );

        } catch (Exception e) {

            e.printStackTrace();

            return ResponseEntity.internalServerError().body(
                    "Batch RAG experiment gagal: " + e.getMessage()
            );
        }
    }
}