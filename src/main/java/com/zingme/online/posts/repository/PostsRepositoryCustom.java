package com.zingme.online.posts.repository;

import com.zingme.online.posts.model.Posts;
import java.time.LocalDateTime;
import java.util.List;

public interface PostsRepositoryCustom {

    List<Posts> findFeed(
            String userId,
            LocalDateTime cursorCreatedAt,
            String cursorId,
            int limit,
            String keyword,
            String tagName,
            String categoryName,
            List<String> searchPostIds
    );
}
