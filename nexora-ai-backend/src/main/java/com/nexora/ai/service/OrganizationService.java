package com.nexora.ai.service;

import com.nexora.ai.dto.request.CreateOrganizationRequest;
import com.nexora.ai.dto.response.OrganizationResponse;
import com.nexora.ai.entity.Organization;
import com.nexora.ai.entity.Subscription;
import com.nexora.ai.entity.User;
import com.nexora.ai.exception.BadRequestException;
import com.nexora.ai.exception.ResourceNotFoundException;
import com.nexora.ai.repository.OrganizationRepository;
import com.nexora.ai.repository.SubscriptionRepository;
import com.nexora.ai.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final UserRepository userRepository;

    @Transactional
    public OrganizationResponse createOrganization(CreateOrganizationRequest request, String userEmail) {
        // Check if organization name already exists
        if (organizationRepository.existsByName(request.getName())) {
            throw new BadRequestException("Organization name already exists");
        }

        // Create organization
        Organization organization = new Organization();
        organization.setName(request.getName());
        organization.setDescription(request.getDescription());
        organization.setActive(true);

        Organization savedOrg = organizationRepository.save(organization);

        // Create default FREE subscription
        Subscription subscription = new Subscription();
        subscription.setOrganization(savedOrg);
        subscription.setPlan(Subscription.SubscriptionPlan.FREE);
        subscription.setStatus(Subscription.SubscriptionStatus.ACTIVE);
        subscription.setStartDate(LocalDateTime.now());
        subscription.setTokenQuota(10000L);
        subscription.setTokensUsed(0L);

        Subscription savedSubscription = subscriptionRepository.save(subscription);

        // Assign creator as OWNER
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        user.setOrganization(savedOrg);
        user.setRole(User.UserRole.OWNER);
        userRepository.save(user);

        return buildOrganizationResponse(savedOrg, savedSubscription);
    }

    public OrganizationResponse getOrganization(Long organizationId) {
        Organization organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", "id", organizationId));

        Subscription subscription = subscriptionRepository.findByOrganizationId(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription not found for organization"));

        return buildOrganizationResponse(organization, subscription);
    }

    @Transactional
    public void assignUserToOrganization(Long organizationId, Long userId, User.UserRole role) {
        Organization organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", "id", organizationId));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        user.setOrganization(organization);
        user.setRole(role);
        userRepository.save(user);
    }

    public java.util.List<com.nexora.ai.dto.response.UserDTO> getMembers(Long organizationId) {
        return userRepository.findByOrganizationId(organizationId).stream()
                .map(user -> com.nexora.ai.dto.response.UserDTO.builder()
                        .id(user.getId())
                        .email(user.getEmail())
                        .firstName(user.getFirstName())
                        .lastName(user.getLastName())
                        .role(user.getRole().name())
                        .organizationId(user.getOrganization() != null ? user.getOrganization().getId() : null)
                        .organizationName(user.getOrganization() != null ? user.getOrganization().getName() : null)
                        .build())
                .collect(java.util.stream.Collectors.toList());
    }

    @Transactional
    public void addMember(Long organizationId, String email, User.UserRole role) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));

        assignUserToOrganization(organizationId, user.getId(), role);
    }

    private OrganizationResponse buildOrganizationResponse(Organization organization, Subscription subscription) {
        return OrganizationResponse.builder()
                .id(organization.getId())
                .name(organization.getName())
                .description(organization.getDescription())
                .subscriptionPlan(subscription.getPlan().name())
                .subscriptionStatus(subscription.getStatus().name())
                .tokenQuota(subscription.getTokenQuota())
                .tokensUsed(subscription.getTokensUsed())
                .createdAt(organization.getCreatedAt())
                .build();
    }
}
