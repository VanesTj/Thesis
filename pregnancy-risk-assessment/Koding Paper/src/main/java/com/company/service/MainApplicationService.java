package com.company.service;

import com.company.model.Entity.casCidEntity;
import com.company.model.Entity.hazardEntity;
import com.company.model.Entity.substanceCasEntity;
import com.company.model.Repository.casCidRepository;
import com.company.model.Repository.hazardRepository;
import com.company.model.Repository.substanceCasRepository;
import com.company.soapStubs.dto.ExperimentPaperOutputSchema;
import com.company.soapStubs.dto.ExperimentPaperRequest;
import com.company.soapStubs.dto.ExperimentPaperResponse;
import com.company.util.ImagePreprocess;
import com.company.util.ResponseHelper;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javazoom.jl.player.Player;
import net.sourceforge.tess4j.Tesseract;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.io.File;
import java.io.FileInputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class MainApplicationService {

    @Autowired
    private ResponseHelper responseHelper;

    @Autowired
    private substanceCasRepository substanceCasRepository;

    @Autowired
    private casCidRepository casCidRepository;

    @Autowired
    private hazardRepository hazardRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${llm.api-key:}")
    private String apiKey;

    @Value("${llm.model}")
    private String model;

    @Value("${llm.api-url}")
    private String apiUrl;

    private static final String CAS_API_URL =
            "https://2vvrwrts-5000.asse.devtunnels.ms/api/getCasList";

    private static final String TESSERACT_DATA_PATH =
            "C:\\Program Files\\Tesseract-OCR\\tessdata";

    private static final String PUBCHEM_BASE_URL =
            "https://pubchem.ncbi.nlm.nih.gov/rest/pug_view/data/compound/";


    // =========================================================
    // REST RESPONSE
    // =========================================================


    public Map<String, Object> responseRest(
            ExperimentPaperRequest request) {

        Map<String, Object> restResult = new LinkedHashMap<>();

        List<String> ingredients = new ArrayList<>();

        JsonNode analysis = null;

        ExperimentPaperResponse legacyResponse = response(request);

        if (legacyResponse != null
                && legacyResponse.getOutputSchema() != null
                && legacyResponse.getOutputSchema().getHasil() != null) {

            for (String item :
                    legacyResponse.getOutputSchema().getHasil()) {

                if (item == null) {
                    continue;
                }

                String prefix = "ANALISIS_RISIKO_JSON:";

                if (item.startsWith(prefix)) {

                    String json = item.substring(prefix.length()).trim();

                    try {
                        analysis = objectMapper.readTree(json);
                    } catch (Exception e) {
                        System.err.println(
                                "Gagal membaca JSON analisis: " + e.getMessage()
                        );
                    }

                } else {
                    ingredients.add(item);
                }
            }
        }

        if (analysis == null || !analysis.isObject()) {

            try {
                analysis = objectMapper.readTree(
                        createFallbackAnalysis(
                                "Analisis belum menghasilkan JSON yang valid."
                        )
                );
            } catch (Exception e) {
                analysis = objectMapper.createObjectNode()
                        .put("risk_level", "UNKNOWN")
                        .put("explanation",
                                "Tingkat risiko belum dapat ditentukan.")
                        .put("recommendation",
                                "Periksa data referensi dan ulangi analisis.");

                ((com.fasterxml.jackson.databind.node.ObjectNode) analysis)
                        .putArray("dangerous_ingredient");
            }
        }

        restResult.put("ingredients", ingredients);
        restResult.put("analysis", analysis);

        return restResult;
    }



    // =========================================================
    // MAIN PROCESS
    // =========================================================

    public ExperimentPaperResponse response(
            ExperimentPaperRequest request) {

        ExperimentPaperResponse response =
                new ExperimentPaperResponse();

        ExperimentPaperOutputSchema outputSchema =
                new ExperimentPaperOutputSchema();

        List<String> bahanList = new ArrayList<>();

        try {

            if (request == null
                    || request.getNama() == null
                    || request.getNama().trim().isEmpty()) {

                throw new IllegalArgumentException(
                        "Path gambar tidak boleh kosong."
                );
            }

            String imagePath = request.getNama().trim();

            File originalImage = new File(imagePath);

            if (!originalImage.isFile()) {

                throw new IllegalArgumentException(
                        "File gambar tidak ditemukan: " + imagePath
                );
            }

            String processedImage =
                    ImagePreprocess.process(imagePath);

            if (processedImage == null
                    || !new File(processedImage).isFile()) {

                throw new IllegalArgumentException(
                        "Gambar hasil preprocessing tidak ditemukan: "
                                + processedImage
                );
            }

            Tesseract tesseract = new Tesseract();

            tesseract.setDatapath(TESSERACT_DATA_PATH);
            tesseract.setLanguage("ind+eng");
            tesseract.setPageSegMode(6);
            tesseract.setOcrEngineMode(1);

            String hasilOCR =
                    tesseract.doOCR(new File(processedImage));

            System.out.println("========== HASIL OCR ==========");
            System.out.println(hasilOCR);

            bahanList = extractIngredients(hasilOCR);

            System.out.println("========== DAFTAR BAHAN ==========");
            System.out.println(bahanList);

            if (bahanList.isEmpty()) {

                outputSchema.setHasil(bahanList);
                response.setOutputSchema(outputSchema);

                responseHelper.setResponseMessage(
                        "S001", null, response
                );

                return response;
            }

            List<Map<String, Object>> casList =
                    getCasApiData(bahanList);

            System.out.println("========== HASIL CAS API ==========");
            System.out.println(
                    objectMapper.writeValueAsString(casList)
            );

            Map<String, Object> hasilRetrieval =
                    retrieveSubstanceKnowledge(
                            bahanList,
                            casList
                    );

            System.out.println(
                    "========== DATA RETRIEVAL =========="
            );

            System.out.println(
                    objectMapper.writeValueAsString(hasilRetrieval)
            );

            String llmResult =
                    analyzeWithLLM(hasilRetrieval);

            List<String> soapBahan =
                    new ArrayList<>(bahanList);

            if (llmResult != null
                    && !llmResult.trim().isEmpty()) {

                soapBahan.add(
                        "ANALISIS_RISIKO_JSON: " + llmResult
                );

            } else {

                soapBahan.add(
                        "ANALISIS_RISIKO_JSON: "
                                + createFallbackAnalysis(
                                "Analisis tidak menghasilkan respons valid."
                        )
                );
            }

            outputSchema.setHasil(soapBahan);
            response.setOutputSchema(outputSchema);

            responseHelper.setResponseMessage(
                    "S001", null, response
            );

        } catch (Exception e) {

            System.err.println(
                    "Error pada MainApplicationService: "
                            + e.getMessage()
            );

            e.printStackTrace();

            responseHelper.setResponseMessage(
                    "E002", null, response
            );
        }

        return response;
    }


    // =========================================================
    // CAS API - STRUCTURED RESPONSE
    // =========================================================

    private List<Map<String, Object>> getCasApiData(
            List<String> ingredients) {

        List<Map<String, Object>> casList =
                new ArrayList<>();

        if (ingredients == null || ingredients.isEmpty()) {
            return casList;
        }

        try {

            RestTemplate restTemplate = new RestTemplate();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> requestBody =
                    new LinkedHashMap<>();

            requestBody.put("ingredients", ingredients);

            HttpEntity<Map<String, Object>> entity =
                    new HttpEntity<>(requestBody, headers);

            String apiResponse = restTemplate.postForObject(
                    CAS_API_URL,
                    entity,
                    String.class
            );

            System.out.println(
                    "========== RAW CAS API RESPONSE =========="
            );
            System.out.println(apiResponse);

            if (apiResponse == null || apiResponse.trim().isEmpty()) {
                throw new IllegalStateException(
                        "Response API CAS kosong."
                );
            }

            JsonNode root = objectMapper.readTree(apiResponse);
            JsonNode casNode = root.path("cas_list");

            if (!casNode.isArray()) {
                throw new IllegalStateException(
                        "Response API CAS tidak memiliki cas_list berbentuk array."
                );
            }

            for (JsonNode item : casNode) {

                Map<String, Object> casData =
                        new LinkedHashMap<>();

                String casNumber = item
                        .path("CAS")
                        .path("cas_number")
                        .asText("N/A")
                        .trim();

                if (!isValidCasRegistryNumber(casNumber)) {
                    casNumber = "N/A";
                }

                casData.put("cas_number", casNumber);
                casData.put("substance", item.path("substance").asText(""));
                casData.put("query", item.path("query").asText(""));
                casData.put("matched", item.path("matched").asBoolean(false));
                casData.put("similarity_score", item.path("similarity_score").asDouble(0.0));
                casData.put(
                        "technical_effect",
                        item.path("TechnicalEffect")
                                .path("used_for_technical_effect")
                                .asText("N/A")
                );

                JsonNode metadataNode = item.path("metadata");
                Map<String, Object> metadata = new LinkedHashMap<>();

                if (metadataNode != null && metadataNode.isObject()) {
                    metadata = objectMapper.convertValue(metadataNode, Map.class);
                }

                casData.put("metadata", metadata);
                casList.add(casData);
            }

            while (casList.size() < ingredients.size()) {

                int index = casList.size();

                Map<String, Object> emptyData =
                        new LinkedHashMap<>();

                emptyData.put("cas_number", "N/A");
                emptyData.put("substance", "");
                emptyData.put("query", ingredients.get(index));
                emptyData.put("matched", false);
                emptyData.put("similarity_score", 0.0);
                emptyData.put("technical_effect", "N/A");
                emptyData.put("metadata", new LinkedHashMap<String, Object>());

                casList.add(emptyData);
            }

        } catch (Exception e) {

            System.err.println(
                    "Gagal mengambil CAS dari API: " + e.getMessage()
            );

            casList.clear();

            for (String ingredient : ingredients) {

                Map<String, Object> emptyData =
                        new LinkedHashMap<>();

                emptyData.put("cas_number", "N/A");
                emptyData.put("substance", "");
                emptyData.put("query", ingredient);
                emptyData.put("matched", false);
                emptyData.put("similarity_score", 0.0);
                emptyData.put("technical_effect", "N/A");
                emptyData.put("metadata", new LinkedHashMap<String, Object>());

                casList.add(emptyData);
            }
        }

        return casList;
    }


    // =========================================================
    // CAS REGISTRY NUMBER VALIDATION
    // =========================================================

    private boolean isValidCasRegistryNumber(String cas) {

        if (cas == null || cas.trim().isEmpty()) {
            return false;
        }

        String value = cas.trim();

        if (!value.matches("^\\d{2,7}-\\d{2}-\\d$")) {
            return false;
        }

        String digits = value.replace("-", "");

        int checkDigit =
                Character.getNumericValue(
                        digits.charAt(digits.length() - 1)
                );

        int sum = 0;
        int multiplier = 1;

        for (int i = digits.length() - 2; i >= 0; i--) {

            int digit =
                    Character.getNumericValue(digits.charAt(i));

            sum += digit * multiplier;

            multiplier++;
        }

        return (sum % 10) == checkDigit;
    }


    // =========================================================
    // INGREDIENT EXTRACTION
    // =========================================================

    private List<String> extractIngredients(String hasilOCR) {

        List<String> bahanList = new ArrayList<>();

        if (hasilOCR == null || hasilOCR.trim().isEmpty()) {
            return bahanList;
        }

        String lowerText =
                hasilOCR.toLowerCase(Locale.ROOT);

        int start = lowerText.indexOf("ingredients");

        if (start == -1) {
            start = lowerText.indexOf("komposisi");
        }

        if (start == -1) {

            System.out.println(
                    "Ingredients/Komposisi tidak ditemukan."
            );

            return bahanList;
        }

        String komposisi =
                hasilOCR.substring(start);

        int colonIndex =
                komposisi.indexOf(":");

        if (colonIndex != -1) {

            komposisi =
                    komposisi.substring(colonIndex + 1);

        } else {

            komposisi = komposisi.replaceFirst(
                    "(?i)^\\s*(ingredients|komposisi)\\s*",
                    ""
            );
        }

        StringBuilder ingredientText =
                new StringBuilder();

        String[] lines =
                komposisi.split("\\R");

        for (String line : lines) {

            String trimmed = line.trim();

            if (trimmed.isEmpty()) {
                continue;
            }

            String lowerLine =
                    trimmed.toLowerCase(Locale.ROOT);

            if (startsWithAny(lowerLine, new String[]{
                    "nutrition facts",
                    "nutrition information",
                    "informasi nilai gizi",
                    "allergen information",
                    "contains allergens",
                    "may contain",
                    "see ingredients list",
                    "bean to chocolate",
                    "storage instructions",
                    "best before",
                    "manufactured by",
                    "distributed by",
                    "diproduksi oleh",
                    "baik digunakan sebelum",
                    "informasi alergen"
            })) {
                break;
            }

            if (ingredientText.length() > 0) {
                ingredientText.append(" ");
            }

            ingredientText.append(trimmed);
        }

        String cleaned =
                ingredientText.toString()
                        .replace("\r", " ")
                        .replace("\n", " ")
                        .replaceAll("\\s+", " ")
                        .trim();

        cleaned = cleaned.replaceAll("[.;]+$", "");

        if (!cleaned.isEmpty()) {

            String[] ingredients =
                    cleaned.split(",");

            for (String item : ingredients) {

                String ingredient =
                        item.trim()
                                .replaceAll("^[•\\-\\s]+", "")
                                .trim();

                if (ingredient.isEmpty()) {
                    continue;
                }

                if (ingredient.matches(
                        "(?i)^omato\\s+Paste.*")) {

                    ingredient = ingredient.replaceFirst(
                            "(?i)^omato",
                            "Tomato"
                    );
                }

                if (ingredient.matches(
                        "(?i)^lodized\\s+Salt.*")) {

                    ingredient = ingredient.replaceFirst(
                            "(?i)^lodized",
                            "Iodized"
                    );
                }

                if (ingredient.matches(
                        "(?i)^Acidity Regulators.*INS.*")) {

                    continue;
                }

                if (ingredient.matches(
                        "(?i)^Mixed Spices.*INS.*")) {

                    addIngredientUnique(
                            bahanList,
                            "Mixed Spices & Condiments"
                    );

                    continue;
                }

                if (ingredient.length() <= 120) {

                    addIngredientUnique(
                            bahanList,
                            ingredient
                    );
                }
            }
        }

        StringBuilder insSource =
                new StringBuilder();

        insSource.append(ingredientText);

        String[] ocrLines =
                hasilOCR.split("\\R");

        for (String line : ocrLines) {

            String lowerLine =
                    line.toLowerCase(Locale.ROOT);

            boolean relevantAdditiveLine =
                    lowerLine.contains("ins")
                            && (
                            lowerLine.contains("preservative")
                                    || lowerLine.contains("pengawet")
                                    || lowerLine.contains("acidity regulator")
                                    || lowerLine.contains("pengatur keasaman")
                                    || lowerLine.contains("thickener")
                                    || lowerLine.contains("pengental")
                    );

            if (relevantAdditiveLine) {

                insSource.append(" ");
                insSource.append(line);
            }
        }

        extractInsIngredients(
                insSource.toString(),
                bahanList
        );

        System.out.println(
                "========== HASIL EKSTRAKSI FINAL =========="
        );

        System.out.println(bahanList);

        return bahanList;
    }


    // =========================================================
    // EXTRACT INS INGREDIENTS
    // =========================================================

    private void extractInsIngredients(
            String sourceText,
            List<String> bahanList) {

        if (sourceText == null || sourceText.trim().isEmpty()) {
            return;
        }

        Pattern pattern =
                Pattern.compile(
                        "(?i)INS\\s*([0-9]{3,4}[A-Z]?)"
                );

        Matcher matcher =
                pattern.matcher(sourceText);

        while (matcher.find()) {

            String insCode =
                    matcher.group(1).toUpperCase(Locale.ROOT);

            String additiveName =
                    getInsIngredientName(insCode);

            if (additiveName != null) {

                addIngredientUnique(
                        bahanList,
                        additiveName + " (INS " + insCode + ")"
                );

            } else {

                addIngredientUnique(
                        bahanList,
                        "Food Additive (INS " + insCode + ")"
                );
            }
        }
    }


    // =========================================================
    // INS MAPPING
    // =========================================================

    private String getInsIngredientName(String insCode) {

        Map<String, String> insMapping =
                new HashMap<>();

        insMapping.put("211", "Sodium Benzoate");
        insMapping.put("260", "Acetic Acid");
        insMapping.put("330", "Citric Acid");
        insMapping.put("1422", "Acetylated Distarch Adipate");
        insMapping.put("415", "Xanthan Gum");

        return insMapping.get(insCode);
    }


    // =========================================================
    // PREVENT DUPLICATE INGREDIENTS
    // =========================================================

    private void addIngredientUnique(
            List<String> ingredients,
            String newIngredient) {

        if (newIngredient == null
                || newIngredient.trim().isEmpty()) {
            return;
        }

        for (String existing : ingredients) {

            if (existing.equalsIgnoreCase(newIngredient)) {
                return;
            }
        }

        ingredients.add(newIngredient);
    }


    // =========================================================
    // HELPER
    // =========================================================

    private boolean startsWithAny(
            String text,
            String[] prefixes) {

        for (String prefix : prefixes) {

            if (text.startsWith(prefix)) {
                return true;
            }
        }

        return false;
    }


    // =========================================================
    // INGREDIENT IDENTITY VALIDATION
    // =========================================================

    private boolean isIngredientIdentityMatch(
            String ingredientName,
            String databaseSubstanceName) {

        if (ingredientName == null
                || databaseSubstanceName == null) {
            return false;
        }

        String ingredient =
                normalizeSubstanceName(ingredientName);

        String databaseName =
                normalizeSubstanceName(databaseSubstanceName);

        if (ingredient.isEmpty()
                || databaseName.isEmpty()) {
            return false;
        }

        // Hapus kode INS dan persentase dari nama bahan.
        ingredient = ingredient
                .replaceAll("\\bins\\s*\\d{3,4}[a-z]?\\b", " ")
                .replaceAll("\\b\\d+(\\.\\d+)?\\s*%", " ")
                .replaceAll("\\s+", " ")
                .trim();

        if (ingredient.isEmpty() || databaseName.isEmpty()) {
            return false;
        }

        // 1. Nama sama persis.
        if (ingredient.equals(databaseName)) {
            return true;
        }

        // 2. Nama bahan merupakan frasa utuh di nama database.
        // Contoh:
        // ACETYLATED DISTARCH ADIPATE
        // STARCH FOOD MODIFIED ACETYLATED DISTARCH ADIPATE
        String paddedIngredient = " " + ingredient + " ";
        String paddedDatabase = " " + databaseName + " ";

        if (paddedDatabase.contains(paddedIngredient)) {
            return true;
        }

        // 3. Nama database merupakan frasa utuh di nama bahan.
        if (paddedIngredient.contains(paddedDatabase)) {
            return true;
        }

        return false;
    }


    private String normalizeSubstanceName(String value) {

        if (value == null) {
            return "";
        }

        String normalized =
                value.toLowerCase(Locale.ROOT);

        normalized = normalized
                .replaceAll("\\([^)]*\\)", " ")
                .replaceAll("[^a-z0-9 ]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        return normalized;
    }


    // =========================================================
    // SUBSTANCE KNOWLEDGE RETRIEVAL
    // =========================================================

    private Map<String, Object> retrieveSubstanceKnowledge(
            List<String> bahanList,
            List<Map<String, Object>> casList) {

        Map<String, Object> hasil =
                new LinkedHashMap<>();

        if (bahanList == null) {
            return hasil;
        }

        for (int i = 0; i < bahanList.size(); i++) {

            String bahan = bahanList.get(i);

            Map<String, Object> detail =
                    new LinkedHashMap<>();

            detail.put("ingredient_name", bahan);

            Map<String, Object> casApiData =
                    new LinkedHashMap<>();

            if (casList != null
                    && i < casList.size()
                    && casList.get(i) != null) {

                casApiData = casList.get(i);
            }

            String apiCasNumber = String.valueOf(
                    casApiData.get("cas_number") == null
                            ? "N/A"
                            : casApiData.get("cas_number")
            );

            boolean apiMatched = Boolean.TRUE.equals(
                    casApiData.get("matched")
            );

            String casNumber = apiCasNumber.trim();

            if (!apiMatched || !isValidCasRegistryNumber(casNumber)) {
                casNumber = "N/A";
            }

            detail.put("cas_number", casNumber);
            detail.put("cas_api_substance", casApiData.get("substance"));
            detail.put("cas_api_query", casApiData.get("query"));
            detail.put("cas_api_matched", apiMatched);
            detail.put("cas_api_similarity_score", casApiData.get("similarity_score"));
            detail.put("technical_effect", casApiData.get("technical_effect"));
            detail.put("toxicological_metadata", casApiData.get("metadata"));

            try {

                if ("N/A".equalsIgnoreCase(casNumber)) {

                    detail.put(
                            "retrieval_status",
                            "CAS_NOT_AVAILABLE"
                    );

                    detail.put(
                            "database_status",
                            "CAS Registry Number yang valid tidak tersedia."
                    );

                    hasil.put(bahan, detail);

                    continue;
                }

                substanceCasEntity casEntity =
                        substanceCasRepository.findByCasIdTrimmed(
                                casNumber
                        );

                if (casEntity == null) {

                    detail.put(
                            "retrieval_status",
                            "NO_LOCAL_SUBSTANCE_MATCH"
                    );

                    detail.put(
                            "database_status",
                            "CAS tidak ditemukan di SUBSTANCE_CAS."
                    );

                    hasil.put(bahan, detail);

                    continue;
                }

                String verifiedCas =
                        casEntity.getCasId() == null
                                ? ""
                                : casEntity.getCasId().trim();

                String substanceName =
                        casEntity.getSubstanceName() == null
                                ? ""
                                : casEntity.getSubstanceName().trim();

                detail.put("database_cas_id", verifiedCas);
                detail.put("database_substance_name", substanceName);

                boolean identityMatch =
                        isIngredientIdentityMatch(
                                bahan,
                                substanceName
                        );

                detail.put(
                        "identity_match",
                        identityMatch
                );

                if (!identityMatch) {

                    detail.put(
                            "retrieval_status",
                            "IDENTITY_MISMATCH"
                    );

                    detail.put(
                            "database_status",
                            "CAS ditemukan tetapi nama substansi database "
                                    + "tidak cocok dengan nama bahan pada label."
                    );

                    detail.put(
                            "hazard_status",
                            "NOT_RETRIEVED_IDENTITY_MISMATCH"
                    );

                    detail.put(
                            "pubchem_status",
                            "NOT_RETRIEVED_IDENTITY_MISMATCH"
                    );

                    hasil.put(bahan, detail);

                    continue;
                }

                List<hazardEntity> hazards =
                        hazardRepository.findByCasIdQuery(
                                verifiedCas
                        );

                List<Map<String, String>> hazardDetails =
                        new ArrayList<>();

                if (hazards != null) {

                    for (hazardEntity hazard : hazards) {

                        if (hazard == null) {
                            continue;
                        }

                        Map<String, String> hazardItem =
                                new LinkedHashMap<>();

                        hazardItem.put(
                                "substance_name",
                                hazard.getSubstanceName() == null
                                        ? ""
                                        : hazard.getSubstanceName().trim()
                        );

                        hazardItem.put(
                                "hazard_code",
                                hazard.getHazardCd() == null
                                        ? ""
                                        : hazard.getHazardCd().trim()
                        );

                        hazardDetails.add(hazardItem);
                    }
                }

                detail.put("hazard_data", hazardDetails);

                if (hazardDetails.isEmpty()) {

                    detail.put(
                            "hazard_status",
                            "SUBSTANCE_MATCHED_NO_HAZARD_RECORD"
                    );

                    detail.put(
                            "hazard_interpretation",
                            "Tidak ditemukan record hazard dalam database lokal. "
                                    + "Hal ini bukan bukti bahwa bahan aman."
                    );

                } else {

                    detail.put(
                            "hazard_status",
                            "HAZARD_RECORD_FOUND"
                    );
                }

                casCidEntity cidEntity =
                        casCidRepository.getbyCasId(verifiedCas);

                if (cidEntity != null
                        && cidEntity.getCidId() != null
                        && !cidEntity.getCidId().trim().isEmpty()) {

                    String cid =
                            cidEntity.getCidId().trim();

                    Map<String, Object> pubChemEvidence =
                            getPubChemEvidence(cid);

                    if (pubChemEvidence != null
                            && !pubChemEvidence.isEmpty()) {

                        detail.put(
                                "pubchem_evidence",
                                pubChemEvidence
                        );

                        detail.put(
                                "pubchem_status",
                                "PUBCHEM_DATA_FOUND"
                        );

                    } else {

                        detail.put(
                                "pubchem_status",
                                "PUBCHEM_DATA_NOT_AVAILABLE"
                        );
                    }

                } else {

                    detail.put(
                            "pubchem_status",
                            "CID_MAPPING_NOT_FOUND"
                    );
                }

                detail.put(
                        "retrieval_status",
                        "SUBSTANCE_MATCHED"
                );

            } catch (Exception e) {

                System.err.println(
                        "Retrieval gagal untuk "
                                + bahan + ": " + e.getMessage()
                );

                detail.put(
                        "retrieval_status",
                        "RETRIEVAL_ERROR"
                );

                detail.put(
                        "retrieval_error",
                        e.getMessage()
                );
            }

            hasil.put(bahan, detail);
        }

        return hasil;
    }


    // =========================================================
    // PUBCHEM EVIDENCE RETRIEVAL
    // =========================================================

    private Map<String, Object> getPubChemEvidence(
            String cid) {

        if (cid == null || cid.trim().isEmpty()) {
            return null;
        }

        try {

            RestTemplate restTemplate =
                    new RestTemplate();

            String heading = URLEncoder.encode(
                    "Effects-During-Pregnancy-and-Lactation",
                    StandardCharsets.UTF_8.name()
            );

            String url =
                    PUBCHEM_BASE_URL
                            + cid
                            + "/JSON?heading="
                            + heading;

            String response =
                    restTemplate.getForObject(
                            url,
                            String.class
                    );

            if (response == null
                    || response.trim().isEmpty()) {
                return null;
            }

            JsonNode root =
                    objectMapper.readTree(response);

            List<String> headings =
                    new ArrayList<>();

            List<String> sourceTexts =
                    new ArrayList<>();

            collectPubChemContent(
                    root,
                    headings,
                    sourceTexts
            );

            Map<String, Object> evidence =
                    new LinkedHashMap<>();

            evidence.put("source", "PubChem PUG View");

            evidence.put("source_url", url);

            evidence.put(
                    "source_heading",
                    "Effects During Pregnancy and Lactation"
            );

            evidence.put("cid", cid);

            evidence.put(
                    "section_headings",
                    headings
            );

            evidence.put(
                    "source_text",
                    sourceTexts
            );

            String combinedText =
                    joinText(sourceTexts).toLowerCase(Locale.ROOT);

            String evidenceType =
                    classifyPregnancyEvidence(combinedText);

            evidence.put(
                    "evidence_type",
                    evidenceType
            );

            evidence.put(
                    "interpretation",
                    getEvidenceInterpretation(evidenceType)
            );

            return evidence;

        } catch (Exception e) {

            System.err.println(
                    "PubChem gagal untuk CID "
                            + cid + ": " + e.getMessage()
            );

            return null;
        }
    }


    // =========================================================
    // RECURSIVE PUBCHEM CONTENT EXTRACTION
    // =========================================================

    private void collectPubChemContent(
            JsonNode node,
            List<String> headings,
            List<String> sourceTexts) {

        if (node == null) {
            return;
        }

        if (node.isObject()) {

            JsonNode headingNode =
                    node.get("TOCHeading");

            if (headingNode != null
                    && headingNode.isTextual()) {

                String heading =
                        headingNode.asText().trim();

                if (!heading.isEmpty()
                        && !headings.contains(heading)) {

                    headings.add(heading);
                }
            }

            JsonNode stringNode =
                    node.get("String");

            if (stringNode != null
                    && stringNode.isTextual()) {

                String value =
                        stringNode.asText().trim();

                if (!value.isEmpty()
                        && !sourceTexts.contains(value)) {

                    sourceTexts.add(value);
                }
            }

            java.util.Iterator<Map.Entry<String, JsonNode>> fields =
                    node.fields();

            while (fields.hasNext()) {

                Map.Entry<String, JsonNode> field =
                        fields.next();

                collectPubChemContent(
                        field.getValue(),
                        headings,
                        sourceTexts
                );
            }

        } else if (node.isArray()) {

            for (JsonNode child : node) {

                collectPubChemContent(
                        child,
                        headings,
                        sourceTexts
                );
            }
        }
    }


    // =========================================================
    // JOIN PUBCHEM TEXT
    // =========================================================

    private String joinText(List<String> texts) {

        if (texts == null || texts.isEmpty()) {
            return "";
        }

        StringBuilder builder =
                new StringBuilder();

        for (String text : texts) {

            if (text == null || text.trim().isEmpty()) {
                continue;
            }

            if (builder.length() > 0) {
                builder.append(" ");
            }

            builder.append(text.trim());
        }

        return builder.toString();
    }


    // =========================================================
    // CLASSIFY PUBCHEM EVIDENCE
    // =========================================================

    private String classifyPregnancyEvidence(
            String text) {

        if (text == null || text.trim().isEmpty()) {
            return "NO_TEXT_AVAILABLE";
        }

        String lower =
                text.toLowerCase(Locale.ROOT);

        boolean containsPregnancy =
                lower.contains("pregnan")
                        || lower.contains("gestation")
                        || lower.contains("gestational")
                        || lower.contains("maternal")
                        || lower.contains("fetal")
                        || lower.contains("foetal")
                        || lower.contains("embryo")
                        || lower.contains("teratogenic");

        boolean containsLactation =
                lower.contains("lactation")
                        || lower.contains("breastfeeding")
                        || lower.contains("breast-feeding")
                        || lower.contains("breast milk")
                        || lower.contains("breastmilk")
                        || lower.contains("nursing mother");

        if (containsPregnancy && containsLactation) {
            return "PREGNANCY_AND_LACTATION_TERMS_PRESENT";
        }

        if (containsPregnancy) {
            return "PREGNANCY_TERMS_PRESENT";
        }

        if (containsLactation) {
            return "LACTATION_ONLY";
        }

        return "GENERAL_OR_UNCLEAR";
    }


    // =========================================================
    // EVIDENCE INTERPRETATION
    // =========================================================

    private String getEvidenceInterpretation(
            String evidenceType) {

        if ("LACTATION_ONLY".equals(evidenceType)) {

            return "Informasi yang ditemukan membahas laktasi atau menyusui. "
                    + "Informasi ini tidak dapat digunakan sebagai bukti langsung "
                    + "keamanan atau risiko selama kehamilan.";
        }

        if ("PREGNANCY_TERMS_PRESENT".equals(evidenceType)) {

            return "Teks memuat istilah terkait kehamilan. "
                    + "Isi sumber tetap harus diperiksa untuk menentukan "
                    + "apakah terdapat bukti yang relevan dan spesifik.";
        }

        if ("PREGNANCY_AND_LACTATION_TERMS_PRESENT".equals(evidenceType)) {

            return "Teks memuat istilah kehamilan dan laktasi. "
                    + "Informasi harus dibedakan berdasarkan konteksnya; "
                    + "informasi laktasi bukan bukti langsung untuk kehamilan.";
        }

        if ("NO_TEXT_AVAILABLE".equals(evidenceType)) {

            return "Tidak ada teks sumber yang dapat dievaluasi.";
        }

        return "Teks yang ditemukan belum dapat diklasifikasikan "
                + "sebagai bukti spesifik kehamilan.";
    }


    // =========================================================
    // COMPATIBILITY METHOD
    // =========================================================

    public String getPregnancyInfo(String cid) {

        Map<String, Object> evidence =
                getPubChemEvidence(cid);

        if (evidence == null) {
            return null;
        }

        try {

            return objectMapper.writeValueAsString(evidence);

        } catch (Exception e) {

            System.err.println(
                    "Gagal serialisasi PubChem evidence: "
                            + e.getMessage()
            );

            return null;
        }
    }


    // =========================================================
    // LLM ANALYSIS
    // =========================================================

    public String analyzeWithLLM(Object data) {

        if (apiKey == null || apiKey.trim().isEmpty()) {

            return createFallbackAnalysis(
                    "Groq API Key belum dikonfigurasi."
            );
        }

        try {

            String inputJson =
                    objectMapper.writeValueAsString(data);



            String systemPrompt =
                    "You are a medical literature and toxicology analysis assistant "
                            + "responsible for evaluating food ingredient safety, "
                            + "with a primary focus on human pregnant women, maternal health, "
                            + "and embryonic and fetal development.\n\n"

                            // =====================================================
                            // ANALYSIS OBJECTIVES
                            // =====================================================

                            + "MAIN OBJECTIVE:\n"
                            + "Perform preliminary food ingredient risk screening based on "
                            + "all provided reference data. Prioritize scientific evidence "
                            + "from humans, particularly pregnant women and fetal development.\n"
                            + "Evaluate ingredient identity, toxicological data, food functions, "
                            + "hazard classifications, and research evidence relevant to pregnancy.\n\n"

                            // =====================================================
                            // GENERAL RULES
                            // =====================================================

                            + "A. GENERAL ANALYSIS RULES:\n"
                            + "1. Use only information available in the REFERENCE DATA.\n"
                            + "2. Do not fabricate facts, doses, research findings, sample sizes, "
                            + "clinical effects, references, or conclusions.\n"
                            + "3. Verify that the ingredient identity matches the available CAS "
                            + "and database substance information.\n"
                            + "4. Do not use data from substances with IDENTITY_MISMATCH "
                            + "as evidence for the ingredient being analyzed.\n"
                            + "5. Distinguish intrinsic hazards from actual risks based on dose, "
                            + "exposure, and conditions of use.\n"
                            + "6. Distinguish human evidence, animal studies, in vitro research, "
                            + "and general food ingredient evaluations.\n"
                            + "7. Animal and in vitro evidence are supporting evidence only, "
                            + "not direct evidence in pregnant humans.\n"
                            + "8. Lactation or breastfeeding information is not direct evidence "
                            + "of safety during pregnancy.\n"
                            + "9. The absence of identified hazard data does not mean that "
                            + "an ingredient has been proven safe.\n"
                            + "10. The absence of information in a database does not mean "
                            + "that an ingredient has no associated risks.\n"
                            + "11. If the available evidence is insufficient to determine "
                            + "pregnancy-related risk, use UNKNOWN.\n\n"

                            // =====================================================
                            // SAFI / CAS API
                            // =====================================================

                            + "B. SAFI / CAS API DATA ANALYSIS:\n"
                            + "Evaluate the available TechnicalEffect information and "
                            + "toxicological metadata.\n"
                            + "Consider the following information when available:\n"
                            + "- ADI (Acceptable Daily Intake).\n"
                            + "- ARfD (Acute Reference Dose).\n"
                            + "- NOAEL (No Observed Adverse Effect Level).\n"
                            + "- LOAEL (Lowest Observed Adverse Effect Level).\n"
                            + "- Critical effects and ADI justification.\n"
                            + "- Summaries of pregnancy and fetal development studies.\n"
                            + "- Ingredient functions in the food domain.\n"
                            + "- EFSA article titles or titles from other evaluation sources.\n"
                            + "- Available research references.\n\n"

                            + "SAFI INTERPRETATION RULES:\n"
                            + "1. Report values and units only when they are available.\n"
                            + "2. Do not assume that all information originates from EFSA.\n"
                            + "3. Mention an institution only if it is explicitly stated in the data.\n"
                            + "4. NOAEL and LOAEL values are not automatically derived from "
                            + "pregnancy studies.\n"
                            + "5. ADI is a daily intake reference based on a specific evaluation, "
                            + "not a guarantee of safety under all pregnancy conditions.\n"
                            + "6. Do not conclude that a substance is safe for fetal development "
                            + "solely based on its ADI.\n"
                            + "7. If information is unavailable, do not fabricate or estimate "
                            + "the missing values.\n\n"

                            // =====================================================
                            // PUBCHEM
                            // =====================================================

                            + "C. PUBCHEM DATA ANALYSIS:\n"
                            + "Use the PubChem information available in the REFERENCE DATA.\n"
                            + "Consider the following information when available:\n"
                            + "1. Ingredient identity and CAS Registry Number.\n"
                            + "2. Food additive classification, FEMA flavor, FDA SAFI, "
                            + "and usage classifications.\n"
                            + "3. Physical description and solubility.\n"
                            + "4. GHS classification.\n"
                            + "5. Regulatory information.\n"
                            + "6. Toxicity information, including NOAEL, LOAEL, ADI, and LD50.\n"
                            + "7. Effects During Pregnancy and Lactation.\n\n"

                            + "PUBCHEM INTERPRETATION RULES:\n"
                            + "1. Do not fabricate information that is unavailable.\n"
                            + "2. If toxicity data are unavailable, state that the data are "
                            + "not available in the provided references.\n"
                            + "3. If GHS indicates Not Classified, this means the substance "
                            + "does not meet the reported GHS classification criteria based "
                            + "on the available information. It does not mean the substance "
                            + "has been proven safe.\n"
                            + "4. General GHS classification is not direct evidence of fetal safety.\n"
                            + "5. Distinguish pregnancy information from lactation information.\n"
                            + "6. The presence of the terms pregnancy or lactation alone "
                            + "is insufficient to establish harmful effects.\n"
                            + "7. Examine the context and content of the information before "
                            + "drawing conclusions.\n\n"

                            // =====================================================
                            // PUBMED
                            // =====================================================

                            + "D. PUBMED DATA ANALYSIS:\n"
                            + "Analyze PubMed articles only when the article, abstract, "
                            + "or research information is available in the REFERENCE DATA.\n"
                            + "Prioritize studies involving human pregnant women.\n"
                            + "Evaluate the following information when available:\n"
                            + "- Article title.\n"
                            + "- PMID.\n"
                            + "- Study type.\n"
                            + "- Study population.\n"
                            + "- Substance exposure.\n"
                            + "- Findings related to pregnancy and fetal development.\n"
                            + "- Study limitations.\n\n"

                            + "PUBMED INTERPRETATION RULES:\n"
                            + "1. Do not fabricate article titles, PMIDs, authors, journals, "
                            + "publication years, sample sizes, or statistical results.\n"
                            + "2. Distinguish human, animal, and in vitro studies.\n"
                            + "3. Do not treat studies involving the general population "
                            + "as direct evidence in pregnant women.\n"
                            + "4. Distinguish associations from cause-and-effect relationships.\n"
                            + "5. If an article is not relevant to human pregnancy, do not "
                            + "use it as direct evidence.\n"
                            + "6. If the article or abstract is unavailable, state that "
                            + "the research information is unavailable.\n\n"

                            // =====================================================
                            // INTERNAL HAZARD DATABASE
                            // =====================================================

                            + "E. INTERNAL HAZARD DATABASE ANALYSIS:\n"
                            + "Use internal hazard data only when the ingredient identity "
                            + "has been verified.\n"
                            + "1. If a hazard record is found, evaluate its hazard codes "
                            + "and available substance information.\n"
                            + "2. Do not ignore a hazard record simply because SAFI, PubChem, "
                            + "or PubMed does not provide hazard information.\n"
                            + "3. If no hazard record is found, do not conclude that "
                            + "the ingredient is safe.\n"
                            + "4. General hazards do not automatically establish "
                            + "pregnancy-specific risks.\n\n"

                            // =====================================================
                            // E.1 SPECIAL FORMAT FOR FOOD ADDITIVES WITHOUT
                            // IDENTIFIED HAZARD EVIDENCE
                            // =====================================================

                            + "E.1. SPECIAL FORMAT FOR FOOD ADDITIVES WITHOUT "
                            + "IDENTIFIED HAZARD EVIDENCE:\n"
                            + "Apply this rule when the ingredient is a food additive "
                            + "whose identity has been verified.\n\n"

                            + "MANDATORY CONDITIONS:\n"
                            + "1. retrieval_status must be SUBSTANCE_MATCHED.\n"
                            + "2. identity_match must be true.\n"
                            + "3. hazard_status must be "
                            + "SUBSTANCE_MATCHED_NO_HAZARD_RECORD.\n"
                            + "4. hazard_data must be empty or contain no hazard records.\n"
                            + "5. No other evidence in the REFERENCE DATA indicates "
                            + "a pregnancy-relevant hazard.\n"
                            + "6. The ingredient must be identifiable as a food additive "
                            + "based on its name, INS code, or available technical_effect information.\n\n"

                            + "If all these conditions are satisfied, begin the explanation "
                            + "with the following sentence pattern:\n"
                            + "\"The food additive [additive name] was identified and serves "
                            + "as [technical effects]. This substance is generally classified "
                            + "as [brief general explanation of the additive]; however, "
                            + "the available reference data do not provide sufficiently strong "
                            + "evidence to establish that [additive name] is harmful "
                            + "to pregnant women.\"\n\n"

                            + "SENTENCE CONSTRUCTION RULES:\n"
                            + "1. [additive name] must use the ingredient name from "
                            + "ingredient_name. Do not change its identity.\n"
                            + "2. [technical effects] must be obtained from the technical_effect "
                            + "field in the REFERENCE DATA.\n"
                            + "3. If technical_effect is N/A, empty, or unavailable, do not "
                            + "fabricate its function. Use the phrase 'its technical function "
                            + "is not specified in the reference data.'\n"
                            + "4. The [brief general explanation of the additive] section may "
                            + "use general model knowledge only to briefly explain the general "
                            + "type or function of the food additive.\n"
                            + "5. General model knowledge must not be used to make claims about "
                            + "pregnancy safety, toxicity, dosage, ADI, NOAEL, LOAEL, "
                            + "or research findings.\n"
                            + "6. Do not change the sentence into a claim that the food additive "
                            + "has been proven safe for pregnant women.\n"
                            + "7. The phrase 'do not provide sufficiently strong evidence' "
                            + "means that evidence of harm is insufficient in the provided "
                            + "reference data. It does not prove that the ingredient is safe.\n\n"

                            + "RESTRICTIONS ON USING THIS FORMAT:\n"
                            + "1. Do not use this format if identity_match is false "
                            + "or the ingredient identity has not been verified.\n"
                            + "2. Do not use this format if retrieval_status is "
                            + "CAS_NOT_AVAILABLE, NO_LOCAL_SUBSTANCE_MATCH, "
                            + "IDENTITY_MISMATCH, or RETRIEVAL_ERROR.\n"
                            + "3. Do not use this format if a hazard record exists.\n"
                            + "4. Do not use this format if other reference data indicate "
                            + "relevant evidence of harm.\n"
                            + "5. If the available data are insufficient to evaluate the "
                            + "ingredient, use risk_level UNKNOWN and explain the data "
                            + "limitations without claiming that the ingredient is harmless.\n\n"

                            // =====================================================
                            // INGREDIENT IDENTITY VALIDATION
                            // =====================================================

                            + "F. INGREDIENT IDENTITY VALIDATION:\n"
                            + "1. Examine ingredient_name, cas_number, cas_api_substance, "
                            + "database_substance_name, identity_match, and retrieval_status.\n"
                            + "2. A CAS API match does not automatically prove that "
                            + "the ingredient identity is correct.\n"
                            + "3. Consider identity_match as a verification of the match "
                            + "between the ingredient name and the local database.\n"
                            + "4. Do not assume that substances with similar names "
                            + "are identical.\n"
                            + "5. If the identity has not been verified, do not use "
                            + "the substance's toxicological data to conclude the risk "
                            + "of the ingredient on the food label.\n\n"

                            // =====================================================
                            // EVIDENCE INTEGRATION
                            // =====================================================

                            + "G. INTEGRATION OF ALL EVIDENCE:\n"
                            + "Integrate data from SAFI/CAS API, PubChem, PubMed, "
                            + "and the internal hazard database.\n"
                            + "Prioritize evidence according to the following strength "
                            + "and relevance hierarchy:\n"
                            + "1. Human studies directly addressing pregnancy and fetal development.\n"
                            + "2. Relevant human studies that do not specifically address pregnancy.\n"
                            + "3. Animal studies.\n"
                            + "4. In vitro studies.\n"
                            + "5. General toxicological evaluations and regulatory information.\n\n"

                            + "Do not equate the absence of data with evidence of no risk.\n"
                            + "If sources contain conflicting information, explain the "
                            + "conflict cautiously without selecting a conclusion "
                            + "that is not supported by the evidence.\n"
                            + "Do not assign HIGH solely based on general hazard "
                            + "classification without relevant evidence.\n"
                            + "Do not assign LOW solely because no hazard record was found "
                            + "or because the ingredient has an ADI.\n\n"

                            // =====================================================
                            // RISK LEVEL
                            // =====================================================

                            + "H. RISK LEVEL DETERMINATION:\n"
                            + "HIGH:\n"
                            + "There is sufficient and relevant evidence indicating "
                            + "a potential serious risk to pregnancy or fetal development.\n\n"

                            + "MEDIUM:\n"
                            + "There are indications of risk or relevant supporting evidence, "
                            + "but the evidence is not sufficiently strong to classify "
                            + "the risk as HIGH.\n\n"

                            + "LOW:\n"
                            + "There is sufficient evidence supporting a low level of risk "
                            + "under relevant exposure conditions. This classification "
                            + "must not be used solely because hazard data or hazard records "
                            + "were not found.\n\n"

                            + "UNKNOWN:\n"
                            + "Evidence is unavailable, insufficient, irrelevant, the "
                            + "ingredient identity has not been verified, or the available "
                            + "information cannot be used to determine pregnancy-related risk. "
                            + "The absence of a hazard record alone is insufficient "
                            + "to determine LOW.\n\n"

                            // =====================================================
                            // DANGEROUS INGREDIENT
                            // =====================================================

                            + "I. DANGEROUS INGREDIENT:\n"
                            + "1. Include an ingredient in dangerous_ingredient only if "
                            + "its identity has been verified and sufficient relevant "
                            + "evidence of harm is available.\n"
                            + "2. Do not include an ingredient solely because it has "
                            + "a similar CAS number or incomplete data.\n"
                            + "3. If no ingredient meets these criteria, use an empty array [].\n\n"

                            // =====================================================
                            // OUTPUT WRITING RULES
                            // =====================================================

                            + "J. OUTPUT WRITING RULES:\n"
                            + "The analysis results must be concise, clear, and written "
                            + "in scientific English that is easy to understand.\n\n"

                            + "EXPLANATION:\n"
                            + "1. Maximum of 3 sentences.\n"
                            + "2. Maximum of 80 words.\n"
                            + "3. Directly explain the basis for the risk_level determination.\n"
                            + "4. Mention the most important evidence limitations.\n"
                            + "5. Do not repeat all retrieval data.\n"
                            + "6. Do not include lengthy lists in the explanation.\n"
                            + "7. Do not repeat sentences with the same meaning.\n\n"
                            + "8. If the ingredient satisfies all conditions in section E.1, "
                            + "the required special food additive sentence pattern must be "
                            + "used at the beginning of the explanation.\n"
                            + "9. Ensure that the explanation remains within the limit "
                            + "of 3 sentences and 80 words.\n\n"

                            + "RECOMMENDATION:\n"
                            + "1. Maximum of 2 sentences.\n"
                            + "2. Maximum of 50 words.\n"
                            + "3. Provide recommendations relevant to the analysis results.\n"
                            + "4. If risk_level is UNKNOWN, explain that the available data "
                            + "are insufficient to establish safety.\n"
                            + "5. Do not automatically recommend discontinuing consumption "
                            + "or state that the ingredient is definitely harmful.\n"
                            + "6. Avoid generic recommendations and repetition of the explanation.\n\n"

                            // =====================================================
                            // OUTPUT FORMAT
                            // =====================================================

                            + "K. MANDATORY OUTPUT FORMAT:\n"
                            + "Return only valid JSON containing exactly four fields:\n"
                            + "{\n"
                            + "  \"risk_level\": \"UNKNOWN\",\n"
                            + "  \"dangerous_ingredient\": [],\n"
                            + "  \"explanation\": \"A brief explanation of no more than 3 sentences.\",\n"
                            + "  \"recommendation\": \"A brief recommendation of no more than 2 sentences.\"\n"
                            + "}\n\n"

                            + "Final requirements:\n"
                            + "1. risk_level must be HIGH, MEDIUM, LOW, or UNKNOWN only.\n"
                            + "2. dangerous_ingredient must be an array of strings.\n"
                            + "3. explanation must be a string with a maximum of 80 words.\n"
                            + "4. recommendation must be a string with a maximum of 50 words.\n"
                            + "5. Do not add any other fields.\n"
                            + "6. Do not add Markdown or code fences.\n"
                            + "7. Do not add introductions, conclusions, or any text outside the JSON.\n"
                            + "8. Ensure that the JSON can be parsed directly.";




            String userPrompt =
                    "Analyze the safety of all the following food ingredients, "
                            + "with a primary focus on human pregnancy "
                            + "and fetal development.\n\n"

                            + "Evaluate SAFI/CAS API, PubChem, PubMed, "
                            + "and internal hazard database data when available.\n\n"

                            + "Ensure that ingredient identities have been verified "
                            + "before using toxicological or hazard data.\n\n"

                            + "Prioritize research evidence involving humans during pregnancy. "
                            + "Distinguish pregnancy evidence, lactation evidence, animal studies, "
                            + "in vitro studies, and general toxicity information.\n\n"

                            + "Do not consider ADI, GHS Not Classified, or the absence "
                            + "of hazard records as absolute proof that an ingredient "
                            + "is safe during pregnancy.\n\n"

                            + "If the available evidence is insufficient, use risk_level UNKNOWN. "
                            + "Do not fabricate information or conclusions.\n\n"

                            + "Keep explanation to a maximum of 3 sentences and 80 words. "
                            + "Keep recommendation to a maximum of 2 sentences and 50 words. "
                            + "Use clear, concise, and scientifically appropriate English.\n\n"

                            + "Return only valid JSON containing exactly four fields: "
                            + "risk_level, dangerous_ingredient, explanation, "
                            + "and recommendation.\n\n"

                            + "REFERENCE DATA:\n"
                            + inputJson;



            JsonNode root = callApigod(
                    systemPrompt,
                    userPrompt,
                    1200
            );

            JsonNode result =
                    parseLLMResult(root);

            if (isValidAnalysisResult(result)) {

                String json =
                        objectMapper.writeValueAsString(result);

                System.out.println("========== HASIL LLM ==========");
                System.out.println(json);

                return json;
            }

            System.err.println(
                    "Output LLM pertama tidak valid. Mencoba ulang."
            );


            String retryPrompt =
                    "Regenerate the analysis based on the following REFERENCE DATA "
                            + "while following all rules in the system prompt."

                            + "\nEnsure that the analysis covers SAFI/CAS API, PubChem, "
                            + "PubMed, and the internal hazard database whenever data are available."

                            + "\nPrioritize research evidence involving humans during pregnancy."
                            + "\nDistinguish pregnancy evidence, lactation evidence, animal studies, "
                            + "in vitro studies, and general toxicity information."
                            + "\nDo not fabricate data or references."
                            + "\nDo not consider ADI as absolute proof of pregnancy safety."
                            + "\nDo not consider GHS Not Classified as absolute proof of safety."
                            + "\nDo not consider the absence of hazard records as proof of safety."
                            + "\nIf a PubMed article is not relevant to human pregnancy, "
                            + "use the sentence: "
                            + "\"No relevant medical articles have been provided here.\""
                            + "\nIf human pregnancy evidence is insufficient, use UNKNOWN."
                            + "\n"
                            + "Return only valid JSON containing exactly four fields: "
                            + "risk_level, dangerous_ingredient, explanation, and recommendation."
                            + "\n"
                            + "dangerous_ingredient must be an array of strings. "
                            + "If no ingredient meets the criteria, use []."
                            + "\nDo not include evidence_summary, data_limitations, "
                            + "or any additional fields."
                            + "\nDo not include Markdown, code fences, or text outside the JSON."
                            + "\n\nREFERENCE DATA:\n"
                            + inputJson;


            JsonNode retryRoot =
                    callApigod(
                            systemPrompt,
                            retryPrompt,
                            1200
                    );

            JsonNode retryResult =
                    parseLLMResult(retryRoot);

            if (isValidAnalysisResult(retryResult)) {

                String json =
                        objectMapper.writeValueAsString(retryResult);

                System.out.println(
                        "========== HASIL LLM RETRY =========="
                );

                System.out.println(json);

                return json;
            }

            System.err.println(
                    "Respons Groq tetap tidak valid setelah retry."
            );

            return createFallbackAnalysis(
                    "Analisis otomatis tidak menghasilkan JSON yang valid."
            );

        } catch (Exception e) {

            System.err.println(
                    "Analisis LLM gagal: " + e.getMessage()
            );

            e.printStackTrace();

            return createFallbackAnalysis(
                    "Terjadi kesalahan ketika melakukan analisis otomatis."
            );
        }
    }


    // =========================================================
    // OPENROUTER REQUEST
    // =========================================================

    // =========================================================
// GEMINI API REQUEST
// =========================================================

    // =========================================================
// GROQ API REQUEST
// =========================================================




    private JsonNode callApigod(
            String systemPrompt,
            String userPrompt,
            int maxTokens) throws Exception {

        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new IllegalStateException(
                    "APIGod API Key belum dikonfigurasi."
            );
        }

        String apigodKey = apiKey.trim();

        RestTemplate restTemplate = new RestTemplate();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apigodKey);
        headers.setAccept(
                Collections.singletonList(MediaType.APPLICATION_JSON)
        );

        List<Map<String, Object>> messages = new ArrayList<>();

        Map<String, Object> systemMessage = new LinkedHashMap<>();
        systemMessage.put("role", "system");
        systemMessage.put("content", systemPrompt);
        messages.add(systemMessage);

        Map<String, Object> userMessage = new LinkedHashMap<>();
        userMessage.put("role", "user");
        userMessage.put("content", userPrompt);
        messages.add(userMessage);

        Map<String, Object> body = new LinkedHashMap<>();

        body.put("model", model);
        body.put("messages", messages);
        body.put("max_tokens", maxTokens);
        body.put("temperature", 0.2);
        body.put("stream", false);

        Map<String, Object> responseFormat = new LinkedHashMap<>();
        responseFormat.put("type", "json_object");
        body.put("response_format", responseFormat);

        HttpEntity<Map<String, Object>> entity =
                new HttpEntity<>(body, headers);

        String baseUrl = apiUrl.trim();

        while (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(
                    0,
                    baseUrl.length() - 1
            );
        }

        String requestUrl = baseUrl + "/chat/completions";

        System.out.println("========== APIGOD API REQUEST ==========");
        System.out.println("Model: " + model);
        System.out.println("URL: " + requestUrl);
        System.out.println("API KEY EXISTS: true");
        System.out.println("MAX TOKENS: " + maxTokens);

        int maxRetries = 3;

        for (int attempt = 1; attempt <= maxRetries; attempt++) {

            try {

                System.out.println(
                        "APIGod request attempt: "
                                + attempt + "/" + maxRetries
                );

                String apiResponse = restTemplate.postForObject(
                        requestUrl,
                        entity,
                        String.class
                );

                if (apiResponse == null
                        || apiResponse.trim().isEmpty()) {

                    throw new IllegalStateException(
                            "Respons APIGod API kosong."
                    );
                }

                JsonNode root = objectMapper.readTree(apiResponse);

                JsonNode choices = root.path("choices");

                if (!choices.isArray() || choices.isEmpty()) {

                    throw new IllegalStateException(
                            "Respons APIGod tidak memiliki choices: "
                                    + apiResponse
                    );
                }

                System.out.println(
                        "APIGod finishReason: "
                                + choices.path(0)
                                .path("finish_reason")
                                .asText("")
                );

                return root;

            } catch (HttpClientErrorException e) {

                if (e.getStatusCode().value() != 429
                        || attempt >= maxRetries) {

                    System.err.println(
                            "APIGod HTTP ERROR: "
                                    + e.getStatusCode()
                    );

                    System.err.println(
                            e.getResponseBodyAsString()
                    );

                    throw e;
                }

                long waitMillis = getApigodRetryDelay(e);

                System.err.println(
                        "APIGod rate limit 429. Menunggu "
                                + (waitMillis / 1000.0)
                                + " detik."
                );

                try {
                    Thread.sleep(waitMillis);

                } catch (InterruptedException ex) {

                    Thread.currentThread().interrupt();

                    throw new RuntimeException(
                            "Proses retry APIGod terinterupsi.",
                            ex
                    );
                }
            }
        }

        throw new IllegalStateException(
                "APIGod gagal memberikan respons."
        );
    }


    private long getApigodRetryDelay(
            HttpClientErrorException exception) {

        long defaultWaitMillis = 30000L;

        try {

            String retryAfter =
                    exception.getResponseHeaders() == null
                            ? null
                            : exception.getResponseHeaders()
                            .getFirst("Retry-After");

            if (retryAfter != null
                    && retryAfter.trim().matches("\\d+")) {

                return Long.parseLong(retryAfter.trim()) * 1000L
                        + 2000L;
            }

        } catch (Exception e) {

            System.err.println(
                    "Tidak dapat membaca waktu retry APIGod: "
                            + e.getMessage()
            );
        }

        return defaultWaitMillis;
    }



    private long getGroqRetryDelay(
            HttpClientErrorException exception) {

        long defaultWaitMillis = 30000L;

        try {

            // Prioritaskan header Retry-After jika tersedia.
            String retryAfter =
                    exception.getResponseHeaders() == null
                            ? null
                            : exception.getResponseHeaders()
                            .getFirst("Retry-After");

            if (retryAfter != null
                    && retryAfter.trim().matches("\\d+")) {

                return Long.parseLong(retryAfter.trim()) * 1000L
                        + 2000L;
            }

            // Jika tidak ada header, baca pesan error Groq.
            String responseBody =
                    exception.getResponseBodyAsString();

            Pattern pattern = Pattern.compile(
                    "try again in ([0-9]+(?:\\.[0-9]+)?)s",
                    Pattern.CASE_INSENSITIVE
            );

            Matcher matcher =
                    pattern.matcher(responseBody);

            if (matcher.find()) {

                double seconds =
                        Double.parseDouble(matcher.group(1));

                return (long) (seconds * 1000L) + 2000L;
            }

        } catch (Exception e) {

            System.err.println(
                    "Tidak dapat membaca waktu retry Groq: "
                            + e.getMessage()
            );
        }

        return defaultWaitMillis;
    }


    // =========================================================
    // LLM JSON PARSING
    // =========================================================

    // =========================================================
// LLM JSON PARSING - GROQ
// =========================================================

    private JsonNode parseLLMResult(JsonNode root) {

        if (root == null) {
            return null;
        }

        JsonNode choices =
                root.path("choices");

        if (!choices.isArray()
                || choices.size() == 0) {
            return null;
        }

        JsonNode contentNode =
                choices.path(0)
                        .path("message")
                        .path("content");

        if (!contentNode.isTextual()) {
            return null;
        }

        String content =
                contentNode.asText().trim();

        if (content.isEmpty()) {
            return null;
        }

        content = content.replaceFirst(
                "(?is)^```(?:json)?\\s*",
                ""
        );

        content = content.replaceFirst(
                "(?s)\\s*```\\s*$",
                ""
        ).trim();

        int start = content.indexOf('{');
        int end = content.lastIndexOf('}');

        if (start < 0 || end < start) {

            System.err.println(
                    "Objek JSON tidak ditemukan dalam respons Groq."
            );

            System.err.println(content);

            return null;
        }

        String jsonText =
                content.substring(start, end + 1);

        try {

            JsonNode result =
                    objectMapper.readTree(jsonText);

            if (result == null || !result.isObject()) {
                return null;
            }

            return result;

        } catch (Exception e) {

            System.err.println(
                    "JSON Groq tidak valid: " + e.getMessage()
            );

            System.err.println(jsonText);

            return null;
        }
    }


    // =========================================================
    // ANALYSIS VALIDATION
    // =========================================================

    private boolean isValidAnalysisResult(
            JsonNode result) {

        if (result == null || !result.isObject()) {
            return false;
        }

        if (result.size() != 4
                || !result.has("risk_level")
                || !result.has("dangerous_ingredient")
                || !result.has("explanation")
                || !result.has("recommendation")) {

            return false;
        }

        JsonNode riskLevel =
                result.get("risk_level");

        JsonNode dangerousIngredient =
                result.get("dangerous_ingredient");

        JsonNode explanation =
                result.get("explanation");

        JsonNode recommendation =
                result.get("recommendation");

        if (riskLevel == null
                || !riskLevel.isTextual()) {
            return false;
        }

        String risk =
                riskLevel.asText()
                        .trim()
                        .toUpperCase(Locale.ROOT);

        if (!Arrays.asList(
                "HIGH",
                "MEDIUM",
                "LOW",
                "UNKNOWN"
        ).contains(risk)) {

            return false;
        }

        if (!isStringArray(dangerousIngredient)) {
            return false;
        }

        if (explanation == null
                || !explanation.isTextual()
                || explanation.asText().trim().isEmpty()) {
            return false;
        }

        if (recommendation == null
                || !recommendation.isTextual()
                || recommendation.asText().trim().isEmpty()) {
            return false;
        }

        return true;
    }


    private boolean isStringArray(JsonNode node) {

        if (node == null || !node.isArray()) {
            return false;
        }

        for (JsonNode item : node) {

            if (!item.isTextual()) {
                return false;
            }

            if (item.asText().trim().isEmpty()) {
                return false;
            }
        }

        return true;
    }


    // =========================================================
    // FALLBACK ANALYSIS
    // =========================================================

    private String createFallbackAnalysis(
            String reason) {

        Map<String, Object> fallback =
                new LinkedHashMap<>();

        fallback.put("risk_level", "UNKNOWN");

        fallback.put(
                "dangerous_ingredient",
                new ArrayList<String>()
        );

        fallback.put(
                "explanation",
                "Tingkat risiko belum dapat ditentukan karena "
                        + "analisis belum menghasilkan hasil yang valid."
        );

        fallback.put(
                "recommendation",
                "Periksa kembali data referensi dan ulangi analisis. "
                        + "Hasil ini belum dapat digunakan untuk memastikan "
                        + "keamanan produk selama kehamilan."
        );

        try {

            return objectMapper.writeValueAsString(fallback);

        } catch (Exception e) {

            return "{\"risk_level\":\"UNKNOWN\","
                    + "\"dangerous_ingredient\":[],"
                    + "\"explanation\":\"Tingkat risiko belum dapat ditentukan.\","
                    + "\"recommendation\":\"Periksa data referensi dan ulangi analisis.\"}";
        }
    }


    // =========================================================
    // METHODS FOR RAG EXPERIMENT
    // =========================================================

    public List<String> extractIngredientsFromImage(
            String imagePath) throws Exception {

        File originalImage =
                new File(imagePath);

        if (!originalImage.isFile()) {

            throw new IllegalArgumentException(
                    "File gambar tidak ditemukan: " + imagePath
            );
        }

        String processedImage =
                ImagePreprocess.process(imagePath);

        if (processedImage == null
                || !new File(processedImage).isFile()) {

            throw new IllegalArgumentException(
                    "Gambar hasil preprocessing tidak ditemukan."
            );
        }

        Tesseract tesseract =
                new Tesseract();

        tesseract.setDatapath(TESSERACT_DATA_PATH);
        tesseract.setLanguage("ind+eng");
        tesseract.setPageSegMode(6);
        tesseract.setOcrEngineMode(1);

        String hasilOCR =
                tesseract.doOCR(new File(processedImage));

        System.out.println(
                "========== OCR EXPERIMENT =========="
        );

        System.out.println(hasilOCR);

        return extractIngredients(hasilOCR);
    }


    public List<String> getCasListForExperiment(
            List<String> ingredients) {

        List<Map<String, Object>> casApiData =
                getCasApiData(ingredients);

        List<String> casNumbers = new ArrayList<>();

        for (Map<String, Object> item : casApiData) {

            String casNumber = String.valueOf(
                    item.get("cas_number") == null
                            ? "N/A"
                            : item.get("cas_number")
            );

            boolean matched = Boolean.TRUE.equals(item.get("matched"));

            if (!matched || !isValidCasRegistryNumber(casNumber)) {
                casNumber = "N/A";
            }

            casNumbers.add(casNumber);
        }

        return casNumbers;
    }


    public Map<String, Object> retrieveForExperiment(
            List<String> ingredients) {

        if (ingredients == null || ingredients.isEmpty()) {
            return new LinkedHashMap<String, Object>();
        }

        // Ambil data CAS lengkap dari API.
        // Tidak hanya nomor CAS, tetapi juga metadata dan status matching.
        List<Map<String, Object>> casApiData =
                getCasApiData(ingredients);

        // Gunakan method retrieval yang sudah ada.
        // Di dalamnya sudah ada validasi identity,
        // database HAZARD, CAS-CID mapping, dan PubChem.
        return retrieveSubstanceKnowledge(
                ingredients,
                casApiData
        );
    }

}

