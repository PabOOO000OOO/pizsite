package com.example.shop.order.client;

import java.math.BigDecimal;

/** Часть ответа catalog-service, нужная для корзины и заказов. */
public record ProductInfo(Integer productId, String productName, BigDecimal price, int stock) {}
