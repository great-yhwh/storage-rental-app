# Nginx

## Что делает

- Проксирует `/api/**`, `/admin/**`, `/uploads/**`, `/ws` → `backend:8080`
- **Prod:** rate limit на `/api/v1/clients/login` (анти-брутфорс), rate limit на `/api/**`, кэш `/uploads/**` (30 дней, immutable), security headers (`X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy`), `access_log off` для `/ws` (токен из query-параметра не попадёт в логи)
- **Dev:** без rate limit, без кэша, `access_log` для `/ws` включён (для отладки)
- SSL не используется — доступ по HTTP/IP

## Структура

```
infra/nginx/
├── conf.d-dev/
│   └── storage-rental.conf      # dev: HTTP, без rate limit, без кэша
├── conf.d-prod/
│   └── storage-rental.conf      # prod: HTTP, rate limit, кэш, security headers
└── README.md
```

## Запуск

### Dev (порт 8067)

```bash
cd /Users/redan/IdeaProjects/storage-rental-app
docker compose up -d --build
```

Доступ:

- API: `http://localhost:8067/api/v1/...` (или `http://<IP>:8067/api/v1/...`)
- Админка: `http://localhost:8067/admin-login`
- Мобилка: `API_BASE_URL = 'http://<IP>:8067/api/v1'`
    - Android-эмулятор: `http://10.0.2.2:8067/api/v1`
    - iOS-симулятор: `http://localhost:8067/api/v1`

Порт настраивается через env:

```bash
NGINX_PORT=8070 docker compose up -d
```

### Prod (порт 80)

```bash
docker compose -f docker-compose.yaml -f docker-compose.prod.yml up -d --build
```

Что меняет `docker-compose.prod.yml`:

- `nginx` → `conf.d-prod/` (rate limit, кэш, security headers) + порт 80 по умолчанию
- `backend`, `postgres`, `redis` — без наружных портов (только внутри `storage-network`)
- `pgadmin` — в профиле `admin` (не запускается по умолчанию)

Доступ:

- API: `http://<IP>/api/v1/...`
- Админка: `http://<IP>/admin-login`
- Мобилка: `API_BASE_URL = 'http://<IP>/api/v1'`

Порт по умолчанию — 80. Если 80 занят:

```bash
NGINX_PORT=8080 docker compose -f docker-compose.yaml -f docker-compose.prod.yml up -d
```

## Проверка

### Dev (8067)

```bash
# API
curl -I http://localhost:8067/api/v1/storage/available
# 200, Content-Type: application/json

# Админка
curl -I http://localhost:8067/admin-login
# 200

# Медиа (если есть файл в uploads/)
curl -I http://localhost:8067/uploads/units/<uuid>.jpg
# 200

# nginx видит backend (внутри сети)
docker exec storage_nginx ping -c 1 backend
# 1 packets transmitted, 1 received
```

### Prod (80)

```bash
# API
curl -I http://<IP>/api/v1/storage/available
# 200 + security headers (X-Content-Type-Options, X-Frame-Options, Referrer-Policy)

# Rate limit на логин
for i in $(seq 1 10); do
  curl -s -o /dev/null -w "%{http_code}\n" \
    -X POST http://<IP>/api/v1/clients/login \
    -H "Content-Type: application/json" \
    -d '{"phone":"+79999999999","password":"x"}'
done
# ~5×401, потом 429 (Too Many Requests)

# Порты backend/postgres/redis НЕ торчат наружу
docker compose -f docker-compose.yaml -f docker-compose.prod.yml ps
# У backend/postgres/redis колонка PORTS пуста
# У nginx — 0.0.0.0:80->80/tcp
```

## Отладка

### 502 Bad Gateway

Причины:

1. **`nginx` не в сети `storage-network`** — `docker exec storage_nginx ping backend` → `bad address 'backend'`. Проверь `networks: - storage-network` в базовом `docker-compose.yaml` (у сервиса `nginx`).
2. **`backend` ещё стартует** (Spring Boot 15–30 сек) — подожди, повтори `curl`.
3. **Backend упал** — `docker compose logs --tail=50 backend`.

Диагностика:

```bash
docker compose logs --tail=50 nginx
docker compose logs --tail=50 backend
```

### 429 Too Many Requests на логин

Rate limit сработал (5/мин на IP). Для dev — не должно быть (в `conf.d-dev` лимит не настроен). Если видишь 429 в dev — проверь, что nginx поднят с `conf.d-dev`, а не `conf.d-prod`:

```bash
docker exec storage_nginx cat /etc/nginx/conf.d/storage-rental.conf | grep limit_req
# В dev вывода быть не должно
```

### Как применить изменения конфига без пересборки

```bash
# После правки infra/nginx/conf.d-*/storage-rental.conf
docker compose exec nginx nginx -t              # проверить синтаксис
docker compose exec nginx nginx -s reload       # перечитать конфиг
```

## Что не настроено (на будущее)

- **SSL / HTTPS** — сейчас HTTP. Когда появится домен — добавить SSL-блок в `conf.d-prod` + Let's Encrypt (certbot-контейнер).
- **Health-check для backend** — `depends_on` ждёт только запуска контейнера, не готовности Spring Boot. Первые 15–30 секунд после `up` возможны 502. Если критично — добавить `healthcheck` в `backend` + `depends_on: backend: condition: service_healthy`.
- **Логи в файл** — сейчас docker logs. Для аудита — смонтировать `/var/log/nginx` volume.

## Что где в конфигах

### `conf.d-dev/storage-rental.conf`

- `server_name _;` (любой Host)
- нет rate limit, нет кэша
- `/ws` → `access_log` включён (отладка)
- `client_max_body_size 10M`

### `conf.d-prod/storage-rental.conf`

- `server_name _;` (любой Host — доступ по IP)
- `limit_req_zone` для `/api/v1/clients/login` (5/мин) и `/api/` (60/мин)
- `expires 30d` + `Cache-Control: public, immutable` для `/uploads/`
- security headers (`X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy`)
- `/ws` → `access_log off` (токен не попадёт в логи)
- `client_max_body_size 10M`