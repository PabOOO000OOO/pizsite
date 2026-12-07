package com.example.shop.catalog.service;

import com.example.shop.common.ApiException;
import com.example.shop.catalog.dto.Dtos.*;
import com.example.shop.catalog.model.Category;
import com.example.shop.catalog.model.Product;
import com.example.shop.catalog.repository.CategoryRepository;
import com.example.shop.catalog.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CatalogService {
    private static final Logger log = LoggerFactory.getLogger(CatalogService.class);

    private final CategoryRepository categories;
    private final ProductRepository products;

    public CatalogService(CategoryRepository categories, ProductRepository products) {
        this.categories = categories;
        this.products = products;
    }

    // ---------- категории ----------
    @Transactional(readOnly = true)
    public List<CategoryResponse> findCategories() {
        return categories.findAll().stream().map(CategoryResponse::of).toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse findCategory(int id) {
        return CategoryResponse.of(getCategory(id));
    }

    public CategoryResponse createCategory(CategoryRequest r) {
        return CategoryResponse.of(categories.save(new Category(r.categoryName(), r.active())));
    }

    public CategoryResponse updateCategory(int id, CategoryRequest r) {
        Category c = getCategory(id);
        c.setCategoryName(r.categoryName());
        c.setActive(r.active());
        return CategoryResponse.of(categories.save(c));
    }

    public void deleteCategory(int id) {
        Category c = getCategory(id);
        if (products.existsByCategoryCategoryId(id)) throw ApiException.conflict("Category contains products");
        categories.delete(c);
    }

    // ---------- товары ----------
    @Transactional(readOnly = true)
    public List<ProductResponse> findProducts(Integer categoryId, int page, int size) {
        var pageable = PageRequest.of(page, size);
        var slice = categoryId == null ? products.findAll(pageable) : products.findByCategoryCategoryId(categoryId, pageable);
        return slice.map(ProductResponse::of).getContent();
    }

    @Transactional(readOnly = true)
    public ProductResponse findProduct(int id) {
        return ProductResponse.of(getProduct(id));
    }

    public ProductResponse createProduct(ProductRequest r) {
        Product p = new Product();
        apply(p, r);
        log.info("Product created: {}", r.productName());
        return ProductResponse.of(products.save(p));
    }

    public ProductResponse updateProduct(int id, ProductRequest r) {
        Product p = getProduct(id);
        apply(p, r);
        return ProductResponse.of(products.save(p));
    }

    public void deleteProduct(int id) {
        products.delete(getProduct(id));
    }

    /** Используется order-service (через Feign). */
    public void decreaseStock(int id, int qty) {
        getProduct(id);
        if (qty <= 0) throw ApiException.badRequest("quantity must be > 0");
        if (products.decreaseStock(id, qty) == 0) {
            throw ApiException.conflict("Not enough stock for product " + id);
        }
        log.info("Stock of product {} decreased by {}", id, qty);
    }

    public void increaseStock(int id, int qty) {
        getProduct(id);
        if (qty <= 0) throw ApiException.badRequest("quantity must be > 0");
        products.increaseStock(id, qty);
        log.info("Stock of product {} increased by {}", id, qty);
    }

    private void apply(Product p, ProductRequest r) {
        p.setProductName(r.productName());
        p.setDescription(r.description());
        p.setPrice(r.price());
        p.setStock(r.stock());
        p.setPopular(Boolean.TRUE.equals(r.popular()));
        p.setCategory(r.categoryId() == null ? null : getCategory(r.categoryId()));
    }

    private Product getProduct(int id) {
        return products.findById(id).orElseThrow(() -> ApiException.notFound("Product not found: " + id));
    }

    private Category getCategory(int id) {
        return categories.findById(id).orElseThrow(() -> ApiException.notFound("Category not found: " + id));
    }
}
