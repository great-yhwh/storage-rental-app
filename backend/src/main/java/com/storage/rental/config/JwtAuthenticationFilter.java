package com.storage.rental.config;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.storage.rental.service.JwtService;

/**
 * Фильтр, извлекающий JWT из заголовка {@code Authorization: Bearer ...} и устанавливающий {@code
 * Authentication} в {@link SecurityContextHolder}.
 *
 * <p>Вставляется в API-цепочку перед {@code UsernamePasswordAuthenticationFilter} (см. {@code
 * SecurityConfig}). На каждый запрос:
 *
 * <ol>
 *   <li>Читает заголовок {@code Authorization}.
 *   <li>Если заголовка нет или он не начинается с {@code "Bearer "} — пропускает запрос как
 *       анонимный.
 *   <li>Иначе извлекает токен, проверяет валидность через {@link JwtService#isTokenValid(String)}.
 *   <li>Если валиден — достаёт {@code clientId} и кладёт в {@code SecurityContext} {@link
 *       UsernamePasswordAuthenticationToken} с {@code principal = clientId}, {@code credentials =
 *       null}, {@code authorities = emptyList}.
 * </ol>
 *
 * <p>Контроллеры потом могут получить {@code clientId} через {@code @AuthenticationPrincipal Long
 * clientId} или {@code SecurityContextHolder.getContext().getAuthentication().getPrincipal()}.
 *
 * <p><b>Осторожно (важно):</b>
 *
 * <ul>
 *   <li><b>Authorities пустые.</b> {@code Collections.emptyList()} — у аутентификации <b>нет
 *       ролей</b>. {@code hasRole("ADMIN")} / {@code hasAuthority(...)} на API-цепочке всегда
 *       false. Если добавите ролевую проверку на API — фильтр придётся доработать: класть роль
 *       (например, {@code ROLE_CLIENT} для клиентов) в authorities. Сейчас API-цепочка полагается
 *       только на {@code authenticated()} — и это единственное, что «работает».
 *   <li><b>Нет обработки истёкшего/невалидного токена.</b> Если {@code isTokenValid} вернул {@code
 *       false} — фильтр просто пропускает запрос без аутентификации. Дальше {@code
 *       authorizeHttpRequests} отклонит запрос (403/401), если эндпоинт защищён. Это
 *       <b>корректно</b>: клиент без валидного токена не получит доступ. Но клиенту не приходит
 *       явного «токен истёк» — он видит просто 403. Для UX стоит добавить {@code
 *       AuthenticationEntryPoint} с осмысленным JSON-телом (например, {@code
 *       {"error":"token_expired"}}) — это делается в {@code SecurityConfig.exceptionHandling}.
 *   <li><b>{@link JwtService#extractClientId(String)} может бросить исключение</b> (см. Javadoc
 *       {@code JwtService}) — оно не ловится здесь. Если токен валиден по подписи/сроку, но claim
 *       {@code clientId} отсутствует или не того типа — фильтр упадёт с {@code JwtException} /
 *       {@code RequiredTypeException}, запрос получит 500. Стоит обернуть извлечение в {@code
 *       try/catch} и трактовать ошибку как «невалидный токен».
 *   <li><b>Нет проверки, что клиент существует/активен.</b> После смены/удаления клиента его JWT
 *       продолжает работать до истечения срока. Нет отзыва токена (см. Javadoc {@code JwtService}).
 *       Если это критично — нужен blacklist в Redis или короткий TTL + refresh.
 *   <li><b>{@code principal = clientId} (Long).</b> Контроллеры должны явно объявить тип:
 *       {@code @AuthenticationPrincipal Long clientId} или {@code (Long) auth.getPrincipal()}. Если
 *       ожидается {@code Client} — придётся дополнительно сходить в БД (или в Redis-кэш через
 *       {@code ClientService.getById}).
 *   <li><b>Фильтр зарегистрирован как {@code @Component}.</b> Spring Boot автоматически
 *       регистрирует его <b>и</b> как servlet-фильтр в общем конвейере, <b>и</b> мы вручную
 *       добавляем его в API-цепочку ({@code addFilterBefore(jwtFilter, ...)}). Это значит, что
 *       фильтр может выполниться <b>дважды</b> на одном запросе. Обычно безвредно (идемпотентно —
 *       токен один и тот же), но <b>неправильно</b>. Чтобы избежать двойной регистрации, нужно либо
 *       <ul>
 *         <li>убрать {@code @Component} и создавать бин явно {@code @Bean} в {@code SecurityConfig}
 *             (или другом {@code @Configuration});
 *         <li>либо зарегистрировать {@code FilterRegistrationBean} с {@code setEnabled(false)} для
 *             этого бина.
 *       </ul>
 *       См. также: фильтр не {@code @Order}-аннотированный — порядок в общем конвейере определяется
 *       Spring Boot'ом, а в Security-цепочке — {@code addFilterBefore}. Двойной запуск может
 *       приводить к неожиданностям, если фильтр начнёт делать что-то неидемпотентное.
 *   <li><b>{@code OncePerRequestFilter}</b> гарантирует выполнение не более одного раза <b>за
 *       запрос в рамках одного конвейера</b>, но не спасает от двойной регистрации
 *       (servlet-конвейер + Security-цепочка).
 *   <li><b>{@code Bearer } — с пробелом.</b> {@code startsWith("Bearer ")} корректно. Токен
 *       извлекается {@code substring(7)} — тоже корректно (7 = длина {@code "Bearer "}).
 *   <li><b>Нет логирования.</b> При отладке проблем с токеном (истёк, неверная подпись) в логах
 *       ничего нет. Полезно добавить debug-лог с причиной отказа, <b>не логируя сам токен</b>.
 * </ul>
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    /**
     * Проверяет {@code Authorization: Bearer ...} и, если токен валиден, устанавливает {@code
     * Authentication} с {@code principal = clientId}.
     *
     * <p>Если заголовка нет, токен невалиден или при извлечении {@code clientId} произошла ошибка —
     * запрос продолжается анонимным (дальше его отклонит {@code authorizeHttpRequests}, если
     * эндпоинт защищён).
     *
     * <p><b>Осторожно:</b> {@code jwtService.extractClientId(token)} не обёрнут в {@code try/catch}
     * — исключение из JJWT (например, {@code RequiredTypeException}) приведёт к 500. См.
     * «Осторожно» в Javadoc класса.
     */
    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);

        if (jwtService.isTokenValid(token)) {
            Long clientId = jwtService.extractClientId(token);
            String role = jwtService.extractRole(token);

            List<SimpleGrantedAuthority> authorities = new ArrayList<>();
            if (role != null && !role.isBlank()) {
                authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
            }

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(clientId, null, authorities);

            SecurityContextHolder.getContext().setAuthentication(authentication);
        }

        filterChain.doFilter(request, response);
    }
}
