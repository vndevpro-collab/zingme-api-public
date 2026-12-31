package com.zingme.online.posts.dto;

import com.zingme.online.category_posts.model.CategoryPost;
import com.zingme.online.posts.model.Posts;


import java.util.List;

public record PostsResponse(
        List<Posts> items,
        CategoryPost category,
        String nextPageToken,
        boolean hasMore,
        List<?> profileUserList
) {}
