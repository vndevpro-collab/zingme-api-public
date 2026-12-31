package com.zingme.online.groups.repository;

import com.zingme.online.groups.model.GroupJoinRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GroupJoinRequestRepository
        extends JpaRepository<GroupJoinRequest, String> {

    boolean existsByGroup_IdAndUser_Id(
            String groupId,
            String userId
    );

    Optional<GroupJoinRequest> findByGroup_IdAndUser_Id(
            String groupId,
            String userId
    );

    List<GroupJoinRequest> findByGroup_Id(
            String groupId
    );

    List<GroupJoinRequest> findByUser_Id(
            String userId
    );

    void deleteByGroup_IdAndUser_Id(
            String groupId,
            String userId
    );

    void deleteByGroup_Id(
            String groupId
    );
}