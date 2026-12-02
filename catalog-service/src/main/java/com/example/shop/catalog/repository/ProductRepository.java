package com.example.shop.catalog.repository;

import com.example.shop.catalog.model.Product;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Integer> {
    Slice<Product> findByCategoryCategoryId(Integer categoryId, Pageable pageable);

    boolean existsByCategoryCategoryId(Integer categoryId);

    boolean existsByProductName(String productName);

    /** Атомарное списание остатка: вернёт 0, если товара не хватает. */
    @Modifying(clearAutomatically = true)
    @Query("update Product p set p.stock = p.stock - :qty where p.productId = :id and p.stock >= :qty")
    int decreaseStock(@Param("id") Integer id, @Param("qty") int qty);

    @Modifying(clearAutomatically = true)
    @Query("update Product p set p.stock = p.stock + :qty where p.productId = :id")
    int increaseStock(@Param("id") Integer id, @Param("qty") int qty);
}
