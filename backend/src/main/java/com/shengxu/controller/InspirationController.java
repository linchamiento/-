package com.shengxu.controller;

import com.shengxu.dto.ApiResponse;
import com.shengxu.service.InspirationService;
import com.shengxu.service.RateLimitService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/api/v1/inspiration")
public class InspirationController {
    private final InspirationService inspirationService;
    private final RateLimitService rateLimit;

    public InspirationController(InspirationService inspirationService, RateLimitService rateLimit) {
        this.inspirationService = inspirationService;
        this.rateLimit = rateLimit;
    }

    @PostMapping("/generate")
    public ApiResponse<InspirationService.Result> generate(Authentication authentication,
                                                           @Valid @RequestBody(required = false) Request request) {
        rateLimit.check("inspiration:generate", String.valueOf(authentication.getPrincipal()), 15, Duration.ofMinutes(1));
        Request safeRequest = request == null ? new Request(null, false) : request;
        return ApiResponse.ok(inspirationService.generate(safeRequest.model(), Boolean.TRUE.equals(safeRequest.instrumental())));
    }

    public record Request(String model, Boolean instrumental) {}
}
