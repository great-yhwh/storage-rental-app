package com.storage.rental.config;

import java.util.List;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.storage.rental.service.AdminUserDetailsService;

/**
 * Конфигурация Spring Security: три независимые цепочки фильтров (статика, админка, мобильное API)
 * и общий CORS.
 *
 * <p>Три цепочки, разделённые по {@code securityMatcher} и упорядоченные через {@code @Order}:
 *
 * <ol>
 *   <li><b>Order 0 — статика и медиа.</b> {@code /uploads/**}, {@code /css/**}, {@code /images/**},
 *       {@code /js/**}, {@code /favicon.ico} — доступны всем без аутентификации. Без сессии ({@code
 *       STATELESS}).
 *   <li><b>Order 1 — веб-админка.</b> {@code /admin/**}, {@code /admin-login}, {@code
 *       /admin-logout}. Form-login + HTTP-сессия ({@code IF_REQUIRED}). Требует роль {@code
 *       ROLE_ADMIN} для {@code /admin/**}. Использует {@link AdminUserDetailsService} + {@code
 *       BCrypt}.
 *   <li><b>Order 2 — мобильное API.</b> {@code /api/**}, {@code /ws/**}, Swagger.
 *       JWT-аутентификация через {@link JwtAuthenticationFilter}. {@code STATELESS}. Публичные
 *       эндпоинты — регистрация, логин, витрина, Swagger.
 * </ol>
 *
 * <p><b>Осторожно (важно):</b>
 *
 * <ul>
 *   <li><b>API-цепочка не проверяет роли.</b> В {@code apiFilterChain} для защищённых эндпоинтов
 *       стоит только {@code .anyRequest().authenticated()}. Это значит, что <b>любой
 *       аутентифицированный клиент</b> (не админ) получает доступ ко всем {@code /api/**}, которые
 *       не перечислены в {@code permitAll}. Если {@code AdminController} живёт под {@code /api/**}
 *       (например, {@code /api/v1/admin/**}) — <b>клиент может дёргать админские эндпоинты</b>.
 *       <b>Проверьте пути контроллеров.</b> Если админ-API есть, нужно добавить {@code
 *       .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")} до {@code
 *       .anyRequest().authenticated()}, и убедиться, что {@link JwtAuthenticationFilter} кладёт в
 *       {@code Authentication} роль (сейчас — {@code Collections.emptyList()}).
 *   <li><b>{@link JwtAuthenticationFilter} не выставляет authorities.</b> {@code new
 *       UsernamePasswordAuthenticationToken(clientId, null, Collections.emptyList())} — у
 *       аутентификации <b>нет ролей</b>. Поэтому {@code hasRole("ADMIN")} / {@code
 *       hasAuthority(...)} на API-цепочке <b>всегда false</b>. Если добавите ролевую проверку —
 *       фильтр придётся доработать (положить {@code ROLE_CLIENT} / {@code ROLE_ADMIN} в
 *       authorities, например, на основе claim'а в токене).
 *   <li><b>CORS: {@code allowedOriginPatterns("*")} + {@code allowCredentials(true)}.</b> Spring
 *       допускает такую комбинацию (в отличие от {@code allowedOrigins("*")}, который с credentials
 *       не работает), но фактически это значит «принимаем запросы с любого origin с credentials».
 *       Для API на JWT (без cookies) credentials не нужны — можно поставить {@code
 *       allowCredentials(false)} и сузить {@code allowedOriginPatterns} до конкретных доменов на
 *       проде. Сейчас — <b>широко открыто</b>.
 *   <li><b>CSRF отключён во всех цепочках.</b> Для stateless API с JWT (в заголовке, не в cookie) —
 *       это правильно. Для админки с form-login + сессия — <b>CSRF-защита обычно нужна</b>: cookie
 *       {@code JSESSIONID} уйдёт с любого стороннего POST-запроса, если браузер пользователя
 *       залогинен в админке. Сейчас {@code csrf(AbstractHttpConfigurer::disable)} и в admin-цепочке
 *       — это <b>потенциальная CSRF-уязвимость админки</b>. Если админка — внутренний инструмент,
 *       риск ниже, но стоит включить CSRF (Spring добавляет {@code _csrf} в формы Thymeleaf
 *       автоматически).
 *   <li><b>Публичные эндпоинты API.</b> {@code /api/v1/clients} и {@code /api/v1/clients/login} —
 *       регистрация и вход. {@code /api/v1/storage/available} и {@code /api/v1/storage/units/**} —
 *       витрина. {@code /ws/**} — WebSocket (аутентификация — на уровне {@code
 *       WebSocketAuthInterceptor}, см. отдельный Javadoc). Swagger — публично (для dev-удобства; на
 *       проде стоит закрыть).
 *   <li><b>{@code /api/v1/storage/units/**} в {@code permitAll} — это GET-only или все методы?</b>
 *       {@code permitAll} разрешает <b>все</b> HTTP-методы по этим путям. Если {@code
 *       StorageController} под {@code /api/v1/storage/units} имеет не только GET, но и
 *       POST/PUT/DELETE — они тоже открыты всем. Проверьте контроллер; если мутации есть — нужно
 *       ограничить методы ({@code requestMatchers(HttpMethod.GET, ...).permitAll()}).
 *   <li><b>Статическая цепочка ({@code @Order(0)}) — {@code anyRequest().permitAll()}.</b> Матчится
 *       только на перечисленные префиксы, всё остальное «проваливается» в другие цепочки (по
 *       порядку). Это ок.
 *   <li><b>Admin-цепочка: {@code defaultSuccessUrl("/admin/requests", true)}.</b> Флаг {@code true}
 *       означает «всегда редиректить на эту страницу после логина, даже если был запрошен другой
 *       URL». Обычно хотят {@code false} — тогда пользователь вернётся туда, куда шёл. Сейчас —
 *       принудительно на список заявок. Не баг, но поведение стоит зафиксировать.
 *   <li><b>Admin-цепочка: {@code sessionCreationPolicy(IF_REQUIRED)}.</b> Сессия создаётся при
 *       логине. Ок. Но нет настройки таймаута/конкурентных сессий — при необходимости добавляйте в
 *       {@code application.properties} ({@code server.servlet.session.timeout}).
 *   <li><b>Нет {@code exceptionHandling}.</b> Для API при неаутентифицированном запросе к
 *       защищённому эндпоинту Spring вернёт <b>403</b> (или редирект на форму логина по умолчанию),
 *       а не <b>401</b>. Для JWT-API обычно хотят 401 с JSON-телом. Сейчас — стандартное поведение
 *       Spring, что для мобильного клиента может быть неожиданно. Кандидат на добавление {@code
 *       exceptionHandling(e -> e.authenticationEntryPoint(...))}.
 *   <li><b>{@code @EnableWebSecurity}</b> — нужен, чтобы Spring Security применил конфигурацию. Ок.
 *   <li><b>Порядок цепочек.</b> {@code @Order(0/1/2)} — чем меньше число, тем раньше применяется.
 *       Матчеры должны быть непересекающимися, иначе «победит» первая подходящая цепочка. Сейчас
 *       матчеры не пересекаются — ок.
 * </ul>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtFilter;
    private final AdminUserDetailsService adminUserDetailsService;
    private final PasswordEncoder passwordEncoder;

    public SecurityConfig(
            JwtAuthenticationFilter jwtFilter,
            AdminUserDetailsService adminUserDetailsService,
            PasswordEncoder passwordEncoder) {
        this.jwtFilter = jwtFilter;
        this.adminUserDetailsService = adminUserDetailsService;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Провайдер аутентификации для админки: {@link AdminUserDetailsService} + {@link
     * PasswordEncoder} (BCrypt). Используется в admin-цепочке для form-login.
     */
    @Bean
    public DaoAuthenticationProvider adminAuthenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(adminUserDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder);
        return authProvider;
    }

    // =========================================================================
    // 0. Цепочка для медиа-файлов и статики: доступна ВСЕМ без авторизации
    // =========================================================================
    /**
     * Цепочка 0: статика и медиа — без аутентификации. Матчится на {@code /uploads/**}, {@code
     * /css/**}, {@code /images/**}, {@code /js/**}, {@code /favicon.ico}.
     */
    @Bean
    @Order(0)
    public SecurityFilterChain staticResourcesFilterChain(HttpSecurity http) throws Exception {
        http.securityMatcher(
                        "/uploads/**",
                        "/api/v1/uploads/**",
                        "/css/**",
                        "/images/**",
                        "/js/**",
                        "/favicon.ico")
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(
                        session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());

        return http.build();
    }

    // =========================================================================
    // 1. Цепочка для веб-админки (/admin/**, /admin-login)
    // =========================================================================
    /**
     * Цепочка 1: веб-админка. Form-login + HTTP-сессия, роль {@code ROLE_ADMIN} для {@code
     * /admin/**}.
     *
     * <p><b>Осторожно:</b> CSRF отключён, хотя для form-login + cookie-сессии он обычно нужен. См.
     * Javadoc класса.
     */
    @Bean
    @Order(1)
    public SecurityFilterChain adminFilterChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/admin/**", "/admin-login", "/admin-logout")
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(
                        session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .authenticationProvider(adminAuthenticationProvider())
                .authorizeHttpRequests(
                        auth ->
                                auth.requestMatchers("/admin-login")
                                        .permitAll()
                                        .requestMatchers("/admin/**")
                                        .hasRole("ADMIN")
                                        .anyRequest()
                                        .authenticated())
                .formLogin(
                        form ->
                                form.loginPage("/admin-login")
                                        .loginProcessingUrl("/admin-login")
                                        .defaultSuccessUrl("/admin/requests", true)
                                        .failureUrl("/admin-login?error=true")
                                        .permitAll())
                .logout(
                        logout ->
                                logout.logoutUrl("/admin-logout")
                                        .logoutSuccessUrl("/admin-login?logout=true")
                                        .invalidateHttpSession(true)
                                        .deleteCookies("JSESSIONID")
                                        .permitAll());

        return http.build();
    }

    // =========================================================================
    // 2. Цепочка для мобильного API: /api/**, /ws/**, Swagger (JWT)
    // =========================================================================
    /**
     * Цепочка 2: мобильное API. JWT-аутентификация через {@link JwtAuthenticationFilter}.
     *
     * <p><b>Осторожно:</b>
     *
     * <ul>
     *   <li>Для защищённых эндпоинтов используется только {@code authenticated()} — <b>без проверки
     *       роли</b>. Любой аутентифицированный клиент имеет доступ ко всем {@code /api/**}, не
     *       перечисленным в {@code permitAll}. Если админ-API находится под {@code /api/**} —
     *       клиент может его дёргать. См. Javadoc класса.
     *   <li>{@code /api/v1/storage/units/**} в {@code permitAll} разрешает все HTTP-методы по этому
     *       пути. Если там есть POST/PUT/DELETE — они тоже открыты всем.
     * </ul>
     */
    @Bean
    @Order(2)
    public SecurityFilterChain apiFilterChain(HttpSecurity http) throws Exception {
        http.securityMatcher(
                        "/api/**",
                        "/ws/**",
                        "/swagger-ui/**",
                        "/swagger-ui.html",
                        "/v3/api-docs/**")
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(
                        session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(
                        auth ->
                                auth.requestMatchers(
                                                HttpMethod.POST,
                                                "/api/v1/clients",
                                                "/api/v1/clients/login")
                                        .permitAll()
                                        .requestMatchers(
                                                HttpMethod.GET,
                                                "/api/v1/storage/available",
                                                "/api/v1/storage/units/**")
                                        .permitAll()
                                        .requestMatchers(
                                                "/ws/**",
                                                "/swagger-ui/**",
                                                "/swagger-ui.html",
                                                "/v3/api-docs/**")
                                        .permitAll()
                                        .anyRequest()
                                        .authenticated())
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    // =========================================================================
    // Общая конфигурация CORS для работы с приложением и браузером
    // =========================================================================
    /**
     * CORS для всех путей.
     *
     * <p><b>Осторожно:</b> {@code allowedOriginPatterns("*")} + {@code allowCredentials(true)} —
     * очень широкая настройка. Для API на JWT (без cookies) credentials можно отключить и сузить
     * origins на проде. См. Javadoc класса.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(List.of("*"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS", "HEAD"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    /**
     * Отключает автоматическую регистрацию {@link JwtAuthenticationFilter} как servlet-фильтра
     * (Spring Boot делает это для любого бина типа {@code Filter} — {@code @Component} на фильтре).
     *
     * <p>Без этого фильтр выполняется <b>дважды</b> (servlet-конвейер + API security-цепочка) и —
     * главное — срабатывает для <b>всех</b> запросов, включая {@code /admin/**} (Thymeleaf,
     * form-login). Если клиент с валидным JWT зайдёт в админку — фильтр установит {@code
     * Authentication} с {@code clientId} (Long), что конфликтует с админской аутентификацией.
     *
     * <p>С отключённой регистрацией фильтр остаётся только в {@code apiFilterChain} через {@code
     * addFilterBefore} — работает для {@code /api/**}, {@code /ws/**}, Swagger. См. {@code
     * docs/review.md} #17.
     */
    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter> jwtAuthenticationFilterRegistration(
            JwtAuthenticationFilter filter) {
        FilterRegistrationBean<JwtAuthenticationFilter> registration =
                new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }
}
