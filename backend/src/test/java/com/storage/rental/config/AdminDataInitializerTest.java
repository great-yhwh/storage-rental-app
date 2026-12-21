package com.storage.rental.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.storage.rental.entity.AdminUser;
import com.storage.rental.repository.AdminUserRepository;

import io.qameta.allure.*;

@Epic("Security")
@Feature("AdminDataInitializer")
@ExtendWith(MockitoExtension.class)
class AdminDataInitializerTest {

    @Mock private AdminUserRepository adminUserRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @InjectMocks private AdminDataInitializer initializer;

    private void setConfig(String username, String password) {
        ReflectionTestUtils.setField(initializer, "defaultUsername", username);
        ReflectionTestUtils.setField(initializer, "defaultPassword", password);
    }

    @Test
    @Story("Инициализация")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("run: админа нет → создаёт с ролью ROLE_ADMIN и хешем пароля")
    void run_adminNotExists_createsAdmin() {
        setConfig("admin", "secret");
        when(adminUserRepository.existsByUsername("admin")).thenReturn(false);
        when(passwordEncoder.encode("secret")).thenReturn("hashed");

        initializer.run();

        ArgumentCaptor<AdminUser> captor = ArgumentCaptor.forClass(AdminUser.class);
        verify(adminUserRepository).save(captor.capture());
        AdminUser saved = captor.getValue();
        assertThat(saved.getUsername()).isEqualTo("admin");
        assertThat(saved.getPassword()).isEqualTo("hashed");
        assertThat(saved.getRole()).isEqualTo("ROLE_ADMIN");
    }

    @Test
    @Story("Инициализация")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("run: админ уже есть → no-op")
    void run_adminExists_doesNothing() {
        setConfig("admin", "secret");
        when(adminUserRepository.existsByUsername("admin")).thenReturn(true);

        initializer.run();

        verify(adminUserRepository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }
}
