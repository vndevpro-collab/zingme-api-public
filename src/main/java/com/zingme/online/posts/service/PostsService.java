package com.zingme.online.posts.service;

import com.zingme.online.posts.dto.PostCursor;
import com.zingme.online.posts.dto.PostsResponse;
import com.zingme.online.posts.model.Posts;
import com.zingme.online.posts.repository.PostsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PostsService {

    private final PostsRepository postsRepository;
    private final PostCursorService postCursorService;

    // PostRedisService và các service đếm reaction khi triển khai đầy đủ.

    @Transactional(readOnly = true)
    public PostsResponse getAllPosts(
            String pageToken,
            int limit,
            String userId,
            String keyword,
            String tagName,
            String categoryName
    ) {
        int safeLimit = Math.max(1, Math.min(limit, 50));

        LocalDateTime cursorCreatedAt = null;
        String cursorId = null;

        if (pageToken != null && !pageToken.isBlank()) {
            PostCursor cursor = postCursorService.decode(pageToken);

            cursorCreatedAt = cursor.createdAt();
            cursorId = cursor.id();
        }

        List<String> searchPostIds = null;

        List<Posts> items = postsRepository.findFeed(
                userId,
                cursorCreatedAt,
                cursorId,
                safeLimit + 1,
                keyword,
                tagName,
                categoryName,
                searchPostIds
        );

        boolean hasMore = items.size() > safeLimit;

        if (hasMore) {
            items.remove(items.size() - 1);
        }

        String nextPageToken = null;

        if (hasMore && !items.isEmpty()) {
            Posts lastItem = items.get(items.size() - 1);

            nextPageToken = postCursorService.encode(
                    lastItem.getCreatedAt(),
                    lastItem.getId()
            );
        }

        return new PostsResponse(
                items,
                null, // TODO: lấy category nếu có categoryName
                nextPageToken,
                hasMore,
                List.of()
        );
    }
}