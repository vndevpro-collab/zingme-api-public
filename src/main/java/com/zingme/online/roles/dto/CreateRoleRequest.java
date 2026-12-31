
package com.zingme.online.roles.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateRoleRequest {

    @NotBlank(message = "Tên role không được để trống")
    @Size(max = 255, message = "Tên role tối đa 255 ký tự")
    private String name;
}
