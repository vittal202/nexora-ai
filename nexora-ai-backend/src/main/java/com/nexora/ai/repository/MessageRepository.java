package com.nexora.ai.repository;

import com.nexora.ai.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {

    List<Message> findByChatSessionIdOrderByTimestampAsc(Long chatSessionId);

    List<Message> findByChatSessionId(Long chatSessionId);

    List<Message> findTop50ByChatSession_User_IdOrderByTimestampDesc(Long userId);
}
