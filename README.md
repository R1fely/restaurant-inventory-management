# Restaurant Inventory Management

Монолитный backend для управления складом ресторана, поставками, рецептурами и заказами.

## Технологии
- Java 21, Spring Boot 3.4
- Spring Web, Spring Data JPA, Bean Validation
- PostgreSQL 16, Flyway
- Maven, Docker Compose, GitHub Actions

## Архитектура
Запрос проходит через слои: `client → controller → service → repository → database`.

- **controller** — REST API и HTTP-контракты;
- **service** — бизнес-правила и транзакционные сценарии;
- **repository** — Spring Data JPA, запросы и блокировки;
- **entity** — JPA-модель предметной области;
- **api** — DTO и единая обработка ошибок.

Сервис не содержит SQL и не обращается к `JdbcTemplate`. Схема БД управляется миграциями Flyway, Hibernate работает в режиме `ddl-auto: validate`.

## Функциональность
- продукты и регистрация поставок;
- партии склада с датами годности;
- автоматический расчёт срока годности по нормативу продукта;
- просмотр остатков и партий с истекающим сроком;
- блюда и рецептуры;
- оформление заказов с проверкой ингредиентов;
- FEFO-списание;
- динамический стоп-лист и горячие предложения;
- журнал движений товаров;
- транзакционный откат при нехватке запасов;
- пессимистические блокировки партий для защиты от конкурентных заказов.

## Запуск
Требуются Docker и Docker Compose:
```bash
docker compose up --build
```
API: http://localhost:8080  
Health: http://localhost:8080/actuator/health

Остановка: `docker compose down`. Для удаления БД вместе с данными: `docker compose down -v`.

## API
| Метод | Endpoint | Назначение |
|---|---|---|
| POST | `/api/products` | Создать продукт |
| GET | `/api/products` | Список продуктов |
| POST | `/api/deliveries` | Принять поставку |
| POST | `/api/dishes` | Создать блюдо и рецептуру |
| POST | `/api/orders` | Оформить заказ |
| GET | `/api/stock` | Остатки |
| GET | `/api/stock/expiring?withinDays=7` | Истекающие партии |
| GET | `/api/stop-list` | Стоп-лист |
| GET | `/api/hot-offers` | Горячие предложения |
| GET | `/api/stock/movements` | Журнал движений |

## Проверки
GitHub Actions выполняет `mvn clean verify` на Java 21 и PostgreSQL 16. Интеграционные тесты покрывают валидацию, поставки, FEFO, rollback и конкурентное оформление заказов.
