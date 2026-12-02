package com.example.shop.order.client;

import com.example.shop.common.ApiException;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * Fallback вызывается при любой ошибке вызова (в том числе когда Circuit Breaker разомкнут).
 * Бизнес-ответы каталога (404/409) переводим обратно в понятные ошибки,
 * а недоступность сервиса превращаем в 503.
 */
@Component
public class CatalogClientFallbackFactory implements FallbackFactory<CatalogClient> {
    private static final Logger log = LoggerFactory.getLogger(CatalogClientFallbackFactory.class);

    @Override
    public CatalogClient create(Throwable cause) {
        return new CatalogClient() {
            @Override
            public ProductInfo getProduct(int id) { throw translate(cause); }

            @Override
            public void decreaseStock(int id, int quantity) { throw translate(cause); }

            @Override
            public void increaseStock(int id, int quantity) { throw translate(cause); }
        };
    }

    private ApiException translate(Throwable cause) {
        if (cause instanceof FeignException.NotFound) return ApiException.notFound("Product not found");
        if (cause instanceof FeignException.Conflict) return ApiException.conflict("Not enough product in stock");
        log.warn("catalog-service call failed: {}", cause.toString());
        return ApiException.unavailable("Catalog service is temporarily unavailable, try again later");
    }
}
