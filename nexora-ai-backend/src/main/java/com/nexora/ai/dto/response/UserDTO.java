package com.nexora.ai.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserDTO {
    private Long id;
    private Long organizationId;
    private String email;
    private String firstName;
    private String lastName;
    private String role;
    private String organizationName;
    private String subscriptionPlan;
    private String appearance;
    private String accentColor;
    private String language;
    private String spokenLanguage;
    private String voice;
}
