package com.storage.rental.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.time.Duration;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.storage.rental.dto.ClientCreateDto;
import com.storage.rental.dto.ClientUpdateDto;
import com.storage.rental.entity.Client;
import com.storage.rental.exception.ConflictException;
import com.storage.rental.exception.NotFoundException;
import com.storage.rental.exception.UnauthorizedException;
import com.storage.rental.factory.TestDataFactory;
import com.storage.rental.repository.ClientRepository;

import io.qameta.allure.*;

@Epic("Clients")
@Feature("ClientService")
@ExtendWith(MockitoExtension.class)
class ClientServiceTest {

    @Mock private ClientRepository clientRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private RedisTemplate<String, Object> redisTemplate;
    @Mock private ValueOperations<String, Object> valueOps;

    private ObjectMapper objectMapper;
    private ClientService clientService;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        clientService =
                new ClientService(clientRepository, passwordEncoder, redisTemplate, objectMapper);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOps);
    }

    // =====================================================================
    // createClient
    // =====================================================================

    @Test
    @Story("Регистрация")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("createClient: успешная регистрация")
    void createClient_happyPath() {
        ClientCreateDto dto = TestDataFactory.clientCreateDto();
        when(clientRepository.existsByPhone(dto.phone())).thenReturn(false);
        when(clientRepository.existsByEmail(dto.email())).thenReturn(false);
        when(passwordEncoder.encode(dto.password())).thenReturn("hashed");
        when(clientRepository.save(any(Client.class)))
                .thenAnswer(
                        inv -> {
                            Client c = inv.getArgument(0);
                            c.setId(1L);
                            return c;
                        });

        Client created = clientService.createClient(dto);

        assertThat(created.getId()).isEqualTo(1L);
        assertThat(created.getPhone()).isEqualTo(dto.phone());
        assertThat(created.getPassword()).isEqualTo("hashed");
        assertThat(created.getRegisteredAt()).isNotNull();
        verify(passwordEncoder).encode(dto.password());
        verify(clientRepository).save(any(Client.class));
    }

    @Test
    @Story("Регистрация")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("createClient: телефон уже занят → исключение")
    void createClient_phoneExists_throws() {
        ClientCreateDto dto = TestDataFactory.clientCreateDto();
        when(clientRepository.existsByPhone(dto.phone())).thenReturn(true);

        assertThatThrownBy(() -> clientService.createClient(dto))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("телефон");

        verify(clientRepository, never()).save(any());
    }

    @Test
    @Story("Регистрация")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("createClient: email уже занят → исключение")
    void createClient_emailExists_throws() {
        ClientCreateDto dto = TestDataFactory.clientCreateDto();
        when(clientRepository.existsByPhone(dto.phone())).thenReturn(false);
        when(clientRepository.existsByEmail(dto.email())).thenReturn(true);

        assertThatThrownBy(() -> clientService.createClient(dto))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("email");
    }

    // =====================================================================
    // authenticate
    // =====================================================================

    @Test
    @Story("Аутентификация")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("authenticate: успешный вход")
    void authenticate_happyPath() {
        Client client = TestDataFactory.client();
        when(clientRepository.findByPhone(client.getPhone())).thenReturn(Optional.of(client));
        when(passwordEncoder.matches("secret123", client.getPassword())).thenReturn(true);

        Client result = clientService.authenticate(client.getPhone(), "secret123");

        assertThat(result).isSameAs(client);
    }

    @Test
    @Story("Аутентификация")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("authenticate: неверный пароль → единое сообщение 'Неверные учётные данные'")
    void authenticate_wrongPassword_throws() {
        Client client = TestDataFactory.client();
        when(clientRepository.findByPhone(client.getPhone())).thenReturn(Optional.of(client));
        when(passwordEncoder.matches("wrong", client.getPassword())).thenReturn(false);

        assertThatThrownBy(() -> clientService.authenticate(client.getPhone(), "wrong"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Неверные учётные данные");
    }

    @Test
    @Story("Аутентификация")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("authenticate: телефон не найден → единое сообщение 'Неверные учётные данные'")
    void authenticate_phoneNotFound_throws() {
        when(clientRepository.findByPhone("+79990000000")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> clientService.authenticate("+79990000000", "any"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Неверные учётные данные");
    }

    @Test
    @Story("Аутентификация")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName(
            "authenticate: одинаковое сообщение для 'не найден' и 'неверный пароль' (анти-enumeration)")
    void authenticate_sameErrorMessageForNotFoundAndWrongPassword() {
        // Сценарий 1: телефон не найден
        when(clientRepository.findByPhone("+79999999999")).thenReturn(Optional.empty());
        String notFoundMessage =
                org.assertj.core.api.Assertions.catchThrowable(
                                () -> clientService.authenticate("+79999999999", "any"))
                        .getMessage();

        // Сценарий 2: телефон найден, пароль неверный
        Client client = TestDataFactory.client();
        when(clientRepository.findByPhone(client.getPhone())).thenReturn(Optional.of(client));
        when(passwordEncoder.matches("wrong", client.getPassword())).thenReturn(false);
        String wrongPasswordMessage =
                org.assertj.core.api.Assertions.catchThrowable(
                                () -> clientService.authenticate(client.getPhone(), "wrong"))
                        .getMessage();

        // Главное: сообщения ОДИНАКОВЫЕ — иначе user enumeration
        assertThat(notFoundMessage)
                .as("сообщения должны быть одинаковыми — иначе можно перебирать телефоны")
                .isEqualTo(wrongPasswordMessage);
    }

    // =====================================================================
    // getById
    // =====================================================================

    @Test
    @Story("Профиль")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("getById: кэш-промах → читаем из БД и кладём в кэш")
    void getById_cacheMiss_loadsFromDbAndCaches() {
        Client expected = TestDataFactory.client(42L);
        when(valueOps.get("client:profile:42")).thenReturn(null);
        when(clientRepository.findById(42L)).thenReturn(Optional.of(expected));

        Client result = clientService.getById(42L);

        assertThat(result).isSameAs(expected);
        verify(valueOps).set(eq("client:profile:42"), anyString(), any(Duration.class));
    }

    @Test
    @Story("Профиль")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("getById: кэш-попадание → без запроса в БД")
    void getById_cacheHit_returnsFromCache() throws Exception {
        Client cached = TestDataFactory.client(42L);
        String json = objectMapper.writeValueAsString(cached);
        when(valueOps.get("client:profile:42")).thenReturn(json);

        Client result = clientService.getById(42L);

        assertThat(result.getId()).isEqualTo(42L);
        verifyNoInteractions(clientRepository);
    }

    @Test
    @Story("Профиль")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("getById: не найден → исключение")
    void getById_notFound_throws() {
        when(valueOps.get("client:profile:42")).thenReturn(null);
        when(clientRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> clientService.getById(42L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    @Story("Профиль")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("getById: пароль НЕ попадает в Redis-кэш")
    void getById_passwordNotSerializedToCache() {
        Client client = TestDataFactory.client(42L);
        when(valueOps.get("client:profile:42")).thenReturn(null);
        when(clientRepository.findById(42L)).thenReturn(Optional.of(client));

        clientService.getById(42L);

        ArgumentCaptor<String> jsonCaptor = ArgumentCaptor.forClass(String.class);
        verify(valueOps).set(eq("client:profile:42"), jsonCaptor.capture(), any(Duration.class));

        String cachedJson = jsonCaptor.getValue();
        assertThat(cachedJson)
                .as("JSON в Redis-кэше не должен содержать password (даже хеш)")
                .doesNotContain("password")
                .doesNotContain(TestDataFactory.DEFAULT_PASSWORD_HASH);
    }

    // =====================================================================
    // updateProfile
    // =====================================================================

    @Test
    @Story("Профиль")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("updateProfile: успешное обновление + сброс кэша")
    void updateProfile_happyPath() {
        Client existing = TestDataFactory.client(1L);
        existing.setEmail("old@example.com");

        when(clientRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(clientRepository.existsByEmailAndIdNot("new@example.com", 1L)).thenReturn(false);
        when(clientRepository.save(existing)).thenReturn(existing);

        ClientUpdateDto dto = new ClientUpdateDto("Пётр", "Петров", "Петрович", "new@example.com");

        Client result = clientService.updateProfile(1L, dto);

        assertThat(result.getEmail()).isEqualTo("new@example.com");
        assertThat(result.getFirstName()).isEqualTo("Пётр");
        assertThat(result.getLastName()).isEqualTo("Петров");
        assertThat(result.getMiddleName()).isEqualTo("Петрович");
        verify(redisTemplate).delete("client:profile:1");
    }

    @Test
    @Story("Профиль")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("updateProfile: email занят другим → исключение")
    void updateProfile_emailConflict_throws() {
        Client existing = TestDataFactory.client(1L);
        existing.setEmail("old@example.com");

        when(clientRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(clientRepository.existsByEmailAndIdNot("taken@example.com", 1L)).thenReturn(true);

        ClientUpdateDto dto = new ClientUpdateDto(null, null, null, "taken@example.com");

        assertThatThrownBy(() -> clientService.updateProfile(1L, dto))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("email");
    }
}
