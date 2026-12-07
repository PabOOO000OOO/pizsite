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
@RequestMapping("/api/products")
@Tag(name = "Products", description = "Просмотр - всем, изменение - admin и manager")
public class ProductController {
    private final CatalogService service;

    public ProductController(CatalogService service) { this.service = service; }

    @GetMapping
    @Operation(summary = "Список товаров (публичный), можно фильтровать по категории")
    public List<ProductResponse> list(@RequestParam(required = false) Integer categoryId,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "20") int size) {
        return service.findProducts(categoryId, page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Товар по ID (публичный)")
    public ProductResponse get(@PathVariable int id) { return service.findProduct(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать товар (admin, manager)")
    public ProductResponse create(CurrentUser user, @Valid @RequestBody ProductRequest request) {
        user.requireRole("admin", "manager");
        return service.createProduct(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Изменить товар (admin, manager)")
    public ProductResponse update(CurrentUser user, @PathVariable int id, @Valid @RequestBody ProductRequest request) {
        user.requireRole("admin", "manager");
        return service.updateProduct(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить товар (admin, manager)")
    public void delete(CurrentUser user, @PathVariable int id) {
        user.requireRole("admin", "manager");
        service.deleteProduct(id);
    }
}
