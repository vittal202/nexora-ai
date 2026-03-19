package com.nexora.ai.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SendMessageRequest {

    private String content;

    @NotNull(message = "Chat session ID is required")
    private Long chatSessionId;

    private String imageData;

    private String fileData;

    private String fileName;
}
