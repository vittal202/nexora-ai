package com.nexora.ai.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Image Generation Service using HuggingFace Inference API.
 * Calls stabilityai/stable-diffusion-xl-base-1.0 via the HF Router,
 * saves the returned image bytes to the local "uploads/" directory,
 * then returns a localhost URL that Spring s static-resource handler can serve.
 */
@Service
@Slf4j
public class ImageGenerationService {

    @Value("${huggingface.api-key}")
    private String hfToken;

    @Value("${huggingface.api-url}")
    private String hfApiUrl;

    /**
     * Generates an image for the given prompt via HuggingFace SDXL.
     * Returns a local URL like http://localhost:8080/uploads/img_<ts>.png
     * on success, or null on failure.
     */
    public String generateImageBase64(String prompt) {
        if (prompt == null || prompt.trim().isEmpty()) {
            return null;
        }

        log.info("Generating image via HuggingFace SDXL for prompt: [{}]", prompt);

        try {
            String enhancedPrompt = prompt.trim()
                    + ", ultra-realistic, photorealistic, 8k resolution, "
                    + "highly detailed, cinematic lighting, masterpiece, high quality";

            String safePrompt = enhancedPrompt.replace("\\", "\\\\").replace("\"", "\\\"");
            String payload = "{\"inputs\":\"" + safePrompt + "\"}";

            URL url = new URL(hfApiUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Authorization", "Bearer " + hfToken);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setConnectTimeout(30_000);
            conn.setReadTimeout(120_000);
            conn.setDoOutput(true);

            try (java.io.OutputStream os = conn.getOutputStream()) {
                os.write(payload.getBytes(StandardCharsets.UTF_8));
            }

            int code = conn.getResponseCode();
            if (code >= 400) {
                try (InputStream err = conn.getErrorStream()) {
                    if (err != null) {
                        String body = new String(err.readAllBytes(), StandardCharsets.UTF_8);
                        log.error("HuggingFace API error {}: {}", code, body);
                    }
                }
                return null;
            }

            byte[] imageBytes;
            try (InputStream is = conn.getInputStream()) {
                imageBytes = is.readAllBytes();
            }

            if (imageBytes == null || imageBytes.length == 0) {
                log.error("HuggingFace returned empty response body");
                return null;
            }

            Path uploadDir = Paths.get("uploads");
            if (!Files.exists(uploadDir)) {
                Files.createDirectories(uploadDir);
            }

            String filename = "img_" + System.currentTimeMillis() + ".png";
            Path filePath = uploadDir.resolve(filename);
            Files.write(filePath, imageBytes);

            log.info("Image saved to {}", filePath.toAbsolutePath());

            return "http://localhost:8080/uploads/" + filename;

        } catch (Exception e) {
            log.error("Image generation failed for prompt=[{}]: {}", prompt, e.getMessage(), e);
            return null;
        }
    }
}
