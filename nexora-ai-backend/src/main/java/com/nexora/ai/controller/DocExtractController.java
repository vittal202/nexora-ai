package com.nexora.ai.controller;

import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.Map;

/**
 * Extracts plain text from .doc (Word 97–2003 binary) and .docx files
 * using Apache POI, and returns the result as JSON for the frontend.
 *
 * Endpoint: POST /api/extract-doc-text
 * Field: file (multipart)
 * Returns: { "text": "..." } or { "error": "..." }
 */
@RestController
@RequestMapping("/api")
public class DocExtractController {

    @PostMapping("/extract-doc-text")
    public ResponseEntity<Map<String, String>> extractText(
            @RequestParam("file") MultipartFile file) {

        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "No file provided"));
        }

        String filename = file.getOriginalFilename() != null
                ? file.getOriginalFilename().toLowerCase()
                : "";

        try (InputStream is = file.getInputStream()) {

            String extractedText;

            if (filename.endsWith(".doc")) {
                // Legacy binary Word 97–2003 format
                try (HWPFDocument doc = new HWPFDocument(is);
                        WordExtractor extractor = new WordExtractor(doc)) {
                    extractedText = extractor.getText();
                }

            } else if (filename.endsWith(".docx")) {
                // Modern OOXML format
                try (XWPFDocument doc = new XWPFDocument(is);
                        XWPFWordExtractor extractor = new XWPFWordExtractor(doc)) {
                    extractedText = extractor.getText();
                }

            } else {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Unsupported file type. Only .doc and .docx are supported."));
            }

            if (extractedText == null || extractedText.isBlank()) {
                return ResponseEntity.ok(Map.of("text", "[Document appears to be empty or could not extract text]"));
            }

            return ResponseEntity.ok(Map.of("text", extractedText.trim()));

        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Failed to extract text: " + e.getMessage()));
        }
    }
}
