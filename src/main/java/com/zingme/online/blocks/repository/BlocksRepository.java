package com.zingme.online.blocks.repository;

import com.zingme.online.blocks.model.Blocks;
import com.zingme.online.blocks.dto.BlockedUserResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BlocksRepository extends JpaRepository<Blocks, String> {

    boolean existsByBlockerIdAndBlockedId(
            String blockerId,
            String blockedId
    );

    boolean existsByBlockerIdAndBlockedIdOrBlockerIdAndBlockedId(
            String blockerId1,
            String blockedId1,
            String blockerId2,
            String blockedId2
    );

    void deleteByBlockerIdAndBlockedId(
            String blockerId,
            String blockedId
    );

    @Query("""
    SELECT CASE WHEN COUNT(b) > 0 THEN true ELSE false END
    FROM Blocks b
    WHERE (b.blockerId = :userAId AND b.blockedId = :userBId)
       OR (b.blockerId = :userBId AND b.blockedId = :userAId)
""")
    boolean isBlocked(
            @Param("userAId") String userAId,
            @Param("userBId") String userBId
    );
    Page<BlockedUserResponse> findMyBlockedList(
            @Param("blockerId") String blockerId,
            Pageable pageable
    );
}