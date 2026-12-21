package com.storage.rental.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

/**
 * Конфигурация OpenAPI (Swagger UI) для REST API.
 *
 * <p>Задаёт метаданные документации: заголовок, версию, описание. UI доступен по {@code
 * /swagger-ui.html} / {@code /swagger-ui/index.html}, спецификация — по {@code /v3/api-docs}.
 *
 * <p><b>Как использовать:</b>
 *
 * <ul>
 *   <li>Открой {@code /swagger-ui.html} в браузере — увидишь все эндпоинты, сгруппированные по
 *       контроллерам.
 *   <li>Для защищённых эндпоинтов в Swagger нужно вручную добавлять заголовок {@code Authorization:
 *       Bearer <token>} (см. «Осторожно» — security scheme не настроен).
 * </ul>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li><b>Не настроена security scheme (JWT).</b> В Swagger UI нет кнопки «Authorize», куда можно
 *       вставить токен. Для защищённых эндпоинтов приходится вручную добавлять заголовок {@code
 *       Authorization} в каждом запросе. Чтобы исправить, добавь в {@code OpenAPI}:
 *       <pre>{@code
 * .components(new Components().addSecuritySchemes("bearer",
 *     new SecurityScheme()
 *         .type(SecurityScheme.Type.HTTP)
 *         .scheme("bearer")
 *         .bearerFormat("JWT")))
 * .addSecurityItem(new SecurityRequirement().addList("bearer"))
 *
 * }</pre>
 *       После этого в UI появится кнопка «Authorize».
 *   <li><b>Версия API {@code 0.1.0}.</b> Не соответствует путям {@code /api/v1/...} (в путях —
 *       {@code v1}). Стоит синхронизировать: либо {@code 1.0.0}, либо {@code 1.0.0-SNAPSHOT}.
 *   <li><b>Swagger доступен публично</b> (см. {@code SecurityConfig}: {@code /swagger-ui/**},
 *       {@code /v3/api-docs/**} в {@code permitAll}). Для dev — удобно, для прода — утечка карты
 *       API. На проде стоит закрыть (например, по роли ADMIN или по IP-whitelist).
 *   <li><b>Нет описания {@code servers}.</b> Если API доступен по разным базовым URL (dev/prod),
 *       можно задать {@code .servers(...)} — сейчас Swagger берёт текущий хост.
 *   <li><b>Нет тегов/группировки.</b> Эндпоинты будут сгруппированы по контроллерам (по умолчанию —
 *       по имени класса). Для больших API полезно явно задавать {@code @Tag} в контроллерах. Сейчас
 *       — на усмотрение.
 * </ul>
 */
@Configuration
public class OpenApiConfig {

    /**
     * Метаданные OpenAPI-спецификации: заголовок, версия, описание.
     *
     * <p><b>Осторожно:</b> security scheme (JWT) не настроена — в Swagger UI нет кнопки
     * «Authorize». См. Javadoc класса.
     */
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(
                        new Info()
                                .title("API Аренда кладовок")
                                .version("0.1.0")
                                .description(
                                        "Документация REST API для мобильного приложения аренды кладовок"));
    }
}
