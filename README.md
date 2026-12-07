# Microshop — сайт пиццерии «Supercalifragilisticexpialidocious» на микросервисах (Spring Cloud)

Монолит `8prakt` (Spring Boot + Thymeleaf) разделён на микросервисы. Стек: Java 17, Spring Boot 3.2.5, Spring Cloud 2023.0.1, PostgreSQL.

## Архитектура

```
                      ┌────────────────┐        ┌───────────────┐
   клиент ──────────► │  api-gateway   │◄──────►│ eureka-server │  :8761  (реестр сервисов)
   (Swagger / curl)   │  :8080         │        └───────▲───────┘
                      │ JWT + routes + │                │ регистрация
                      │ Circuit Breaker│        ┌───────┴───────┐
                      └───┬────┬───┬───┘        │ config-server │  :8888  (конфиги всех сервисов)
              lb://       │    │   │            └───────────────┘
        ┌─────────────────┘    │   └──────────────────┐
┌───────▼──────┐      ┌────────▼───────┐      ┌───────▼───────┐
│ user-service │      │ catalog-service│◄─────│ order-service │
│ :8081        │      │ :8082          │ Feign│ :8083         │
│ users_db     │      │ catalog_db     │ + CB │ orders_db     │
└──────────────┘      └────────────────┘      └───────────────┘
```

| Модуль | Порт | Назначение |
|---|---|---|
| `config-server` | 8888 | Spring Cloud Config (native, файлы в `config-server/src/main/resources/config`) |
| `eureka-server` | 8761 | Service Discovery |
| `api-gateway` | 8080 | Spring Cloud Gateway: маршруты, проверка JWT, Circuit Breaker, общий Swagger UI |
| `user-service` | 8081 | Регистрация, вход (выдача JWT), пользователи, роли |
| `catalog-service` | 8082 | Категории и товары, остатки на складе |
| `order-service` | 8083 | Корзина и заказы; ходит в catalog-service через Feign |
| `common` | — | Общий код: обработка ошибок, `CurrentUser`, логирование запросов, OpenAPI |

## Соответствие требованиям задания

| Требование | Где реализовано |
|---|---|
| ≥ 3 микросервиса | `user-service`, `catalog-service`, `order-service` |
| Spring Cloud Config | `config-server` + `config/*.yml`; клиенты подключаются через `spring.config.import=configserver:` |
| Eureka | `eureka-server`; все сервисы — Eureka-клиенты; шлюз и Feign используют `lb://имя-сервиса` |
| API Gateway | `api-gateway`, маршруты в `config/api-gateway.yml`, `JwtAuthFilter` |
| Circuit Breaker* | Шлюз: фильтр `CircuitBreaker` + `FallbackController`. order-service: Feign + Resilience4j + `CatalogClientFallbackFactory` |
| Мониторинг и логирование* | Actuator (`/actuator/health, metrics, prometheus, loggers`), логи в консоль и `logs/<service>.log`, сквозной `requestId` в каждой строке лога и между сервисами |
| API-документация* | springdoc-openapi в каждом сервисе (`/swagger-ui.html`) + общий Swagger UI на шлюзе: http://localhost:8080/swagger-ui.html |

## Что исправлено по сравнению с монолитом

* Убраны отключённый CSRF и дыры в авторизации REST: права проверяются по роли из JWT (`CurrentUser.requireRole`).
* REST больше не отдаёт JPA-сущности (хеш пароля, рекурсия связей) — только DTO.
* Деньги — `BigDecimal`, у товара есть остаток `stock`, списание атомарное (`update ... where stock >= qty`).
* У каждого сервиса своя БД; связи между сервисами — по ID (`userId`, `productId`), а не внешними ключами.
* Креды БД и JWT-секрет лежат в Config Server, а не в коде сервисов.

Вместо Thymeleaf-страниц — простой сайт на одной HTML-странице (`api-gateway/src/main/resources/static/index.html`), открывается на http://localhost:8080 и работает через REST API шлюза. Страницы: Акции (колесо удачи раз в день → купон на скидку, применяется в корзине; API `/api/coupons/*` в order-service), Главная (баннер, акции, популярное, кнопка регистрации в подвале), Меню, Корзина (только для вошедших), О нас (контакты и текст). Адрес и телефон в «О нас» — заглушки, замените на свои.

**Если база уже создавалась раньше**, при переходе на меню пиццерии сбросьте её: `docker compose down -v`, затем `docker compose up --build`.

## Запуск

### Вариант 1. Docker (рекомендуется)
```bash
docker compose up --build
```
Первый запуск долгий (сборка Maven). Сервисы сами перезапускаются, пока не поднимутся Config Server и Eureka.

### Вариант 2. Локально
Нужны JDK 17, Maven и PostgreSQL на `localhost:5432` (пользователь/пароль `postgres/postgres`):
```sql
CREATE DATABASE users_db; CREATE DATABASE catalog_db; CREATE DATABASE orders_db;
```
```bash
mvn clean package -DskipTests
# запускать по порядку, каждый в своём терминале:
java -jar config-server/target/config-server-1.0.0.jar
java -jar eureka-server/target/eureka-server-1.0.0.jar
java -jar user-service/target/user-service-1.0.0.jar
java -jar catalog-service/target/catalog-service-1.0.0.jar
java -jar order-service/target/order-service-1.0.0.jar
java -jar api-gateway/target/api-gateway-1.0.0.jar
```
Проверка: http://localhost:8761 — должны быть зарегистрированы `API-GATEWAY`, `USER-SERVICE`, `CATALOG-SERVICE`, `ORDER-SERVICE`.

## Тестовые пользователи
`admin / admin123`, `manager / manager123`, `user / user123` (создаются при первом запуске, см. `user-service.yml`, `app.seed`).

## Сценарий проверки (curl)
```bash
# 1. каталог — публичный
curl http://localhost:8080/api/products

# 2. вход
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"user","password":"user123"}' | python3 -c "import sys,json;print(json.load(sys.stdin)['token'])")

# 3. корзина и заказ
curl -X POST http://localhost:8080/api/cart/items -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"productId":1,"quantity":2}'
curl -X POST http://localhost:8080/api/orders -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"paymentMethod":"CARD","deliveryAddress":"Москва, Тверская 1","deliveryPhone":"+79990000000"}'
curl http://localhost:8080/api/orders/my -H "Authorization: Bearer $TOKEN"

# 4. без токена / с чужой ролью
curl -i http://localhost:8080/api/cart                       # 401
curl -i http://localhost:8080/api/users -H "Authorization: Bearer $TOKEN"   # 403
```

## Демонстрация Circuit Breaker
1. Остановите `catalog-service`.
2. `POST /api/cart/items` → после таймаута/ошибок order-service вернёт **503** «Catalog service is temporarily unavailable» (сработал fallback Feign). После ~5 неудачных вызовов цепь размыкается и ответ приходит мгновенно (`CallNotPermittedException`).
3. `GET /api/products` → шлюз вернёт **503** из `FallbackController`.
4. Состояние цепей: `http://localhost:8080/actuator/circuitbreakers`. Через 10 с цепь переходит в half-open, после запуска каталога — закрывается.

## Мониторинг и логи
* `http://localhost:8080/actuator/health` (+ `metrics`, `prometheus`, `gateway`, `circuitbreakers`); у каждого сервиса свой `/actuator/*` на его порту.
* Формат лога: `INFO [order-service,a1b2c3d4] ... POST /api/orders -> 201 (84 ms)`. Один и тот же `requestId` виден в логах шлюза, order-service и catalog-service.
* Уровни логирования можно менять на лету: `POST /actuator/loggers/com.example.shop` с `{"configuredLevel":"TRACE"}`.

## Ограничения (для обсуждения в отчёте)
* Заказ — не распределённая транзакция: используется компенсация (возврат остатков при сбое). Более надёжный вариант — Saga / брокер сообщений.
* Конфигурация в Config Server — `native` (в jar). Для продакшена — Git-репозиторий конфигов + шифрование секретов.
* Внутренние сервисы доверяют заголовкам `X-User-*` от шлюза, поэтому их порты нельзя открывать наружу (в `docker-compose` они не опубликованы).
* Автотестов нет.

## Оформление сайта
* Палитра: Hunyadi yellow `#E09F3E`, Auburn `#9E2A2B`, Dark slate gray `#335C67`, Vanilla `#FFF3B0` (фон страниц).
* Картинки лежат в `api-gateway/src/main/resources/static/img/`. Фото блюд подключаются по названию блюда (таблица `DISH` в `index.html`); блюдо без фото показывается с эмодзи категории.
* Главная: карусель акций (стрелки, точки, автопрокрутка). Меню: клик по блюду открывает карточку (половина фото + плашка с составом и ценой).
* Акции: колесо удачи и 9 акций, среди них коллаборация с «Пять ночей с Фредди» (ведёт на страницу `#merch` с двумя брелками) и «Южный парк» с пометкой «СКОРО». Мерч — отдельная категория «Мерч» в каталоге, добавляется автоматически при старте catalog-service и покупается через обычную корзину.
* О нас: карта Leaflet + OpenStreetMap; адрес «Москва, Веерная улица, 30к6» ищется геокодером Nominatim прямо в браузере (ключи не нужны), плюс кнопки Яндекс Карты / Google Maps / 2ГИС.
* Фон всех страниц — фото дайнера (`img/bg-diner.webp`, второй вариант лежит рядом: `img/bg-diner2.webp`) под светлой плёнкой; меняется в CSS у `body`.
