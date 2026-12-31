package com.zingme.online.groups.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class JoinGroupRequest {

    @NotBlank
    private String groupId;
}