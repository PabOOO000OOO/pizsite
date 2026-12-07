package com.example.shop.order.controller;

import com.example.shop.common.CurrentUser;
import com.example.shop.order.dto.Dtos.*;
import com.example.shop.order.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@Tag(name = "Cart", description = "Корзина текущего пользователя")
public class CartController {
    private final CartService service;

    public CartController(CartService service) { this.service = service; }

    @GetMapping
    @Operation(summary = "Моя корзина")
    public CartResponse view(CurrentUser user) { return service.view(user.id()); }

    @PostMapping("/items")
    @Operation(summary = "Добавить товар в корзину",
            description = "Цена и остаток проверяются в catalog-service (Feign + Circuit Breaker)")
    public CartResponse add(CurrentUser user, @Valid @RequestBody AddToCartRequest request) {
        return service.addItem(user.id(), request);
    }

    @PutMapping("/items/{itemId}")
    @Operation(summary = "Изменить количество")
    public CartResponse update(CurrentUser user, @PathVariable int itemId,
                               @Valid @RequestBody UpdateQuantityRequest request) {
        return service.updateQuantity(user.id(), itemId, request.quantity());
    }

    @DeleteMapping("/items/{itemId}")
    @Operation(summary = "Убрать позицию из корзины")
    public CartResponse remove(CurrentUser user, @PathVariable int itemId) {
        return service.removeItem(user.id(), itemId);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Очистить корзину")
    public void clear(CurrentUser user) { service.clear(user.id()); }
}
