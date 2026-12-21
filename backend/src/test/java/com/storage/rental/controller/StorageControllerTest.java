package com.storage.rental.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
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
import com.storage.rental.dto.MyRequestDto;
import com.storage.rental.exception.GlobalRestExceptionHandler;
import com.storage.rental.factory.TestDataFactory;
import com.storage.rental.service.StorageService;

import io.qameta.allure.*;

@Epic("Storage")
@Feature("StorageController")
@ExtendWith(MockitoExtension.class)
class StorageControllerTest {

    @Mock private StorageService storageService;

    private MockMvc mockMvc;
    private final ObjectMapper om = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc =
                MockMvcBuilders.standaloneSetup(new StorageController(storageService))
                        .setControllerAdvice(new GlobalRestExceptionHandler())
                        .build();
    }

    private Authentication auth(long id) {
        return new UsernamePasswordAuthenticationToken(id, null, List.of());
    }

    @Test
    @Story("Витрина")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("GET /api/v1/storage/available: возвращает список")
    void getAvailableUnits() throws Exception {
        when(storageService.getAvailableUnits()).thenReturn(List.of(TestDataFactory.storageUnit()));

        mockMvc.perform(get("/api/v1/storage/available"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].number").value(TestDataFactory.DEFAULT_UNIT_NUMBER));
    }

    @Test
    @Story("Юнит")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("GET /api/v1/storage/units/{id}: возвращает юнит")
    void getUnitById() throws Exception {
        when(storageService.getUnitById(10L)).thenReturn(TestDataFactory.storageUnit());

        mockMvc.perform(get("/api/v1/storage/units/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value(TestDataFactory.DEFAULT_UNIT_NUMBER));
    }

    @Test
    @Story("Юнит")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("GET /api/v1/storage/units/{id}: скрытый/несуществующий → 404")
    void getUnitById_notFound_returns404() throws Exception {
        when(storageService.getUnitById(999L))
                .thenThrow(
                        new org.springframework.web.server.ResponseStatusException(
                                org.springframework.http.HttpStatus.NOT_FOUND, "Бокс не найден"));

        mockMvc.perform(get("/api/v1/storage/units/999")).andExpect(status().isNotFound());
    }

    @Test
    @Story("Заявка")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("POST /api/v1/storage/requests: юнит занят → 409")
    void createRequest_busyUnit_returns409() throws Exception {
        when(storageService.createRentalRequest(anyLong(), any()))
                .thenThrow(
                        new org.springframework.web.server.ResponseStatusException(
                                org.springframework.http.HttpStatus.CONFLICT, "Бокс уже занят"));

        mockMvc.perform(
                        post("/api/v1/storage/requests")
                                .principal(auth(1L))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(om.writeValueAsString(TestDataFactory.rentalRequestDto())))
                .andExpect(status().isConflict());
    }

    @Test
    @Story("Заявка")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("POST /api/v1/storage/requests: создаёт заявку")
    void createRequest() throws Exception {
        when(storageService.createRentalRequest(anyLong(), any()))
                .thenReturn(TestDataFactory.request());

        mockMvc.perform(
                        post("/api/v1/storage/requests")
                                .principal(auth(1L))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(om.writeValueAsString(TestDataFactory.rentalRequestDto())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(TestDataFactory.DEFAULT_REQUEST_ID));
    }

    @Test
    @Story("Мои заявки")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("GET /api/v1/storage/my-requests: возвращает список DTO")
    void getMyRequests() throws Exception {
        MyRequestDto dto =
                new MyRequestDto(
                        1L,
                        "NEW",
                        "Новая",
                        null,
                        10L,
                        "A-101",
                        5,
                        "Москва",
                        "Тверская",
                        "1",
                        "2",
                        "/uploads/units/x.jpg",
                        "15000",
                        3);
        when(storageService.getMyRequests(1L)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/v1/storage/my-requests").principal(auth(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].statusCode").value("NEW"))
                .andExpect(jsonPath("$[0].totalAmount").value("15000"))
                .andExpect(jsonPath("$[0].months").value(3));
    }
}
