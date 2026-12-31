package com.zingme.online.conversation.repository;

import com.zingme.online.conversation.model.ConversationMember;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversationMemberRepository
        extends JpaRepository<ConversationMember, String> {

    boolean existsByConversation_IdAndUserId(
            String conversationId,
            String userId
    );
}