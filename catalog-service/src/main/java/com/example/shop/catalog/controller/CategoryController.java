package com.example.shop.catalog.controller;

import com.example.shop.common.CurrentUser;
import com.example.shop.catalog.dto.Dtos.*;
import com.example.shop.catalog.service.CatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@Tag(name = "Categories", description = "Просмотр - всем, изменение - admin и manager")
public class CategoryController {
    private final CatalogService service;

    public CategoryController(CatalogService service) { this.service = service; }

    @GetMapping
    @Operation(summary = "Список категорий (публичный)")
    public List<CategoryResponse> list() { return service.findCategories(); }

    @GetMapping("/{id}")
    @Operation(summary = "Категория по ID (публичный)")
    public CategoryResponse get(@PathVariable int id) { return service.findCategory(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать категорию (admin, manager)")
    public CategoryResponse create(CurrentUser user, @Valid @RequestBody CategoryRequest request) {
        user.requireRole("admin", "manager");
        return service.createCategory(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Изменить категорию (admin, manager)")
    public CategoryResponse update(CurrentUser user, @PathVariable int id, @Valid @RequestBody CategoryRequest request) {
        user.requireRole("admin", "manager");
        return service.updateCategory(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить категорию (admin, manager)")
    public void delete(CurrentUser user, @PathVariable int id) {
        user.requireRole("admin", "manager");
        service.deleteCategory(id);
    }
}
