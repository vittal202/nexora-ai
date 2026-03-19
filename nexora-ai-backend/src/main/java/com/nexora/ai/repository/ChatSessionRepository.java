package com.nexora.ai.repository;

import com.nexora.ai.entity.ChatSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatSessionRepository extends JpaRepository<ChatSession, Long> {

    List<ChatSession> findByUserId(Long userId);

    List<ChatSession> findByOrganizationId(Long organizationId);

    List<ChatSession> findByUserIdAndActiveTrue(Long userId);
}
