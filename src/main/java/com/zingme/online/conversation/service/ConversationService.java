package com.zingme.online.conversation.service;

import com.zingme.online.conversation.model.Conversation;
import com.zingme.online.conversation.model.ConversationMember;
import com.zingme.online.conversation.repository.ConversationMemberRepository;
import com.zingme.online.conversation.repository.ConversationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ConversationService {

    private final ConversationRepository conversationRepository;
    private final ConversationMemberRepository memberRepository;

    @Transactional
    public Conversation getOrCreatePrivateConversation(
            String user1Id,
            String user2Id
    ) {
        List<Conversation> conversations =
                conversationRepository.findPrivateConversation(
                        user1Id,
                        user2Id
                );

        if (!conversations.isEmpty()) {
            return conversations.get(0);
        }

        Conversation newConversation = new Conversation();
        newConversation.setType("PRIVATE");

        newConversation = conversationRepository.save(newConversation);

        ConversationMember member1 = new ConversationMember();
        member1.setConversation(newConversation);
        member1.setUserId(user1Id);

        ConversationMember member2 = new ConversationMember();
        member2.setConversation(newConversation);
        member2.setUserId(user2Id);

        memberRepository.saveAll(List.of(member1, member2));

        return newConversation;
    }

    public boolean checkMemberInConversation(
            String conversationId,
            String userId
    ) {
        boolean isMember =
                memberRepository.existsByConversation_IdAndUserId(
                        conversationId,
                        userId
                );

        if (!isMember) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "User is not a member of the conversation"
            );
        }

        return true;
    }
}