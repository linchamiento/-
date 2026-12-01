package com.shengxu.controller;

import com.shengxu.dto.ApiResponse;
import com.shengxu.dto.AuthDtos.UpdateProfile;
import com.shengxu.dto.AuthDtos.UserView;
import com.shengxu.service.AuthService;
import com.shengxu.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/users/me")
public class UserController {
    private final AuthService auth;
    private final UserService users;

    public UserController(AuthService auth, UserService users) {
        this.auth = auth;
        this.users = users;
    }

    @GetMapping
    public ApiResponse<UserView> me(Authentication a) {
        return ApiResponse.ok(auth.me((Long) a.getPrincipal()));
    }

    @PatchMapping
    public ApiResponse<UserView> update(Authentication a, @Valid @RequestBody UpdateProfile body) {
        Long uid = (Long) a.getPrincipal();
        users.update(uid, body.username());
        return ApiResponse.ok(auth.me(uid));
    }

    @PostMapping("/avatar")
    public ApiResponse<Map<String, String>> avatar(Authentication a, @RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(Map.of("avatarUrl", users.avatar((Long) a.getPrincipal(), file)));
    }
}
