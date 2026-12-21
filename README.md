# Storage Rental App

Сервис аренды кладовок: **backend** на Spring Boot + **мобильный клиент** на React Native + **веб-панель администратора** (Thymeleaf).

## Стек

### Backend
- **Java 17**, **Spring Boot 3.x**
- **Spring Security** + **JWT** (аутентификация)
- **Spring Data JPA** + Hibernate
- **PostgreSQL 15** (основная БД)
- **Redis 7** (кэш, pub/sub для WebSocket)
- **WebSocket** (горизонтальное масштабирование через Redis Pub/Sub)
- **Thymeleaf** (веб-админка)
- **Swagger / OpenAPI 3**
- **BCrypt** (хеширование паролей)
- **Maven**

### Frontend
- **React Native**
- **TypeScript**
- **React Navigation**
- **AsyncStorage** (хранение JWT)

### Инфраструктура
- **Docker**, **Docker Compose**
- **Nginx** (reverse proxy, rate limit, статика `/uploads/**`)
- **Makefile**

### Тестирование
- **JUnit 5** + **Mockito** + **AssertJ**
- **Allure** (отчёты)
- **JaCoCo** (покрытие кода)
- **MockMvc** (controller-тесты)

## Быстрый старт

### Требования
- Docker + Docker Compose
- Make (опционально)
- Node.js 18+ и JDK 17 — для локальной разработки без Docker

### 1. Настроить окружение

```bash
cp .env.example .env
```

Заполнить `.env`:

```env
# Database
POSTGRES_DB=storage_rental
POSTGRES_USER=storage
POSTGRES_PASSWORD=storage_secret

# Redis
REDIS_PORT=6379

# JWT
JWT_SECRET=<base64-строка от 32+ байт>
JWT_EXPIRATION=86400000

# Admin (создаётся при первом старте)
ADMIN_DEFAULT_USERNAME=admin
ADMIN_DEFAULT_PASSWORD=admin_secret

# pgAdmin
PGADMIN_DEFAULT_EMAIL=admin@example.com
PGADMIN_DEFAULT_PASSWORD=pgadmin_secret
```

### 2. Запустить dev

```bash
make up
# или
docker compose up -d --build
```

Первый старт — 30–60 сек (Spring Boot поднимается, Hibernate создаёт таблицы, `AdminDataInitializer` создаёт админа).

### 3. Проверить

```bash
curl http://localhost:8067/api/v1/storage/available
curl -I http://localhost:8067/admin-login
```

**Доступы:**

| Что        | URL                                     |
|------------|-----------------------------------------|
| API        | `http://localhost:8067/api/v1/...`      |
| Swagger UI | `http://localhost:8067/swagger-ui.html` |
| Админка    | `http://localhost:8067/admin-login`     |
| pgAdmin    | `http://localhost:5050`                 |
| WebSocket  | `ws://localhost:8067/ws?token=<JWT>`    |

Логин/пароль админа — из `.env`: `ADMIN_DEFAULT_USERNAME` / `ADMIN_DEFAULT_PASSWORD`.

### 4. Запустить мобильное приложение

```bash
cd frontend
npm install

make mobile-start

make mobile-android
```

Убедиться, что `frontend/src/config/constants.ts` → `API_BASE_URL` указывает на правильный хост:
- iOS-симулятор: `http://localhost:8067/api/v1`
- Android-эмулятор: `http://10.0.2.2:8067/api/v1`
- Реальное устройство: `http://<IP_машины>:8067/api/v1`

### 5. Запустить prod

```bash
docker compose -f docker-compose.yaml -f docker-compose.prod.yml up -d --build
```

Отличия prod:
- Nginx на **порту 80** (переопределяется `NGINX_PORT`)
- Rate limit на `/api/v1/clients/login` (5/мин), кэш `/uploads/**`, security headers
- `backend`, `postgres`, `redis` **не торчат наружу** — только внутри `storage-network`
- `pgadmin` — в профиле `admin` (не запускается по умолчанию)

Подробнее — [`infra/nginx/README.md`](infra/nginx/README.md).

## Команды (Makefile)

```bash
make help            
```

### Docker
| Команда             | Что делает                            |
|---------------------|---------------------------------------|
| `make up`           | Запустить все контейнеры в фоне       |
| `make down`         | Остановить все контейнеры             |
| `make restart`      | Перезапустить (`down` + `up`)         |
| `make build`        | Пересобрать образы и запустить        |
| `make logs`         | Логи всех сервисов (follow)           |
| `make logs-backend` | Логи только backend                   |
| `make ps`           | Статус контейнеров                    |
| `make redis-cli`    | Зайти в `redis-cli` внутри контейнера |

### Мобилка
| Команда               | Что делает                  |
|-----------------------|-----------------------------|
| `make mobile-start`   | Запустить Metro Bundler     |
| `make mobile-android` | Собрать и запустить Android |
| `make clean`          | Очистить кэш Gradle         |

### Форматирование и проверки
| Команда             | Что делает                                                |
|---------------------|-----------------------------------------------------------|
| `make format`       | Форматировать всё (frontend + backend)                    |
| `make format-front` | Prettier для frontend                                     |
| `make format-back`  | Spotless для backend                                      |
| `make check-front`  | Prettier + TypeScript (без изменений)                     |
| `make check-back`   | Spotless check                                            |
| `make check`        | **check-front + check-back + test-back** — перед коммитом |
| `make pre-commit`   | **format + check + test-back-coverage** — полный прогон   |

### Тесты и отчёты
| Команда                   | Что делает                                       |
|---------------------------|--------------------------------------------------|
| `make test`               | Все тесты (сейчас — backend)                     |
| `make test-back`          | JUnit + JaCoCo + Allure-results (`clean verify`) |
| `make test-back-fast`     | Тесты без `clean` (быстрее)                      |
| `make test-back-serve`    | Тесты + **открыть Allure-отчёт** в браузере      |
| `make test-back-report`   | Сгенерировать статический Allure-отчёт           |
| `make test-back-coverage` | Открыть JaCoCo-отчёт в браузере                  |
| `make coverage`           | Тесты + открыть покрытие                         |
| `make clean-reports`      | Удалить сгенерированные отчёты                   |

## Структура проекта

```
storage-rental-app/
├── backend/                 # Spring Boot приложение
│   ├── src/main/java/com/storage/rental/
│   │   ├── config/          # Security, Redis, WebSocket, OpenAPI, ...
│   │   ├── controller/      # REST + Thymeleaf (AdminController)
│   │   ├── dto/             # Request/Response DTO (records)
│   │   ├── entity/          # JPA-сущности (Address, StorageUnit, Request, ...)
│   │   ├── repository/      # Spring Data репозитории
│   │   ├── service/         # Бизнес-логика
│   │   └── websocket/       # WebSocket handler + Redis subscriber
│   ├── src/main/resources/
│   │   ├── templates/admin/ # Thymeleaf-шаблоны админки
│   │   └── application.properties
│   ├── src/test/java/       # JUnit-тесты (100% покрытие)
│   ├── Dockerfile
│   └── pom.xml
│
├── frontend/                # React Native (TypeScript)
│   ├── src/
│   │   ├── screens/         # Home, Booking, Bookings, Profile, ...
│   │   ├── services/        # api.ts, websocket.ts
│   │   ├── components/
│   │   ├── navigation/
│   │   └── config/
│   └── package.json
│
├── infra/nginx/             # Reverse proxy
│   ├── conf.d-dev/          # HTTP, порт 8067, без rate limit
│   ├── conf.d-prod/         # HTTP, порт 80, rate limit + кэш
│   └── README.md
│
├── docker-compose.yaml          # Dev (базовый)
├── docker-compose.prod.yml      # Prod-override
├── Makefile
├── .env.example
└── README.md
```

## API

### Клиентское API (`/api/v1`)

| Метод  | Путь                   | Описание                       | Auth |
|--------|------------------------|--------------------------------|------|
| `POST` | `/clients`             | Регистрация                    | —    |
| `POST` | `/clients/login`       | Вход (возвращает JWT)          | —    |
| `GET`  | `/clients/me`          | Текущий профиль                | JWT  |
| `PUT`  | `/clients/profile`     | Обновление ФИО/email           | JWT  |
| `GET`  | `/storage/available`   | Витрина (опубликованные юниты) | —    |
| `GET`  | `/storage/units/{id}`  | Детали юнита                   | —    |
| `POST` | `/storage/requests`    | Создать заявку на аренду       | JWT  |
| `GET`  | `/storage/my-requests` | Мои заявки                     | JWT  |

**Сумма аренды** рассчитывается **на сервере**: 
`Tariff.monthlyPrice × months` по тарифу текущего месяца. 
Клиент `totalAmount` не передаёт — получает рассчитанную сумму в `MyRequestDto`.

### WebSocket

```
ws://<host>:8067/ws?token=<JWT>
```

События (через Redis Pub/Sub → все инстансы):
- `CONNECTED` — при подключении
- `STORAGE_UPDATE` — витрина обновилась (broadcast)
- `REQUEST_STATUS_CHANGED` — статус заявки изменился (персонально)

### Админка (Thymeleaf)

| Путь                  | Раздел                                       |
|-----------------------|----------------------------------------------|
| `/admin-login`        | Вход (form-login, `ROLE_ADMIN`)              |
| `/admin/requests`     | Заявки (список, детали, approve/reject)      |
| `/admin/units`        | Кладовки                                     |
| `/admin/addresses`    | Адреса                                       |
| `/admin/tariffs`      | Тарифы                                       |
| `/admin/clients`      | Клиенты                                      |
| `/admin/agreements`   | Договоры                                     |
| `/admin/payments`     | Платежи                                      |
| `/admin/dictionaries` | Справочники (периоды, каналы, статусы, типы) |

Полное описание — в Swagger UI: `http://localhost:8067/swagger-ui.html`.
