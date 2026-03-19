package com.nexora.ai.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatResponse {

    private Long id;
    private String title;
    private Long userId;
    private Long organizationId;
    private Long totalTokensUsed;
    private Boolean active;
    private LocalDateTime createdAt;
    private List<MessageResponse> messages;
}
