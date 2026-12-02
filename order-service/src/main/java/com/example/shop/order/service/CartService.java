package com.example.shop.order.service;

import com.example.shop.common.ApiException;
import com.example.shop.order.client.CatalogClient;
import com.example.shop.order.client.ProductInfo;
import com.example.shop.order.dto.Dtos.*;
import com.example.shop.order.model.Cart;
import com.example.shop.order.model.CartItem;
import com.example.shop.order.repository.CartRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional
public class CartService {
    private static final Logger log = LoggerFactory.getLogger(CartService.class);

    private final CartRepository carts;
    private final CatalogClient catalog;

    public CartService(CartRepository carts, CatalogClient catalog) {
        this.carts = carts;
        this.catalog = catalog;
    }

    public CartResponse view(int userId) {
        return toResponse(getOrCreate(userId));
    }

    public CartResponse addItem(int userId, AddToCartRequest r) {
        Cart cart = getOrCreate(userId);
        ProductInfo product = catalog.getProduct(r.productId());   // Feign + Circuit Breaker
        CartItem item = cart.getItems().stream()
                .filter(i -> i.getProductId().equals(r.productId())).findFirst().orElse(null);
        int newQty = r.quantity() + (item == null ? 0 : item.getQuantity());
        if (newQty > product.stock()) throw ApiException.conflict("Not enough product in stock");
        if (item == null) {
            item = new CartItem();
            item.setCart(cart);
            item.setProductId(r.productId());
            cart.getItems().add(item);
        }
        item.setQuantity(newQty);
        item.setUnitPrice(product.price());
        log.info("User {} put product {} x{} into cart", userId, r.productId(), r.quantity());
        return toResponse(carts.save(cart));
    }

    public CartResponse updateQuantity(int userId, int itemId, int quantity) {
        Cart cart = getOrCreate(userId);
        CartItem item = find(cart, itemId);
        ProductInfo product = catalog.getProduct(item.getProductId());
        if (quantity > product.stock()) throw ApiException.conflict("Not enough product in stock");
        item.setQuantity(quantity);
        item.setUnitPrice(product.price());
        return toResponse(carts.save(cart));
    }

    public CartResponse removeItem(int userId, int itemId) {
        Cart cart = getOrCreate(userId);
        cart.getItems().remove(find(cart, itemId));
        return toResponse(carts.save(cart));
    }

    public void clear(int userId) {
        Cart cart = getOrCreate(userId);
        cart.getItems().clear();
        carts.save(cart);
    }

    private Cart getOrCreate(int userId) {
        return carts.findByUserId(userId).orElseGet(() -> carts.save(new Cart(userId)));
    }

    private CartItem find(Cart cart, int itemId) {
        return cart.getItems().stream().filter(i -> i.getCartItemId() == itemId).findFirst()
                .orElseThrow(() -> ApiException.notFound("Cart item not found: " + itemId));
    }

    private CartResponse toResponse(Cart cart) {
        List<CartItemResponse> items = cart.getItems().stream()
                .map(i -> new CartItemResponse(i.getCartItemId(), i.getProductId(), i.getQuantity(),
                        i.getUnitPrice(), i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity()))))
                .toList();
        BigDecimal total = items.stream().map(CartItemResponse::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartResponse(cart.getCartId(), cart.getUserId(), items, total);
    }
}
