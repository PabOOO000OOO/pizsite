package com.example.shop.catalog.controller;

import com.example.shop.catalog.dto.Dtos.ProductResponse;
import com.example.shop.catalog.service.CatalogService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * Внутренний API для других микросервисов (вызывается напрямую через Eureka/Feign).
 * В API Gateway маршрута на /internal/** нет, поэтому снаружи он недоступен.
 */
@RestController
@RequestMapping("/internal/products")
@Hidden
public class InternalProductController {
    private final CatalogService service;

    public InternalProductController(CatalogService service) { this.service = service; }

    @GetMapping("/{id}")
    public ProductResponse get(@PathVariable int id) { return service.findProduct(id); }

    @PostMapping("/{id}/decrease")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void decrease(@PathVariable int id, @RequestParam int quantity) { service.decreaseStock(id, quantity); }

    @PostMapping("/{id}/increase")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void increase(@PathVariable int id, @RequestParam int quantity) { service.increaseStock(id, quantity); }
}
