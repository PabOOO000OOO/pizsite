package com.example.shop.order.service;

import com.example.shop.common.ApiException;
import com.example.shop.common.CurrentUser;
import com.example.shop.order.client.CatalogClient;
import com.example.shop.order.client.ProductInfo;
import com.example.shop.order.dto.Dtos.*;
import com.example.shop.order.model.*;
import com.example.shop.order.repository.CartRepository;
import com.example.shop.order.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class OrderService {
    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orders;
    private final CartRepository carts;
    private final CatalogClient catalog;
    private final CouponService couponService;

    public OrderService(OrderRepository orders, CartRepository carts, CatalogClient catalog,
                        CouponService couponService) {
        this.orders = orders;
        this.carts = carts;
        this.catalog = catalog;
        this.couponService = couponService;
    }

    /**
     * Оформление заказа из корзины. Остатки списываются в catalog-service; если что-то пошло не так
     * (не хватило товара, сервис недоступен, ошибка БД) - уже списанное возвращается обратно
     * (простая компенсация вместо распределённой транзакции).
     */
    public OrderResponse createFromCart(int userId, CreateOrderRequest r) {
        Cart cart = carts.findByUserId(userId).orElseThrow(() -> ApiException.badRequest("Cart is empty"));
        if (cart.getItems().isEmpty()) throw ApiException.badRequest("Cart is empty");

        Order order = new Order();
        order.setUserId(userId);
        order.setOrderNumber("ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        order.setPaymentMethod(r.paymentMethod());
        order.setDeliveryAddress(r.deliveryAddress());
        order.setDeliveryPhone(r.deliveryPhone());

        List<int[]> reserved = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        try {
            for (CartItem ci : cart.getItems()) {
                ProductInfo product = catalog.getProduct(ci.getProductId());
                catalog.decreaseStock(ci.getProductId(), ci.getQuantity());
                reserved.add(new int[]{ci.getProductId(), ci.getQuantity()});

                OrderItem oi = new OrderItem();
                oi.setProductId(product.productId());
                oi.setProductName(product.productName());
                oi.setQuantity(ci.getQuantity());
                oi.setUnitPrice(product.price());
                oi.setTotalPrice(product.price().multiply(BigDecimal.valueOf(ci.getQuantity())));
                order.addItem(oi);
                total = total.add(oi.getTotalPrice());
            }
            if (r.couponCode() != null && !r.couponCode().isBlank()) {
                Coupon coupon = couponService.claim(userId, r.couponCode());
                BigDecimal discount = total.multiply(BigDecimal.valueOf(coupon.getDiscountPercent()))
                        .divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP);
                order.setDiscountAmount(discount);
                order.setCouponCode(coupon.getCode());
                total = total.subtract(discount);
            }
            order.setTotalAmount(total);
            orders.saveAndFlush(order);
        } catch (RuntimeException e) {
            log.warn("Order failed for user {}, rolling back {} reservations: {}", userId, reserved.size(), e.toString());
            for (int[] res : reserved) {
                try {
                    catalog.increaseStock(res[0], res[1]);
                } catch (RuntimeException ex) {
                    log.error("Could not return stock of product {} x{}: {}", res[0], res[1], ex.toString());
                }
            }
            throw e;
        }
        cart.getItems().clear();
        carts.save(cart);
        log.info("Order {} created for user {}, total {}", order.getOrderNumber(), userId, total);
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findMy(int userId) {
        return orders.findByUserIdOrderByOrderDateDesc(userId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findAll(int page, int size) {
        return orders.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "orderDate")))
                .map(this::toResponse).getContent();
    }

    @Transactional(readOnly = true)
    public OrderResponse findById(int id, CurrentUser user) {
        Order o = get(id);
        if (!o.getUserId().equals(user.id()) && !user.hasRole("admin", "manager"))
            throw ApiException.forbidden("This is not your order");
        return toResponse(o);
    }

    public OrderResponse changeStatus(int id, OrderStatus status) {
        Order o = get(id);
        o.setStatus(status);
        log.info("Order {} status -> {}", o.getOrderNumber(), status);
        return toResponse(orders.save(o));
    }

    public void delete(int id) {
        orders.delete(get(id));
    }

    private Order get(int id) {
        return orders.findById(id).orElseThrow(() -> ApiException.notFound("Order not found: " + id));
    }

    private OrderResponse toResponse(Order o) {
        List<OrderItemResponse> items = o.getItems().stream()
                .map(i -> new OrderItemResponse(i.getOrderItemId(), i.getProductId(), i.getProductName(),
                        i.getQuantity(), i.getUnitPrice(), i.getTotalPrice()))
                .toList();
        return new OrderResponse(o.getOrderId(), o.getOrderNumber(), o.getUserId(), o.getOrderDate(),
                o.getTotalAmount(), o.getPaymentMethod(), o.getDeliveryAddress(), o.getDeliveryPhone(),
                o.getStatus().name(),
                o.getDiscountAmount() == null ? BigDecimal.ZERO : o.getDiscountAmount(),
                o.getCouponCode(), items);
    }
}
