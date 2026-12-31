package com.zingme.online.profile.dto;


import java.util.List;

public record GroupResponse(
        String id,
        String name,
        List<SubGroupResponse> subGroups
) {}