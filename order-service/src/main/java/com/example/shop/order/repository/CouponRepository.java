package com.example.shop.order.repository;

import com.example.shop.order.model.Coupon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CouponRepository extends JpaRepository<Coupon, Integer> {
    Optional<Coupon> findByCodeAndUserId(String code, Integer userId);

    List<Coupon> findByUserIdAndUsedFalseAndExpiresAtAfterOrderByExpiresAtAsc(Integer userId, LocalDateTime now);

    /** Атомарно «гасит» купон: вернёт 0, если его уже использовали. */
    @Modifying(clearAutomatically = true)
    @Query("update Coupon c set c.used = true where c.couponId = :id and c.used = false")
    int markUsed(@Param("id") Integer id);
}
