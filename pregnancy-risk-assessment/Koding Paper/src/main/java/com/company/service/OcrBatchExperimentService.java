
package com.company.service;

import com.company.soapStubs.dto.OcrBatchExperimentRequest;
import com.company.soapStubs.dto.OcrBatchExperimentResponse;
import com.company.soapStubs.dto.OcrBatchExperimentResponse.EvaluationResult;
import com.company.soapStubs.dto.OcrBatchExperimentResponse.ImageResult;
import com.company.util.ImagePreprocess;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class OcrBatchExperimentService {

    @Value("${tesseract.data-path:C:\\Program Files\\Tesseract-OCR\\tessdata}")
    private String tesseractDataPath;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final Set<String> IMAGE_EXTENSIONS =
            new HashSet<>(Arrays.asList(
                    "jpg", "jpeg", "png", "bmp", "tif", "tiff"
            ));

    // =========================================================
    // BATCH EXPERIMENT
    // =========================================================

    public OcrBatchExperimentResponse evaluateBatch(
            OcrBatchExperimentRequest request) {

        if (request == null
                || request.getImageDirectory() == null
                || request.getGroundTruthDirectory() == null) {
            throw new IllegalArgumentException(
                    "Image directory dan ground truth directory wajib diisi"
            );
        }

        File imageDirectory = new File(request.getImageDirectory());
        File groundTruthDirectory = new File(request.getGroundTruthDirectory());

        if (!imageDirectory.isDirectory()) {
            throw new IllegalArgumentException(
                    "Image directory tidak ditemukan"
            );
        }

        if (!groundTruthDirectory.isDirectory()) {
            throw new IllegalArgumentException(
                    "Ground truth directory tidak ditemukan"
            );
        }

        File[] imageFiles = imageDirectory.listFiles(file ->
                file.isFile() && isImageFile(file)
        );

        if (imageFiles == null || imageFiles.length == 0) {
            throw new IllegalArgumentException(
                    "Tidak ada gambar dalam dataset"
            );
        }

        Arrays.sort(
                imageFiles,
                Comparator.comparing(File::getName)
        );

        List<ImageResult> results = new ArrayList<>();

        MetricAccumulator withoutPreprocessing =
                new MetricAccumulator();

        MetricAccumulator withPreprocessing =
                new MetricAccumulator();

        int successfulImages = 0;
        int failedImages = 0;

        for (File imageFile : imageFiles) {

            String filename = imageFile.getName();
            String basename = getBasename(filename);

            File jsonFile = new File(
                    groundTruthDirectory,
                    basename + ".json"
            );

            if (!jsonFile.exists()) {

                failedImages++;

                results.add(ImageResult.builder()
                        .filename(filename)
                        .error("Ground truth JSON tidak ditemukan")
                        .build());

                continue;
            }

            try {

                // Baca ground truth
                String groundTruth = readGroundTruth(jsonFile);

                // OCR tanpa preprocessing
                String rawOCR = performOCR(imageFile);

                // OCR dengan preprocessing
                String processedOCR =
                        performPreprocessedOCR(imageFile);

                // Ekstraksi ingredients
                String rawIngredients =
                        extractIngredients(rawOCR);

                String processedIngredients =
                        extractIngredients(processedOCR);

                // Hitung metrik per gambar
                EvaluationResult rawMetrics =
                        calculateMetrics(
                                groundTruth,
                                rawIngredients
                        );

                EvaluationResult processedMetrics =
                        calculateMetrics(
                                groundTruth,
                                processedIngredients
                        );

                // Akumulasi metrik seluruh dataset
                withoutPreprocessing.add(
                        groundTruth,
                        rawIngredients
                );

                withPreprocessing.add(
                        groundTruth,
                        processedIngredients
                );

                // Simpan detail hasil
                results.add(ImageResult.builder()
                        .filename(filename)
                        .groundTruth(groundTruth)
                        .ocrWithoutPreprocessing(rawIngredients)
                        .ocrWithPreprocessing(processedIngredients)
                        .withoutPreprocessing(rawMetrics)
                        .withPreprocessing(processedMetrics)
                        .build());

                successfulImages++;

            } catch (Exception e) {

                failedImages++;

                results.add(ImageResult.builder()
                        .filename(filename)
                        .error(e.getMessage() == null
                                ? "Terjadi kesalahan saat memproses gambar"
                                : e.getMessage())
                        .build());
            }
        }

        return OcrBatchExperimentResponse.builder()
                .totalImages(imageFiles.length)
                .successfulImages(successfulImages)
                .failedImages(failedImages)
                .withoutPreprocessing(
                        withoutPreprocessing.result()
                )
                .withPreprocessing(
                        withPreprocessing.result()
                )
                .details(results)
                .build();
    }

    // =========================================================
    // IMAGE FILE UTILITIES
    // =========================================================

    private boolean isImageFile(File file) {

        String name = file.getName().toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');

        if (dot < 0) {
            return false;
        }

        return IMAGE_EXTENSIONS.contains(
                name.substring(dot + 1)
        );
    }

    private String getBasename(String filename) {

        int dot = filename.lastIndexOf('.');

        return dot < 0
                ? filename
                : filename.substring(0, dot);
    }

    // =========================================================
    // GROUND TRUTH JSON
    // =========================================================

    private String readGroundTruth(File jsonFile)
            throws IOException {

        JsonNode root = objectMapper.readTree(jsonFile);

        if (root == null || !root.isArray()) {
            throw new IllegalArgumentException(
                    "Format JSON harus berupa array"
            );
        }

        List<String> texts = new ArrayList<>();

        for (JsonNode item : root) {

            JsonNode textNode = item.get("text");

            if (textNode != null
                    && !textNode.asText().trim().isEmpty()) {

                texts.add(textNode.asText());
            }
        }

        if (texts.isEmpty()) {
            throw new IllegalArgumentException(
                    "Ground truth tidak memiliki field text"
            );
        }

        return String.join(" ", texts);
    }

    // =========================================================
    // TESSERACT OCR
    // =========================================================

    private Tesseract createTesseract() {

        Tesseract tesseract = new Tesseract();

        tesseract.setDatapath(tesseractDataPath);
        tesseract.setLanguage("ind+eng");
        tesseract.setPageSegMode(6);
        tesseract.setOcrEngineMode(1);

        return tesseract;
    }

    // OCR gambar asli
    private String performOCR(File imageFile)
            throws IOException, TesseractException {

        BufferedImage image = ImageIO.read(imageFile);

        if (image == null) {
            throw new IOException(
                    "Gambar tidak dapat dibaca: " + imageFile.getName()
            );
        }

        return createTesseract().doOCR(image);
    }

    // OCR gambar setelah preprocessing
    private String performPreprocessedOCR(File imageFile)
            throws Exception {

        // ImagePreprocess.process() mengembalikan String berupa path
        String processedImagePath = ImagePreprocess.process(
                imageFile.getAbsolutePath()
        );

        if (processedImagePath == null
                || processedImagePath.trim().isEmpty()) {
            throw new IOException(
                    "Preprocessing tidak menghasilkan path gambar"
            );
        }

        File processedImageFile = new File(processedImagePath);

        if (!processedImageFile.exists()) {
            throw new IOException(
                    "File hasil preprocessing tidak ditemukan: "
                            + processedImagePath
            );
        }

        try {

            // Baca hasil preprocessing sebagai File
            return performOCR(processedImageFile);

        } finally {

            // Hapus file hasil preprocessing setelah OCR selesai
            if (processedImageFile.exists()) {
                processedImageFile.delete();
            }
        }
    }

    // =========================================================
    // INGREDIENT EXTRACTION
    // =========================================================

    private String extractIngredients(String ocrText) {

        if (ocrText == null || ocrText.trim().isEmpty()) {
            return "";
        }

        String normalized = ocrText.replace("\r", "\n");

        Pattern pattern = Pattern.compile(
                "(?i)(ingredients|ingredient|komposisi)\\s*[:\\-]?\\s*"
        );

        Matcher matcher = pattern.matcher(normalized);

        if (!matcher.find()) {
            return "";
        }

        String result = normalized.substring(matcher.end());

        Pattern ending = Pattern.compile(
                "(?i)\\b(nutrition facts|nilai gizi|allergen information|"
                        + "storage|best before|manufactured by|directions)\\b"
        );

        Matcher endingMatcher = ending.matcher(result);

        if (endingMatcher.find()) {
            result = result.substring(
                    0,
                    endingMatcher.start()
            );
        }

        return result
                .replaceAll("[\\r\\n]+", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    // =========================================================
    // EVALUATION METRICS
    // =========================================================

    private EvaluationResult calculateMetrics(
            String groundTruth,
            String prediction) {

        MetricAccumulator accumulator = new MetricAccumulator();

        accumulator.add(groundTruth, prediction);

        return accumulator.result();
    }

    // =========================================================
    // TEXT NORMALIZATION
    // =========================================================

    private String normalizeText(String text) {

        return Normalizer.normalize(
                text == null ? "" : text,
                Normalizer.Form.NFKC
        )
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();
    }

    private List<String> tokenizeWords(String text) {

        if (text.trim().isEmpty()) {
            return Collections.emptyList();
        }

        return Arrays.asList(text.split("\\s+"));
    }

    // =========================================================
    // INGREDIENT TOKENIZATION
    // =========================================================

    private List<String> splitIngredients(String text) {

        List<String> ingredients = new ArrayList<>();

        StringBuilder current = new StringBuilder();
        int parenthesesDepth = 0;

        String input = text == null ? "" : text;

        for (char c : input.toCharArray()) {

            if (c == '(') {
                parenthesesDepth++;
            }

            if (c == ')') {
                parenthesesDepth = Math.max(0, parenthesesDepth - 1);
            }

            if (c == ',' && parenthesesDepth == 0) {

                addIngredient(
                        ingredients,
                        current.toString()
                );

                current.setLength(0);

            } else {
                current.append(c);
            }
        }

        addIngredient(
                ingredients,
                current.toString()
        );

        return ingredients;
    }

    private void addIngredient(
            List<String> list,
            String value) {

        String normalized = normalizeText(value)
                .replaceAll("[^\\p{L}\\p{N}% ]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        if (!normalized.isEmpty()) {
            list.add(normalized);
        }
    }

    // =========================================================
    // LEVENSHTEIN DISTANCE
    // =========================================================

    private int levenshtein(
            String first,
            String second) {

        return levenshtein(
                first.chars()
                        .mapToObj(c -> String.valueOf((char) c))
                        .collect(Collectors.toList()),

                second.chars()
                        .mapToObj(c -> String.valueOf((char) c))
                        .collect(Collectors.toList())
        );
    }

    private int levenshtein(
            List<String> first,
            List<String> second) {

        int[][] dp = new int[
                first.size() + 1
                ][
                second.size() + 1
                ];

        for (int i = 0; i <= first.size(); i++) {
            dp[i][0] = i;
        }

        for (int j = 0; j <= second.size(); j++) {
            dp[0][j] = j;
        }

        for (int i = 1; i <= first.size(); i++) {

            for (int j = 1; j <= second.size(); j++) {

                int cost = first.get(i - 1)
                        .equals(second.get(j - 1))
                        ? 0 : 1;

                dp[i][j] = Math.min(
                        Math.min(
                                dp[i - 1][j] + 1,
                                dp[i][j - 1] + 1
                        ),
                        dp[i - 1][j - 1] + cost
                );
            }
        }

        return dp[first.size()][second.size()];
    }

    // =========================================================
    // DATASET METRIC ACCUMULATOR
    // =========================================================

    private class MetricAccumulator {

        private long charErrors;
        private long totalChars;

        private long wordErrors;
        private long totalWords;

        private long tp;
        private long fp;
        private long fn;

        void add(
                String groundTruth,
                String prediction) {

            String reference = normalizeText(groundTruth);
            String hypothesis = normalizeText(prediction);

            // CER
            charErrors += levenshtein(
                    reference,
                    hypothesis
            );

            totalChars += reference.length();

            // WER
            List<String> refWords = tokenizeWords(reference);
            List<String> predWords = tokenizeWords(hypothesis);

            wordErrors += levenshtein(
                    refWords,
                    predWords
            );

            totalWords += refWords.size();

            // Precision, Recall, F1
            Set<String> refIngredients =
                    new HashSet<>(splitIngredients(groundTruth));

            Set<String> predIngredients =
                    new HashSet<>(splitIngredients(prediction));

            Set<String> common =
                    new HashSet<>(refIngredients);

            common.retainAll(predIngredients);

            tp += common.size();
            fp += predIngredients.size() - common.size();
            fn += refIngredients.size() - common.size();
        }

        EvaluationResult result() {

            double cer = totalChars == 0
                    ? 0
                    : (double) charErrors / totalChars;

            double wer = totalWords == 0
                    ? 0
                    : (double) wordErrors / totalWords;

            double precision = tp + fp == 0
                    ? 0
                    : (double) tp / (tp + fp);

            double recall = tp + fn == 0
                    ? 0
                    : (double) tp / (tp + fn);

            double f1 = precision + recall == 0
                    ? 0
                    : 2 * precision * recall
                    / (precision + recall);

            return EvaluationResult.builder()
                    .cer(cer)
                    .wer(wer)
                    .precision(precision)
                    .recall(recall)
                    .f1(f1)
                    .build();
        }
    }
}
