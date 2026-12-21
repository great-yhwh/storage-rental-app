# Code Review: storage-rental-app (backend)

> Документ подготовлен по результатам прохода по всему backend-коду:
> entity → dto → repository → service → config → websocket → controller.
>
> **Цель:** зафиксировать критичные находки, дать рекомендации по исправлению
> и приоритизировать работу. Не является заменой тикетам — скорее «карта»
> для планирования.

## Содержание

- [Как читать документ](#как-читать-документ)
- [Сводная таблица находок](#сводная-таблица-находок)
- [Критичные находки (P0)](#критичные-находки-p0)
- [Высокий приоритет (P1)](#высокий-приоритет-p1)
- [Средний приоритет (P2)](#средний-приоритет-p2)
- [Низкий приоритет (P3)](#низкий-приоритет-p3)
- [Системные замечания (паттерны)](#системные-замечания-паттерны)
- [Что сделано хорошо](#что-сделано-хорошо)
- [Рекомендуемый план работ](#рекомендуемый-план-работ)

---

## Как читать документ

**Приоритеты:**

| Приоритет | Что означает |
|-----------|--------------|
| **P0** | Безопасность / утечка данных / полная неработоспособность функции. Чинить немедленно. |
| **P1** | Ломает функциональность или приводит к частичным состояниям / 500 на штатных сценариях. Чинить в ближайшем спринте. |
| **P2** | Ухудшает UX, производительность, поддерживаемость. Чинить по возможности. |
| **P3** | Стилистика, косметика, «на будущее». |

**Каждая находка содержит:**
- Где (класс / метод)
- Что не так
- Почему это плохо (последствия)
- Как чинить (с сниппетом, где уместно)

---

## Сводная таблица находок

| # | P | Где | Суть |
|---|:-:|-----|------|
| 1 | P0 | `StorageService.createRentalRequest` | `totalAmount` от клиента сохраняется как есть |
| 2 | P0 | `FileStorageService.deleteFile` | Path traversal — нет нормализации пути |
| 3 | P0 | `ClientService.getById` | BCrypt-хеш пароля попадает в Redis-кэш |
| 4 | P0 | `RedisConfig` + `RedisWsPublisher` | Несовпадение сериализаторов → WS-события не доставляются |
| 5 | P0 | `RedisConfig` + `StorageService` | `StringRedisSerializer` ломает кэш `List<...>` → кэш не работает |
| 6 | P0 | `ClientController` | `Map.of` с `null` → NPE → 500 |
| 7 | P1 | `SecurityConfig` + `JwtAuthenticationFilter` | API-цепочка без проверки ролей, authorities пустые |
| 8 | P1 | `SecurityConfig` | CSRF отключён в admin-цепочке (form-login + сессия) |
| 9 | P1 | `SecurityConfig` | `/api/v1/storage/units/**` в `permitAll` — все HTTP-методы |
| 10 | P1 | `StorageController.getUnitById` | Нет проверки `isPublished` — скрытые юниты доступны публично |
| 11 | P1 | `StorageService.createRentalRequest` | Нет проверки «юнит свободен/опубликован» |
| 12 | P1 | `StorageService` | WS-событие публикуется внутри транзакции (до коммита) |
| 13 | P1 | `AdminController` | `redisTemplate.delete(...)` без `try/catch` → 500 после записи в БД |
| 14 | P1 | `AdminController` | Нет `@Transactional` — частичные состояния |
| 15 | P1 | `AdminController` / `StorageController` | `orElseThrow()` / `RuntimeException` → 500, нет `@ControllerAdvice` |
| 16 | P1 | `ClientController.login` | User enumeration (разные сообщения) |
| 17 | P1 | `JwtAuthenticationFilter` | Двойная регистрация фильтра |
| 18 | P1 | `WebSocketAuthInterceptor` | Токен в query-параметре — утечка через логи |
| 19 | P2 | `AdminController.getAddressDetail` | Фильтрация в памяти (O(N) юнитов) |
| 20 | P2 | `RedisSessionService.getOnlineUsers` | `KEYS` вместо `SCAN` |
| 21 | P2 | `StorageUnit` / `Address` | `EAGER`-связи → N+1 и тяжёлые запросы |
| 22 | P2 | `StorageWebSocketHandler` | Одна сессия на телефон (мультисессия не поддерживается) |
| 23 | P2 | `WebSocketConfig` | `setAllowedOrigins("*")` — широко открыто |
| 24 | P2 | `SecurityConfig` | CORS: `allowedOriginPatterns("*")` + `allowCredentials(true)` |
| 25 | P2 | `SecurityConfig` | Нет `exceptionHandling` — 403 вместо 401 для API |
| 26 | P2 | `ClientController` / `StorageController` | Возвращают сущности целиком вместо DTO |
| 27 | P2 | `AdminController.approveRequest` / `rejectRequest` | Fallback-статус без проверки → несогласованное состояние |
| 28 | P2 | `AdminController.updateRequest` | Тихий no-op при невалидном статусе |
| 29 | P2 | `AdminController.deleteMedia` / `deleteAddressMedia` | Два шага без транзакции |
| 30 | P2 | `ClientController` | Разнобой в наборе полей ответа |
| 31 | P2 | `ClientController.login` | Нет rate limiting |
| 32 | P2 | `OpenApiConfig` | Security scheme (JWT) не настроена |
| 33 | P2 | `AdminDataInitializer` | Пароль из `application.properties` |
| 34 | P2 | `AdminDataInitializer` | Гонка при кластере |
| 35 | P2 | `JwtAuthenticationFilter` | `extractClientId` без `try/catch` |
| 36 | P2 | Все DTO | Нет Bean Validation аннотаций |
| 37 | P2 | `StorageUnitRepository` / `RequestRepository` | Нет пагинации |
| 38 | P2 | `ClientService.authenticate` | Нет логирования неудачных попыток |
| 39 | P2 | `RedisWsPublisher` | Свой `ObjectMapper`, ошибки проглатываются |
| 40 | P3 | `WebSocketAuthInterceptor` | `extractPhone` до `isTokenValid` — лишний парсинг |
| 41 | P3 | `WebMvcConfig` | CORS дублируется с `SecurityConfig` |
| 42 | P3 | `WebMvcConfig` | Два `ResourceLocation` для одного хендлера |
| 43 | P3 | `AdminController` | `@Controller` без `@RequestMapping` на классе |
| 44 | P3 | `AdminController.saveUnit` / `saveAddress` | Нет валидации `area`/`street`/`number` |
| 45 | P3 | `Request` | Нет `@PrePersist` для `createdAt` |
| 46 | P3 | `Request` | Нет `removeProperty` |
| 47 | P3 | `Agreement` / `Payment` / `PaymentDetail` | Нет репозиториев |
| 48 | P3 | `RequestStatus.code` / `RequestType.code` | Нет уникальности в БД |
| 49 | P3 | `Agreement.status` / `Payment.status` / `Payment.paymentType` / `PaymentDetail.detailType` | Свободные строки без справочников |
| 50 | P3 | `Payment.amount` / `Tariff.monthlyPrice` | `Integer` для денег |
| 51 | P3 | `StorageUnit.isPublished` | `Boolean` vs `boolean` (разнобой с `AdminUser.active`) |
| 52 | P3 | `AddressMedia` / `StorageUnitMedia` | Нет `sortOrder`, нет `equals`/`hashCode` |
| 53 | P3 | `WsMessageDto` | `data` — `Object`, нет договорённости «тип → формат» |
| 54 | P3 | `WsMessageDto` | `Serializable` без `serialVersionUID` |
| 55 | P3 | `MyRequestDto.imageUrl` | «Первое медиа» неявно |
| 56 | P3 | `RedisSessionService` | TTL 24 часа не продлевается |
| 57 | P3 | `SecurityConfig` | `defaultSuccessUrl(..., true)` — форсированный редирект |
| 58 | P3 | `PasswordConfig` | `BCryptPasswordEncoder` без `DelegatingPasswordEncoder` |
| 59 | P3 | `StorageUnit` / `Address` | `@JsonIgnoreProperties` + циклы в JSON |
| 60 | P3 | `Payment.paymentDetail` | `@ManyToOne`, не `@OneToOne` — очистка реквизитов |

---

## Критичные находки (P0)

### 1. `StorageService.createRentalRequest`: `totalAmount` от клиента сохраняется как есть

**Где:** `service/StorageService.java`, метод `createRentalRequest`.

**Что не так:**

```java
request.addProperty("totalAmount", String.valueOf(dto.totalAmount()));
```

Сумма приходит из `RentalRequestDto.totalAmount` (тело запроса) и **сохраняется без пересчёта**.

**Почему плохо:**

Клиент может подставить любую сумму — от нуля до миллиона. Это прямая дыра в безопасности: заявка уйдёт в БД с «правильной» суммой, а админ/платёжный шлюз не пересчитает.

**Как чинить:**

1. Сумма должна считаться на сервере:
    - найти `Tariff` для юнита/периода;
    - умножить `monthlyPrice × months`;
    - учесть сезонность (`Period`) и скидки.
2. Поле `totalAmount` в `RentalRequestDto` **убрать** (или оставить только для отображения, но игнорировать).
3. В `createRentalRequest`:

```java
// было: request.addProperty("totalAmount", String.valueOf(dto.totalAmount()));
BigDecimal total = tariffService.calculateTotal(unit, dto.months());
request.addProperty("totalAmount", total.toPlainString());
```

> Если переходить на `BigDecimal` — см. находку #50.

---

### ~~2. `FileStorageService.deleteFile`: path traversal~~ ЗАКРЫТО 2026-12-21

**Где:** `service/FileStorageService.java`, метод `deleteFile`.

**Что не так:**

```java
if (fileUrl == null || !fileUrl.startsWith("/uploads/")) {
    return;
}
String relativePath = fileUrl.replaceFirst("^/uploads/", "");
Path filePath = rootDir.resolve(relativePath);
Files.deleteIfExists(filePath);
```

Проверка `startsWith("/uploads/")` **не нормализует путь**. Строка `/uploads/../../etc/passwd` проходит проверку, а `rootDir.resolve("../../etc/passwd")` выходит за пределы `uploads/`.

**Почему плохо:**

Если `fileUrl` приходит из внешнего источника (например, админ-форма, импорт, будущее API) — можно удалить чужой файл.

**Как чинить:**

```java
public void deleteFile(String fileUrl) {
    if (fileUrl == null || !fileUrl.startsWith("/uploads/")) {
        return;
    }
    String relativePath = fileUrl.substring("/uploads/".length());
    try {
        Path root = rootDir.toAbsolutePath().normalize();
        Path target = root.resolve(relativePath).normalize();
        if (!target.startsWith(root)) {
            return; // попытка выйти за пределы uploads/
        }
        Files.deleteIfExists(target);
    } catch (IOException ignored) {
    }
}
```

Плюс — отдельно — стоит валидировать `fileUrl` при записи (whitelist расширений).

---

### ~~3. `ClientService.getById`: BCrypt-хеш пароля попадает в Redis-кэш~~ ЗАКРЫТО 2026-12-21

**Где:** `service/ClientService.java`, метод `getById`.

**Что не так:**

```java
String json = objectMapper.writeValueAsString(client);
redisTemplate.opsForValue().set(cacheKey, json, Duration.ofHours(24));
```

`Client` сериализуется целиком, включая поле `password` (BCrypt-хеш).

**Почему плохо:**

- Хеш пароля попадает в Redis — открытый текст в JSON.
- Кто угодно с доступом к Redis (или к дампу Redis) получает хеши паролей.
- Хеш — это «отложенный пароль»: при слабом пароле его можно подобрать.

**Как чинить:**

Вариант 1 (минимальный): исключить `password` из JSON:

```java
// в Client
@JsonIgnore
public String getPassword() { ... }
```

Вариант 2 (правильный): кэшировать не сущность, а DTO профиля без `password`:

```java
public ClientProfileDto getById(Long clientId) {
    // ... get from cache or DB, map to DTO
}
```

Рекомендую вариант 2 — заодно снимает проблему с `EAGER`-связями в будущем.

---

### ~~4. `RedisConfig` + `RedisWsPublisher`: WS-события через Redis не доставляются~~ ✅ 2026-12-21

**Где:** `config/RedisConfig.java`, `service/RedisWsPublisher.java`.

**Что не так:**

- `RedisWsPublisher` сериализует сообщение в JSON-строку и шлёт через `redisTemplate.convertAndSend(topic, json)`.
- `RedisTemplate` настроен на `StringRedisSerializer` — сообщение уходит как строка.
- `MessageListenerAdapter` (в `RedisConfig.messageListener(...)`) **по умолчанию** использует `JdkSerializationRedisSerializer` для разбора входящих байт.
- JDK-десериализация на plain JSON падает с `SerializationException` **до** вызова `RedisWebSocketSubscriber.onMessage`.
- `onMessage` **не вызывается** → WS-события через Redis **не доставляются**.

**Почему плохо:**

Вся схема горизонтального масштабирования WebSocket (публикация через Redis Pub/Sub → доставка на всех инстансах) **не работает**. События типа `STORAGE_UPDATE` / `REQUEST_STATUS_CHANGED`, отправленные через `wsPublisher`, до клиентов не доходят (кроме `CONNECTED` в `afterConnectionEstablished` — он шлётся напрямую).

**Как чинить:**

Вариант 1 (минимальный): задать адаптеру string-сериализатор:

```java
@Bean
public MessageListenerAdapter messageListener(RedisWebSocketSubscriber subscriber) {
    MessageListenerAdapter adapter = new MessageListenerAdapter(subscriber, "onMessage");
    adapter.setSerializer(new StringRedisSerializer());
    return adapter;
}
```

Вариант 2 (правильный): заменить `MessageListenerAdapter` на `MessageListener`, читающий байты явно:

```java
@Bean
public MessageListener messageListener(RedisWebSocketSubscriber subscriber) {
    return (message, pattern) ->
        subscriber.onMessage(new String(message.getBody(), StandardCharsets.UTF_8));
}
```

И регистрировать в `RedisMessageListenerContainer`:

```java
container.addMessageListener(messageListener, wsTopic);
```

---

### ~~5. `RedisConfig` + `StorageService`: кэш `List<...>` не работает~~ ✅ 2026-12-21
**Где:** `config/RedisConfig.java`, `service/StorageService.java` (методы `getAvailableUnits`, `getMyRequests`).

**Что не так:**

- `RedisConfig` настроен на `StringRedisSerializer` для значений.
- `StorageService` пытается положить в Redis `List<StorageUnit>` / `List<MyRequestDto>` через `opsForValue().set(...)`.
- `StringRedisSerializer` не умеет сериализовать `List` — бросает `ClassCastException`.
- В `StorageService` все операции с Redis обёрнуты в `try/catch` — исключение проглатывается, пишется `warn` в лог.
- **Кэш молча не работает** — каждый вызов `getAvailableUnits` / `getMyRequests` идёт в БД.

Дополнительно: `StorageUnit` **не реализует `Serializable`**, а `MyRequestDto` — record (тоже не `Serializable`). Если бы даже сериализатор был JDK — упало бы.

**Почему плохо:**

- Производительность: витрина и список заявок бьют в БД на каждый запрос.
- Разработчик думает, что кэш есть, — а его нет.
- Логи засоряются warning'ами.

**Как чинить:**

Вариант 1 (минимальный, соответствует текущему стилю проекта): в `StorageService` сериализовать через `ObjectMapper` явно (как уже сделано в `ClientService.getById`):

```java
private static final TypeReference<List<StorageUnit>> UNIT_LIST_TYPE = new TypeReference<>() {};
private static final TypeReference<List<MyRequestDto>> MY_REQUEST_LIST_TYPE = new TypeReference<>() {};

// чтение
String cached = redisTemplate.opsForValue().get(CACHE_AVAILABLE_UNITS).toString();
List<StorageUnit> units = objectMapper.readValue(cached, UNIT_LIST_TYPE);

// запись
redisTemplate.opsForValue().set(
    CACHE_AVAILABLE_UNITS,
    objectMapper.writeValueAsString(units),
    Duration.ofHours(1));
```

⚠️ Но `StorageUnit` с `EAGER`-связями (`address` → медиа, `media`) при JSON-сериализации уйдёт в Redis целиком — тяжело и с риском циклов. Лучше кэшировать DTO.

Вариант 2 (правильный): перевести `RedisTemplate` на `GenericJackson2JsonRedisSerializer` и кэшировать DTO. Осторожно: с `EAGER`-сущностями JPA Jackson может упасть на циклах — нужны DTO.

Вариант 3 (если кэш пока не нужен): **убрать кэширование** из `StorageService` совсем — код станет проще, поведение честнее.

---

### ~~6. `ClientController`: `Map.of` с `null` → NPE → 500~~ ЗАКРЫТО (2026-12-21)
**Где:** `controller/ClientController.java`, методы `registerClient`, `updateProfile`.

**Что не так:**

```java
// registerClient
return ResponseEntity.ok(
        Map.of(
                "token", token,
                "id", client.getId(),
                "phone", client.getPhone(),
                "firstName", client.getFirstName())); // может быть null!

// updateProfile
return ResponseEntity.ok(
        Map.of(
                "id", client.getId(),
                "phone", client.getPhone(),
                "firstName", client.getFirstName(), // может быть null!
                "lastName", client.getLastName(),   // может быть null!
                "email", client.getEmail() != null ? client.getEmail() : ""));
```

`Map.of` **запрещает `null` в значениях** — бросает `NullPointerException`.

Если клиент зарегистрировался без `firstName` (DTO это позволяет — нет `@NotBlank`) или обновил профиль с `null` в `firstName`/`lastName` — **500**.

В `login` и `getMe` проверки есть (`!= null ? ... : ""`) — там ок.

**Почему плохо:**

- Штатный сценарий (регистрация без имени) → 500.
- Клиент не понимает, что произошло, — ошибка сервера.

**Как чинить:**

Привести к единому виду с `login`/`getMe`:

```java
return ResponseEntity.ok(
        Map.of(
                "token", token,
                "id", client.getId(),
                "phone", client.getPhone(),
                "firstName", client.getFirstName() != null ? client.getFirstName() : ""));
```

И аналогично в `updateProfile`:

```java
"firstName", client.getFirstName() != null ? client.getFirstName() : "",
"lastName", client.getLastName() != null ? client.getLastName() : "",
```

Лучше — вынести маппинг в отдельный метод, чтобы не дублировать тернарники.

**Статус:** Закрыто 2026-12-21. Фикс: в `ClientController.registerClient` и `updateProfile` добавлена проверка `!= null ? ... : ""` для `firstName`/`lastName`. Тест `register_nullFirstName_returns500` переименован в `register_nullFirstName_returnsOkWithEmptyFirstName`, добавлен `updateProfile_nullNames_returnsOkWithEmptyStrings`.
---

## Высокий приоритет (P1)

### 7. `SecurityConfig` + `JwtAuthenticationFilter`: API-цепочка без проверки ролей

**Где:** `config/SecurityConfig.java` (`apiFilterChain`), `config/JwtAuthenticationFilter.java`.

**Что не так:**

- В `apiFilterChain` для защищённых эндпоинтов стоит только `.anyRequest().authenticated()`.
- `JwtAuthenticationFilter` кладёт в `SecurityContext` `UsernamePasswordAuthenticationToken(clientId, null, Collections.emptyList())` — **authorities пустые**.
- `hasRole("ADMIN")` / `hasAuthority(...)` на API-цепочке всегда `false`.

**Почему плохо:**

- Любой аутентифицированный клиент имеет доступ ко всем `/api/**`, не перечисленным в `permitAll`. Если `AdminController` живёт под `/api/**` (сейчас — нет, но легко переедет) — **клиент сможет дёргать админ-API**.
- Даже если добавить `.hasRole("ADMIN")` — оно не сработает из-за пустых authorities.

**Как чинить:**

1. Проверить, где живут админские REST-эндпоинты. Если под `/api/**` — добавить `.requestMatchers("/api/v1/admin/**").hasRole("ADMIN")` **до** `.anyRequest().authenticated()`.
2. В `JwtAuthenticationFilter` класть роль в authorities. Например, завести claim `role = "CLIENT"` или `"ADMIN"` в токене и маппить его:

```java
String role = jwtService.extractRole(token); // новый метод
List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role));
UsernamePasswordAuthenticationToken authentication =
        new UsernamePasswordAuthenticationToken(clientId, null, authorities);
```

3. Если админ-API остаётся под `/admin/**` (Thymeleaf) — эта находка менее критична, но всё равно стоит зафиксировать явное намерение в коде/документе.

---

### 8. `SecurityConfig`: CSRF отключён в admin-цепочке

**Где:** `config/SecurityConfig.java`, `adminFilterChain`.

**Что не так:**

```java
http.securityMatcher("/admin/**", "/admin-login", "/admin-logout")
        .csrf(AbstractHttpConfigurer::disable)
        ...
        .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
        .formLogin(...)
```

Form-login + HTTP-сессия (`JSESSIONID`) + **отключённый CSRF**.

**Почему плохо:**

Это **потенциальная CSRF-уязвимость админки**. Если админ залогинен в админке, сторонний сайт может отправить POST-запрос на `/admin/requests/{id}/approve` — браузер автоматически приложит cookie `JSESSIONID`, и запрос пройдёт.

Для внутреннего инструмента риск ниже, но **неправильно** с точки зрения Spring Security.

**Как чинить:**

Включить CSRF для admin-цепочки (убрать `csrf(AbstractHttpConfigurer::disable)`). Thymeleaf-формы автоматически получают `_csrf` (при использовании `th:action`), и Spring Security будет проверять токен:

```java
// adminFilterChain: убрать .csrf(disable)
// в шаблонах: <form th:action="@{/admin/requests/{id}/approve(id=${request.id})}" method="post">
//   <input type="hidden" th:name="${_csrf.parameterName}" th:value="${_csrf.token}"/>
```

Для API-цепочки (stateless, JWT в заголовке) CSRF можно оставить отключённым — это нормально.

---

### 9. `SecurityConfig`: `/api/v1/storage/units/**` в `permitAll` — все HTTP-методы

**Где:** `config/SecurityConfig.java`, `apiFilterChain`.

**Что не так:**

```java
auth.requestMatchers(
        "/api/v1/storage/available",
        "/api/v1/storage/units/**", // <-- ДОБАВИТЬ ЭТУ СТРОКУ
        ...
).permitAll()
```

`permitAll` разрешает **все** HTTP-методы по этому пути.

**Почему плохо:**

Если `StorageController` когда-либо добавит POST/PUT/DELETE на `/units/**` — они будут открыты всем без аутентификации. Сейчас в `StorageController` таких нет, но защита «по пути, а не по методу» — хрупкая.

**Как чинить:**

Ограничить методы явно:

```java
auth.requestMatchers(HttpMethod.GET, "/api/v1/storage/units/**").permitAll()
    .requestMatchers(HttpMethod.GET, "/api/v1/storage/available").permitAll()
    ...
```

Тогда будущие мутации на `/units/**` автоматически потребуют аутентификацию.

---

### ~~10. `StorageController.getUnitById`: нет проверки `isPublished`~~ ✅ 2026-12-21

**Где:** `controller/StorageController.java`, `service/StorageService.java` (`getUnitById`).

**Что не так:**

`GET /api/v1/storage/units/{id}` — публичный (в `permitAll`). `StorageService.getUnitById(id)` находит юнит по id **без проверки `isPublished`**.

**Почему плохо:**

Скрытые юниты (`isPublished = false` или `null`) доступны по прямому id. Если id подбирается перебором — можно увидеть «скрытые» юниты.

**Как чинить:**

Вариант 1 — проверять `isPublished` в `getUnitById`:

```java
public StorageUnit getUnitById(Long id) {
    StorageUnit unit = unitRepository.findById(id)
        .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Бокс не найден"));
    if (!Boolean.TRUE.equals(unit.getIsPublished())) {
        throw new ResponseStatusException(NOT_FOUND, "Бокс не найден");
    }
    return unit;
}
```

Вариант 2 — разделить «публичный» и «админский» методы: `getPublishedUnitById` (публичный) и `getUnitById` (для админки, без проверки).

---

### ~~11. `StorageService.createRentalRequest`: нет проверки «юнит свободен/опубликован»~~ ✅ 2026-12-21
**Где:** `service/StorageService.java`, `createRentalRequest`.

**Что не так:**

Метод находит юнит по id и создаёт заявку — **без проверки**, что юнит опубликован и не занят.

**Почему плохо:**

- Можно подать заявку на скрытый юнит.
- Можно подать заявку на уже занятый юнит (одобренная заявка или активный договор).
- В `AdminController.approveRequest` юнит снимается с публикации (`isPublished = false`), но **заявки на него уже могут существовать**. Вторая заявка останется в подвешенном состоянии.

**Как чинить:**

```java
if (!Boolean.TRUE.equals(unit.getIsPublished())) {
    throw new RuntimeException("Юнит недоступен для аренды");
}
// проверить, что нет активной заявки/договора на этот юнит
boolean hasActive = requestRepository.existsByStorageUnitIdAndStatus_CodeIn(
    unit.getId(), List.of("APPROVED", "PAID", "ACTIVE"));
if (hasActive) {
    throw new RuntimeException("Юнит уже занят");
}
```

Понадобится метод в `RequestRepository` (и, вероятно, `AgreementRepository` — см. находку #47).

---

### ~~12. `StorageService`: WS-событие публикуется внутри транзакции~~ ✅ 2026-12-21

**Где:** `service/StorageService.java`, `createRentalRequest`.

**Что не так:**

```java
@Transactional
public Request createRentalRequest(...) {
    ...
    Request saved = requestRepository.save(request);

    redisTemplate.delete(...);
    wsPublisher.broadcast("STORAGE_UPDATE", Map.of(...));
    return saved;
}
```

Публикация WS-события и сброс кэша — **до коммита транзакции**.

**Почему плохо:**

- Если транзакция откатится (например, ошибка после `broadcast`) — клиенты получат «фантомное» событие о заявке, которой нет в БД.
- И наоборот: если `broadcast` упадёт (он глушит исключения — см. #39), заявка сохранится, а событие потеряется.

**Как чинить:**

Публиковать **после коммита**:

```java
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
    @Override
    public void afterCommit() {
        wsPublisher.broadcast("STORAGE_UPDATE", Map.of(...));
    }
});
```

Или через `@TransactionalEventListener(phase = AFTER_COMMIT)` — но это требует публикации события Spring `ApplicationEventPublisher`, что меняет архитектуру.

Аналогично — сброс кэша: `redisTemplate.delete` тоже стоит делать после коммита (иначе при откате кэш уже сброшен — не критично, но консистентнее).

---

### ~~13. `AdminController`: `redisTemplate.delete(...)` без `try/catch` → 500 после записи в БД~~ ✅ 2026-12-21
**Где:** `controller/AdminController.java`, методы `updateRequest`, `approveRequest`, `rejectRequest`, `saveUnit`, `uploadMedia`, `deleteMedia`, `saveAddress`, `uploadAddressMedia`, `deleteAddressMedia`.

**Что не так:**

```java
requestRepository.save(req);  // БД изменена
redisTemplate.delete(CLIENT_REQUESTS_CACHE_PREFIX + req.getClient().getId());  // без try/catch
```

Если Redis недоступен — исключение вылетит из контроллера, пользователь увидит **500**, хотя БД уже изменена.

**Почему плохо:**

- Частичное состояние: БД обновлена, кэш не сброшен, пользователь видит ошибку 500.
- При `approveRequest`: статус сохранён, юнит снят с публикации, **потом** падение на сбросе кэша → все изменения в БД применены, но админ видит 500. Повторить операцию нельзя — она не идемпотентна (статус уже одобрен, юнит уже скрыт).

**Как чинить:**

Обернуть сброс кэша и публикацию WS в `try/catch` (как в `StorageService`), либо вынести в helper:

```java
private void bestEffort(Runnable action) {
    try {
        action.run();
    } catch (Exception e) {
        log.warn("Best-effort failed: {}", e.getMessage());
    }
}

// использование
bestEffort(() -> redisTemplate.delete(CACHE_AVAILABLE_UNITS));
bestEffort(() -> wsPublisher.broadcast(...));
```

Или лучше — вынести всю бизнес-логику в сервис с `@Transactional` (см. #14).

---

### 14. `AdminController`: нет `@Transactional` — частичные состояния

**Где:** `controller/AdminController.java`.

**Что не так:**

Контроллер вызывает репозитории напрямую. Каждый `save` / `findById` оборачивается в **свою** транзакцию.

Пример — `approveRequest`:
1. `requestRepository.save(req)` — транзакция 1
2. `storageUnitRepository.save(unit)` — транзакция 2
3. `redisTemplate.delete(...)` — не транзакция (Redis)
4. `wsPublisher.broadcast(...)` — не транзакция (Redis)

Если шаг 2 упадёт — шаг 1 уже закоммичен. Частичное состояние.

**Почему плохо:**

- Бизнес-операция «одобрить заявку» должна быть атомарной: статус изменён + юнит скрыт. Сейчас — не атомарна.
- `req.getClient()` — `LAZY`-связь, работающая только благодаря **OSIV** (Open Session In View). Если OSIV отключат (для производительности) — `LazyInitializationException` в контроллере.

**Как чинить:**

Вынести бизнес-логику в сервис с `@Transactional`:

```java
@Service
public class AdminRequestService {
    @Transactional
    public void approve(Long requestId) {
        // ... вся логика approveRequest
    }
}
```

Контроллер становится тонким: вызывает сервис, ловит исключения, редиректит.

Плюс — это лечит #13 (сброс кэша и WS — после коммита, через `TransactionSynchronizationManager`).

---

### ~~15. `AdminController` / `StorageController`: `orElseThrow()` / `RuntimeException` → 500, нет `@ControllerAdvice`~~ ✅ 2026-12-21
**Где:** `controller/AdminController.java`, `controller/StorageController.java`.

**Что не так:**

- `AdminController`: `requestRepository.findById(id).orElseThrow()` — `NoSuchElementException` → 500.
- `StorageController`: `RuntimeException` из `StorageService` (например, «Бокс не найден») → 500.

**Почему плохо:**

- Неверный id в URL — штатная ситуация для админки (устаревшая ссылка) и для API (клиент мог передать неверный id) — а получаем 500.
- В `AdminController` сообщение `NoSuchElementException` пустое (или техническое).
- В `StorageController` тело ответа может содержать stack trace (в dev).

**Как чинить:**

1. Ввести иерархию доменных исключений:

```java
public class NotFoundException extends RuntimeException { ... }
public class ConflictException extends RuntimeException { ... }
public class BusinessException extends RuntimeException { ... }
```

2. В сервисах бросать их вместо `RuntimeException`.
3. Добавить `@ControllerAdvice`:

```java
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<?> notFound(NotFoundException e) {
        return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
    }
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<?> conflict(ConflictException e) {
        return ResponseEntity.status(409).body(Map.of("error", e.getMessage()));
    }
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<?> business(BusinessException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }
}
```

Для `AdminController` (Thymeleaf) — отдельный `@ControllerAdvice`, возвращающий страницу ошибки.

4. В `AdminController` — заменить `orElseThrow()` на `orElseThrow(() -> new NotFoundException("Заявка не найдена"))`.

---

### ~~16. `ClientController.login`: user enumeration~~ ✅ 2026-12-21
**Где:** `controller/ClientController.java`, `login`, и `service/ClientService.java`, `authenticate`.

**Что не так:**

```java
// ClientService
if (clientRepository.findByPhone(phone).isEmpty()) {
    throw new RuntimeException("Пользователь с таким номером телефона не найден");
}
if (!passwordEncoder.matches(rawPassword, client.getPassword())) {
    throw new RuntimeException("Неверный пароль");
}
```

Разные сообщения при одинаковом статусе 401. По ответу можно определить, зарегистрирован ли телефон.

**Почему плохо:**

Злоумышленник может перебирать телефоны и узнавать, какие зарегистрированы. Полезно для таргетированных атак (фишинг, перебор пароля по известному логину).

**Как чинить:**

Единое сообщение:

```java
public Client authenticate(String phone, String rawPassword) {
    Client client = clientRepository.findByPhone(phone)
        .orElseThrow(() -> new RuntimeException("Неверные учётные данные"));
    if (!passwordEncoder.matches(rawPassword, client.getPassword())) {
        throw new RuntimeException("Неверные учётные данные");
    }
    return client;
}
```

И в контроллере — единый 401 с тем же сообщением.

---

### ~~17. `JwtAuthenticationFilter`: двойная регистрация фильтра~~ ✅ 2026-12-21
**Где:** `config/JwtAuthenticationFilter.java` + `config/SecurityConfig.java`.

**Что не так:**

Фильтр помечен `@Component` — Spring Boot автоматически регистрирует его как servlet-фильтр в общем конвейере. **И** `SecurityConfig` добавляет его в Security-цепочку через `addFilterBefore(jwtFilter, ...)`. На один запрос фильтр выполняется **дважды**.

**Почему плохо:**

Сейчас — безвредно (фильтр идемпотентен: токен один и тот же, `Authentication` перезаписывается тем же значением). Но при добавлении неидемпотентной логики (например, аудит, rate limiting) — будет двойной эффект.

**Как чинить:**

Убрать `@Component` с фильтра и создать бин явно в `SecurityConfig`:

```java
@Bean
public JwtAuthenticationFilter jwtAuthenticationFilter(JwtService jwtService) {
    return new JwtAuthenticationFilter(jwtService);
}
```

Или зарегистрировать `FilterRegistrationBean` с `setEnabled(false)` для этого бина.

---

### 18. `WebSocketAuthInterceptor`: токен в query-параметре — утечка через логи

**Где:** `config/WebSocketAuthInterceptor.java`.

**Что не так:**

```java
String token = UriComponentsBuilder.fromUri(request.getURI())
        .build()
        .getQueryParams()
        .getFirst("token");
```

Токен в URL — попадает в access-логи сервера, логи прокси/балансировщика, историю браузера.

**Почему плохо:**

Известный компромисс WebSocket (браузер не позволяет ставить заголовки на handshake). Но токен в логах — риск: кто угодно с доступом к логам получает валидный токен.

**Как чинить:**

Минимальный набор:

1. **Исключить `/ws` из access-логов** (или маскировать `token=`).
2. **Использовать короткоживущий WS-токен** — отдельный `expiration` (например, 5 минут), чтобы утечка через логи была менее опасной.
3. **Только `wss://`** на проде — TLS защищает токен в пути.
4. (Опционально) **одноразовый ticket** — `POST /api/v1/ws-ticket` возвращает одноразовый короткоживущий токен, `WebSocketAuthInterceptor` его валидирует и «сжигает».

---

## Средний приоритет (P2)

### 19. `AdminController.getAddressDetail`: фильтрация в памяти

**Где:** `controller/AdminController.java`, `getAddressDetail`.

**Что не так:**

```java
List<StorageUnit> unitsAtAddress =
        storageUnitRepository.findAll().stream()
                .filter(u -> u.getAddress() != null && u.getAddress().getId().equals(id))
                .toList();
```

Загружает **все** юниты (каждый с `EAGER`-адресом и медиа) и фильтрует в Java.

**Почему плохо:**

O(N) по всем юнитам на каждый просмотр адреса. При росте каталога — деградация.

**Как чинить:**

Добавить в `StorageUnitRepository`:

```java
List<StorageUnit> findByAddressId(Long addressId);
```

И использовать его.

---

### 20. `RedisSessionService.getOnlineUsers`: `KEYS` вместо `SCAN`

**Где:** `service/RedisSessionService.java`.

**Что не так:**

```java
Set<String> keys = redisTemplate.keys(KEY_PREFIX + "*");
```

Команда `KEYS` — **O(N) по всей БД Redis**, блокирует Redis на время выполнения.

**Почему плохо:**

На проде с большим количеством ключей — блокировка Redis → задержки для всех клиентов.

**Как чинить:**

Заменить на `SCAN`:

```java
public Set<String> getOnlineUsers() {
    Set<String> result = new HashSet<>();
    ScanOptions options = ScanOptions.scanOptions().match(KEY_PREFIX + "*").count(100).build();
    try (Cursor<byte[]> cursor = redisTemplate.executeWithStickyConnection(
            conn -> conn.scan(options))) {
        while (cursor.hasNext()) {
            result.add(new String(cursor.next(), UTF_8).replace(KEY_PREFIX, ""));
        }
    }
    return result;
}
```

Или проще — вести отдельный `Set` телефонов онлайн (`SADD`/`SREM`), а не сканировать ключи.

---

### 21. `StorageUnit` / `Address`: `EAGER`-связи → N+1 и тяжёлые запросы

**Где:** `entity/StorageUnit.java`, `entity/Address.java`.

**Что не так:**

- `StorageUnit.address` — `EAGER`.
- `StorageUnit.media` — `EAGER`.
- `Address.media` — `EAGER`.

Тройной `EAGER`: выборка юнита тянет адрес и медиа, адрес — свои медиа.

**Почему плохо:**

- `StorageUnitRepository.findAllByIsPublishedTrue()` на большом каталоге — тяжёлый запрос.
- `AdminController.listUnits` (`storageUnitRepository.findAll()`) — то же самое.
- `StorageService.getAvailableUnits` — то же.

**Как чинить:**

1. Перевести связи в `LAZY`.
2. В репозиториях — `@EntityGraph` / `join fetch` там, где нужно.
3. Для списка — отдельные DTO (без `EAGER`-полей).

Это большая переработка, но она окупится на любом сколько-нибудь заметном объёме данных.

---

### 22. `StorageWebSocketHandler`: одна сессия на телефон

**Где:** `websocket/StorageWebSocketHandler.java`.

**Что не так:**

```java
private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();
sessions.put(phone, session);
```

Второе подключение того же пользователя (вкладка/устройство) **перезаписывает** первую сессию.

**Почему плохо:**

- Мультисессия не поддерживается — вторая вкладка «затирает» первую.
- Сообщения уходят только на последнюю сессию.
- При отключении второй сессии первая (затёртая) уже не получит сообщений.

**Как чинить:**

```java
private final Map<String, Set<WebSocketSession>> sessions = new ConcurrentHashMap<>();

// добавление
sessions.computeIfAbsent(phone, k -> ConcurrentHashMap.newKeySet()).add(session);

// удаление
Set<WebSocketSession> set = sessions.get(phone);
if (set != null) {
    set.remove(session);
    if (set.isEmpty()) sessions.remove(phone);
}

// отправка
sessions.getOrDefault(phone, Set.of()).forEach(s -> sendRaw(s, json));
```

И в `RedisSessionService` — хранить не одну сессию на телефон, а набор sessionId.

---

### 23. `WebSocketConfig`: `setAllowedOrigins("*")`

**Где:** `config/WebSocketConfig.java`.

**Что не так:**

```java
registry.addHandler(storageWebSocketHandler, "/ws")
        .addInterceptors(webSocketAuthInterceptor)
        .setAllowedOrigins("*"); // в проде ограничить
```

Комментарий уже говорит «в проде ограничить» — но это нужно сделать.

**Почему плохо:**

Любой сайт может инициировать WS-соединение от имени пользователя (если у него есть валидный токен в query-параметре — а он есть). CSRF-подобная атака.

**Как чинить:**

Указать конкретные домены клиента (мобильное приложение — это не браузер, но если есть web-клиент — его домен):

```java
.setAllowedOrigins("https://app.example.com", "https://admin.example.com")
```

---

### 24. `SecurityConfig`: CORS слишком широкий

**Где:** `config/SecurityConfig.java`, `corsConfigurationSource`.

**Что не так:**

```java
configuration.setAllowedOriginPatterns(List.of("*"));
configuration.setAllowCredentials(true);
```

Принимаем запросы с любого origin **с credentials**.

**Почему плохо:**

- Для API на JWT (заголовок `Authorization`, без cookies) `allowCredentials` не нужен.
- Широко открыто — риск CSRF-подобных атак.

**Как чинить:**

- Для API-цепочки: `allowCredentials(false)`, `allowedOriginPatterns` сузить до доменов клиента.
- Для admin-цепочки: конкретные домены, `allowCredentials(true)` (нужно для cookie `JSESSIONID`).

---

### 25. `SecurityConfig`: нет `exceptionHandling` — 403 вместо 401 для API

**Где:** `config/SecurityConfig.java`, `apiFilterChain`.

**Что не так:**

Неаутентифицированный запрос к защищённому API-эндпоинту получает **403** (или редирект на форму логина), а не **401** с JSON-телом.

**Почему плохо:**

- Мобильный клиент ожидает 401 + `{"error": "unauthorized"}` — получает 403 с HTML или пустым телом.
- Сложно отличить «не аутентифицирован» от «недостаточно прав».

**Как чинить:**

```java
.exceptionHandling(ex -> ex
    .authenticationEntryPoint((req, res, e) -> {
        res.setStatus(401);
        res.setContentType("application/json");
        res.getWriter().write("{\"error\":\"unauthorized\"}");
    })
    .accessDeniedHandler((req, res, e) -> {
        res.setStatus(403);
        res.setContentType("application/json");
        res.getWriter().write("{\"error\":\"forbidden\"}");
    }))
```

Применить только к `apiFilterChain` (для admin-цепочки — стандартное поведение с редиректом на `/admin-login`).

---

### 26. `ClientController` / `StorageController`: возвращают сущности целиком

**Где:** `controller/StorageController.java`.

**Что не так:**

`GET /available` и `GET /units/{id}` возвращают `StorageUnit` (JPA-сущность) целиком — включая `address` (со своими медиа), `media`, `isPublished`, `number`, `area`.

**Почему плохо:**

- Избыточно для витрины.
- Раскрывает внутреннюю структуру (id, флаги).
- Потенциальные циклы в JSON (см. #59).
- При изменении сущности — ломается контракт API.

**Как чинить:**

Ввести DTO (например, `StorageUnitDto` с полями `id`, `number`, `area`, `address` (плоский), `imageUrls`) и маппить в сервисе.

---

### 27. `AdminController.approveRequest` / `rejectRequest`: fallback-статус без проверки

**Где:** `controller/AdminController.java`.

**Что не так:**

```java
RequestStatus approvedStatus =
        requestStatusRepository
                .findByCode("APPROVED")
                .or(() -> requestStatusRepository.findByCode("PAID"))
                .orElse(null);

if (approvedStatus != null) {
    req.setStatus(approvedStatus);
}
req.setProcessedAt(LocalDateTime.now());
requestRepository.save(req);
```

Если в справочнике нет ни `APPROVED`, ни `PAID` — `approvedStatus == null`, статус **не меняется**, но `processedAt` выставляется и (в `approveRequest`) юнит снимается с публикации.

**Почему плохо:**

Несогласованное состояние: заявка не одобрена, а юнит скрыт.

**Как чинить:**

Fail-fast:

```java
RequestStatus approvedStatus = requestStatusRepository.findByCode("APPROVED")
        .or(() -> requestStatusRepository.findByCode("PAID"))
        .orElseThrow(() -> new IllegalStateException(
            "В справочнике статусов нет APPROVED/PAID"));
```

И — проверять наличие статусов при старте приложения (например, в `AdminDataInitializer` или отдельном `ApplicationRunner`), чтобы не узнать о проблеме в момент одобрения заявки.

---

### 28. `AdminController.updateRequest`: тихий no-op при невалидном статусе

**Где:** `controller/AdminController.java`, `updateRequest`.

**Что не так:**

```java
RequestStatus status = requestStatusRepository.findByCode(statusCode).orElse(null);
if (status != null) {
    // ... обновляем
    redirectAttributes.addFlashAttribute("message", "Статус заявки успешно обновлен");
}
```

Если `statusCode` невалиден — ничего не делается, но сообщение «успешно обновлен» **не показывается** (оно внутри `if`). Однако и ошибки нет — админ не понимает, что произошло.

**Почему плохо:**

Тихий no-op — админ думает, что всё ок, а статус не изменился.

**Как чинить:**

```java
RequestStatus status = requestStatusRepository.findByCode(statusCode)
        .orElseThrow(() -> new NotFoundException("Статус не найден: " + statusCode));
```

Или — вернуть flash-ошибку и не редиректить с «успешно».

---

### 29. `AdminController.deleteMedia` / `deleteAddressMedia`: два шага без транзакции

**Где:** `controller/AdminController.java`.

**Что не так:**

```java
if (media != null) {
    fileStorageService.deleteFile(media.getFileUrl());  // файл на диске
    mediaRepository.delete(media);                       // запись в БД
    ...
}
```

Если удаление из БД упадёт — файл уже удалён, запись останется («висячая» запись с битым URL).

**Почему плохо:**

Несогласованное состояние. При следующей попытке удалить медиа — `deleteFile` уже не найдёт файл (no-op), а `delete` из БД пройдёт.

**Как чинить:**

- Сначала БД, потом файл: «висячий файл» безопаснее «висячей записи».
- Или обернуть в `@Transactional` (в сервисе) — но удаление файла всё равно не транзакционно. Придётся либо удалять файл после коммита, либо мириться с возможным «мусором».

---

### 30. `ClientController`: разнобой в наборе полей ответа

**Где:** `controller/ClientController.java`.

**Что не так:**

- `registerClient` → `{token, id, phone, firstName}`
- `login` → `{token, id, phone, firstName, email}`
- `updateProfile` → `{id, phone, firstName, lastName, email}` (нет `middleName`, хотя его только что можно было обновить)
- `getMe` → `{id, phone, firstName, lastName, middleName, email}`

**Почему плохо:**

Клиенту приходится помнить, что где приходит. `updateProfile` не возвращает `middleName` — придётся дёргать `/me`.

**Как чинить:**

Привести к единому виду — например, везде возвращать полный профиль (или отдельный DTO `ClientProfileDto` с фиксированным набором полей). Плюс — вынести маппинг в один метод.

---

### 31. `ClientController.login`: нет rate limiting

**Где:** `controller/ClientController.java`, `login`.

**Что не так:**

`/login` можно перебирать без ограничений.

**Почему плохо:**

Перебор пароля / телефонов. Даже с BCrypt (медленный хеш) — при большом числе запросов можно подобрать слабый пароль.

**Как чинить:**

- Spring Security + bucket4j / resilience4j.
- Nginx `limit_req` на `/api/v1/clients/login`.
- Или — простой счётчик в Redis: `INCR login:attempts:{phone}`, `EXPIRE 900`, блокировка после N попыток.

---

### 32. `OpenApiConfig`: security scheme (JWT) не настроена

**Где:** `config/OpenApiConfig.java`.

**Что не так:**

В `OpenAPI` нет `Components` / `SecurityScheme` — в Swagger UI нет кнопки «Authorize».

**Почему плохо:**

Для защищённых эндпоинтов приходится вручную добавлять `Authorization: Bearer <token>` в каждом запросе. Неудобно.

**Как чинить:**

```java
@Bean
public OpenAPI customOpenAPI() {
    return new OpenAPI()
            .info(new Info()...)
            .components(new Components()
                    .addSecuritySchemes("bearer",
                            new SecurityScheme()
                                    .type(SecurityScheme.Type.HTTP)
                                    .scheme("bearer")
                                    .bearerFormat("JWT")))
            .addSecurityItem(new SecurityRequirement().addList("bearer"));
}
```

---

### 33. `AdminDataInitializer`: пароль из `application.properties`

**Где:** `config/AdminDataInitializer.java`.

**Что не так:**

```java
@Value("${admin.default.username}")
private String defaultUsername;

@Value("${admin.default.password}")
private String defaultPassword;
```

Пароль по умолчанию — из `application.properties`.

**Почему плохо:**

Если файл с дефолтным паролем попадёт в репозиторий — утечка. Даже если сейчас не попал — при следующем коммите легко.

**Как чинить:**

- На проде пароль должен приходить из переменных окружения (`ADMIN_DEFAULT_PASSWORD`) или секрет-хранилища.
- Проверить `.gitignore` (должен исключать `application-prod.properties` / `application-local.properties`).
- В примере конфига (`application.properties.example`) — оставить placeholder.
- В `AdminDataInitializer` — fail-fast, если пароль пустой или слишком короткий.

---

### 34. `AdminDataInitializer`: гонка при кластере

**Где:** `config/AdminDataInitializer.java`.

**Что не так:**

```java
if (!adminUserRepository.existsByUsername(defaultUsername)) {
    AdminUser defaultAdmin = new AdminUser(...);
    adminUserRepository.save(defaultAdmin);
}
```

Если приложение запускается в нескольких экземплярах одновременно (кластер) — оба могут пройти `existsByUsername` и попытаться создать админа.

**Почему плохо:**

Второй упадёт на `DataIntegrityViolationException` (уникальный индекс на `username`). Не дубль, но **приложение упадёт при старте**.

**Как чинить:**

```java
try {
    adminUserRepository.save(defaultAdmin);
} catch (DataIntegrityViolationException e) {
    log.info("Админ '{}' уже создан другим инстансом", defaultUsername);
}
```

Или — `@Profile("!prod")` на инициализаторе (на проде админ создаётся миграцией).

---

### 35. `JwtAuthenticationFilter`: `extractClientId` без `try/catch`

**Где:** `config/JwtAuthenticationFilter.java`.

**Что не так:**

```java
if (jwtService.isTokenValid(token)) {
    Long clientId = jwtService.extractClientId(token);  // может бросить
    ...
}
```

`extractClientId` может бросить `RequiredTypeException` (если claim `clientId` отсутствует или не того типа) — исключение не ловится → **500**.

**Почему плохо:**

Токен может быть валиден по подписи/сроку, но без `clientId` (например, выдан другим сервисом) — 500 вместо 401.

**Как чинить:**

```java
try {
    if (jwtService.isTokenValid(token)) {
        Long clientId = jwtService.extractClientId(token);
        // ...
    }
} catch (Exception e) {
    log.debug("Invalid JWT: {}", e.getMessage());
    // не аутентифицируем — запрос пойдёт анонимным, дальше отклонит authorizeHttpRequests
}
```

---

### 36. Все DTO: нет Bean Validation аннотаций

**Где:** `dto/*.java`.

**Что не так:**

Ни в одном DTO нет `@NotBlank`, `@NotNull`, `@Positive`, `@Pattern`, `@Email` и т.п.

**Почему плохо:**

Вся валидация — в сервисах. Если где-то упущено — мусор попадёт в БД (или упадёт на constraint → 500).

**Как чинить:**

- Добавить аннотации в DTO (`ClientCreateDto.phone` — `@NotBlank`, `@Pattern(regexp = "...")`, `RentalRequestDto.months` — `@Positive`, `@NotNull`, и т.д.).
- Добавить `@Valid` на `@RequestBody` в контроллерах.
- Добавить `@ExceptionHandler(MethodArgumentNotValidException.class)` в `@ControllerAdvice` → 400 с деталями.

---

### 37. `StorageUnitRepository` / `RequestRepository`: нет пагинации

**Где:** `repository/StorageUnitRepository.java`, `repository/RequestRepository.java`.

**Что не так:**

- `RequestRepository.findAllByOrderByCreatedAtDesc()` — все заявки в память.
- `RequestRepository.findByClientIdOrderByCreatedAtDesc(clientId)` — все заявки клиента.
- `StorageUnitRepository.findAllByIsPublishedTrue()` — все юниты.

**Почему плохо:**

При росте данных — деградация, OOM.

**Как чинить:**

```java
Page<Request> findAllByOrderByCreatedAtDesc(Pageable pageable);
Page<Request> findByClientIdOrderByCreatedAtDesc(Long clientId, Pageable pageable);
Page<StorageUnit> findAllByIsPublishedTrue(Pageable pageable);
```

И — параметры `page`, `size` в контроллерах. Для админки — Thymeleaf-пагинация.

---

### 38. `ClientService.authenticate`: нет логирования неудачных попыток

**Где:** `service/ClientService.java`, `authenticate`.

**Что не так:**

Нет логирования ни успешных, ни неудачных попыток входа.

**Почему плохо:**

Для безопасности полезно логировать неудачные попытки (без пароля, разумеется) — это помогает обнаружить атаки.

**Как чинить:**

```java
log.info("Login attempt for phone {}", phone);  // или маскированный
if (!passwordEncoder.matches(rawPassword, client.getPassword())) {
    log.warn("Failed login attempt for phone {}", phone);
    throw new RuntimeException("Неверные учётные данные");
}
```

Не логировать сам пароль.

---

### 39. `RedisWsPublisher`: свой `ObjectMapper`, ошибки проглатываются

**Где:** `service/RedisWsPublisher.java`.

**Что не так:**

```java
private final ObjectMapper mapper = new ObjectMapper();
```

Отдельный `ObjectMapper`, не Spring-конфигурированный. Не видит `JavaTimeModule` и других настроек.

И:

```java
private void publish(WsMessageDto message) {
    try {
        String json = mapper.writeValueAsString(message);
        redisTemplate.convertAndSend(topic.getTopic(), json);
    } catch (Exception e) {
        log.error("[Redis Publish] Ошибка отправки события в Redis", e);
    }
}
```

Ошибки публикации проглатываются — вызывающий код не узнает, что событие не ушло.

**Почему плохо:**

- При появлении `LocalDateTime` в `data` — сериализация упадёт.
- Критичные события (например, смена статуса заявки) могут «молча» потеряться.

**Как чинить:**

1. Инжектить бин `ObjectMapper` из Spring:

```java
public RedisWsPublisher(RedisTemplate<String, Object> redisTemplate,
                        ChannelTopic wsTopic,
                        ObjectMapper mapper) {
    this.redisTemplate = redisTemplate;
    this.topic = wsTopic;
    this.mapper = mapper;
}
```

2. Вернуть `boolean` из `publish` (или бросить исключение), чтобы вызывающий код мог решить:

```java
public boolean broadcast(String type, Object data) {
    return publish(new WsMessageDto(type, null, data));
}

private boolean publish(WsMessageDto message) {
    try {
        String json = mapper.writeValueAsString(message);
        redisTemplate.convertAndSend(topic.getTopic(), json);
        return true;
    } catch (Exception e) {
        log.error("[Redis Publish] Ошибка отправки события в Redis", e);
        return false;
    }
}
```

Аналогичные `ObjectMapper` — в `RedisWebSocketSubscriber` и `StorageWebSocketHandler`.

---

## Низкий приоритет (P3)

### 40. `WebSocketAuthInterceptor`: `extractPhone` до `isTokenValid`

**Где:** `config/WebSocketAuthInterceptor.java`.

**Что не так:**

```java
String phone = jwtService.extractPhone(token);
boolean valid = jwtService.isTokenValid(token);
```

Двойной парсинг токена. И порядок странный — `extractPhone` вызывается до проверки.

**Как чинить:**

```java
if (!jwtService.isTokenValid(token)) {
    return false;
}
String phone = jwtService.extractPhone(token);
```

Или — добавить в `JwtService` метод `extractAllClaims` публичным (или `parseToken`), возвращающий все claim'ы за один парсинг.

---

### 41. `WebMvcConfig`: CORS дублируется с `SecurityConfig`

**Где:** `config/WebMvcConfig.java`.

**Что не так:**

CORS настроен и здесь (`addCorsMappings`), и в `SecurityConfig` (`corsConfigurationSource`).

**Как чинить:**

Оставить только `SecurityConfig` — там это конфигурируется на уровне фильтров Spring Security. `WebMvcConfig.addCorsMappings` — избыточен.

---

### 42. `WebMvcConfig`: два `ResourceLocation` для одного хендлера

**Где:** `config/WebMvcConfig.java`.

**Что не так:**

```java
registry.addResourceHandler("/uploads/**", "/api/v1/uploads/**")
        .addResourceLocations(uploadPath, "file:" + uploadDir + "/");
```

Два `ResourceLocation`, ведущие в один каталог, в разных форматах.

**Как чинить:**

Оставить один:

```java
registry.addResourceHandler("/uploads/**", "/api/v1/uploads/**")
        .addResourceLocations("file:" + uploadDir + "/");
```

---

### 43. `AdminController`: `@Controller` без `@RequestMapping` на классе

**Где:** `controller/AdminController.java`.

**Что не так:**

Все пути — в аннотациях методов. При добавлении новых методов легко забыть `/admin` префикс.

**Как чинить:**

```java
@Controller
@RequestMapping("/admin")
public class AdminController {
    @GetMapping("/requests")  // вместо /admin/requests
    ...
}
```

Исключение — `/admin-login` (не под `/admin`), его можно оставить в отдельном контроллере или в `SecurityConfig` через `loginPage("/admin-login")` без контроллера (Thymeleaf-шаблон подхватится).

---

### 44. `AdminController.saveUnit` / `saveAddress`: нет валидации

**Где:** `controller/AdminController.java`.

**Что не так:**

- `area` — может быть отрицательной/нулевой.
- `number` — пустая строка пройдёт (в сущности `nullable = false`, но пустая строка — не null).
- `street`/`block` — пустая строка пройдёт.

**Как чинить:**

Добавить проверки в контроллере или (лучше) в сервисе:

```java
if (area == null || area <= 0) {
    redirectAttributes.addFlashAttribute("error", "Площадь должна быть положительной");
    return "redirect:/admin/units/" + id;
}
```

Или — Bean Validation на форме (если используем `@ModelAttribute` вместо `@RequestParam`).

---

### 45. `Request`: нет `@PrePersist` для `createdAt`

**Где:** `entity/Request.java`.

**Что не так:**

`createdAt` выставляется вручную в `StorageService.createRentalRequest` (и в `AdminController`). В отличие от `AdminUser.createdAt`, где есть `@PrePersist`.

**Почему плохо:**

Легко забыть выставить — запись уйдёт с `null`. И сортировка `ORDER BY createdAt DESC` (в `RequestRepository`) с `null` работает нестабильно.

**Как чинить:**

```java
@PrePersist
protected void onCreate() {
    if (this.createdAt == null) {
        this.createdAt = LocalDateTime.now();
    }
}
```

Оставить ручное выставление в сервисе как fallback — не помешает.

---

### 46. `Request`: нет `removeProperty`

**Где:** `entity/Request.java`.

**Что не так:**

Есть `addProperty(String, String)`, а обратного метода нет.

**Почему плохо:**

Удаление свойства возможно только через прямую работу с коллекцией (`getProperties().remove(...)`) — неочевидно и легко забыть про `orphanRemoval`.

**Как чинить:**

```java
public void removeProperty(RequestProperty property) {
    this.properties.remove(property);
    property.setRequest(null);
}
```

---

### 47. `Agreement` / `Payment` / `PaymentDetail`: нет репозиториев

**Где:** `repository/`.

**Что не так:**

В `entity` эти сущности есть, а в `repository` — нет. Работа с ними идёт только через каскады от других сущностей (что маловероятно для `Payment`/`Agreement`) или через `EntityManager`/`JdbcTemplate` (что стоит проверить).

**Почему плохо:**

- Невозможно искать договоры клиента, платежи по договору и т.п.
- Проверка «юнит свободен» (см. #11) невозможна без `AgreementRepository`.

**Как чинить:**

Создать репозитории:

```java
public interface AgreementRepository extends JpaRepository<Agreement, Long> {
    List<Agreement> findByClientId(Long clientId);
    List<Agreement> findByStorageUnitIdAndStatus(Long unitId, String status);
}

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByAgreementId(Long agreementId);
}

public interface PaymentDetailRepository extends JpaRepository<PaymentDetail, Long> {
}
```

---

### 48. `RequestStatus.code` / `RequestType.code`: нет уникальности в БД

**Где:** `entity/RequestStatus.java`, `entity/RequestType.java`.

**Что не так:**

```java
@Column(length = 20)
private String code;
```

Нет `unique = true`. `findByCode` вернёт `Optional`, но при дублях упадёт с `NonUniqueResultException`.

**Как чинить:**

Добавить `unique = true` и миграцию с уникальным индексом:

```java
@Column(length = 20, unique = true, nullable = false)
private String code;
```

---

### 49. Свободные строки вместо справочников/enum

**Где:** `Agreement.status`, `Payment.status`, `Payment.paymentType`, `PaymentDetail.detailType`.

**Что не так:**

Четыре «статусных» поля — свободные строки. Опечатки → «пропавшие» записи в выборках.

**Как чинить:**

- Вынести в справочники (как `RequestStatus`) или Java-enum.
- Минимум — константы в Java (`AgreementStatuses.ACTIVE`, `PaymentStatuses.PAID`, `PaymentTypes.CARD`, и т.д.).
- Валидация при сохранении.

---

### 50. `Payment.amount` / `Tariff.monthlyPrice`: `Integer` для денег

**Где:** `entity/Payment.java`, `entity/Tariff.java`.

**Что не так:**

`Integer` — нет копеек, риск переполнения при больших суммах.

**Как чинить:**

Если валюта целочисленная (рубли без копеек) — зафиксировать это явно в Javadoc/DTO/документации API.

Иначе — переходить на `BigDecimal`:

```java
@Column(precision = 19, scale = 2)
private BigDecimal amount;
```

---

### 51. `StorageUnit.isPublished`: `Boolean` vs `boolean`

**Где:** `entity/StorageUnit.java`.

**Что не так:**

`Boolean` (обёртка, nullable) — в отличие от `AdminUser.active` (`boolean`, примитив).

**Как чинить:**

Привести к единому виду. `boolean` с дефолтом `false` — проще (не бывает `null`):

```java
@Column(name = "is_published", nullable = false)
private boolean isPublished = false;
```

---

### 52. `AddressMedia` / `StorageUnitMedia`: нет `sortOrder`, нет `equals`/`hashCode`

**Где:** `entity/AddressMedia.java`, `entity/StorageUnitMedia.java`.

**Что не так:**

- Нет `sortOrder` — порядок медиа неявный (порядок вставки).
- Нет `equals`/`hashCode` (в отличие от остальных сущностей).

**Как чинить:**

- Если важен порядок показа — добавить `sortOrder` + сортировку.
- Если `equals`/`hashCode` не нужны — зафиксировать это в Javadoc («намеренно не переопределяем»).

---

### 53. `WsMessageDto.data`: `Object`, нет договорённости «тип → формат»

**Где:** `dto/WsMessageDto.java`.

**Что не так:**

`data` — `Object`. Договорённость «какой `type` → какой формат `data`» существует только в коде.

**Как чинить:**

- Зафиксировать таблицу «тип → формат» в Javadoc/DTO/отдельном документе (`docs/websocket.md`).
- Рассмотреть типизированные подклассы (sealed-иерархия) или JSON-схему с валидацией.

---

### 54. `WsMessageDto`: `Serializable` без `serialVersionUID`

**Где:** `dto/WsMessageDto.java`.

**Что не так:**

`implements Serializable` без `serialVersionUID`. Если используется Java-сериализация (Redis JDK-сериализатор), изменение класса сломает совместимость.

**Как чинить:**

Добавить:

```java
private static final long serialVersionUID = 1L;
```

Или (предпочтительно) — перейти на JSON-сериализацию (что уже частично сделано через `ObjectMapper`).

---

### 55. `MyRequestDto.imageUrl`: «первое медиа» неявно

**Где:** `dto/MyRequestDto.java`, `StorageService.toMyRequestDto`.

**Что не так:**

```java
imageUrl = u.getMedia().get(0).getFileUrl();
```

Порядок медиа не зафиксирован (см. #52), «главное фото» не определено.

**Как чинить:**

- Ввести `sortOrder` (см. #52) и брать медиа с минимальным `sortOrder`.
- Или — явное поле `isMain` / `isCover` в медиа.

---

### 56. `RedisSessionService`: TTL 24 часа не продлевается

**Где:** `service/RedisSessionService.java`.

**Что не так:**

```java
redisTemplate.expire(key, Duration.ofHours(24));
```

TTL выставляется при подключении. Если WebSocket живёт дольше 24 часов — ключ истечёт, `isUserOnline` начнёт возвращать `false`, хотя соединение ещё активно.

**Как чинить:**

- Продлевать TTL при активности (heartbeat / `PING`).
- Или — использовать короткий TTL и heartbeat: если клиент не прислал `PING` за N минут — сессия считается «зависшей».

---

### 57. `SecurityConfig`: `defaultSuccessUrl(..., true)` — форсированный редирект

**Где:** `config/SecurityConfig.java`, `adminFilterChain`.

**Что не так:**

```java
.defaultSuccessUrl("/admin/requests", true)
```

Флаг `true` означает «всегда редиректить на эту страницу после логина, даже если был запрошен другой URL».

**Как чинить:**

Обычно хотят `false` — тогда пользователь вернётся туда, куда шёл:

```java
.defaultSuccessUrl("/admin/requests")  // false по умолчанию
```

Не баг, но поведение стоит зафиксировать (или изменить).

---

### 58. `PasswordConfig`: `BCryptPasswordEncoder` без `DelegatingPasswordEncoder`

**Где:** `config/PasswordConfig.java`.

**Что не так:**

«Голый» `BCryptPasswordEncoder` — хеши не имеют префикса `{bcrypt}`. При переходе на другой алгоритм (Argon2, PBKDF2) придётся поддерживать старые BCrypt-хеши.

**Как чинить:**

```java
@Bean
public PasswordEncoder passwordEncoder() {
    return PasswordEncoderFactories.createDelegatingPasswordEncoder();
}
```

Но — потребуется миграция существующих хешей (добавить префикс `{bcrypt}` при следующем логине). Пока — не критично, но на будущее стоит держать в уме.

---

### 59. `StorageUnit` / `Address`: `@JsonIgnoreProperties` + циклы в JSON

**Где:** `entity/StorageUnit.java`, `entity/Address.java`.

**Что не так:**

`@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})` — защита от сериализации прокси Hibernate. Но:
- `Address.media` → `AddressMedia` (с `@JsonIgnore` на `address`).
- `StorageUnit.media` → `StorageUnitMedia` (с `@JsonIgnore` на `storageUnit`).
- `StorageUnit.address` → `Address` → `media` → `AddressMedia` (адрес игнорируется).

Циклы разорваны `@JsonIgnore` на обратных ссылках — ок. Но `StorageUnit` в JSON уйдёт целиком с `address` и `media` — тяжело и раскрывает структуру (см. #26).

**Как чинить:**

Возвращать DTO вместо сущностей (см. #26).

---

### 60. `Payment.paymentDetail`: `@ManyToOne`, не `@OneToOne`

**Где:** `entity/Payment.java`.

**Что не так:**

```java
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "payment_detail_id")
private PaymentDetail paymentDetail;
```

Одни реквизиты используются в нескольких платежах. При удалении платежа реквизиты остаются «висеть» (нет `orphanRemoval`).

**Как чинить:**

Если одни реквизиты могут использоваться в нескольких платежах (сохранённая карта) — `@ManyToOne` корректен, но нужна политика очистки (когда реквизиты больше не используются — удалять). Если реквизиты всегда уникальны для платежа — `@OneToOne` + `orphanRemoval`.

---

## Системные замечания (паттерны)

Это не отдельные баги, а повторяющиеся проблемы — стоит починить системно, чтобы не наступать снова.

### 1. Исключения: `RuntimeException` вместо доменных

**Где:** `ClientService`, `StorageService`, `StorageController`, `ClientController`.

Все ошибки — `RuntimeException` с текстовым сообщением. Контроллеры ловят `RuntimeException` и возвращают 400/401 — либо (в `StorageController`) не ловят вообще → 500.

**Что делать:**

- Ввести иерархию доменных исключений: `NotFoundException`, `ConflictException`, `BusinessException`, `UnauthorizedException`.
- В сервисах бросать их.
- `@RestControllerAdvice` маппит на HTTP-статусы:

```java
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<?> notFound(NotFoundException e) {
        return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
    }
    // и т.д.
}
```

Это лечит #15 и делает поведение API предсказуемым.

### 2. Bean Validation отсутствует везде

**Где:** `dto/*.java`, все контроллеры.

**Что делать:**

- Добавить `@NotBlank`, `@NotNull`, `@Positive`, `@Email`, `@Pattern` в DTO.
- Добавить `@Valid` на `@RequestBody` в контроллерах.
- `@ExceptionHandler(MethodArgumentNotValidException.class)` → 400 с деталями.

### 3. Нет `@ControllerAdvice`

**Где:** весь проект.

**Что делать:**

- Для REST (`@RestControllerAdvice`) — маппинг доменных исключений на HTTP-статусы + JSON-тело.
- Для Thymeleaf (`@ControllerAdvice`) — страница ошибки.

Это лечит #15, #28 и делает ошибки предсказуемыми.

### 4. Нет `@Transactional` в контроллерах

**Где:** `AdminController` (все методы, работающие с БД).

**Что делать:**

- Вынести бизнес-логику в сервис с `@Transactional`.
- Контроллер — тонкий: вызывает сервис, ловит исключения, редиректит.
- Побочные эффекты (Redis, WS) — после коммита (см. #12).

Это лечит #13, #14.

### 5. Redis: ошибки проглатываются молча

**Где:** `StorageService`, `ClientService` (в `getById` — частично), `RedisWsPublisher`.

**Что делать:**

- Либо — `best-effort` helper с явным логированием (как сейчас в `StorageService`), но **везде** (в `AdminController` — сейчас нет).
- Либо — пробрасывать исключения, чтобы вызывающий код знал, что кэш не сброшен / событие не отправлено.

### 6. `ObjectMapper`: три разных в разных местах

**Где:** `RedisWsPublisher`, `RedisWebSocketSubscriber`, `StorageWebSocketHandler` (свои), `ClientService` (инжектится).

**Что делать:**

- Инжектить бин `ObjectMapper` из Spring везде.
- Это гарантирует единые настройки (`JavaTimeModule`, `NON_NULL`, и т.д.).

### 7. `EAGER`-связи в JPA

**Где:** `StorageUnit`, `Address`.

**Что делать:**

- Перевести в `LAZY`.
- `@EntityGraph` / `join fetch` там, где нужно.
- DTO для списков.

Это лечит #21, #19, частично #26.

### 8. Нет логирования в контроллерах

**Где:** все контроллеры.

**Что делать:**

- Логировать действия админа (кто одобрил заявку, кто удалил фото) — для аудита.
- Логировать неудачные попытки входа (без пароля) — для безопасности.

---

## Что сделано хорошо

Чтобы не выглядело как «всё плохо» — вещи, которые сделаны правильно и стоит сохранить:

1. **JWT в заголовке `Authorization: Bearer`** — стандартный и правильный способ для API.
2. **BCrypt для паролей** — правильный выбор для хеширования.
3. **Разделение Security-цепочек** (`@Order(0/1/2)`) — статика, админка, API. Чисто и понятно.
4. **`@JsonIgnore` на обратных ссылках медиа** — защита от циклов при сериализации.
5. **`@PrePersist` для `createdAt`** в `AdminUser`, `AddressMedia`, `StorageUnitMedia` — правильно.
6. **`orphanRemoval` + `addMedia`/`removeMedia`** — правильная работа с двунаправленными связями.
7. **Разделение `ClientService` / `StorageService`** — по доменным областям, а не «god-service».
8. **`RedisWsPublisher` / `RedisWebSocketSubscriber`** — правильная схема горизонтального масштабирования WS через Pub/Sub (если починить сериализаторы — см. #4).
9. **`CommandLineRunner` для начального админа** — идемпотентный (`existsByUsername`), не создаёт дублей.
10. **`@ControllerAdvice` отсутствует, но контроллеры хотя бы пытаются ловить исключения** (`ClientController`) — не идеально, но лучше, чем ничего.
11. **Документация кода** — после этого прохода появились Javadoc на всех классах; разработчик может навестись и понять, что это и зачем.
12. **`Request.addProperty`** — удобный helper для добавления свойств заявки.
13. **Использование `record` для DTO** — современно и лаконично.
14. **`@Value` для конфигурации** (JWT, админ) — правильно.

---

## Рекомендуемый план работ

### Спринт 1: P0 — безопасность и «не работает»

Цель: закрыть дыры и починить то, что сломано.

1. **#1** — `totalAmount` пересчитывать на сервере.
2. **#2** — path traversal в `deleteFile`.
3. **#3** — убрать `password` из Redis-кэша.
4. **#4** — починить `MessageListenerAdapter` (string-сериализатор) → WS-события доставляются.
5. **#5** — починить кэш `List<...>` в `StorageService` (через `ObjectMapper` или убрать кэш).
6. **#6** — `Map.of` с `null` в `ClientController` → NPE → 500.

### Спринт 2: P1 — безопасность и надёжность

7. **#7** — роли в API-цепочке + authorities в `JwtAuthenticationFilter`.
8. **#8** — CSRF в admin-цепочке.
9. **#9** — `HttpMethod.GET` в `permitAll` для `/units/**`.
10. **#10** — проверка `isPublished` в `getUnitById`.
11. **#11** — проверка «юнит свободен» в `createRentalRequest`.
12. **#12** — WS-событие после коммита транзакции.
13. **#13** — `best-effort` helper для Redis в `AdminController`.
14. **#14** — вынести бизнес-логику `AdminController` в сервис с `@Transactional`.
15. **#15** — доменные исключения + `@ControllerAdvice`.
16. **#16** — единое сообщение в `authenticate`.
17. **#17** — убрать двойную регистрацию `JwtAuthenticationFilter`.
18. **#18** — исключить `/ws` из access-логов / короткий WS-токен.

### Спринт 3: P2 — производительность и UX

19. **#19** — `findByAddressId` в `StorageUnitRepository`.
20. **#20** — `SCAN` вместо `KEYS`.
21. **#21** — `LAZY` + `@EntityGraph` для `StorageUnit`/`Address`.
22. **#22** — мультисессия в `StorageWebSocketHandler`.
23. **#23** — `setAllowedOrigins` в `WebSocketConfig`.
24. **#24** — сузить CORS.
25. **#25** — `exceptionHandling` (401/403 JSON) для API.
26. **#26** — DTO вместо сущностей в `StorageController`.
27. **#27** — fail-fast при отсутствии статуса в `approveRequest`/`rejectRequest`.
28. **#28** — не «успешно обновлен» при невалидном статусе.
29. **#29** — порядок «БД → файл» при удалении медиа.
30. **#30** — единый набор полей в ответах `ClientController`.
31. **#31** — rate limiting на `/login`.
32. **#32** — security scheme в `OpenApiConfig`.
33. **#33** — пароль админа из env/секрет-хранилища.
34. **#34** — обработка гонки в `AdminDataInitializer`.
35. **#35** — `try/catch` вокруг `extractClientId`.
36. **#36** — Bean Validation в DTO + `@Valid` в контроллерах.
37. **#37** — пагинация в репозиториях.
38. **#38** — логирование неудачных попыток входа.
39. **#39** — инжектить `ObjectMapper` + возвращать `boolean` из `publish`.

### Спринт 4: P3 — косметика и «на будущее»

40-60. По списку.

---

## Приложение: как воспроизвести находки

Для P0/P1 находок — минимальные сценарии:

| # | Сценарий |
|---|----------|
| 1 | `POST /api/v1/storage/requests` с телом `{"unitId": 1, "months": 1, "paymentType": "CARD", "totalAmount": 1}` — заявка сохранится с `totalAmount = 1`. |
| 2 | В админке (или через будущий API) вызвать `deleteFile("/uploads/../../tmp/test")` — файл вне `uploads/` удалится. |
| 3 | `ClientService.getById(1)` → в Redis ключ `client:profile:1` содержит JSON с `password`. |
| 4 | `wsPublisher.broadcast("TEST", Map.of("x", 1))` → в логах Spring `SerializationException`, `RedisWebSocketSubscriber.onMessage` не вызывается. |
| 5 | `storageService.getAvailableUnits()` дважды → в логах warning «Ошибка записи units:available», второй вызов идёт в БД. |
| 6 | `POST /api/v1/clients` с телом `{"phone": "+79990001122", "password": "x"}` (без `firstName`) → 500 `NullPointerException`. |

---

*Документ подготовлен по результатам прохода по backend-коду. При исправлении находок — обновляйте статус (например, добавляйте `~~#1~~` или `[x]`).*