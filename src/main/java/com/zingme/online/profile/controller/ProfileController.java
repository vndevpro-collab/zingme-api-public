package com.zingme.online.profile.controller;

import com.zingme.online.profile.dto.ProfileResponse;
import com.zingme.online.profile.service.ProfileService;
import com.zingme.online.security.dto.UserPrincipal;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping
    public ProfileResponse getProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit,
            @RequestHeader(value = "deviceid", required = false)
            String currentDeviceId
    ) {
        return profileService.getProfile(
                principal.getId(),
                page,
                limit,
                currentDeviceId
        );
    }
}