package com.shengxu.dto;

import jakarta.validation.constraints.*;

public final class AuthDtos {
    private AuthDtos() {}

    public record Register(
            @NotBlank @Size(min = 2, max = 40) String username,
            @Email @NotBlank @Size(max = 160) String email,
            @NotBlank @Size(min = 8, max = 72) String password
    ) {}

    public record Login(
            @Email @NotBlank String email,
            @NotBlank String password
    ) {}

    public record UpdateProfile(
            @NotBlank @Size(min = 2, max = 40) String username
    ) {}

    public record UserView(
            Long id,
            String username,
            String email,
            String avatarUrl,
            Integer creditBalance,
            String role
    ) {}
}
