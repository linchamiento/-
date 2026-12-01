ALTER TABLE `user` ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'USER' AFTER avatar_url;
ALTER TABLE music_task ADD KEY idx_task_submit_stage (submit_stage, status, next_poll_at);
ALTER TABLE music_library ADD KEY idx_library_user_source (user_id, deleted, source_type, created_at DESC);
