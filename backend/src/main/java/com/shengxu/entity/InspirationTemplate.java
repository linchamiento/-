package com.shengxu.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class InspirationTemplate {
    private Long id;
    private Long userId;
    private String title;
    private String prompt;
    private String style;
    private String mood;
    private String model;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
