package org.malvo.cloudstorage.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Locale;

import static org.malvo.cloudstorage.exception.ErrorMessages.*;

public record RequestUserDto(@NotBlank(message = EMPTY_USERNAME_CONSTRAINT_VIOLATION)
                             @Size(min = 8, max = 32,
        message = USERNAME_CONSTRAINT_VIOLATION) String username,
                             @NotBlank(message = EMPTY_PASSWORD_CONSTRAINT_VIOLATION) @Size(min = 8, max = 72,
                                     message = PASSWORD_CONSTRAINT_VIOLATION) String password) {
    public RequestUserDto {
        username = username.trim().toLowerCase(Locale.ROOT);
    }
}
