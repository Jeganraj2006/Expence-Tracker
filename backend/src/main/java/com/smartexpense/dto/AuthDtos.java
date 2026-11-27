package com.smartexpense.dto;

import com.smartexpense.entity.User;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Size(min = 8, max = 72, message = "must be between 8 and 72 characters") String password) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password) {}

    public record SavingsGoalRequest(
            @NotNull @PositiveOrZero @Digits(integer = 12, fraction = 2) BigDecimal monthlySavingsGoal) {}

    public record UserResponse(Long id, String name, String email, BigDecimal monthlySavingsGoal) {
        public static UserResponse from(User u) {
            return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getMonthlySavingsGoal());
        }
    }

    public record AuthResponse(String token, UserResponse user) {}
}
