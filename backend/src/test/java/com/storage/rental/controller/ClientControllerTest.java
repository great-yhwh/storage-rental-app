package com.storage.rental.controller;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storage.rental.dto.ClientCreateDto;
import com.storage.rental.entity.Client;
import com.storage.rental.exception.ConflictException;
import com.storage.rental.exception.GlobalRestExceptionHandler;
import com.storage.rental.exception.NotFoundException;
import com.storage.rental.exception.UnauthorizedException;
import com.storage.rental.factory.TestDataFactory;
import com.storage.rental.service.ClientService;
import com.storage.rental.service.JwtService;

import io.qameta.allure.*;

@Epic("Clients")
@Feature("ClientController")
@ExtendWith(MockitoExtension.class)
class ClientControllerTest {

    @Mock private ClientService clientService;
    @Mock private JwtService jwtService;

    private MockMvc mockMvc;
    private final ObjectMapper om = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc =
                MockMvcBuilders.standaloneSetup(new ClientController(clientService, jwtService))
                        .setControllerAdvice(new GlobalRestExceptionHandler())
                        .build();
    }

    private Authentication authFor(long id) {
        return new UsernamePasswordAuthenticationToken(id, null, List.of());
    }

    // ============ registerClient ============

    @Test
    @Story("Регистрация")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("POST /api/v1/clients: успех → 200 + token")
    void register_happyPath() throws Exception {
        Client client = TestDataFactory.client();
        when(clientService.createClient(any(ClientCreateDto.class))).thenReturn(client);
        when(jwtService.generateToken(client.getId(), client.getPhone())).thenReturn("jwt-token");

        mockMvc.perform(
                        post("/api/v1/clients")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(om.writeValueAsString(TestDataFactory.clientCreateDto())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token"))
                .andExpect(jsonPath("$.id").value(client.getId()))
                .andExpect(jsonPath("$.firstName").value(client.getFirstName()));
    }

    @Test
    @Story("Регистрация")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("POST /api/v1/clients: телефон занят → 409")
    void register_phoneExists_returns409() throws Exception {
        when(clientService.createClient(any())).thenThrow(new ConflictException("занят"));

        mockMvc.perform(
                        post("/api/v1/clients")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(om.writeValueAsString(TestDataFactory.clientCreateDto())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    @Story("Регистрация")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("POST /api/v1/clients: firstName = null → 200, firstName = ''")
    void register_nullFirstName_returnsOkWithEmptyFirstName() throws Exception {
        Client client = TestDataFactory.client();
        client.setFirstName(null);
        when(clientService.createClient(any())).thenReturn(client);
        when(jwtService.generateToken(anyLong(), any())).thenReturn("t");

        mockMvc.perform(
                        post("/api/v1/clients")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(om.writeValueAsString(TestDataFactory.clientCreateDto())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value(""));
    }

    // ============ login ============

    @Test
    @Story("Логин")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("POST /api/v1/clients/login: успех → 200 + token")
    void login_happyPath() throws Exception {
        Client client = TestDataFactory.client();
        when(clientService.authenticate(client.getPhone(), "secret123")).thenReturn(client);
        when(jwtService.generateToken(client.getId(), client.getPhone())).thenReturn("jwt-token");

        mockMvc.perform(
                        post("/api/v1/clients/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(om.writeValueAsString(TestDataFactory.loginDto())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token"));
    }

    @Test
    @Story("Логин")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("POST /api/v1/clients/login: неверные данные → 401")
    void login_wrongCredentials_returns401() throws Exception {
        when(clientService.authenticate(any(), any()))
                .thenThrow(new UnauthorizedException("неверные"));

        mockMvc.perform(
                        post("/api/v1/clients/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(om.writeValueAsString(TestDataFactory.loginDto())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").exists());
    }

    // ============ updateProfile ============

    @Test
    @Story("Профиль")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("PUT /api/v1/clients/profile: успех → 200")
    void updateProfile_happyPath() throws Exception {
        Client client = TestDataFactory.client();
        when(clientService.updateProfile(1L, TestDataFactory.clientUpdateDto())).thenReturn(client);

        mockMvc.perform(
                        put("/api/v1/clients/profile")
                                .principal(authFor(1L))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(om.writeValueAsString(TestDataFactory.clientUpdateDto())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value(client.getPhone()));
    }

    @Test
    @Story("Профиль")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("PUT /api/v1/clients/profile: email занят → 409")
    void updateProfile_conflict_returns409() throws Exception {
        when(clientService.updateProfile(anyLong(), any()))
                .thenThrow(new ConflictException("занят"));

        mockMvc.perform(
                        put("/api/v1/clients/profile")
                                .principal(authFor(1L))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(om.writeValueAsString(TestDataFactory.clientUpdateDto())))
                .andExpect(status().isConflict());
    }

    @Test
    @Story("Профиль")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("PUT /api/v1/clients/profile: клиент не найден → 404")
    void updateProfile_notFound_returns404() throws Exception {
        when(clientService.updateProfile(anyLong(), any()))
                .thenThrow(new NotFoundException("не найден"));

        mockMvc.perform(
                        put("/api/v1/clients/profile")
                                .principal(authFor(1L))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(om.writeValueAsString(TestDataFactory.clientUpdateDto())))
                .andExpect(status().isNotFound());
    }

    @Test
    @Story("Профиль")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("PUT /api/v1/clients/profile: firstName/lastName = null → 200, пустые строки")
    void updateProfile_nullNames_returnsOkWithEmptyStrings() throws Exception {
        Client client = TestDataFactory.client();
        client.setFirstName(null);
        client.setLastName(null);
        when(clientService.updateProfile(eq(1L), any())).thenReturn(client);

        mockMvc.perform(
                        put("/api/v1/clients/profile")
                                .principal(authFor(1L))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(om.writeValueAsString(TestDataFactory.clientUpdateDto())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value(""))
                .andExpect(jsonPath("$.lastName").value(""));
    }

    // ============ getMe ============

    @Test
    @Story("Профиль")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("GET /api/v1/clients/me: успех → 200")
    void getMe_happyPath() throws Exception {
        Client client = TestDataFactory.client(1L);
        when(clientService.getById(1L)).thenReturn(client);

        mockMvc.perform(get("/api/v1/clients/me").principal(authFor(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value(client.getPhone()))
                .andExpect(jsonPath("$.email").value(client.getEmail()));
    }

    @Test
    @Story("Профиль")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("GET /api/v1/clients/me: не найден → 404")
    void getMe_notFound_returns404() throws Exception {
        when(clientService.getById(1L)).thenThrow(new NotFoundException("не найден"));

        mockMvc.perform(get("/api/v1/clients/me").principal(authFor(1L)))
                .andExpect(status().isNotFound());
    }
}
