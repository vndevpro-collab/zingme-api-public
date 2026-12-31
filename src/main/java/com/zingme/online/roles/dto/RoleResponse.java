
package com.zingme.online.roles.dto;

import com.zingme.online.roles.model.Roles;

public record RoleResponse(
        String id,
        String name,
        String createdBy
) {
    public static RoleResponse from(Roles role) {
        return new RoleResponse(
                role.getId(),
                role.getName(),
                role.getCreateBy() != null
                        ? role.getCreateBy().getUsername()
                        : null
        );
    }
}
