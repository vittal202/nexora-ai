package com.nexora.ai.controller;

import com.nexora.ai.service.ImageGenerationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/images")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class ImageController {

    private final ImageGenerationService imageGenerationService;

    /**
     * Generate an image via OpenRouter FLUX.1-schnell.
     * Returns a JSON with a base64 data URL.
     *
     * POST /api/images/generate
     * Body: { "prompt": "a dog" }
     */
    @PostMapping("/generate")
    public ResponseEntity<?> generateImage(@RequestBody Map<String, String> body) {
        String prompt = body.get("prompt");
        if (prompt == null || prompt.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Prompt is required"));
        }

        log.info("Image generation request for prompt: [{}]", prompt);

        try {
            String dataUrl = imageGenerationService.generateImageBase64(prompt.trim());
            if (dataUrl == null || dataUrl.isEmpty()) {
                return ResponseEntity.status(502).body(Map.of("error", "Image generation failed"));
            }
            return ResponseEntity.ok(Map.of("dataUrl", dataUrl));
        } catch (Exception e) {
            log.error("Image generation error", e);
            return ResponseEntity.status(502).body(Map.of("error", "Image generation failed: " + e.getMessage()));
        }
    }
}
