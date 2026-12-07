package com.example.shop.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class Dtos {
    private Dtos() {}

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 50) String username,
            @NotBlank @Size(min = 4, max = 100) String password,
            @NotBlank String phone) {}

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}

    public record TokenResponse(String token, String tokenType, String username, String role) {}

    /** Создание/изменение пользователя администратором. При изменении password можно не передавать. */
    public record UserRequest(
            @NotBlank @Size(min = 3, max = 50) String username,
            String password,
            @NotBlank String phone,
            @NotNull Integer roleId) {}

    public record UserResponse(Integer userId, String username, String phone, String role) {}

    public record RoleRequest(@NotBlank String roleName) {}
}
