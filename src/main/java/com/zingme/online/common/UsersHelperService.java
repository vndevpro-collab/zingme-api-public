
package com.zingme.online.common;

import com.zingme.online.users.model.UserRole;
import com.zingme.online.users.model.Users;
import com.zingme.online.users.repository.UserProfileInfo;
import com.zingme.online.users.repository.UsersRepository;
import com.zingme.online.users.repository.UserBasicInfo;

import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UsersHelperService {

    private final UsersRepository usersRepository;

    public UsersHelperService(UsersRepository usersRepository) {
        this.usersRepository = usersRepository;
    }

    public boolean existsByUsername(String username) {
        return usersRepository.existsByUsername(username);
    }

    // Check email exists
    public boolean existsByEmail(String email) {
        return usersRepository.existsByEmail(email);
    }

    public boolean existsByRole(UserRole role) {
        return usersRepository.existsByRole(role);
    }

    public Optional<UserBasicInfo> findByUsername(String username) {
        return usersRepository.findByUsername(username);
    }

    public Optional<UserBasicInfo> findBasicInfoById(String userId) {
        return usersRepository.findBasicInfoById(userId);
    }
    public Optional<UserProfileInfo> findUserById(String userId) {
        return usersRepository.findProfileById(userId);
    }

    public Optional<UserBasicInfo> findSenderId(String senderId) {
        return usersRepository.findBasicInfoById(senderId);

    }

    public Optional<UserBasicInfo> findReceiverId(String receiverId) {
        return usersRepository.findBasicInfoById(receiverId);
    }
    public Optional<Users> findUserEntityById(String userId) {
        return usersRepository.findById(userId);
    }
}
