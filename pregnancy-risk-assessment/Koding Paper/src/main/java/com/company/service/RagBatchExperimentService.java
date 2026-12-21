
package com.company.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileFilter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class RagBatchExperimentService {

    @Autowired
    private MainApplicationService mainApplicationService;

    @Autowired
    private ObjectMapper objectMapper;

    // =========================================================
    // 1. BATCH EXPERIMENT
    // =========================================================

    public Map<String, Object> runBatchExperiment(
            String folderPath) throws Exception {

        if (folderPath == null || folderPath.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Folder path tidak boleh kosong."
            );
        }

        File folder = new File(folderPath);

        if (!folder.exists() || !folder.isDirectory()) {
            throw new IllegalArgumentException(
                    "Folder tidak ditemukan: " + folderPath
            );
        }

        File[] imageFiles = folder.listFiles(new FileFilter() {
            @Override
            public boolean accept(File file) {

                if (!file.isFile()) {
                    return false;
                }

                String name = file.getName().toLowerCase();

                return name.endsWith(".jpg")
                        || name.endsWith(".jpeg")
                        || name.endsWith(".png")
                        || name.endsWith(".bmp")
                        || name.endsWith(".tif")
                        || name.endsWith(".tiff");
            }
        });

        if (imageFiles == null || imageFiles.length == 0) {
            throw new IllegalStateException(
                    "Tidak ditemukan gambar dalam folder."
            );
        }

        Arrays.sort(imageFiles, new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return a.getName().compareToIgnoreCase(b.getName());
            }
        });

        List<Map<String, Object>> samples =
                new ArrayList<Map<String, Object>>();

        List<Map<String, String>> errors =
                new ArrayList<Map<String, String>>();

        System.out.println("========== BATCH PROPOSED RAG ==========");
        System.out.println("Folder: " + folder.getAbsolutePath());
        System.out.println("Total gambar: " + imageFiles.length);

        for (File imageFile : imageFiles) {

            System.out.println(
                    "\nProcessing: " + imageFile.getName()
            );

            try {
                Map<String, Object> sample =
                        runSingleImage(imageFile);

                samples.add(sample);

                System.out.println(
                        "SUCCESS: " + imageFile.getName()
                );

            } catch (Exception e) {

                System.err.println(
                        "FAILED: " + imageFile.getName()
                );

                e.printStackTrace();

                Map<String, String> error =
                        new LinkedHashMap<String, String>();

                error.put("image_path", imageFile.getName());
                error.put("error", e.getMessage() == null
                        ? e.getClass().getSimpleName()
                        : e.getMessage());

                errors.add(error);
            }
        }

        Map<String, Object> result =
                new LinkedHashMap<String, Object>();

        result.put("system", "Proposed RAG");
        result.put("total_images", imageFiles.length);
        result.put("successful_samples", samples.size());
        result.put("failed_images", errors.size());
        result.put("samples", samples);
        result.put("errors", errors);

        System.out.println("\n========== BATCH COMPLETED ==========");
        System.out.println("Total: " + imageFiles.length);
        System.out.println("Success: " + samples.size());
        System.out.println("Failed: " + errors.size());

        return result;
    }


    // =========================================================
    // 2. PROCESS SINGLE IMAGE USING PROPOSED RAG
    // =========================================================

    private Map<String, Object> runSingleImage(
            File imageFile) throws Exception {

        String sampleId = "SAMPLE-"
                + UUID.randomUUID().toString().substring(0, 8);

        // STEP 1: OCR DAN EKSTRAKSI INGREDIENTS

        List<String> ingredients =
                mainApplicationService.extractIngredientsFromImage(
                        imageFile.getAbsolutePath()
                );

        if (ingredients == null || ingredients.isEmpty()) {
            throw new IllegalStateException(
                    "Ingredients tidak berhasil diekstrak."
            );
        }

        // STEP 2: RETRIEVAL DATABASE + PUBCHEM

        Map<String, Object> ragContext =
                mainApplicationService.retrieveForExperiment(
                        ingredients
                );

        if (ragContext == null) {
            ragContext = new LinkedHashMap<String, Object>();
        }

        // STEP 3: LLM DENGAN PROPOSED RAG

        String answer =
                mainApplicationService.analyzeWithLLM(
                        ragContext
                );

        Map<String, Object> parsedAnswer =
                parseAnswer(answer);

        // STEP 4: BUILD USER INPUT

        String userInput = buildUserInput(ingredients);

        // STEP 5: CONVERT RETRIEVAL CONTEXT

        List<String> retrievedContexts =
                convertRetrievedContexts(ragContext);

        // STEP 6: BUILD RAGAS SAMPLE

        Map<String, Object> sample =
                new LinkedHashMap<String, Object>();

        sample.put("sample_id", sampleId);
        sample.put("image_path", imageFile.getName());
        sample.put("user_input", userInput);

        // RAGAS response berupa string.
        sample.put(
                "response",
                objectMapper.writeValueAsString(parsedAnswer)
        );

        sample.put("retrieved_contexts", retrievedContexts);

        // Data tambahan untuk pengecekan hasil.
        sample.put("ingredients", ingredients);

        return sample;
    }


    // =========================================================
    // 3. PARSE LLM RESPONSE
    // =========================================================

    private Map<String, Object> parseAnswer(
            String answer) throws Exception {

        if (answer == null || answer.trim().isEmpty()) {
            throw new IllegalStateException(
                    "LLM returned an empty response."
            );
        }

        JsonNode jsonNode = objectMapper.readTree(answer);

        if (jsonNode == null || !jsonNode.isObject()) {
            throw new IllegalStateException(
                    "LLM response bukan JSON object yang valid."
            );
        }

        return objectMapper.convertValue(
                jsonNode,
                Map.class
        );
    }


    // =========================================================
    // 4. BUILD USER INPUT FOR RAGAS
    // =========================================================

    private String buildUserInput(
            List<String> ingredients) {

        StringBuilder input = new StringBuilder();

        input.append(
                "Analisis keamanan bahan pangan berikut "
        );

        input.append(
                "dalam konteks kehamilan.\n\n"
        );

        input.append("Daftar ingredients:\n");

        input.append(ingredients.toString());

        input.append(
                "\n\nGunakan bukti hasil retrieval, "
        );

        input.append(
                "prioritaskan ketepatan identifikasi bahan, "
        );

        input.append(
                "dan berikan penjelasan serta rekomendasi. "
        );

        input.append(
                "Jika bukti tidak cukup, gunakan UNKNOWN."
        );

        return input.toString();
    }


    // =========================================================
    // 5. CONVERT RETRIEVAL CONTEXTS
    // =========================================================

    private List<String> convertRetrievedContexts(
            Map<String, Object> ragContext) throws Exception {

        List<String> contexts = new ArrayList<String>();

        if (ragContext == null || ragContext.isEmpty()) {
            return contexts;
        }

        for (Map.Entry<String, Object> entry :
                ragContext.entrySet()) {

            Map<String, Object> contextDocument =
                    new LinkedHashMap<String, Object>();

            contextDocument.put(
                    "ingredient_name",
                    entry.getKey()
            );

            contextDocument.put(
                    "retrieval_data",
                    entry.getValue()
            );

            contexts.add(
                    objectMapper.writeValueAsString(
                            contextDocument
                    )
            );
        }

        return contexts;
    }
}
