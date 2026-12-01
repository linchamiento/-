package com.shengxu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shengxu.entity.MusicTask;
import com.shengxu.mapper.MusicTaskMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
public class MusicTaskScheduler {
    private static final Logger log = LoggerFactory.getLogger(MusicTaskScheduler.class);
    private static final String LOCK_KEY = "music:scheduler:lock";
    private static final int MAX_POLL_COUNT = 30;
    private static final int MAX_AGE_MINUTES = 30;
    private static final DefaultRedisScript<Long> RELEASE_LOCK_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class
    );

    private final MusicTaskMapper tasks;
    private final SunoApiService suno;
    private final TaskProcessor processor;
    private final StringRedisTemplate redis;

    public MusicTaskScheduler(MusicTaskMapper tasks,
                              SunoApiService suno,
                              TaskProcessor processor,
                              StringRedisTemplate redis) {
        this.tasks = tasks;
        this.suno = suno;
        this.processor = processor;
        this.redis = redis;
    }

    @Scheduled(fixedDelay = 2000)
    public void run() {
        if (!suno.configured()) {
            return;
        }
        String lockToken = UUID.randomUUID().toString();
        Boolean acquired = redis.opsForValue().setIfAbsent(LOCK_KEY, lockToken, 60, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(acquired)) {
            return;
        }
        try {
            int recovered = tasks.recoverStaleSubmitting();
            if (recovered > 0) {
                log.warn("Recovered stale SUBMITTING music tasks count={}", recovered);
            }
            submit();
            poll();
        } finally {
            try {
                redis.execute(RELEASE_LOCK_SCRIPT, List.of(LOCK_KEY), lockToken);
            } catch (Exception e) {
                log.warn("Failed to release scheduler lock type={} message={}", e.getClass().getSimpleName(), e.getMessage());
            }
        }
    }

    private void submit() {
        List<MusicTask> pending = tasks.selectList(
                new LambdaQueryWrapper<MusicTask>()
                        .eq(MusicTask::getSubmitStage, "CREATED")
                        .last("LIMIT 5"));
        for (MusicTask t : pending) {
            if (tasks.claimSubmit(t.getId()) != 1) {
                continue;
            }
            try {
                processor.submitted(t, suno.create(t));
            } catch (Exception e) {
                log.warn("Music task provider submission uncertain id={} type={} message={}",
                        t.getId(), e.getClass().getSimpleName(), e.getMessage());
                processor.uncertain(t.getId(), "提交结果待核实，请勿重复创建任务");
            }
        }
    }

    private void poll() {
        LocalDateTime now = LocalDateTime.now();
        List<MusicTask> active = tasks.selectList(
                new LambdaQueryWrapper<MusicTask>()
                        .eq(MusicTask::getStatus, "PROCESSING")
                        .eq(MusicTask::getSubmitStage, "SUBMITTED")
                        .le(MusicTask::getNextPollAt, now)
                        .last("LIMIT 10"));
        for (MusicTask t : active) {
            int pollCount = t.getPollCount() == null ? 0 : t.getPollCount();
            boolean expired = pollCount >= MAX_POLL_COUNT
                    || (t.getCreatedAt() != null && t.getCreatedAt().isBefore(now.minusMinutes(MAX_AGE_MINUTES)));
            if (expired) {
                log.warn("Music task polling timed out id={} pollCount={}", t.getId(), pollCount);
                processor.timeout(t.getId());
                continue;
            }
            try {
                String rawIds = t.getProviderSongIds();
                List<String> ids = rawIds == null ? List.of() : Arrays.stream(rawIds.split(","))
                        .map(String::trim)
                        .filter(x -> !x.isEmpty() && !x.startsWith("pending:"))
                        .toList();
                if (ids.isEmpty()) {
                    processor.uncertain(t.getId(), "上游仅返回占位标识，请人工核实");
                    continue;
                }
                processor.pollResult(t, suno.query(ids));
            } catch (Exception e) {
                log.warn("Music task poll failed id={} pollCount={} type={} message={}",
                        t.getId(), pollCount, e.getClass().getSimpleName(), e.getMessage());
                int nextCount = pollCount + 1;
                t.setPollCount(nextCount);
                t.setNextPollAt(LocalDateTime.now().plusSeconds(Math.min(60, 5 + nextCount * 3L)));
                tasks.updateById(t);
            }
        }
    }
}
