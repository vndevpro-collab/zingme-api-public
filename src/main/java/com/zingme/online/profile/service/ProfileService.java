package com.zingme.online.profile.service;

import com.zingme.online.groups.model.Groups;
import com.zingme.online.groups.repository.GroupsRepository;
import com.zingme.online.posts.model.Posts;
import com.zingme.online.posts.repository.PostsRepository;
import com.zingme.online.profile.dto.GroupResponse;
import com.zingme.online.profile.dto.ProfileResponse;
import com.zingme.online.profile.dto.SubGroupResponse;
import com.zingme.online.users.model.Users;
import com.zingme.online.users.repository.UserProfileInfo;
import com.zingme.online.users.repository.UsersRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UsersRepository usersRepository;
    private final GroupsRepository groupsRepository;
    private final PostsRepository postsRepository;

    @Value("${app.avatar-base-url:https://api.zingme.vn}")
    private String avatarBaseUrl;

    public ProfileResponse getProfile(
            String userId,
            int page,
            int limit,
            String currentDeviceId
    ) {
        int safePage = Math.max(page, 1);
        int takePosts = Math.min(Math.max(limit, 1), 10);
        int offset = (safePage - 1) * takePosts;

        UserProfileInfo user = usersRepository.findProfileById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Không tìm thấy người dùng"
                ));

        List<Posts> posts = postsRepository.findProfilePosts(
                userId,
                org.springframework.data.domain.PageRequest.of(
                        safePage - 1,
                        takePosts
                )
        );

        List<Groups> groupJoined =
                groupsRepository.findGroupsJoinedByUser(userId);

        Map<String, GroupNode> nestedGroups = new LinkedHashMap<>();

        for (Groups group : groupJoined) {

            Groups parent = group.getParentGroup();

            if (parent == null) {
                continue;
            }

            GroupNode parentNode = nestedGroups.computeIfAbsent(
                    parent.getId(),
                    id -> new GroupNode(parent.getId(), parent.getName())
            );

            parentNode.getSubGroups().add(
                    new SubGroupResponse(
                            group.getId(),
                            group.getName()
                    )
            );
        }

        List<GroupResponse> groups = nestedGroups.values()
                .stream()
                .map(node -> new GroupResponse(
                        node.getId(),
                        node.getName(),
                        node.getSubGroups()
                ))
                .toList();

        String avatar = user.getAvatar();

        if (avatar != null &&
                !avatar.startsWith("https://lh3.googleusercontent.com/")) {
            avatar = avatarBaseUrl + "/avatar/" + avatar;
        }

        Map<String, Object> userData = new LinkedHashMap<>();

        userData.put("id", user.getId());
        userData.put("fullname", user.getFullname());
        userData.put("bio", user.getBio());
        userData.put("email", user.getEmail());
        userData.put("username", user.getUsername());
        userData.put("avatar", avatar);
        userData.put("isPro", user.getIsPro());
        userData.put("date", user.getDate());
        userData.put("plan", user.getPlan());
        userData.put("isVerifiedBadge", user.getIsVerifiedBadge());
        userData.put("otherInfo", user.getOtherInfo());
        userData.put("isTwoFactorEnabled", user.getIsTwoFactorEnabled());

        return new ProfileResponse(userData, groups, posts);
    }


    @lombok.Getter
    private static class GroupNode {
        private final String id;
        private final String name;
        private final List<SubGroupResponse> subGroups = new ArrayList<>();

        public GroupNode(String id, String name) {
            this.id = id;
            this.name = name;
        }
    }
}