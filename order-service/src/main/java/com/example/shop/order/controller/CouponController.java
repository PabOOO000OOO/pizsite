package com.example.shop.order.controller;

import com.example.shop.common.CurrentUser;
import com.example.shop.order.dto.Dtos.*;
import com.example.shop.order.service.CouponService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/coupons")
@Tag(name = "Coupons", description = "Колесо удачи и купоны на скидку")
public class CouponController {
    private final CouponService service;

    public CouponController(CouponService service) { this.service = service; }

    @GetMapping("/status")
    @Operation(summary = "Можно ли сегодня крутить колесо + мои действующие купоны")
    public CouponStatus status(CurrentUser user) { return service.status(user.id()); }

    @PostMapping("/spin")
    @Operation(summary = "Крутить колесо (один раз в сутки)")
    public SpinResult spin(CurrentUser user) { return service.spin(user.id()); }
}
