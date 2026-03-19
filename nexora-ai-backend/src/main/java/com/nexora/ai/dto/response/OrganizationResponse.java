package com.nexora.ai.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizationResponse {

    private Long id;
    private String name;
    private String description;
    private String subscriptionPlan;
    private String subscriptionStatus;
    private Long tokenQuota;
    private Long tokensUsed;
    private LocalDateTime createdAt;
}
