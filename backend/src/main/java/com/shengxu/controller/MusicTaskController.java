package com.shengxu.controller;

import com.shengxu.dto.ApiResponse;
import com.shengxu.dto.MusicDtos.CreateTask;
import com.shengxu.dto.MusicDtos.PageView;
import com.shengxu.dto.MusicDtos.TaskView;
import com.shengxu.entity.MusicTask;
import com.shengxu.service.MusicTaskService;
import com.shengxu.service.RateLimitService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

@RestController
@RequestMapping("/api/v1/music-tasks")
public class MusicTaskController {
    private final MusicTaskService s;
    private final RateLimitService rateLimit;

    public MusicTaskController(MusicTaskService s, RateLimitService rateLimit) {
        this.s = s;
        this.rateLimit = rateLimit;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<TaskView>> create(Authentication a,
                                                      @RequestHeader("Idempotency-Key") String key,
                                                      @Valid @RequestBody CreateTask in) {
        Long uid = (Long) a.getPrincipal();
        rateLimit.check("music-tasks:create", String.valueOf(uid), 20, Duration.ofMinutes(1));
        MusicTask t = s.create(uid, key, in);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.ok(s.toView(t)));
    }

    @GetMapping
    public ApiResponse<PageView<TaskView>> list(Authentication a,
                                                @RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "20") long pageSize) {
        return ApiResponse.ok(s.list((Long) a.getPrincipal(), page, pageSize));
    }

    @GetMapping("/{id}")
    public ApiResponse<TaskView> get(Authentication a, @PathVariable Long id) {
        return ApiResponse.ok(s.get((Long) a.getPrincipal(), id));
    }
}
