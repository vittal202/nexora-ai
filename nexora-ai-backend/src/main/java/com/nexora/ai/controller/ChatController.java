package com.nexora.ai.controller;

import com.nexora.ai.dto.request.CreateChatRequest;
import com.nexora.ai.dto.request.SendMessageRequest;
import com.nexora.ai.dto.response.ChatResponse;
import com.nexora.ai.dto.response.MessageResponse;
import com.nexora.ai.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chats")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'MEMBER')")
    public ResponseEntity<ChatResponse> createChatSession(
            @Valid @RequestBody CreateChatRequest request,
            Authentication authentication) {
        String userEmail = authentication.getName();
        ChatResponse response = chatService.createChatSession(request, userEmail);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PostMapping("/messages")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'MEMBER')")
    public ResponseEntity<MessageResponse> sendMessage(
            @Valid @RequestBody SendMessageRequest request,
            Authentication authentication) {
        String userEmail = authentication.getName();
        MessageResponse response = chatService.sendMessage(request, userEmail);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'MEMBER')")
    public ResponseEntity<List<ChatResponse>> getUserChats(Authentication authentication) {
        String userEmail = authentication.getName();
        List<ChatResponse> response = chatService.getUserChats(userEmail);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/history")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'MEMBER')")
    public ResponseEntity<ChatResponse> getChatHistory(
            @PathVariable Long id,
            Authentication authentication) {
        String userEmail = authentication.getName();
        ChatResponse response = chatService.getChatHistory(id, userEmail);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'MEMBER')")
    public ResponseEntity<Void> deleteChatSession(
            @PathVariable Long id,
            Authentication authentication) {
        String userEmail = authentication.getName();
        chatService.deleteChatSession(id, userEmail);
        return ResponseEntity.noContent().build();
    }
}
