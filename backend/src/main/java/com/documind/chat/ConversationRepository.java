package com.documind.chat;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {

    List<Conversation> findByUserIdOrderByUpdatedAtDesc(UUID userId, Pageable pageable);

    Optional<Conversation> findByIdAndUserId(UUID id, UUID userId);

    @Transactional
    long deleteByIdAndUserId(UUID id, UUID userId);

    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("update Conversation c set c.updatedAt = :now where c.id = :id")
    int touch(@Param("id") UUID id, @Param("now") Instant now);
}
