package com.storage.rental.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import com.storage.rental.dto.MyRequestDto;
import com.storage.rental.dto.RentalRequestDto;
import com.storage.rental.entity.*;
import com.storage.rental.exception.NotFoundException;
import com.storage.rental.factory.TestDataFactory;
import com.storage.rental.repository.*;

import io.qameta.allure.*;

@Epic("Storage")
@Feature("StorageService")
@ExtendWith(MockitoExtension.class)
class StorageServiceTest {

    @Mock private StorageUnitRepository unitRepository;
    @Mock private RequestRepository requestRepository;
    @Mock private ClientRepository clientRepository;
    @Mock private RequestStatusRepository requestStatusRepository;
    @Mock private RequestTypeRepository requestTypeRepository;
    @Mock private RedisWsPublisher wsPublisher;
    @Mock private TariffRepository tariffRepository;

    @InjectMocks private StorageService storageService;

    // =====================================================================
    // getAvailableUnits
    // =====================================================================

    @Test
    @Story("Витрина")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("getAvailableUnits: читает опубликованные юниты из БД")
    void getAvailableUnits_loadsFromDb() {
        List<StorageUnit> units = List.of(TestDataFactory.storageUnit());
        when(unitRepository.findAllByIsPublishedTrue()).thenReturn(units);

        List<StorageUnit> result = storageService.getAvailableUnits();

        assertThat(result).isEqualTo(units);
        verify(unitRepository).findAllByIsPublishedTrue();
    }

    @Test
    @Story("Витрина")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("getAvailableUnits: пустой результат")
    void getAvailableUnits_empty() {
        when(unitRepository.findAllByIsPublishedTrue()).thenReturn(List.of());

        List<StorageUnit> result = storageService.getAvailableUnits();

        assertThat(result).isEmpty();
    }

    // =====================================================================
    // createRentalRequest
    // =====================================================================

    @Test
    @Story("Заявка на аренду")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("createRentalRequest: успешное создание, сумма считается по тарифу, WS-событие")
    void createRentalRequest_happyPath() {
        Client client = TestDataFactory.client(1L);
        StorageUnit unit = TestDataFactory.storageUnit(); // isPublished = true
        RequestStatus status = TestDataFactory.requestStatus("NEW", "Новая");
        RequestType type = TestDataFactory.requestType("RENT", "Аренда");
        Tariff tariff = TestDataFactory.tariff(); // monthlyPrice = 5000

        when(clientRepository.findById(1L)).thenReturn(Optional.of(client));
        when(unitRepository.findById(unit.getId())).thenReturn(Optional.of(unit));
        when(requestRepository.existsByStorageUnitIdAndStatus_CodeIn(eq(unit.getId()), any()))
                .thenReturn(false);
        when(requestStatusRepository.findByCode("NEW")).thenReturn(Optional.of(status));
        when(requestTypeRepository.findByCode("RENT")).thenReturn(Optional.of(type));
        when(tariffRepository.findFirstByPeriodMonth(anyString())).thenReturn(Optional.of(tariff));
        when(requestRepository.save(any(Request.class)))
                .thenAnswer(
                        inv -> {
                            Request r = inv.getArgument(0);
                            r.setId(100L);
                            return r;
                        });

        RentalRequestDto dto = TestDataFactory.rentalRequestDto(); // months = 3
        Request result = storageService.createRentalRequest(1L, dto);

        assertThat(result.getId()).isEqualTo(100L);
        assertThat(result.getClient()).isSameAs(client);
        assertThat(result.getStorageUnit()).isSameAs(unit);
        assertThat(result.getStatus()).isSameAs(status);
        assertThat(result.getType()).isSameAs(type);
        assertThat(result.getCreatedAt()).isNotNull();

        assertThat(result.getProperties())
                .filteredOn(p -> "totalAmount".equals(p.getName()))
                .extracting(RequestProperty::getValue)
                .containsExactly("15000");
        assertThat(result.getProperties())
                .extracting(RequestProperty::getName)
                .containsExactlyInAnyOrder("months", "paymentType", "totalAmount");

        verify(wsPublisher).broadcast(eq("STORAGE_UPDATE"), any(Map.class));
    }

    @Test
    @Story("Заявка на аренду")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("createRentalRequest: WS-событие публикуется ТОЛЬКО после коммита транзакции")
    void createRentalRequest_broadcastOnlyAfterCommit() {
        // Активируем синхронизацию транзакции вручную (эмуляция @Transactional)
        TransactionSynchronizationManager.initSynchronization();
        try {
            Client client = TestDataFactory.client(1L);
            StorageUnit unit = TestDataFactory.storageUnit();
            RequestStatus status = TestDataFactory.requestStatus("NEW", "Новая");
            RequestType type = TestDataFactory.requestType("RENT", "Аренда");
            Tariff tariff = TestDataFactory.tariff();

            when(clientRepository.findById(1L)).thenReturn(Optional.of(client));
            when(unitRepository.findById(unit.getId())).thenReturn(Optional.of(unit));
            when(requestRepository.existsByStorageUnitIdAndStatus_CodeIn(eq(unit.getId()), any()))
                    .thenReturn(false);
            when(requestStatusRepository.findByCode("NEW")).thenReturn(Optional.of(status));
            when(requestTypeRepository.findByCode("RENT")).thenReturn(Optional.of(type));
            when(tariffRepository.findFirstByPeriodMonth(anyString()))
                    .thenReturn(Optional.of(tariff));
            when(requestRepository.save(any(Request.class)))
                    .thenAnswer(
                            inv -> {
                                Request r = inv.getArgument(0);
                                r.setId(100L);
                                return r;
                            });

            storageService.createRentalRequest(1L, TestDataFactory.rentalRequestDto());

            // До коммита — broadcast НЕ вызывался
            verify(wsPublisher, never()).broadcast(anyString(), any());

            // Эмулируем успешный коммит — синхронизации вызывают afterCommit
            TransactionSynchronizationManager.getSynchronizations()
                    .forEach(TransactionSynchronization::afterCommit);

            // После коммита — broadcast вызван
            verify(wsPublisher).broadcast(eq("STORAGE_UPDATE"), any(Map.class));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    @Story("Заявка на аренду")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("createRentalRequest: при откате транзакции WS-событие НЕ публикуется")
    void createRentalRequest_rollback_noBroadcast() {
        TransactionSynchronizationManager.initSynchronization();
        try {
            Client client = TestDataFactory.client(1L);
            StorageUnit unit = TestDataFactory.storageUnit();
            RequestStatus status = TestDataFactory.requestStatus("NEW", "Новая");
            RequestType type = TestDataFactory.requestType("RENT", "Аренда");
            Tariff tariff = TestDataFactory.tariff();

            when(clientRepository.findById(1L)).thenReturn(Optional.of(client));
            when(unitRepository.findById(unit.getId())).thenReturn(Optional.of(unit));
            when(requestRepository.existsByStorageUnitIdAndStatus_CodeIn(eq(unit.getId()), any()))
                    .thenReturn(false);
            when(requestStatusRepository.findByCode("NEW")).thenReturn(Optional.of(status));
            when(requestTypeRepository.findByCode("RENT")).thenReturn(Optional.of(type));
            when(tariffRepository.findFirstByPeriodMonth(anyString()))
                    .thenReturn(Optional.of(tariff));
            when(requestRepository.save(any(Request.class)))
                    .thenAnswer(
                            inv -> {
                                Request r = inv.getArgument(0);
                                r.setId(100L);
                                return r;
                            });

            storageService.createRentalRequest(1L, TestDataFactory.rentalRequestDto());

            // Эмулируем откат — НЕ вызываем afterCommit
            // (в реальности при rollback Spring вызывает afterCompletion со статусом rolled_back)

            verify(wsPublisher, never()).broadcast(anyString(), any());
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    @Story("Заявка на аренду")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("createRentalRequest: тариф для текущего месяца не найден → исключение")
    void createRentalRequest_tariffNotFound_throws() {
        when(clientRepository.findById(1L)).thenReturn(Optional.of(TestDataFactory.client(1L)));
        when(unitRepository.findById(anyLong()))
                .thenReturn(Optional.of(TestDataFactory.storageUnit()));
        when(requestRepository.existsByStorageUnitIdAndStatus_CodeIn(anyLong(), any()))
                .thenReturn(false);
        when(requestStatusRepository.findByCode("NEW"))
                .thenReturn(Optional.of(TestDataFactory.requestStatus()));
        when(requestTypeRepository.findByCode("RENT"))
                .thenReturn(Optional.of(TestDataFactory.requestType()));
        when(tariffRepository.findFirstByPeriodMonth(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(
                        () ->
                                storageService.createRentalRequest(
                                        1L, TestDataFactory.rentalRequestDto()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Тариф");

        verify(requestRepository, never()).save(any());
    }

    @Test
    @Story("Заявка на аренду")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("createRentalRequest: клиент не найден → исключение")
    void createRentalRequest_clientNotFound_throws() {
        when(clientRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(
                        () ->
                                storageService.createRentalRequest(
                                        1L, TestDataFactory.rentalRequestDto()))
                .isInstanceOf(NotFoundException.class);

        verify(requestRepository, never()).save(any());
    }

    @Test
    @Story("Заявка на аренду")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("createRentalRequest: юнит не найден → 404")
    void createRentalRequest_unitNotFound_throws() {
        when(clientRepository.findById(1L)).thenReturn(Optional.of(TestDataFactory.client(1L)));
        when(unitRepository.findById(anyLong())).thenReturn(Optional.empty());

        assertThatThrownBy(
                        () ->
                                storageService.createRentalRequest(
                                        1L, TestDataFactory.rentalRequestDto()))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(
                        ex -> {
                            ResponseStatusException rse = (ResponseStatusException) ex;
                            assertThat(rse.getStatusCode())
                                    .isEqualTo(org.springframework.http.HttpStatus.NOT_FOUND);
                        });
    }

    @Test
    @Story("Заявка на аренду")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("createRentalRequest: статус NEW не найден → исключение")
    void createRentalRequest_statusNotFound_throws() {
        when(clientRepository.findById(1L)).thenReturn(Optional.of(TestDataFactory.client(1L)));
        when(unitRepository.findById(anyLong()))
                .thenReturn(Optional.of(TestDataFactory.storageUnit()));
        when(requestRepository.existsByStorageUnitIdAndStatus_CodeIn(anyLong(), any()))
                .thenReturn(false);
        when(requestStatusRepository.findByCode("NEW")).thenReturn(Optional.empty());

        assertThatThrownBy(
                        () ->
                                storageService.createRentalRequest(
                                        1L, TestDataFactory.rentalRequestDto()))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("NEW");
    }

    @Test
    @Story("Заявка на аренду")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("createRentalRequest: юнит не опубликован → 404")
    void createRentalRequest_unpublishedUnit_throws404() {
        Client client = TestDataFactory.client(1L);
        StorageUnit unit = TestDataFactory.storageUnit();
        unit.setIsPublished(false);

        when(clientRepository.findById(1L)).thenReturn(Optional.of(client));
        when(unitRepository.findById(unit.getId())).thenReturn(Optional.of(unit));

        assertThatThrownBy(
                        () ->
                                storageService.createRentalRequest(
                                        1L, TestDataFactory.rentalRequestDto()))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(
                        ex -> {
                            ResponseStatusException rse = (ResponseStatusException) ex;
                            assertThat(rse.getStatusCode())
                                    .isEqualTo(org.springframework.http.HttpStatus.NOT_FOUND);
                        });

        verify(requestRepository, never()).save(any());
    }

    @Test
    @Story("Заявка на аренду")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("createRentalRequest: юнит уже занят (APPROVED/PAID/ACTIVE) → 409")
    void createRentalRequest_busyUnit_throws409() {
        Client client = TestDataFactory.client(1L);
        StorageUnit unit = TestDataFactory.storageUnit();

        when(clientRepository.findById(1L)).thenReturn(Optional.of(client));
        when(unitRepository.findById(unit.getId())).thenReturn(Optional.of(unit));
        when(requestRepository.existsByStorageUnitIdAndStatus_CodeIn(eq(unit.getId()), any()))
                .thenReturn(true);

        assertThatThrownBy(
                        () ->
                                storageService.createRentalRequest(
                                        1L, TestDataFactory.rentalRequestDto()))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(
                        ex -> {
                            ResponseStatusException rse = (ResponseStatusException) ex;
                            assertThat(rse.getStatusCode())
                                    .isEqualTo(org.springframework.http.HttpStatus.CONFLICT);
                        });

        verify(requestRepository, never()).save(any());
    }

    // =====================================================================
    // getMyRequests
    // =====================================================================

    @Test
    @Story("Мои заявки")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName(
            "getMyRequests: возвращает DTO с данными юнита, адреса, медиа, totalAmount и months")
    void getMyRequests_happyPath() {
        Address address = TestDataFactory.address();
        address.addMedia(TestDataFactory.addressMedia(address));

        StorageUnit unit = TestDataFactory.storageUnit();
        unit.setAddress(address);
        unit.addMedia(TestDataFactory.storageUnitMedia(unit));

        Request request = TestDataFactory.request();
        request.setStorageUnit(unit);
        request.addProperty("totalAmount", "15000");
        request.addProperty("months", "3");

        when(requestRepository.findByClientIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(request));

        List<MyRequestDto> result = storageService.getMyRequests(1L);

        assertThat(result).hasSize(1);
        MyRequestDto dto = result.get(0);
        assertThat(dto.id()).isEqualTo(request.getId());
        assertThat(dto.statusCode()).isEqualTo("NEW");
        assertThat(dto.unitId()).isEqualTo(unit.getId());
        assertThat(dto.unitNumber()).isEqualTo(unit.getNumber());
        assertThat(dto.addressCity()).isEqualTo(address.getCity());
        assertThat(dto.imageUrl()).isEqualTo("/uploads/units/uuid-1.jpg");
        assertThat(dto.totalAmount()).isEqualTo("15000");
        assertThat(dto.months()).isEqualTo(3);
    }

    @Test
    @Story("Мои заявки")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("getMyRequests: totalAmount и months отсутствуют → null")
    void getMyRequests_noTotalAmountProperty_returnsNull() {
        Request request = TestDataFactory.request();
        request.setStorageUnit(TestDataFactory.storageUnit());

        when(requestRepository.findByClientIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(request));

        List<MyRequestDto> result = storageService.getMyRequests(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).totalAmount()).isNull();
        assertThat(result.get(0).months()).isNull();
    }

    @Test
    @Story("Мои заявки")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("getMyRequests: months = нечисловая строка → null (не падаем)")
    void getMyRequests_invalidMonthsValue_returnsNull() {
        Request request = TestDataFactory.request();
        request.setStorageUnit(TestDataFactory.storageUnit());
        request.addProperty("months", "not-a-number");

        when(requestRepository.findByClientIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(request));

        List<MyRequestDto> result = storageService.getMyRequests(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).months()).isNull();
    }

    @Test
    @Story("Мои заявки")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("getMyRequests: пустой список")
    void getMyRequests_empty() {
        when(requestRepository.findByClientIdOrderByCreatedAtDesc(1L)).thenReturn(List.of());

        List<MyRequestDto> result = storageService.getMyRequests(1L);

        assertThat(result).isEmpty();
    }

    // =====================================================================
    // getUnitById
    // =====================================================================

    @Test
    @Story("Юнит")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("getUnitById: опубликованный юнит найден")
    void getUnitById_found() {
        StorageUnit unit = TestDataFactory.storageUnit();
        unit.setIsPublished(true);
        when(unitRepository.findById(unit.getId())).thenReturn(Optional.of(unit));

        StorageUnit result = storageService.getUnitById(unit.getId());

        assertThat(result).isSameAs(unit);
    }

    @Test
    @Story("Юнит")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("getUnitById: не найден → 404")
    void getUnitById_notFound_throws() {
        when(unitRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> storageService.getUnitById(99L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(
                        ex -> {
                            ResponseStatusException rse = (ResponseStatusException) ex;
                            assertThat(rse.getStatusCode())
                                    .isEqualTo(org.springframework.http.HttpStatus.NOT_FOUND);
                        });
    }

    @Test
    @Story("Юнит")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("getUnitById: isPublished = false → 404 (скрытый юнит недоступен)")
    void getUnitById_unpublished_throws404() {
        StorageUnit unit = TestDataFactory.storageUnit();
        unit.setIsPublished(false);
        when(unitRepository.findById(unit.getId())).thenReturn(Optional.of(unit));

        assertThatThrownBy(() -> storageService.getUnitById(unit.getId()))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(
                        ex -> {
                            ResponseStatusException rse = (ResponseStatusException) ex;
                            assertThat(rse.getStatusCode())
                                    .isEqualTo(org.springframework.http.HttpStatus.NOT_FOUND);
                        });
    }

    @Test
    @Story("Юнит")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("getUnitById: isPublished = null → 404 (трактуем как 'не опубликован')")
    void getUnitById_nullIsPublished_throws404() {
        StorageUnit unit = TestDataFactory.storageUnit();
        unit.setIsPublished(null);
        when(unitRepository.findById(unit.getId())).thenReturn(Optional.of(unit));

        assertThatThrownBy(() -> storageService.getUnitById(unit.getId()))
                .isInstanceOf(ResponseStatusException.class);
    }
}
