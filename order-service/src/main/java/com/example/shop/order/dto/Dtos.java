package com.example.shop.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class Dtos {
    private Dtos() {}

    public record AddToCartRequest(@NotNull Integer productId, @Min(1) int quantity) {}

    public record UpdateQuantityRequest(@Min(1) int quantity) {}

    public record CartItemResponse(Integer cartItemId, Integer productId, int quantity,
                                   BigDecimal unitPrice, BigDecimal subtotal) {}

    public record CartResponse(Integer cartId, Integer userId, List<CartItemResponse> items, BigDecimal total) {}

    public record CreateOrderRequest(@NotBlank String paymentMethod,
                                     @NotBlank String deliveryAddress,
                                     @NotBlank String deliveryPhone,
                                     String couponCode) {}

    public record CouponResponse(String code, int discountPercent, LocalDateTime expiresAt) {}

    public record CouponStatus(boolean canSpin, List<CouponResponse> coupons) {}

    /** discountPercent = 0 - в этот раз без выигрыша (coupon = null). */
    public record SpinResult(int discountPercent, CouponResponse coupon) {}

    public record OrderItemResponse(Integer orderItemId, Integer productId, String productName, int quantity,
                                    BigDecimal unitPrice, BigDecimal totalPrice) {}

    public record OrderResponse(Integer orderId, String orderNumber, Integer userId, LocalDateTime orderDate,
                                BigDecimal totalAmount, String paymentMethod, String deliveryAddress,
                                String deliveryPhone, String status, BigDecimal discountAmount,
                                String couponCode, List<OrderItemResponse> items) {}
}
