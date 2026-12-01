package com.shengxu.controller;

import com.shengxu.dto.ApiResponse;
import com.shengxu.dto.AuthDtos.Login;
import com.shengxu.dto.AuthDtos.Register;
import com.shengxu.dto.AuthDtos.UserView;
import com.shengxu.service.AuthService;
import com.shengxu.service.RateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService service;
    private final RateLimitService rateLimit;

    public AuthController(AuthService service, RateLimitService rateLimit) {
        this.service = service;
        this.rateLimit = rateLimit;
    }

    @PostMapping("/register")
    public ApiResponse<UserView> register(@Valid @RequestBody Register in, HttpServletRequest req, HttpServletResponse res) {
        rateLimit.check("auth:register", rateLimit.clientIp(req), 5, Duration.ofMinutes(10));
        return ApiResponse.ok(service.register(in, res));
    }

    @PostMapping("/login")
    public ApiResponse<UserView> login(@Valid @RequestBody Login in, HttpServletRequest req, HttpServletResponse res) {
        rateLimit.check("auth:login", rateLimit.clientIp(req), 20, Duration.ofMinutes(5));
        return ApiResponse.ok(service.login(in, res));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest req, HttpServletResponse res) {
        service.logout(req, res);
        return ApiResponse.ok(null);
    }
}
