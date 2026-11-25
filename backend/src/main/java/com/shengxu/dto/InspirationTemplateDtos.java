package com.shengxu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class InspirationTemplateDtos {
    private InspirationTemplateDtos() {}

    public record TemplateRequest(
            @NotBlank @Size(max = 80) String title,
            @NotBlank @Size(max = 2000) String prompt,
            @NotBlank @Size(max = 80) String style,
            @NotBlank @Size(max = 40) String mood,
            @Size(max = 40) String model) {}

    public record TemplateView(Long id, String title, String prompt, String style, String mood,
                               String model, LocalDateTime createdAt, LocalDateTime updatedAt) {}
}
