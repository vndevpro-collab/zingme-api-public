package com.zingme.online.groups.repository;

import com.zingme.online.groups.model.Groups;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface GroupsRepository extends JpaRepository<Groups, String> {

    @Query("""
        SELECT g
        FROM Groups g
        LEFT JOIN FETCH g.admin
        WHERE g.id = :groupId
    """)
    Optional<Groups> findByIdWithAdmin(
            @Param("groupId") String groupId
    );



    // Kiểm tra user có phải admin bổ sung không
    boolean existsByIdAndAdmins_Id(
            String groupId,
            String userId
    );


    @Query("""
        SELECT DISTINCT g
        FROM Group g
        LEFT JOIN g.members u
        LEFT JOIN FETCH g.parentGroup
        WHERE u.id = :userId
    """)
    List<Groups> findGroupsJoinedByUser(
            @Param("userId") String userId
    );
    @Query(
            value = """
            SELECT DISTINCT g
            FROM Groups g
            JOIN g.members u
            LEFT JOIN FETCH g.parentGroup
            WHERE u.id = :userId
        """,
            countQuery = """
            SELECT COUNT(DISTINCT g.id)
            FROM Groups g
            JOIN g.members u
            WHERE u.id = :userId
        """
    )
    Page<Groups> findGroupsJoinedByUser(
            @Param("userId") String userId,
            Pageable pageable
    );

    Optional<Groups> findById(String id);

    boolean existsByIdAndMembers_Id(
            String groupId,
            String userId
    );

    @Modifying
    @Query("""
        UPDATE Groups g
        SET g.name = :name
        WHERE g.id = :groupId
    """)
    int updateGroupName(
            @Param("groupId") String groupId,
            @Param("name") String name
    );
}