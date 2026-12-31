package com.zingme.online.users.repository;

import com.zingme.online.users.model.UserRole;
import com.zingme.online.users.model.Users;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UsersRepository extends JpaRepository<Users, String> {

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);
    boolean existsByRole(UserRole role);
    Optional<UserBasicInfo> findByUsername(String username);
    Optional<UserBasicInfo> findBasicInfoById(String userid);
    @Query("""
    SELECT
        u.id AS id,
        u.fullname AS fullname,
        u.bio AS bio,
        u.email AS email,
        u.username AS username,
        u.avatar AS avatar,
        u.isPro AS isPro,
        u.date AS date,
        u.plan AS plan,
        u.isVerifiedBadge AS isVerifiedBadge,
        u.isTwoFactorEnabled AS isTwoFactorEnabled
    FROM Users u
    LEFT JOIN u.otherInfo oi
    WHERE u.id = :id
""")
    Optional<UserProfileInfo> findProfileById(@Param("id") String id);


}