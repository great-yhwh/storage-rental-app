package com.storage.rental.controller;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.storage.rental.entity.*;
import com.storage.rental.exception.AdminExceptionHandler;
import com.storage.rental.factory.TestDataFactory;
import com.storage.rental.repository.*;
import com.storage.rental.service.FileStorageService;
import com.storage.rental.service.RedisWsPublisher;

import io.qameta.allure.*;

@Epic("Admin")
@Feature("AdminController")
@ExtendWith(MockitoExtension.class)
class AdminControllerTest {

    @Mock private RequestRepository requestRepository;
    @Mock private RequestStatusRepository requestStatusRepository;
    @Mock private RequestTypeRepository requestTypeRepository;
    @Mock private StorageUnitRepository storageUnitRepository;
    @Mock private StorageUnitMediaRepository mediaRepository;
    @Mock private AddressRepository addressRepository;
    @Mock private AddressMediaRepository addressMediaRepository;
    @Mock private TariffRepository tariffRepository;
    @Mock private ClientRepository clientRepository;
    @Mock private AgreementRepository agreementRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private PeriodRepository periodRepository;
    @Mock private ChannelRepository channelRepository;

    @Mock private RedisWsPublisher wsPublisher;
    @Mock private RedisTemplate<String, Object> redisTemplate;
    @Mock private FileStorageService fileStorageService;

    @InjectMocks private AdminController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc =
                MockMvcBuilders.standaloneSetup(controller)
                        .setControllerAdvice(new AdminExceptionHandler())
                        .build();
    }

    // ============================================================
    // LOGIN / INDEX
    // ============================================================

    @Test
    @Story("Login page")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("GET /admin-login → view admin/login")
    void loginPage() throws Exception {
        mockMvc.perform(get("/admin-login")).andExpect(view().name("admin/login"));
    }

    @Test
    @Story("Index")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("GET /admin → redirect /admin/requests")
    void adminIndex() throws Exception {
        mockMvc.perform(get("/admin")).andExpect(redirectedUrl("/admin/requests"));
    }

    // ============================================================
    // REQUESTS
    // ============================================================

    @Test
    @Story("Список заявок")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("GET /admin/requests: без фильтра → findAllByOrderByCreatedAtDesc")
    void listRequests_noFilter() throws Exception {
        when(requestRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of());
        when(requestRepository.count()).thenReturn(0L);

        mockMvc.perform(get("/admin/requests")).andExpect(view().name("admin/requests/list"));

        verify(requestRepository).findAllByOrderByCreatedAtDesc();
    }

    @Test
    @Story("Список заявок")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("GET /admin/requests?statusCode=NEW: с фильтром")
    void listRequests_withFilter() throws Exception {
        when(requestRepository.findAllByStatus_CodeOrderByCreatedAtDesc("NEW"))
                .thenReturn(List.of());
        when(requestRepository.count()).thenReturn(0L);

        mockMvc.perform(get("/admin/requests").param("statusCode", "NEW"))
                .andExpect(view().name("admin/requests/list"));

        verify(requestRepository).findAllByStatus_CodeOrderByCreatedAtDesc("NEW");
    }

    @Test
    @Story("Детали заявки")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("GET /admin/requests/{id} → view admin/requests/detail")
    void getRequestDetail() throws Exception {
        when(requestRepository.findById(1L)).thenReturn(Optional.of(TestDataFactory.request()));
        when(requestStatusRepository.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/admin/requests/1")).andExpect(view().name("admin/requests/detail"));
    }

    @Test
    @Story("Детали заявки")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("GET /admin/requests/{id}: не найдено → редирект с flash-ошибкой")
    void getRequestDetail_notFound() throws Exception {
        when(requestRepository.findById(999L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/admin/requests/999"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/requests"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    @Story("Обновление статуса")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("POST /admin/requests/{id}/update: статус найден → сохраняет, шлёт WS")
    void updateRequest_happyPath() throws Exception {
        Request req = TestDataFactory.request();
        RequestStatus newStatus = TestDataFactory.requestStatus("APPROVED", "Одобрена");
        when(requestRepository.findById(1L)).thenReturn(Optional.of(req));
        when(requestStatusRepository.findByCode("APPROVED")).thenReturn(Optional.of(newStatus));

        mockMvc.perform(post("/admin/requests/1/update").param("statusCode", "APPROVED"))
                .andExpect(redirectedUrl("/admin/requests/1"));

        verify(requestRepository).save(req);
        verify(wsPublisher)
                .sendToUser(eq(TestDataFactory.DEFAULT_PHONE), eq("REQUEST_STATUS_CHANGED"), any());
    }

    @Test
    @Story("Обновление статуса")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("POST /admin/requests/{id}/update: статус не найден → тихий no-op")
    void updateRequest_statusNotFound() throws Exception {
        when(requestRepository.findById(1L)).thenReturn(Optional.of(TestDataFactory.request()));
        when(requestStatusRepository.findByCode("UNKNOWN")).thenReturn(Optional.empty());

        mockMvc.perform(post("/admin/requests/1/update").param("statusCode", "UNKNOWN"))
                .andExpect(redirectedUrl("/admin/requests/1"));

        verify(requestRepository, never()).save(any());
    }

    @Test
    @Story("Одобрение")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("POST /admin/requests/{id}/approve: статус APPROVED, юнит скрыт, WS broadcast")
    void approveRequest_happyPath() throws Exception {
        Request req = TestDataFactory.request();
        StorageUnit unit = req.getStorageUnit();
        RequestStatus approved = TestDataFactory.requestStatus("APPROVED", "Одобрена");
        when(requestRepository.findById(1L)).thenReturn(Optional.of(req));
        when(requestStatusRepository.findByCode("APPROVED")).thenReturn(Optional.of(approved));

        mockMvc.perform(post("/admin/requests/1/approve"))
                .andExpect(redirectedUrl("/admin/requests/1"));

        verify(requestRepository).save(req);
        verify(storageUnitRepository).save(unit);
        verify(wsPublisher).broadcast(eq("STORAGE_UPDATE"), any());
    }

    @Test
    @Story("Одобрение")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("approveRequest: WS-broadcast публикуется только после коммита")
    void approveRequest_broadcastOnlyAfterCommit() throws Exception {
        org.springframework.transaction.support.TransactionSynchronizationManager
                .initSynchronization();
        try {
            Request req = TestDataFactory.request();
            RequestStatus approved = TestDataFactory.requestStatus("APPROVED", "Одобрена");
            when(requestRepository.findById(1L)).thenReturn(Optional.of(req));
            when(requestStatusRepository.findByCode("APPROVED")).thenReturn(Optional.of(approved));

            mockMvc.perform(post("/admin/requests/1/approve"))
                    .andExpect(redirectedUrl("/admin/requests/1"));

            // До коммита — broadcast НЕ вызывался
            verify(wsPublisher, never()).broadcast(anyString(), any());

            // Эмулируем коммит
            org.springframework.transaction.support.TransactionSynchronizationManager
                    .getSynchronizations()
                    .forEach(
                            org.springframework.transaction.support.TransactionSynchronization
                                    ::afterCommit);

            // После — broadcast вызван
            verify(wsPublisher).broadcast(eq("STORAGE_UPDATE"), any());
        } finally {
            org.springframework.transaction.support.TransactionSynchronizationManager
                    .clearSynchronization();
        }
    }

    @Test
    @Story("Одобрение")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("POST /admin/requests/{id}/approve: fallback на PAID")
    void approveRequest_fallbackToPaid() throws Exception {
        Request req = TestDataFactory.request();
        RequestStatus paid = TestDataFactory.requestStatus("PAID", "Оплачена");
        when(requestRepository.findById(1L)).thenReturn(Optional.of(req));
        when(requestStatusRepository.findByCode("APPROVED")).thenReturn(Optional.empty());
        when(requestStatusRepository.findByCode("PAID")).thenReturn(Optional.of(paid));

        mockMvc.perform(post("/admin/requests/1/approve"))
                .andExpect(redirectedUrl("/admin/requests/1"));
    }

    @Test
    @Story("Отклонение")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("POST /admin/requests/{id}/reject: статус REJECTED, юнит опубликован")
    void rejectRequest_happyPath() throws Exception {
        Request req = TestDataFactory.request();
        RequestStatus rejected = TestDataFactory.requestStatus("REJECTED", "Отклонена");
        when(requestRepository.findById(1L)).thenReturn(Optional.of(req));
        when(requestStatusRepository.findByCode("REJECTED")).thenReturn(Optional.of(rejected));

        mockMvc.perform(post("/admin/requests/1/reject"))
                .andExpect(redirectedUrl("/admin/requests/1"));

        verify(storageUnitRepository).save(req.getStorageUnit());
        verify(wsPublisher).broadcast(eq("STORAGE_UPDATE"), any());
    }

    // ============================================================
    // UNITS
    // ============================================================

    @Test
    @Story("Юниты")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("GET /admin/units → view admin/units/list")
    void listUnits() throws Exception {
        when(storageUnitRepository.findAll()).thenReturn(List.of());
        mockMvc.perform(get("/admin/units")).andExpect(view().name("admin/units/list"));
    }

    @Test
    @Story("Юниты")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("GET /admin/units/{id} → view admin/units/detail")
    void getUnitDetail() throws Exception {
        when(storageUnitRepository.findById(10L))
                .thenReturn(Optional.of(TestDataFactory.storageUnit()));
        mockMvc.perform(get("/admin/units/10")).andExpect(view().name("admin/units/detail"));
    }

    @Test
    @Story("Юниты")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("POST /admin/units/{id}/save: сохраняет юнит, сбрасывает кэш, broadcast")
    void saveUnit() throws Exception {
        StorageUnit unit = TestDataFactory.storageUnit();
        when(storageUnitRepository.findById(10L)).thenReturn(Optional.of(unit));

        mockMvc.perform(
                        post("/admin/units/10/save")
                                .param("number", "B-202")
                                .param("area", "10")
                                .param("isPublished", "true")
                                .param("street", "Новая улица")
                                .param("block", "5"))
                .andExpect(redirectedUrl("/admin/units/10"));

        verify(storageUnitRepository).save(unit);
        verify(wsPublisher).broadcast(eq("STORAGE_UPDATE"), any());
    }

    @Test
    @Story("Медиа юнита")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("POST /admin/units/{id}/upload-media: сохраняет файл и медиа")
    void uploadMedia_happyPath() throws Exception {
        StorageUnit unit = TestDataFactory.storageUnit();
        MockMultipartFile file =
                new MockMultipartFile("file", "photo.jpg", "image/jpeg", "data".getBytes());
        when(storageUnitRepository.findById(10L)).thenReturn(Optional.of(unit));
        when(fileStorageService.saveFile(any())).thenReturn("/uploads/units/uuid.jpg");

        mockMvc.perform(multipart("/admin/units/10/upload-media").file(file))
                .andExpect(redirectedUrl("/admin/units/10"));

        verify(mediaRepository).save(any(StorageUnitMedia.class));
    }

    @Test
    @Story("Медиа юнита")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("POST /admin/units/{id}/upload-media: пустой файл → no-op")
    void uploadMedia_emptyFile() throws Exception {
        MockMultipartFile file =
                new MockMultipartFile("file", "empty.jpg", "image/jpeg", new byte[0]);

        mockMvc.perform(multipart("/admin/units/10/upload-media").file(file))
                .andExpect(redirectedUrl("/admin/units/10"));

        verify(mediaRepository, never()).save(any());
    }

    @Test
    @Story("Медиа юнита")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("POST /admin/units/{id}/upload-media: ошибка → flash error")
    void uploadMedia_error() throws Exception {
        MockMultipartFile file =
                new MockMultipartFile("file", "photo.jpg", "image/jpeg", "data".getBytes());
        when(storageUnitRepository.findById(10L))
                .thenReturn(Optional.of(TestDataFactory.storageUnit()));
        when(fileStorageService.saveFile(any())).thenThrow(new RuntimeException("disk full"));

        mockMvc.perform(multipart("/admin/units/10/upload-media").file(file))
                .andExpect(redirectedUrl("/admin/units/10"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    @Story("Медиа юнита")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("POST /admin/units/{unitId}/media/{mediaId}/delete: удаляет файл и запись")
    void deleteMedia_happyPath() throws Exception {
        StorageUnitMedia media = TestDataFactory.storageUnitMedia(TestDataFactory.storageUnit());
        when(mediaRepository.findById(2L)).thenReturn(Optional.of(media));

        mockMvc.perform(post("/admin/units/10/media/2/delete"))
                .andExpect(redirectedUrl("/admin/units/10"));

        verify(fileStorageService).deleteFile(media.getFileUrl());
        verify(mediaRepository).delete(media);
    }

    @Test
    @Story("Медиа юнита")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("POST /admin/units/{unitId}/media/{mediaId}/delete: не найдено → no-op")
    void deleteMedia_notFound() throws Exception {
        when(mediaRepository.findById(999L)).thenReturn(Optional.empty());
        mockMvc.perform(post("/admin/units/10/media/999/delete"))
                .andExpect(redirectedUrl("/admin/units/10"));
        verify(fileStorageService, never()).deleteFile(any());
    }

    // ============================================================
    // ADDRESSES
    // ============================================================

    @Test
    @Story("Адреса")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("GET /admin/addresses → view admin/addresses/list")
    void listAddresses() throws Exception {
        when(addressRepository.findAll()).thenReturn(List.of());
        mockMvc.perform(get("/admin/addresses")).andExpect(view().name("admin/addresses/list"));
    }

    @Test
    @Story("Адреса")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("GET /admin/addresses/{id}: отдаёт адрес и юниты по нему")
    void getAddressDetail() throws Exception {
        Address address = TestDataFactory.address();
        StorageUnit unit = TestDataFactory.storageUnit(address);
        when(addressRepository.findById(100L)).thenReturn(Optional.of(address));
        when(storageUnitRepository.findAll()).thenReturn(List.of(unit));

        mockMvc.perform(get("/admin/addresses/100"))
                .andExpect(view().name("admin/addresses/detail"));
    }

    @Test
    @Story("Адреса")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("POST /admin/addresses/{id}/save: сохраняет адрес")
    void saveAddress() throws Exception {
        Address address = TestDataFactory.address();
        when(addressRepository.findById(100L)).thenReturn(Optional.of(address));

        mockMvc.perform(
                        post("/admin/addresses/100/save")
                                .param("street", "Новая")
                                .param("block", "5"))
                .andExpect(redirectedUrl("/admin/addresses/100"));

        verify(addressRepository).save(address);
    }

    @Test
    @Story("Медиа адреса")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("POST /admin/addresses/{id}/upload-media: сохраняет файл и медиа")
    void uploadAddressMedia() throws Exception {
        Address address = TestDataFactory.address();
        MockMultipartFile file =
                new MockMultipartFile("file", "photo.jpg", "image/jpeg", "data".getBytes());
        when(addressRepository.findById(100L)).thenReturn(Optional.of(address));
        when(fileStorageService.saveFile(any(), eq("addresses")))
                .thenReturn("/uploads/addresses/uuid.jpg");

        mockMvc.perform(multipart("/admin/addresses/100/upload-media").file(file))
                .andExpect(redirectedUrl("/admin/addresses/100"));

        verify(addressMediaRepository).save(any(AddressMedia.class));
    }

    @Test
    @Story("Медиа адреса")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("POST /admin/addresses/{addressId}/media/{mediaId}/delete: удаляет файл и запись")
    void deleteAddressMedia() throws Exception {
        AddressMedia media = TestDataFactory.addressMedia(TestDataFactory.address());
        when(addressMediaRepository.findById(3L)).thenReturn(Optional.of(media));

        mockMvc.perform(post("/admin/addresses/100/media/3/delete"))
                .andExpect(redirectedUrl("/admin/addresses/100"));

        verify(fileStorageService).deleteFile(media.getFileUrl());
        verify(addressMediaRepository).delete(media);
    }

    // ============================================================
    // TARIFFS & DICTIONARIES
    // ============================================================

    @Test
    @Story("Тарифы")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("GET /admin/tariffs → view admin/tariffs/list")
    void listTariffs() throws Exception {
        when(tariffRepository.findAllWithPeriod()).thenReturn(List.of());
        mockMvc.perform(get("/admin/tariffs")).andExpect(view().name("admin/tariffs/list"));
    }

    @Test
    @Story("Справочники")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("GET /admin/dictionaries → view admin/dictionaries/index")
    void listDictionaries() throws Exception {
        when(periodRepository.findAll()).thenReturn(List.of());
        when(channelRepository.findAll()).thenReturn(List.of());
        mockMvc.perform(get("/admin/dictionaries"))
                .andExpect(view().name("admin/dictionaries/index"));
    }

    @Test
    @Story("Надёжность")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("approveRequest: Redis падает при сбросе кэша → 200, юнит обновлён")
    void approveRequest_redisFails_stillSucceeds() throws Exception {
        Request req = TestDataFactory.request();
        RequestStatus approved = TestDataFactory.requestStatus("APPROVED", "Одобрена");
        when(requestRepository.findById(1L)).thenReturn(Optional.of(req));
        when(requestStatusRepository.findByCode("APPROVED")).thenReturn(Optional.of(approved));
        when(redisTemplate.delete(anyString())).thenThrow(new RuntimeException("redis down"));

        mockMvc.perform(post("/admin/requests/1/approve"))
                .andExpect(redirectedUrl("/admin/requests/1"));

        // Операция не сломалась — БД обновлена
        verify(requestRepository).save(req);
        verify(storageUnitRepository).save(req.getStorageUnit());
    }

    @Test
    @Story("Надёжность")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("approveRequest: Redis падает при публикации WS → 200, юнит обновлён")
    void approveRequest_wsPublishFails_stillSucceeds() throws Exception {
        Request req = TestDataFactory.request();
        RequestStatus approved = TestDataFactory.requestStatus("APPROVED", "Одобрена");
        when(requestRepository.findById(1L)).thenReturn(Optional.of(req));
        when(requestStatusRepository.findByCode("APPROVED")).thenReturn(Optional.of(approved));
        doThrow(new RuntimeException("redis pub/sub down"))
                .when(wsPublisher)
                .broadcast(anyString(), any());

        mockMvc.perform(post("/admin/requests/1/approve"))
                .andExpect(redirectedUrl("/admin/requests/1"));

        verify(requestRepository).save(req);
        verify(storageUnitRepository).save(req.getStorageUnit());
    }

    @Test
    @Story("Надёжность")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("updateRequest: Redis падает → 200, статус обновлён")
    void updateRequest_redisFails_stillSucceeds() throws Exception {
        Request req = TestDataFactory.request();
        RequestStatus newStatus = TestDataFactory.requestStatus("APPROVED", "Одобрена");
        when(requestRepository.findById(1L)).thenReturn(Optional.of(req));
        when(requestStatusRepository.findByCode("APPROVED")).thenReturn(Optional.of(newStatus));
        when(redisTemplate.delete(anyString())).thenThrow(new RuntimeException("redis down"));

        mockMvc.perform(post("/admin/requests/1/update").param("statusCode", "APPROVED"))
                .andExpect(redirectedUrl("/admin/requests/1"));

        verify(requestRepository).save(req);
    }
}
