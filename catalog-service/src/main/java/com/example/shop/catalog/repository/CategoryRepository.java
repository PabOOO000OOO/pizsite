package com.example.shop.catalog.repository;

import com.example.shop.catalog.model.Category;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Integer> {
    java.util.Optional<Category> findFirstByCategoryName(String categoryName);
}
