package com.zingme.online.profile.dto;

import com.zingme.online.posts.model.Posts;
import com.zingme.online.profile.service.ProfileService;

import java.util.List;
import java.util.Map;

public record ProfileResponse(
        Map<String, Object> user,
        List<GroupResponse> group,
        List<Posts> posts
) {}