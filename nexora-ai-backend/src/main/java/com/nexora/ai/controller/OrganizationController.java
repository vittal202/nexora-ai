package com.nexora.ai.controller;

import com.nexora.ai.dto.request.CreateOrganizationRequest;
import com.nexora.ai.dto.response.OrganizationResponse;
import com.nexora.ai.service.OrganizationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/organizations")
@RequiredArgsConstructor
public class OrganizationController {

    private final OrganizationService organizationService;

    @PostMapping
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<OrganizationResponse> createOrganization(
            @Valid @RequestBody CreateOrganizationRequest request,
            Authentication authentication) {
        String userEmail = authentication.getName();
        OrganizationResponse response = organizationService.createOrganization(request, userEmail);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'MEMBER')")
    public ResponseEntity<OrganizationResponse> getOrganization(@PathVariable Long id) {
        OrganizationResponse response = organizationService.getOrganization(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/members")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'MEMBER')")
    public ResponseEntity<java.util.List<com.nexora.ai.dto.response.UserDTO>> getMembers(@PathVariable Long id) {
        return ResponseEntity.ok(organizationService.getMembers(id));
    }

    @PostMapping("/{id}/members")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ResponseEntity<Void> addMember(
            @PathVariable Long id,
            @RequestBody java.util.Map<String, String> request) {
        String email = request.get("email");
        String roleStr = request.get("role");
        com.nexora.ai.entity.User.UserRole role = com.nexora.ai.entity.User.UserRole.valueOf(roleStr); // Validate
                                                                                                       // explicitly in
                                                                                                       // real app

        organizationService.addMember(id, email, role);
        return ResponseEntity.ok().build();
    }
}
