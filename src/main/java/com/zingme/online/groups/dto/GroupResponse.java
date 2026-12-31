package com.zingme.online.groups.dto;

import com.zingme.online.groups.model.Groups;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GroupResponse {

    private String id;
    private String name;
    private String description;
    private String adminId;

    public static GroupResponse from(Groups group) {
        GroupResponse response = new GroupResponse();

        response.setId(group.getId());
        response.setName(group.getName());
        response.setDescription(group.getDescription());

        if (group.getAdmin() != null) {
            response.setAdminId(group.getAdmin().getId());
        }

        return response;
    }
}