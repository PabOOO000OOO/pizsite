package com.example.shop.catalog.config;

import com.example.shop.catalog.model.Category;
import com.example.shop.catalog.model.Product;
import com.example.shop.catalog.repository.CategoryRepository;
import com.example.shop.catalog.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Демо-данные меню пиццерии (только если таблицы пусты и app.seed.enabled=true). */
@Component
public class DataInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final CategoryRepository categories;
    private final ProductRepository products;
    @Value("${app.seed.enabled:false}") private boolean enabled;

    public DataInitializer(CategoryRepository categories, ProductRepository products) {
        this.categories = categories;
        this.products = products;
    }

    @Override
    public void run(String... args) {
        if (!enabled) return;
        if (categories.count() == 0) seedMenu();
        seedMerch();   // выполняется и на уже существующей базе (добавит, только если мерча ещё нет)
    }

    private void seedMenu() {
        Category pizza = categories.save(new Category("Пицца", true));
        Category snacks = categories.save(new Category("Закуски", true));
        Category drinks = categories.save(new Category("Напитки", true));
        Category desserts = categories.save(new Category("Десерты", true));
        add("Маргарита", "Томатный соус, свежие томаты, моцарелла, орегано. 30 см", "450.00", 100, pizza, true);
        add("Пепперони", "Пикантная пепперони, моцарелла, томатный соус. 30 см", "550.00", 100, pizza, true);
        add("Четыре сыра", "Моцарелла, чеддер, сливочный соус. 30 см", "620.00", 100, pizza, true);
        add("Гавайская", "Куриное филе, ананас, моцарелла, сливочный соус. 30 см", "540.00", 100, pizza, false);
        add("Мясная", "Пепперони, салями, говядина, ветчина, моцарелла. 30 см", "650.00", 100, pizza, false);
        add("Вегетарианская", "Шампиньоны, болгарский перец, томаты, красный лук, брынза, моцарелла. 30 см", "520.00", 100, pizza, false);
        add("Картофель фри", "Порция 150 г", "150.00", 100, snacks, false);
        add("Куриные наггетсы", "9 штук с соусом на выбор", "280.00", 100, snacks, true);
        add("Coca-Cola 0.5 л", "Газированный напиток", "120.00", 200, drinks, false);
        add("Лимонад домашний 0.4 л", "Лимон, мята, лёд, голубой сироп", "180.00", 100, drinks, false);
        add("Чизкейк", "Сливочный сыр, песочная основа", "260.00", 50, desserts, false);
        add("Тирамису", "Маскарпоне, савоярди, кофе", "290.00", 50, desserts, false);
        log.info("Demo menu created");
    }

    /** Мерч коллаборации с «Пять ночей с Фредди»: отдельная категория, на сайте показывается на странице «Мерч». */
    private void seedMerch() {
        Category merch = categories.findFirstByCategoryName("Мерч")
                .orElseGet(() -> categories.save(new Category("Мерч", true)));
        if (!products.existsByProductName("Брелок «Бонни»"))
            add("Брелок «Бонни»", "Силиконовый брелок с ремешком и гитарой. Коллаборация с Five Nights at Freddy's", "390.00", 30, merch, false);
        if (!products.existsByProductName("Брелок «Фредди с шариком»"))
            add("Брелок «Фредди с шариком»", "Мини-фигурка Funko на карабине. Коллаборация с Five Nights at Freddy's", "490.00", 30, merch, false);
    }

    private void add(String name, String description, String price, int stock, Category category, boolean popular) {
        Product p = new Product();
        p.setProductName(name);
        p.setDescription(description);
        p.setPrice(new BigDecimal(price));
        p.setStock(stock);
        p.setCategory(category);
        p.setPopular(popular);
        products.save(p);
    }
}
