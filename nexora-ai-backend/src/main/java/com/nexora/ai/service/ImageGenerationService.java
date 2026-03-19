package com.nexora.ai.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Fallback Image Generation Service.
 * Because the server environment blocks/timeouts external AI APIs (HuggingFace,
 * Pollinations, OpenRouter Images),
 * this uses reliable public placeholder services (Picsum/Dog CEO) for images so
 * the feature works visually.
 */
@Service
@Slf4j
public class ImageGenerationService {

    /**
     * Generates a placeholder image URL for the given prompt.
     * Returns a direct image URL.
     */
    public String generateImageBase64(String prompt) {
        if (prompt == null || prompt.trim().isEmpty()) {
            return null;
        }

        String lowerPrompt = prompt.toLowerCase();
        log.info("Generating fallback image for prompt: [{}]", prompt);

        try {
            String token = System.getenv("HUGGINGFACE_API_TOKEN") != null
                    ? System.getenv("HUGGINGFACE_API_TOKEN")
                    : "your_huggingface_token_here";
            URL url = new URL(
                    "https://router.huggingface.co/hf-inference/models/stabilityai/stable-diffusion-xl-base-1.0");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);

            // Send the prompt payload
            String enhancedPrompt = prompt
                    + ", ultra-realistic, photorealistic, 8k resolution, highly detailed photograph, cinematic lighting, masterpiece, high quality, real life";
            String payload = "{\"inputs\":\"" + enhancedPrompt.replace("\"", "\\\"") + "\"}";
            try (java.io.OutputStream os = conn.getOutputStream()) {
                os.write(payload.getBytes(StandardCharsets.UTF_8));
            }

            int code = conn.getResponseCode();
            if (code >= 400) {
                log.error("Hugging Face API returned error code: {}", code);
                try (InputStream errorStream = conn.getErrorStream()) {
                    if (errorStream != null) {
                        String errorResponse = new String(errorStream.readAllBytes(), StandardCharsets.UTF_8);
                        log.error("Error details: {}", errorResponse);
                    }
                }
                return null;
            }

            // Read successful image bytes
            byte[] imageBytes;
            try (InputStream is = conn.getInputStream()) {
                imageBytes = is.readAllBytes();
            }

            // Ensure uploads directory exists
            java.nio.file.Path uploadDir = java.nio.file.Paths.get("uploads");
            if (!java.nio.file.Files.exists(uploadDir)) {
                java.nio.file.Files.createDirectories(uploadDir);
            }

            // Save image locally
            String filename = "img_" + System.currentTimeMillis() + ".jpg";
            java.nio.file.Path filePath = uploadDir.resolve(filename);
            java.nio.file.Files.write(filePath, imageBytes);

            log.info("Successfully generated and saved image: {}", filePath.toAbsolutePath());

            // Return local URL
            return "http://localhost:8080/uploads/" + filename;

        } catch (Exception e) {
            log.error("Image generation fallback failed for prompt=[{}]: {}", prompt, e.getMessage(), e);
        }
        return null;
    }
}