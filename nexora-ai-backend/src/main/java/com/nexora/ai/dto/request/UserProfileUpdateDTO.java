package com.nexora.ai.dto.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileUpdateDTO {
    private String firstName;
    private String lastName;
    private String appearance;
    private String accentColor;
    private String language;
    private String spokenLanguage;
    private String voice;
}
