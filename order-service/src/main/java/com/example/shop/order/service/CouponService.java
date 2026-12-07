package com.example.shop.order.service;

import com.example.shop.common.ApiException;
import com.example.shop.order.dto.Dtos.*;
import com.example.shop.order.model.Coupon;
import com.example.shop.order.model.SpinRecord;
import com.example.shop.order.repository.CouponRepository;
import com.example.shop.order.repository.SpinRecordRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/** Колесо удачи: одна попытка в сутки (по московскому времени), выигрыш - купон на скидку на 7 дней. */
@Service
@Transactional
public class CouponService {
    private static final Logger log = LoggerFactory.getLogger(CouponService.class);
    private static final ZoneId ZONE = ZoneId.of("Europe/Moscow");
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final CouponRepository coupons;
    private final SpinRecordRepository spins;
    private final SecureRandom random = new SecureRandom();

    public CouponService(CouponRepository coupons, SpinRecordRepository spins) {
        this.coupons = coupons;
        this.spins = spins;
    }

    @Transactional(readOnly = true)
    public CouponStatus status(int userId) {
        boolean canSpin = spins.findByUserId(userId)
                .map(r -> !today().equals(r.getLastSpinDate())).orElse(true);
        List<CouponResponse> active = coupons
                .findByUserIdAndUsedFalseAndExpiresAtAfterOrderByExpiresAtAsc(userId, LocalDateTime.now())
                .stream().map(this::toResponse).toList();
        return new CouponStatus(canSpin, active);
    }

    public SpinResult spin(int userId) {
        SpinRecord rec = spins.findByUserId(userId).orElseGet(() -> {
            SpinRecord r = new SpinRecord();
            r.setUserId(userId);
            return r;
        });
        if (today().equals(rec.getLastSpinDate()))
            throw ApiException.conflict("Сегодня вы уже крутили колесо. Приходите завтра!");
        rec.setLastSpinDate(today());
        spins.save(rec);

        int percent = roll();
        log.info("User {} spun the wheel: {}%", userId, percent);
        if (percent == 0) return new SpinResult(0, null);

        Coupon c = new Coupon();
        c.setUserId(userId);
        c.setDiscountPercent(percent);
        c.setCode(newCode());
        c.setExpiresAt(LocalDateTime.now().plusDays(7));
        return new SpinResult(percent, toResponse(coupons.save(c)));
    }

    /** Проверяет купон пользователя и помечает его использованным. Возвращает размер скидки в процентах. */
    public Coupon claim(int userId, String code) {
        Coupon c = coupons.findByCodeAndUserId(code.trim().toUpperCase(), userId)
                .orElseThrow(() -> ApiException.badRequest("Купон не найден"));
        if (c.isUsed() || coupons.markUsed(c.getCouponId()) == 0)
            throw ApiException.badRequest("Купон уже использован");
        if (c.getExpiresAt().isBefore(LocalDateTime.now()))
            throw ApiException.badRequest("Срок действия купона истёк");
        log.info("Coupon {} ({}%) used by user {}", c.getCode(), c.getDiscountPercent(), userId);
        return c;
    }

    /** Вероятности: ничего 45%, 5% - 25%, 10% - 18%, 15% - 9%, 20% - 3%. */
    private int roll() {
        int r = random.nextInt(100);
        if (r < 45) return 0;
        if (r < 70) return 5;
        if (r < 88) return 10;
        if (r < 97) return 15;
        return 20;
    }

    private String newCode() {
        StringBuilder sb = new StringBuilder("PIZZA-");
        for (int i = 0; i < 6; i++) sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        return sb.toString();
    }

    private LocalDate today() { return LocalDate.now(ZONE); }

    private CouponResponse toResponse(Coupon c) {
        return new CouponResponse(c.getCode(), c.getDiscountPercent(), c.getExpiresAt());
    }
}
