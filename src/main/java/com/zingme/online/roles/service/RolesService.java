
package com.zingme.online.roles.service;

import com.zingme.online.roles.dto.CreateRoleRequest;
import com.zingme.online.roles.dto.RoleResponse;
import com.zingme.online.roles.model.Roles;
import com.zingme.online.roles.repository.RolesRepository;
import com.zingme.online.users.model.Users;
import com.zingme.online.users.repository.UserBasicInfo;
import com.zingme.online.users.repository.UsersRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class RolesService {

    private final RolesRepository rolesRepository;
    private final UsersRepository usersRepository;

    public RolesService(
            RolesRepository rolesRepository,
            UsersRepository usersRepository
    ) {
        this.rolesRepository = rolesRepository;
        this.usersRepository = usersRepository;
    }

    @Transactional
    public RoleResponse createRole(
            CreateRoleRequest request,
            String userId
    ) {
        UserBasicInfo user = usersRepository.findBasicInfoById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy người dùng"
                ));

        if (!"admin".equals(user.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Bạn không đủ quyền để thực hiện thao tác này"
            );
        }

        String name = request.getName().trim();

        if (rolesRepository.existsByName(name)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Role name already exists"
            );
        }

        Users creatorRef = usersRepository.getReferenceById(userId);

        Roles role = new Roles();
        role.setName(name);
        role.setCreateBy(creatorRef);

        Roles savedRole = rolesRepository.save(role);

        return RoleResponse.from(savedRole);
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> getAllRoles(String userId) {

        UserBasicInfo user = usersRepository.findBasicInfoById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy người dùng"
                ));

        if (!"admin".equals(user.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Bạn không đủ quyền để thực hiện thao tác này"
            );
        }

        return rolesRepository.findAll()
                .stream()
                .map(RoleResponse::from)
                .toList();
    }
}