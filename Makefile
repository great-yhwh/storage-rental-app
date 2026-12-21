.PHONY: help up down restart logs logs-backend ps build mobile-start mobile-android clean format format-front format-back check check-front check-back redis-cli test test-back test-back-serve test-back-report test-back-coverage coverage clean-reports
help: ## Показать справку
	@echo "Доступные команды:"
	@grep -E '^[a-zA-Z_-]+:.*?## .*$$' $(MAKEFILE_LIST) | awk 'BEGIN {FS = ":.*?## "}; {printf "  \033[36m%-18s\033[0m %s\n", $$1, $$2}'

up: ## Запустить все контейнеры в фоне
	docker compose up -d

down: ## Остановить все контейнеры
	docker compose down

restart: down up ## Перезапустить контейнеры

build: ## Пересобрать образы и запустить
	docker compose up -d --build

logs: ## Логи всех сервисов
	docker compose logs -f

logs-backend: ## Логи Java-бэкенда
	docker compose logs -f backend

ps: ## Статус запущенных контейнеров
	docker compose ps

redis-cli: ## Зайти в консоль Redis
	docker compose exec redis redis-cli

mobile-start: ## Запустить Metro Bundler (React Native)
	cd frontend && npm start

mobile-android: ## Собрать и запустить Android
	cd frontend && npm run android

clean: ## Очистить кэш Gradle Android
	cd frontend/android && ./gradlew clean

format-front: ## Форматировать фронтенд (Prettier)
	cd frontend && npx prettier --write "src/**/*.{ts,tsx}"

format-back: ## Форматировать бэкенд (Spotless)
	cd backend && ./mvnw spotless:apply

format: format-front format-back ## Отформатировать ВСЁ

check-front: ## Проверить стиль и типы фронтенда
	cd frontend && npx prettier --check "src/**/*.{ts,tsx}"
	cd frontend && npx tsc --noEmit

check-back: ## Проверить стиль бэкенда
	cd backend && ./mvnw spotless:check

check: check-front check-back ## Проверить весь код перед коммитом

mobile-start-clean: ## Запустить Metro Bundler с очисткой кэша
	cd frontend && npx react-native start --reset-cache

# ==========================================
# ТЕСТЫ И ОТЧЁТЫ
# ==========================================

test: test-back ## Запустить все тесты (сейчас — только backend)

test-back: ## Запустить тесты backend (JUnit 5 + Allure + JaCoCo)
	cd backend && ./mvnw clean verify

test-back-fast: ## Запустить тесты backend без clean (быстрее)
	cd backend && ./mvnw test

test-back-serve: test-back ## Запустить тесты и открыть Allure-отчёт в браузере
	cd backend && ./mvnw allure:serve

test-back-report: ## Сгенерировать статический Allure-отчёт (backend/target/site/allure-maven-plugin)
	cd backend && ./mvnw allure:report

test-back-coverage: ## Открыть JaCoCo-отчёт в браузере (после test-back)
	@if [ -f backend/target/site/jacoco/index.html ]; then \
		open backend/target/site/jacoco/index.html 2>/dev/null || \
		xdg-open backend/target/site/jacoco/index.html 2>/dev/null || \
		echo "Отчёт: backend/target/site/jacoco/index.html"; \
	else \
		echo "JaCoCo-отчёт не найден. Сначала выполни: make test-back"; \
		exit 1; \
	fi

coverage: test-back test-back-coverage ## Тесты + открыть покрытие

clean-reports: ## Удалить сгенерированные отчёты (Allure, JaCoCo)
	rm -rf backend/target/allure-results backend/target/site backend/target/jacoco.exec