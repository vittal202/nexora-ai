package com.nexora.ai.service;

import com.nexora.ai.dto.request.CreateChatRequest;
import com.nexora.ai.dto.request.SendMessageRequest;
import com.nexora.ai.dto.response.ChatResponse;
import com.nexora.ai.dto.response.MessageResponse;
import com.nexora.ai.entity.ChatSession;
import com.nexora.ai.entity.Message;
import com.nexora.ai.entity.User;
import com.nexora.ai.exception.ResourceNotFoundException;
import com.nexora.ai.exception.UnauthorizedException;
import com.nexora.ai.repository.ChatSessionRepository;
import com.nexora.ai.repository.MessageRepository;
import com.nexora.ai.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {

        private final ChatSessionRepository chatSessionRepository;
        private final MessageRepository messageRepository;
        private final UserRepository userRepository;
        private final NvidiaAiService nvidiaAiService;
        private final ImageGenerationService imageGenerationService;

        @Transactional
        public ChatResponse createChatSession(CreateChatRequest request, String userEmail) {
                User user = userRepository.findByEmail(userEmail)
                                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

                if (user.getOrganization() == null) {
                        throw new UnauthorizedException("User must belong to an organization");
                }

                ChatSession chatSession = new ChatSession();
                chatSession.setTitle(request.getTitle());
                chatSession.setUser(user);
                chatSession.setOrganization(user.getOrganization());
                chatSession.setTotalTokensUsed(0L);
                chatSession.setActive(true);

                ChatSession savedSession = chatSessionRepository.save(chatSession);

                return buildChatResponse(savedSession);
        }

        // NOT @Transactional — image fetch (up to 120s) must run with no open DB
        // transaction
        public MessageResponse sendMessage(SendMessageRequest request, String userEmail) {
                // Step 1: validate + save user message in a quick transaction
                long[] ctx = saveUserMessage(request, userEmail);
                long chatSessionId = ctx[0], userTokens = ctx[1], userId = ctx[2], orgId = ctx[3];

                String lower = request.getContent() != null ? request.getContent().toLowerCase() : "";
                // Only trigger image generation if:
                // 1. No file is attached AND
                // 2. The prompt matches image generation keywords
                boolean isImageRequest = (request.getFileData() == null || request.getFileData().isEmpty()) && 
                                ((lower.contains("generate") || lower.contains("create")
                                || lower.contains("make") || lower.contains("show me"))
                                && (lower.contains("image") || lower.contains("picture")
                                                || lower.contains("photo") || lower.contains("drawing")
                                                || lower.contains("illustration")));

                if (isImageRequest) {
                        String cleanPrompt = request.getContent()
                                        .replaceAll("(?i)^(generate|create|make|show me)\\s+(an?|the)?\\s*(image|picture|photo|drawing|illustration)\\s*(of|about)?\\s*",
                                                        "")
                                        .trim();
                        if (cleanPrompt.isEmpty())
                                cleanPrompt = request.getContent();
                        log.info("Image request. Prompt: [{}]", cleanPrompt);

                        String imageContent, storedData;

                        // Step 2: fetch image via OpenRouter FLUX.1-schnell (NO open DB transaction)
                        String base64DataUrl = null;
                        try {
                                base64DataUrl = imageGenerationService.generateImageBase64(cleanPrompt);
                        } catch (Exception ex) {
                                log.error("OpenRouter image generation threw: {}", ex.getMessage());
                        }

                        if (base64DataUrl != null && !base64DataUrl.isEmpty()) {
                                imageContent = "[IMAGE_GENERATED]";
                                storedData = base64DataUrl;
                                log.info("Image generated via OpenRouter, data URL length: {}", base64DataUrl.length());
                        } else {
                                imageContent = "I'm sorry, I was unable to generate an image for that prompt. Please try a different description.";
                                storedData = null;
                                log.warn("OpenRouter image generation returned null for prompt: [{}]", cleanPrompt);
                        }

                        // Step 3: save AI image message in a new transaction
                        return saveImageMessage(chatSessionId, orgId, userId, (int) userTokens, imageContent,
                                        storedData);
                }

                // Regular text chat: get history + call AI + save
                return handleTextMessage(request, userEmail, chatSessionId, userTokens);
        }

        @Transactional
        protected long[] saveUserMessage(SendMessageRequest request, String userEmail) {
                User user = userRepository.findWithOrganizationByEmail(userEmail)
                                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));
                ChatSession session = chatSessionRepository.findById(request.getChatSessionId())
                                .orElseThrow(() -> new ResourceNotFoundException("ChatSession", "id",
                                                request.getChatSessionId()));
                if (!session.getUser().getId().equals(user.getId()))
                        throw new UnauthorizedException("You don't have access to this chat session");
                Message msg = new Message();
                msg.setChatSession(session);
                msg.setContent(request.getContent());
                msg.setRole(Message.MessageRole.USER);
                msg.setTokensUsed(estimateTokens(request.getContent()));
                msg.setImageData(request.getImageData());
                Message saved = messageRepository.save(msg);
                return new long[] { session.getId(), saved.getTokensUsed(), user.getId(),
                                user.getOrganization().getId() };
        }

        @Transactional
        protected MessageResponse saveImageMessage(long chatSessionId, long orgId, long userId,
                        int userTokens, String imageContent, String storedData) {
                ChatSession session = chatSessionRepository.findById(chatSessionId)
                                .orElseThrow(() -> new ResourceNotFoundException("ChatSession", "id", chatSessionId));
                Message imgMsg = new Message();
                imgMsg.setChatSession(session);
                imgMsg.setContent(imageContent);
                imgMsg.setRole(Message.MessageRole.ASSISTANT);
                imgMsg.setTokensUsed(10);
                imgMsg.setImageData(storedData);
                Message saved = messageRepository.saveAndFlush(imgMsg);
                saved.setImageData(storedData);
                session.setTotalTokensUsed(session.getTotalTokensUsed() + userTokens + 10);
                chatSessionRepository.save(session);
                return buildMessageResponse(saved);
        }

        @Transactional
        protected MessageResponse handleTextMessage(SendMessageRequest request, String userEmail,
                        long chatSessionId, long userTokens) {
                User user = userRepository.findWithOrganizationByEmail(userEmail)
                                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));
                ChatSession session = chatSessionRepository.findById(chatSessionId)
                                .orElseThrow(() -> new ResourceNotFoundException("ChatSession", "id", chatSessionId));

                List<Message> conversationHistory = messageRepository
                                .findByChatSessionIdOrderByTimestampAsc(chatSessionId);
                List<Message> globalMsgs = messageRepository
                                .findTop50ByChatSession_User_IdOrderByTimestampDesc(user.getId());
                java.util.Collections.reverse(globalMsgs);

                String globalContext = globalMsgs.stream()
                                .filter(m -> !m.getChatSession().getId().equals(chatSessionId))
                                .filter(m -> {
                                        String c = m.getContent();
                                        if (c == null || c.startsWith("[IMAGE_"))
                                                return false;
                                        if (m.getRole() == Message.MessageRole.ASSISTANT) {
                                                String l = c.toLowerCase().trim();
                                                if ((l.startsWith("hello") || l.startsWith("hi ")
                                                                || l.startsWith("hey")) && c.length() < 120)
                                                        return false;
                                        }
                                        return true;
                                })
                                .map(m -> m.getRole() + ": " + m.getContent())
                                .collect(Collectors.joining("\n"));

                if (!globalContext.isEmpty())
                        globalContext = "BACKGROUND CONTEXT (PAST INTERACTIONS - DO NOT ADDRESS OR SUMMARIZE):\n"
                                        + globalContext;

                String aiResponse;
                try {
                        String enhancedContent = request.getContent();
                        if (request.getFileData() != null && !request.getFileData().isEmpty()) {
                                try {
                                        String text = extractTextFromFile(request.getFileData(), request.getFileName());
                                        // Safegaurd: Truncate massive PDF texts to prevent 429 errors on free
                                        // OpenRouter keys
                                        if (text != null && text.length() > 6000) {
                                                log.warn("Truncating extracted file text from {} to 6000 chars to avoid free-tier rate limits",
                                                                text.length());
                                                text = text.substring(0, 6000)
                                                                + "\n\n...[FILE CONTENT TRUNCATED DUE TO AI FREE TIER LIMITS]...";
                                        }
                                        enhancedContent = String.format(
                                                        "USER PROVIDED ATTACHED FILE [%s] CONTENT:\n\"\"\"\n%s\n\"\"\"\n\nUSER QUESTION/MESSAGE: %s",
                                                        request.getFileName() != null ? request.getFileName()
                                                                        : "Untitled",
                                                        text, request.getContent());
                                } catch (Exception fe) {
                                        log.error("File extraction failed", fe);
                                }
                        }
                        aiResponse = nvidiaAiService.generateResponse(conversationHistory, enhancedContent,
                                        request.getImageData(), user, globalContext);
                } catch (Exception e) {
                        log.error("AI service error: {}", e.getMessage(), e);
                        String userMessage = e.getMessage() != null
                                        ? e.getMessage()
                                        : "Something went wrong. Please try again.";
                        return MessageResponse.builder()
                                        .id(-1L)
                                        .content("⚠️ " + userMessage)
                                        .role(Message.MessageRole.ASSISTANT.name())
                                        .createdAt(java.time.LocalDateTime.now())
                                        .tokensUsed(0)
                                        .build();
                }

                int aiTokens = estimateTokens(aiResponse);
                Message aiMsg = new Message();
                aiMsg.setChatSession(session);
                aiMsg.setContent(aiResponse);
                aiMsg.setRole(Message.MessageRole.ASSISTANT);
                aiMsg.setTokensUsed(aiTokens);
                Message savedAiMsg = messageRepository.save(aiMsg);

                int total = (int) userTokens + aiTokens;
                session.setTotalTokensUsed(session.getTotalTokensUsed() + total);
                chatSessionRepository.save(session);
                return buildMessageResponse(savedAiMsg);
        }

        public List<ChatResponse> getUserChats(String userEmail) {
                User user = userRepository.findByEmail(userEmail)
                                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

                List<ChatSession> chatSessions = chatSessionRepository.findByUserIdAndActiveTrue(user.getId());

                return chatSessions.stream()
                                .map(this::buildChatResponse)
                                .collect(Collectors.toList());
        }

        @Transactional
        public void deleteChatSession(Long chatSessionId, String userEmail) {
                User user = userRepository.findByEmail(userEmail)
                                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

                ChatSession chatSession = chatSessionRepository.findById(chatSessionId)
                                .orElseThrow(() -> new ResourceNotFoundException("ChatSession", "id", chatSessionId));

                if (!chatSession.getUser().getId().equals(user.getId())) {
                        throw new UnauthorizedException("You don't have access to this chat session");
                }

                chatSession.setActive(false);
                chatSessionRepository.save(chatSession);
        }

        public ChatResponse getChatHistory(Long chatSessionId, String userEmail) {
                User user = userRepository.findByEmail(userEmail)
                                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

                ChatSession chatSession = chatSessionRepository.findById(chatSessionId)
                                .orElseThrow(() -> new ResourceNotFoundException("ChatSession", "id", chatSessionId));

                if (!chatSession.getUser().getId().equals(user.getId())) {
                        throw new UnauthorizedException("You don't have access to this chat session");
                }

                List<Message> messages = messageRepository.findByChatSessionIdOrderByTimestampAsc(chatSessionId);

                ChatResponse response = buildChatResponse(chatSession);
                response.setMessages(messages.stream()
                                .map(this::buildMessageResponse)
                                .collect(Collectors.toList()));

                return response;
        }

        private ChatResponse buildChatResponse(ChatSession chatSession) {
                return ChatResponse.builder()
                                .id(chatSession.getId())
                                .title(chatSession.getTitle())
                                .userId(chatSession.getUser().getId())
                                .organizationId(chatSession.getOrganization().getId())
                                .totalTokensUsed(chatSession.getTotalTokensUsed())
                                .active(chatSession.getActive())
                                .createdAt(chatSession.getCreatedAt())
                                .build();
        }

        private MessageResponse buildMessageResponse(Message message) {
                return MessageResponse.builder()
                                .id(message.getId())
                                .content(message.getContent())
                                .role(message.getRole().name())
                                .tokensUsed(message.getTokensUsed())
                                .createdAt(message.getTimestamp())
                                .imageData(message.getImageData())
                                .build();
        }

        private String extractTextFromFile(String base64Data, String fileName) throws IOException {
                byte[] bytes = Base64.getDecoder().decode(base64Data);

                if (fileName != null && fileName.toLowerCase().endsWith(".pdf")) {
                        try (PDDocument document = Loader.loadPDF(bytes)) {
                                PDFTextStripper stripper = new PDFTextStripper();
                                return stripper.getText(document);
                        }
                } else {
                        return new String(bytes, StandardCharsets.UTF_8);
                }
        }

        private int estimateTokens(String text) {
                if (text == null)
                        return 0;
                return Math.max(1, text.length() / 4);
        }
}
