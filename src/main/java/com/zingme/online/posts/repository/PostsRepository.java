package com.zingme.online.posts.repository;

import com.zingme.online.posts.model.Posts;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PostsRepository extends
        JpaRepository<Posts, String>,
        PostsRepositoryCustom {

    @Query("""
        SELECT p
        FROM Posts p
        WHERE p.user.id = :userId
          AND p.groupId IS NULL
        ORDER BY p.createdAt DESC
    """)
    List<Posts> findProfilePosts(
            @Param("userId") String userId,
            Pageable pageable
    );
}