package com.example.shop.user.controller;

import com.example.shop.common.CurrentUser;
import com.example.shop.user.dto.Dtos.RoleRequest;
import com.example.shop.user.model.Role;
import com.example.shop.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/roles")
@Tag(name = "Roles", description = "Роли (только admin)")
public class RoleController {
    private final UserService service;

    public RoleController(UserService service) { this.service = service; }

    @GetMapping
    @Operation(summary = "Список ролей")
    public List<Role> list(CurrentUser user) {
        user.requireRole("admin");
        return service.findRoles();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать роль")
    public Role create(CurrentUser user, @Valid @RequestBody RoleRequest request) {
        user.requireRole("admin");
        return service.createRole(request.roleName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить роль (если не используется)")
    public void delete(CurrentUser user, @PathVariable int id) {
        user.requireRole("admin");
        service.deleteRole(id);
    }
}
