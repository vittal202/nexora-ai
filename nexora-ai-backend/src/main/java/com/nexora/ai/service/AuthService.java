package com.nexora.ai.service;

import com.nexora.ai.dto.request.LoginRequest;
import com.nexora.ai.dto.request.RegisterRequest;
import com.nexora.ai.dto.response.AuthResponse;
import com.nexora.ai.entity.Organization;
import com.nexora.ai.entity.User;
import com.nexora.ai.exception.BadRequestException;
import com.nexora.ai.repository.OrganizationRepository;
import com.nexora.ai.repository.UserRepository;
import com.nexora.ai.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // Check if user already exists
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email already registered");
        }

        // Create or find organization
        Organization organization;
        User.UserRole userRole;

        if (request.getOrganizationName() != null && !request.getOrganizationName().isEmpty()) {
            // Check if organization exists
            organization = organizationRepository.findByName(request.getOrganizationName())
                    .orElseGet(() -> {
                        // Create new organization
                        Organization newOrg = new Organization();
                        newOrg.setName(request.getOrganizationName());
                        newOrg.setActive(true);
                        Organization savedOrg = organizationRepository.save(newOrg);

                        return savedOrg;
                    });

            // First user in new org is OWNER, others are MEMBER
            userRole = organizationRepository.findByName(request.getOrganizationName())
                    .map(org -> userRepository.findByOrganizationId(org.getId()).isEmpty()
                            ? User.UserRole.OWNER
                            : User.UserRole.MEMBER)
                    .orElse(User.UserRole.OWNER);
        } else {
            throw new BadRequestException("Organization name is required");
        }

        // Create user
        User user = new User();
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setRole(userRole);
        user.setOrganization(organization);
        user.setActive(true);

        User savedUser = userRepository.save(user);

        // Generate JWT token
        String token = jwtUtil.generateToken(savedUser.getEmail());

        // Build response
        return AuthResponse.builder()
                .token(token)
                .type("Bearer")
                .userId(savedUser.getId())
                .email(savedUser.getEmail())
                .firstName(savedUser.getFirstName())
                .lastName(savedUser.getLastName())
                .role(savedUser.getRole().name())
                .organizationId(organization.getId())
                .organizationName(organization.getName())
                .build();
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        // Authenticate user
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()));

        // Find user
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BadRequestException("Invalid credentials"));

        // Generate JWT token
        String token = jwtUtil.generateToken(user.getEmail());

        // Build response
        return AuthResponse.builder()
                .token(token)
                .type("Bearer")
                .userId(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(user.getRole().name())
                .organizationId(user.getOrganization() != null ? user.getOrganization().getId() : null)
                .organizationName(user.getOrganization() != null ? user.getOrganization().getName() : null)
                .build();
    }
}
