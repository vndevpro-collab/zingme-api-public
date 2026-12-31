package com.zingme.online.groups.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class AddMembersRequest {

    @NotEmpty
    private List<String> userIds;
}