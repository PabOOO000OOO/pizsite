package com.example.shop.order.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Когда пользователь в последний раз крутил колесо (одна попытка в сутки). */
@Entity
@Table(name = "spin_record")
@Getter @Setter @NoArgsConstructor
public class SpinRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true)
    private Integer userId;

    private LocalDate lastSpinDate;
}
