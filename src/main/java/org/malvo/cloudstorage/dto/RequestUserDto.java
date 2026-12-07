package org.malvo.cloudstorage.dto;

import jakarta.validation.constraints.*;

import java.util.Locale;

public record RequestUserDto(@NotBlank @Size(min = 8, max = 32) String username,
                             @NotBlank @Size(min = 8, max = 72) String password) {
    public RequestUserDto {
        username = username.trim().toLowerCase(Locale.ROOT);
    }
}
