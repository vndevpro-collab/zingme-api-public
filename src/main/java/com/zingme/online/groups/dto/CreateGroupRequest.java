package com.zingme.online.groups.dto;

import com.zingme.online.groups.model.GroupStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateGroupRequest {

        @NotBlank(message = "Tên nhóm không được để trống")
        @Size(max = 255, message = "Tên nhóm tối đa 255 ký tự")
        String name;

        String description;

        GroupStatus status;

        Boolean isAllowViewNoiQuy;
}