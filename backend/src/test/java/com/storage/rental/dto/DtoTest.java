package com.storage.rental.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.qameta.allure.*;

/** Тесты DTO (records): доступ к полям через accessors. */
@Epic("DTO")
class DtoTest {

    @Test
    @DisplayName("ClientCreateDto: accessors")
    void clientCreateDto() {
        ClientCreateDto d = new ClientCreateDto("p", "pw", "f", "l", "e");
        assertThat(d.phone()).isEqualTo("p");
        assertThat(d.password()).isEqualTo("pw");
        assertThat(d.firstName()).isEqualTo("f");
        assertThat(d.lastName()).isEqualTo("l");
        assertThat(d.email()).isEqualTo("e");
    }

    @Test
    @DisplayName("ClientUpdateDto: accessors")
    void clientUpdateDto() {
        ClientUpdateDto d = new ClientUpdateDto("f", "l", "m", "e");
        assertThat(d.firstName()).isEqualTo("f");
        assertThat(d.lastName()).isEqualTo("l");
        assertThat(d.middleName()).isEqualTo("m");
        assertThat(d.email()).isEqualTo("e");
    }

    @Test
    @DisplayName("LoginDto: accessors")
    void loginDto() {
        LoginDto d = new LoginDto("+7", "pw");
        assertThat(d.phone()).isEqualTo("+7");
        assertThat(d.password()).isEqualTo("pw");
    }

    @Test
    @DisplayName("RentalRequestDto: accessors")
    void rentalRequestDto() {
        RentalRequestDto d = new RentalRequestDto(10L, 3, "CARD");
        assertThat(d.unitId()).isEqualTo(10L);
        assertThat(d.months()).isEqualTo(3);
        assertThat(d.paymentType()).isEqualTo("CARD");
    }

    @Test
    @DisplayName("MyRequestDto: accessors")
    void myRequestDto() {
        LocalDateTime now = LocalDateTime.now();
        MyRequestDto d =
                new MyRequestDto(
                        1L, "NEW", "Новая", now, 10L, "A-101", 5, "M", "S", "B", "St", "/i.jpg",
                        "15000", 3);
        assertThat(d.id()).isEqualTo(1L);
        assertThat(d.statusCode()).isEqualTo("NEW");
        assertThat(d.statusName()).isEqualTo("Новая");
        assertThat(d.createdAt()).isEqualTo(now);
        assertThat(d.unitId()).isEqualTo(10L);
        assertThat(d.unitNumber()).isEqualTo("A-101");
        assertThat(d.unitArea()).isEqualTo(5);
        assertThat(d.addressCity()).isEqualTo("M");
        assertThat(d.addressStreet()).isEqualTo("S");
        assertThat(d.addressBlock()).isEqualTo("B");
        assertThat(d.addressStroenie()).isEqualTo("St");
        assertThat(d.imageUrl()).isEqualTo("/i.jpg");
        assertThat(d.totalAmount()).isEqualTo("15000");
        assertThat(d.months()).isEqualTo(3);
    }

    @Test
    @DisplayName("WsMessageDto: accessors + Serializable")
    void wsMessageDto() {
        Map<String, Object> data = Map.of("k", "v");
        WsMessageDto d = new WsMessageDto("TEST", "+7", data);
        assertThat(d.type()).isEqualTo("TEST");
        assertThat(d.targetPhone()).isEqualTo("+7");
        assertThat(d.data()).isEqualTo(data);
        assertThat(d).isInstanceOf(java.io.Serializable.class);
    }
}
