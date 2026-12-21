package com.storage.rental.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.storage.rental.entity.AdminUser;
import com.storage.rental.factory.TestDataFactory;
import com.storage.rental.repository.AdminUserRepository;

import io.qameta.allure.*;

@Epic("Security")
@Feature("AdminUserDetailsService")
@ExtendWith(MockitoExtension.class)
class AdminUserDetailsServiceTest {

    @Mock private AdminUserRepository adminUserRepository;

    @InjectMocks private AdminUserDetailsService service;

    @Test
    @Story("Загрузка администратора")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("loadUserByUsername: активный админ → UserDetails с ролью")
    void loadUserByUsername_activeAdmin_returnsDetails() {
        AdminUser admin = TestDataFactory.adminUser();
        admin.setUsername("root");
        when(adminUserRepository.findByUsername("root")).thenReturn(Optional.of(admin));

        UserDetails details = service.loadUserByUsername("root");

        assertThat(details.getUsername()).isEqualTo("root");
        assertThat(details.getPassword()).isEqualTo(admin.getPassword());
        assertThat(details.isEnabled()).isTrue();
        assertThat(details.getAuthorities())
                .extracting(a -> a.getAuthority())
                .containsExactly("ROLE_ADMIN");
    }

    @Test
    @Story("Загрузка администратора")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("loadUserByUsername: неактивный админ → disabled")
    void loadUserByUsername_inactiveAdmin_disabled() {
        AdminUser admin = TestDataFactory.adminUser();
        admin.setActive(false);
        when(adminUserRepository.findByUsername(admin.getUsername()))
                .thenReturn(Optional.of(admin));

        UserDetails details = service.loadUserByUsername(admin.getUsername());

        assertThat(details.isEnabled()).isFalse();
    }

    @Test
    @Story("Загрузка администратора")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("loadUserByUsername: админ не найден → UsernameNotFoundException")
    void loadUserByUsername_notFound_throws() {
        when(adminUserRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserByUsername("ghost"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
