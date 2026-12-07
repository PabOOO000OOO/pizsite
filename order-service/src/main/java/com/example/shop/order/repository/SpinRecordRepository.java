package com.example.shop.order.repository;

import com.example.shop.order.model.SpinRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpinRecordRepository extends JpaRepository<SpinRecord, Integer> {
    Optional<SpinRecord> findByUserId(Integer userId);
}
