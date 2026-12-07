package com.example.shop.order.controller;

import com.example.shop.common.CurrentUser;
import com.example.shop.order.dto.Dtos.*;
import com.example.shop.order.model.OrderStatus;
import com.example.shop.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@Tag(name = "Orders", description = "Оформление и просмотр заказов")
public class OrderController {
    private final OrderService service;

    public OrderController(OrderService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Оформить заказ из моей корзины",
            description = "Списывает остатки в catalog-service; при ошибке остатки возвращаются")
    public OrderResponse create(CurrentUser user, @Valid @RequestBody CreateOrderRequest request) {
        return service.createFromCart(user.id(), request);
    }

    @GetMapping("/my")
    @Operation(summary = "Мои заказы")
    public List<OrderResponse> my(CurrentUser user) { return service.findMy(user.id()); }

    @GetMapping
    @Operation(summary = "Все заказы (admin, manager)")
    public List<OrderResponse> all(CurrentUser user,
                                   @RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "20") int size) {
        user.requireRole("admin", "manager");
        return service.findAll(page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Заказ по ID (владелец, admin, manager)")
    public OrderResponse get(CurrentUser user, @PathVariable int id) { return service.findById(id, user); }

    @PutMapping("/{id}/status")
    @Operation(summary = "Сменить статус заказа (admin, manager)")
    public OrderResponse status(CurrentUser user, @PathVariable int id, @RequestParam OrderStatus status) {
        user.requireRole("admin", "manager");
        return service.changeStatus(id, status);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить заказ (admin)")
    public void delete(CurrentUser user, @PathVariable int id) {
        user.requireRole("admin");
        service.delete(id);
    }
}
