package com.zingme.online.groups.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateGroupRequest {

    @Size(min = 2, max = 100)
    private String name;

    private String description;
}