package com.zingme.online.users.service;

import com.zingme.online.users.dto.RegisterRequest;
import com.zingme.online.users.dto.RegisterResponse;
import com.zingme.online.users.model.Users;
import com.zingme.online.users.repository.UsersRepository;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseToken;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@Service
public class UsersService {

    private final UsersRepository usersRepository;
    private final FirebaseAuth firebaseAuth;
    private final PasswordEncoder passwordEncoder;

    public UsersService(
            UsersRepository usersRepository,
            FirebaseAuth firebaseAuth,
            PasswordEncoder passwordEncoder
    ) {
        this.usersRepository = usersRepository;
        this.firebaseAuth = firebaseAuth;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public RegisterResponse register(
            RegisterRequest request,
            String authorization
    ) {

        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Firebase token không hợp lệ"
            );
        }

        String idToken = authorization.substring(7).trim();

        if (idToken.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Firebase token không hợp lệ"
            );
        }

        FirebaseToken decodedToken;

        try {
            decodedToken = firebaseAuth.verifyIdToken(idToken);
        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Firebase token hết hạn hoặc không hợp lệ"
            );
        }

        String email = (String) decodedToken.getClaims().get("email");

        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tài khoản Firebase không có email"
            );
        }

        email = email.trim().toLowerCase();

        if (usersRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email đã được đăng ký"
            );
        }

        String username = request.getUsername().trim();

        if (usersRepository.existsByUsername(username)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Username đã tồn tại"
            );
        }

        // 6. Tạo User
        Users user = new Users();

        user.setUsername(username);
        user.setEmail(email);
        user.setFullname(request.getFullname().trim());

        user.setPassword(
                passwordEncoder.encode(request.getPassword())
        );

        user.setCreatedAt(Instant.now());

        user.setIsTwoFactorEnabled(false);
        user.setOtpAttempts(0);
        user.setBackupCodeFailedAttempts(0);

        Users savedUser = usersRepository.save(user);

        return new RegisterResponse(
                savedUser.getId(),
                savedUser.getUsername(),
                savedUser.getEmail(),
                savedUser.getFullname()
        );
    }
}