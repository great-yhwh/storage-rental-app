package com.storage.rental.config;

import java.nio.file.Path;
import java.nio.file.Paths;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Конфигурация Spring MVC: раздача загруженных файлов и CORS.
 *
 * <p>Две задачи:
 *
 * <ol>
 *   <li><b>Статика из {@code uploads/}.</b> Файлы, сохранённые {@code FileStorageService}, доступны
 *       по URL {@code /uploads/**} и {@code /api/v1/uploads/**}. Оба префикса ведут в один каталог
 *       {@code uploads/} (относительно рабочей директории процесса).
 *   <li><b>CORS.</b> Дублирует настройку из {@code SecurityConfig} ({@code
 *       corsConfigurationSource}). См. «Осторожно».
 * </ol>
 *
 * <p><b>Осторожно:</b>
 *
 * <ul>
 *   <li><b>CORS настроен в двух местах.</b> И здесь ({@code addCorsMappings}), и в {@code
 *       SecurityConfig} ({@code corsConfigurationSource}). Spring применит <b>оба</b>, но при
 *       конфликте поведение зависит от порядка/контекста. Обычно для Spring Security достаточно
 *       настройки в {@code SecurityConfig} — эта здесь <b>избыточна</b>. Если оставлять — стоит
 *       убедиться, что настройки идентичны (сейчас — да: те же методы/заголовки, тот же {@code
 *       allowedOriginPatterns("*")}).
 *   <li><b>{@code uploadDir.toUri().toString()} + {@code "file:" + uploadDir + "/"}.</b>
 *       Регистрируются <b>два</b> {@code ResourceLocation} для одного хендлера — один через {@code
 *       toUri()}, второй через {@code file:}. Оба ведут в один каталог, но в разном формате.
 *       Работает, но выглядит избыточно. Достаточно одного варианта — обычно {@code file:} +
 *       абсолютный путь + {@code /} в конце.
 *   <li><b>{@code Paths.get("uploads")} — относительный путь.</b> Зависит от рабочей директории
 *       процесса. В IDE и в jar (см. {@code Dockerfile}) она может отличаться. В контейнере
 *       убедитесь, что каталог смонтирован как volume, иначе файлы пропадут при пересоздании
 *       контейнера. В проде лучше вынести в конфиг ({@code @Value("${storage.upload-dir}")}).
 *   <li><b>Нет контроля доступа к файлам.</b> Всё, что лежит в {@code uploads/}, доступно по URL
 *       <b>без аутентификации</b> (см. {@code SecurityConfig}: {@code /uploads/**} в {@code
 *       permitAll}). Это <b>правильно для публичных фото витрины</b>, но означает: если в каталог
 *       попадёт что-то чувствительное (документ клиента, договор) — оно утечёт. Не храните
 *       чувствительное в {@code uploads/} без отдельной защиты.
 *   <li><b>{@code fileUrl} в сущностях — {@code /uploads/...}.</b> См. {@code FileStorageService}:
 *       возвращает {@code /uploads/<subDir>/<uuid>.<ext>}. Этот URL затем матчится на {@code
 *       /uploads/**} — согласовано.
 *   <li><b>Path traversal через статику.</b> Spring {@code ResourceHttpRequestHandler} нормализует
 *       путь и <b>не позволит</b> выйти за пределы корневого каталога ресурса — в отличие от {@code
 *       FileStorageService.deleteFile}, где такой защиты нет (см. Javadoc {@code
 *       FileStorageService}). Но проверять всё равно полезно.
 *   <li><b>Два префикса {@code /uploads/**} и {@code /api/v1/uploads/**}.</b> Зачем второй? Скорее
 *       всего, для мобильного клиента, который ходит на {@code /api/v1/...}. Оба матчятся в {@code
 *       SecurityConfig} (статика) — согласовано.
 *   <li><b>CORS {@code allowCredentials(true)}</b> — см. замечания к {@code SecurityConfig}. Широко
 *       открыто; для API на JWT можно отключить и сузить origins.
 * </ul>
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    /**
     * Регистрирует раздачу файлов из {@code uploads/} по {@code /uploads/**} и {@code
     * /api/v1/uploads/**}.
     *
     * <p><b>Осторожно:</b> каталог — относительный путь, зависит от рабочей директории. В
     * контейнере — volume. См. Javadoc класса.
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path uploadDir = Paths.get("uploads").toAbsolutePath().normalize();
        String uploadPath = uploadDir.toUri().toString();

        if (!uploadPath.endsWith("/")) {
            uploadPath += "/";
        }

        // Поддерживаем оба пути: /uploads/** и /api/v1/uploads/**
        registry.addResourceHandler("/uploads/**", "/api/v1/uploads/**")
                .addResourceLocations(uploadPath, "file:" + uploadDir + "/");
    }

    /**
     * CORS для всех путей. Дублирует настройку из {@code SecurityConfig.corsConfigurationSource()}
     * — см. «Осторожно» в Javadoc класса.
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS", "HEAD")
                .allowedHeaders("*")
                .allowCredentials(true);
    }
}
