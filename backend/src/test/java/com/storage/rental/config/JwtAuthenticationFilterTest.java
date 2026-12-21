package com.storage.rental.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import com.storage.rental.service.JwtService;

import io.qameta.allure.*;

@Epic("Security")
@Feature("JwtAuthenticationFilter")
@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock private JwtService jwtService;
    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        filter = new JwtAuthenticationFilter(jwtService);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private MockHttpServletRequest req(String authHeader) {
        MockHttpServletRequest r = new MockHttpServletRequest();
        if (authHeader != null) r.addHeader("Authorization", authHeader);
        return r;
    }

    @Test
    @Story("Фильтр")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("нет Authorization → пропускает без аутентификации")
    void noHeader_passesThrough() throws Exception {
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(req(null), new MockHttpServletResponse(), chain);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(chain.getRequest()).isNotNull(); // chain вызван
    }

    @Test
    @Story("Фильтр")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("Authorization без Bearer → пропускает без аутентификации")
    void nonBearer_passesThrough() throws Exception {
        filter.doFilter(req("Basic abc"), new MockHttpServletResponse(), new MockFilterChain());
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    @Story("Фильтр")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("валидный Bearer без role claim → authorities пустые (старый токен)")
    void validBearer_noRoleClaim_emptyAuthorities() throws Exception {
        when(jwtService.isTokenValid("old-token")).thenReturn(true);
        when(jwtService.extractClientId("old-token")).thenReturn(42L);
        when(jwtService.extractRole("old-token")).thenReturn(null);

        filter.doFilter(
                req("Bearer old-token"), new MockHttpServletResponse(), new MockFilterChain());

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        assertThat(auth.getAuthorities()).isEmpty();
    }

    @Test
    @Story("Фильтр")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("валидный Bearer → Authentication с clientId и ROLE_CLIENT")
    void validBearer_setsAuthentication() throws Exception {
        when(jwtService.isTokenValid("good-token")).thenReturn(true);
        when(jwtService.extractClientId("good-token")).thenReturn(42L);
        when(jwtService.extractRole("good-token")).thenReturn("CLIENT");

        filter.doFilter(
                req("Bearer good-token"), new MockHttpServletResponse(), new MockFilterChain());

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        assertThat(auth.getPrincipal()).isEqualTo(42L);
        assertThat(auth.getAuthorities())
                .extracting(a -> a.getAuthority())
                .containsExactly("ROLE_CLIENT");
    }

    @Test
    @Story("Фильтр")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("невалидный Bearer → аутентификация не устанавливается")
    void invalidBearer_doesNotAuthenticate() throws Exception {
        when(jwtService.isTokenValid("bad-token")).thenReturn(false);

        filter.doFilter(
                req("Bearer bad-token"), new MockHttpServletResponse(), new MockFilterChain());

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
}
