package com.zingme.online.profile.repository;

import com.zingme.online.users.model.Users;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProfileRepository extends JpaRepository<Users, String> {

    Optional<Users> findByUsername(String username);

}