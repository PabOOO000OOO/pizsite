package com.example.shop.order.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Декларативный клиент catalog-service. Адрес берётся из Eureka по имени сервиса,
 * вызовы защищены Circuit Breaker-ом, при сбое срабатывает CatalogClientFallbackFactory.
 */
@FeignClient(name = "catalog-service", fallbackFactory = CatalogClientFallbackFactory.class)
public interface CatalogClient {

    @GetMapping("/internal/products/{id}")
    ProductInfo getProduct(@PathVariable("id") int id);

    @PostMapping("/internal/products/{id}/decrease")
    void decreaseStock(@PathVariable("id") int id, @RequestParam("quantity") int quantity);

    @PostMapping("/internal/products/{id}/increase")
    void increaseStock(@PathVariable("id") int id, @RequestParam("quantity") int quantity);
}
