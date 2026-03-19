package com.nexora.ai.service;

import com.nexora.ai.dto.request.PasswordUpdateDTO;
import com.nexora.ai.dto.request.UserProfileUpdateDTO;
import com.nexora.ai.entity.User;
import com.nexora.ai.exception.BadRequestException;
import com.nexora.ai.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.nexora.ai.dto.response.UserDTO;
import org.hibernate.Hibernate;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public UserDTO getCurrentUser(String email) {
        User user = getUserByEmailInternal(email); // Use internal method to get User
        // Initialize lazy-loaded collections/proxies for DTO mapping
        if (user.getOrganization() != null) {
            Hibernate.initialize(user.getOrganization());
            if (user.getOrganization().getSubscription() != null) {
                Hibernate.initialize(user.getOrganization().getSubscription());
            }
        }
        return mapToDTO(user);
    }

    @Transactional
    public UserDTO updateProfile(String email, UserProfileUpdateDTO request) {
        User user = getUserByEmailInternal(email); // Use internal method to get User

        if (request.getFirstName() != null) {
            user.setFirstName(request.getFirstName());
        }
        if (request.getLastName() != null) {
            user.setLastName(request.getLastName());
        }
        if (request.getAppearance() != null) {
            user.setAppearance(request.getAppearance());
        }
        if (request.getAccentColor() != null) {
            user.setAccentColor(request.getAccentColor());
        }
        if (request.getLanguage() != null) {
            user.setLanguage(request.getLanguage());
        }
        if (request.getSpokenLanguage() != null) {
            user.setSpokenLanguage(request.getSpokenLanguage());
        }
        if (request.getVoice() != null) {
            user.setVoice(request.getVoice());
        }

        User savedUser = userRepository.save(user);
        // Initialize lazy-loaded collections/proxies for DTO mapping after save
        if (savedUser.getOrganization() != null) {
            Hibernate.initialize(savedUser.getOrganization());
            if (savedUser.getOrganization().getSubscription() != null) {
                Hibernate.initialize(savedUser.getOrganization().getSubscription());
            }
        }
        return mapToDTO(savedUser);
    }

    // Private helper method to fetch User entity without DTO mapping or extensive
    // initialization
    private User getUserByEmailInternal(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User not found"));
    }

    private UserDTO mapToDTO(User user) {
        return UserDTO.builder()
                .id(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(user.getRole().name())
                .organizationName(user.getOrganization() != null ? user.getOrganization().getName() : null)
                .subscriptionPlan(user.getOrganization() != null && user.getOrganization().getSubscription() != null
                        ? user.getOrganization().getSubscription().getPlan().name()
                        : "FREE")
                .appearance(user.getAppearance())
                .accentColor(user.getAccentColor())
                .language(user.getLanguage())
                .spokenLanguage(user.getSpokenLanguage())
                .voice(user.getVoice())
                .build();
    }

    @Transactional
    public void updatePassword(String email, PasswordUpdateDTO request) {
        User user = getUserByEmailInternal(email); // Use internal method to get User

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadRequestException("Incorrect current password");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    @Transactional
    public void deleteAccount(String email) {
        User user = getUserByEmailInternal(email);
        userRepository.delete(user);
    }
}
