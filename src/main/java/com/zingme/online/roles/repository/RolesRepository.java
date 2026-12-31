
package com.zingme.online.roles.repository;

import com.zingme.online.roles.model.Roles;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RolesRepository extends JpaRepository<Roles, String> {

    boolean existsByName(String name);
}
