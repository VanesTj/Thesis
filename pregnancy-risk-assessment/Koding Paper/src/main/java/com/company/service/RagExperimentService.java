
package com.company.service;

import com.company.soapStubs.dto.RagExperimentResponse;
import com.company.soapStubs.dto.RagExperimentSample;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class RagExperimentService {

    @Autowired
    private MainApplicationService mainApplicationService;

    @Autowired
    private ObjectMapper objectMapper;


    // =========================================================
    // 1. MAIN EXPERIMENT
    // =========================================================

    public RagExperimentResponse runExperiment(String imagePath)
            throws Exception {

        if (imagePath == null || imagePath.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Image path tidak boleh kosong."
            );
        }

        RagExperimentResponse response =
                new RagExperimentResponse();

        String sampleId = "SAMPLE-" +
                UUID.randomUUID().toString().substring(0, 8);

        response.setSampleId(sampleId);


        // -----------------------------------------------------
        // STEP 1: OCR DAN EKSTRAKSI INGREDIENTS
        // -----------------------------------------------------

        List<String> ingredients =
                mainApplicationService.extractIngredientsFromImage(
                        imagePath
                );

        if (ingredients == null) {
            ingredients = new ArrayList<String>();
        }

        if (ingredients.isEmpty()) {
            throw new IllegalStateException(
                    "Tidak ada ingredients yang berhasil diekstrak dari gambar."
            );
        }

        response.setIngredients(ingredients);


        // -----------------------------------------------------
        // STEP 2: BASELINE - LLM WITHOUT RAG
        // -----------------------------------------------------

        Map<String, Object> baseline =
                runWithoutRag(ingredients);

        response.setBaseline(baseline);


        // -----------------------------------------------------
        // STEP 3: RETRIEVAL DATABASE + PUBCHEM
        // -----------------------------------------------------

        Map<String, Object> ragContext =
                mainApplicationService.retrieveForExperiment(
                        ingredients
                );

        if (ragContext == null) {
            ragContext = new LinkedHashMap<String, Object>();
        }


        // -----------------------------------------------------
        // STEP 4: PROPOSED RAG
        // -----------------------------------------------------

        Map<String, Object> proposedRag =
                runWithRag(ragContext);

        response.setProposedRag(proposedRag);


        System.out.println(
                "========== RAG EXPERIMENT COMPLETED =========="
        );

        System.out.println("Sample ID: " + sampleId);

        System.out.println("Ingredients: " + ingredients);


        return response;
    }


    // =========================================================
    // 2. BASELINE: LLM WITHOUT RAG
    // =========================================================

    private Map<String, Object> runWithoutRag(
            List<String> ingredients) throws Exception {

        Map<String, Object> baselineContext =
                new LinkedHashMap<String, Object>();

        baselineContext.put(
                "ingredients",
                ingredients
        );


        // LLM hanya menerima daftar ingredients.
        // Tidak menggunakan hasil retrieval eksternal.

        String answer =
                mainApplicationService.analyzeWithLLM(
                        baselineContext
                );


        Map<String, Object> result =
                new LinkedHashMap<String, Object>();

        result.put(
                "system",
                "LLM without RAG"
        );

        result.put(
                "context",
                baselineContext
        );

        result.put(
                "answer",
                parseAnswer(answer)
        );


        return result;
    }


    // =========================================================
    // 3. PROPOSED RAG
    // =========================================================

    private Map<String, Object> runWithRag(
            Map<String, Object> ragContext) throws Exception {


        // LLM menerima hasil retrieval:
        // - CAS API
        // - SUBSTANCE_CAS
        // - Identity matching
        // - HAZARD database
        // - CAS-CID mapping
        // - PubChem evidence

        String answer =
                mainApplicationService.analyzeWithLLM(
                        ragContext
                );


        Map<String, Object> result =
                new LinkedHashMap<String, Object>();

        result.put(
                "system",
                "Proposed (RAG)"
        );

        result.put(
                "context",
                ragContext
        );

        result.put(
                "answer",
                parseAnswer(answer)
        );


        return result;
    }


    // =========================================================
    // 4. PARSE LLM RESPONSE
    // =========================================================

    private Map<String, Object> parseAnswer(String answer)
            throws Exception {

        if (answer == null || answer.trim().isEmpty()) {

            throw new IllegalStateException(
                    "LLM returned an empty response."
            );
        }

        JsonNode jsonNode =
                objectMapper.readTree(answer);

        if (jsonNode == null || !jsonNode.isObject()) {

            throw new IllegalStateException(
                    "LLM response is not a valid JSON object."
            );
        }

        return objectMapper.convertValue(
                jsonNode,
                Map.class
        );
    }


    // =========================================================
    // 5. BUILD USER INPUT FOR RAGAS
    // =========================================================

    private String buildUserInput(
            List<String> ingredients) {

        StringBuilder input =
                new StringBuilder();

        input.append(
                "Analisis keamanan bahan pangan berikut "
        );

        input.append(
                "dalam konteks kehamilan.\n\n"
        );

        input.append(
                "Daftar ingredients:\n"
        );

        input.append(
                ingredients == null
                        ? "[]"
                        : ingredients.toString()
        );

        input.append(
                "\n\nGunakan bukti yang tersedia, "
        );

        input.append(
                "prioritaskan ketepatan identifikasi bahan, "
        );

        input.append(
                "dan berikan hasil yang singkat. "
        );

        input.append(
                "Jika bukti tidak cukup, gunakan UNKNOWN."
        );

        return input.toString();
    }


    // =========================================================
    // 6. CREATE RAGAS EVALUATION SAMPLE
    // =========================================================

    public RagExperimentSample createEvaluationSample(
            RagExperimentResponse experiment,
            String reference) throws Exception {


        // -----------------------------------------------------
        // VALIDATION
        // -----------------------------------------------------

        if (experiment == null) {
            throw new IllegalArgumentException(
                    "Experiment tidak boleh null."
            );
        }

        if (reference == null || reference.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Reference answer tidak boleh kosong."
            );
        }

        if (experiment.getBaseline() == null
                || experiment.getProposedRag() == null) {

            throw new IllegalArgumentException(
                    "Baseline dan Proposed RAG harus tersedia."
            );
        }

        if (experiment.getIngredients() == null
                || experiment.getIngredients().isEmpty()) {

            throw new IllegalArgumentException(
                    "Ingredients tidak tersedia."
            );
        }


        RagExperimentSample sample =
                new RagExperimentSample();


        // -----------------------------------------------------
        // SAMPLE ID
        // -----------------------------------------------------

        sample.setSampleId(
                experiment.getSampleId()
        );


        // -----------------------------------------------------
        // USER INPUT
        // -----------------------------------------------------

        sample.setUserInput(
                buildUserInput(
                        experiment.getIngredients()
                )
        );


        // -----------------------------------------------------
        // BASELINE RESPONSE
        // -----------------------------------------------------

        Object baselineAnswer =
                experiment.getBaseline().get("answer");

        if (baselineAnswer == null) {
            throw new IllegalStateException(
                    "Baseline answer tidak tersedia."
            );
        }

        String baselineResponse =
                objectMapper.writeValueAsString(
                        baselineAnswer
                );

        sample.setBaselineResponse(
                baselineResponse
        );


        // -----------------------------------------------------
        // PROPOSED RAG RESPONSE
        // -----------------------------------------------------

        Object ragAnswer =
                experiment.getProposedRag().get("answer");

        if (ragAnswer == null) {
            throw new IllegalStateException(
                    "Proposed RAG answer tidak tersedia."
            );
        }

        String ragResponse =
                objectMapper.writeValueAsString(
                        ragAnswer
                );

        sample.setRagResponse(
                ragResponse
        );


        // -----------------------------------------------------
        // BASELINE CONTEXTS
        // -----------------------------------------------------

        List<String> baselineContexts =
                new ArrayList<String>();

        Object baselineContextObject =
                experiment.getBaseline().get("context");

        if (baselineContextObject != null) {

            baselineContexts.add(
                    objectMapper.writeValueAsString(
                            baselineContextObject
                    )
            );
        }

        sample.setBaselineContexts(
                baselineContexts
        );


        // -----------------------------------------------------
        // PROPOSED RAG RETRIEVED CONTEXTS
        // -----------------------------------------------------

        List<String> retrievedContexts =
                new ArrayList<String>();

        Object ragContextObject =
                experiment.getProposedRag().get("context");

        if (ragContextObject instanceof Map) {

            Map<?, ?> ragContext =
                    (Map<?, ?>) ragContextObject;


            for (Map.Entry<?, ?> entry :
                    ragContext.entrySet()) {

                String ingredientName =
                        String.valueOf(entry.getKey());

                Object ingredientContext =
                        entry.getValue();


                Map<String, Object> contextDocument =
                        new LinkedHashMap<String, Object>();

                contextDocument.put(
                        "ingredient_name",
                        ingredientName
                );

                contextDocument.put(
                        "retrieval_data",
                        ingredientContext
                );


                retrievedContexts.add(
                        objectMapper.writeValueAsString(
                                contextDocument
                        )
                );
            }
        }

        sample.setRetrievedContexts(
                retrievedContexts
        );


        // -----------------------------------------------------
        // REFERENCE ANSWER
        // -----------------------------------------------------

        // Reference harus berasal dari hasil verifikasi
        // independen, bukan dari jawaban baseline atau RAG.

        sample.setReference(
                reference.trim()
        );


        return sample;
    }
}
