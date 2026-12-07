package com.example.shop.user.controller;

import com.example.shop.common.CurrentUser;
import com.example.shop.user.dto.Dtos.*;
import com.example.shop.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "Пользователи (управление - только admin)")
public class UserController {
    private final UserService service;

    public UserController(UserService service) { this.service = service; }

    @GetMapping("/me")
    @Operation(summary = "Профиль текущего пользователя")
    public UserResponse me(CurrentUser user) {
        return service.findById(user.id());
    }

    @GetMapping
    @Operation(summary = "Список пользователей (admin)")
    public List<UserResponse> list(CurrentUser user,
                                   @RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "20") int size) {
        user.requireRole("admin");
        return service.findAll(page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Пользователь по ID (admin или сам пользователь)")
    public UserResponse get(CurrentUser user, @PathVariable int id) {
        if (!user.isAdmin() && user.id() != id) user.requireRole("admin");
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать пользователя с любой ролью (admin)")
    public UserResponse create(CurrentUser user, @Valid @RequestBody UserRequest request) {
        user.requireRole("admin");
        return service.create(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Изменить пользователя (admin)")
    public UserResponse update(CurrentUser user, @PathVariable int id, @Valid @RequestBody UserRequest request) {
        user.requireRole("admin");
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить пользователя (admin)")
    public void delete(CurrentUser user, @PathVariable int id) {
        user.requireRole("admin");
        service.delete(id);
    }
}
