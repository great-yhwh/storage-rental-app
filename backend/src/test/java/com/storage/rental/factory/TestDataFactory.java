package com.storage.rental.factory;

import java.time.LocalDateTime;
import java.util.Map;

import com.storage.rental.dto.*;
import com.storage.rental.entity.*;

/**
 * Фабрика тестовых данных.
 *
 * <p>Возвращает объекты с «разумными» значениями по умолчанию. Тесты используют их «как есть» или
 * переопределяют конкретные поля через сеттеры (для сущностей) / конструкторы (для record-DTO).
 *
 * <p><b>Зачем:</b>
 *
 * <ul>
 *   <li>Убрать дублирование из {@code @BeforeEach} каждого теста.
 *   <li>Единый источник правды для тестовых значений — при изменении поля в сущности правим в одном
 *       месте.
 *   <li>Понятные имена ({@code client()}, {@code request()}, {@code rentalRequestDto()}) — тест
 *       читается как рассказ.
 * </ul>
 *
 * <p><b>Как использовать:</b>
 *
 * <pre>{@code
 * // Просто «дефолтный» объект
 * Client client = TestDataFactory.client();
 *
 * // С нужным id
 * Client client = TestDataFactory.client(42L);
 *
 * // С нужным телефоном
 * Client client = TestDataFactory.client("+79990001122");
 *
 * // Кастомный — берём дефолт и переопределяем
 * Client client = TestDataFactory.client();
 * client.setPhone("+79990001122");
 * client.setEmail("custom@example.com");
 *
 * // DTO (record, immutable) — либо дефолт, либо явный конструктор
 * ClientCreateDto dto = TestDataFactory.clientCreateDto();
 * ClientCreateDto custom = new ClientCreateDto("+7999...", "pwd", "Имя", "Фам", "e@e.com");
 * }</pre>
 *
 * <p><b>Осторожно:</b> фабрика не «сбрасывается» между тестами — каждый вызов возвращает новый
 * объект. Но если тест мутирует вложенные объекты (например, {@code
 * request().getClient().setPhone(...)}), это не заденет другие вызовы — они создают новые
 * экземпляры.
 */
public final class TestDataFactory {

    // ============ Значения по умолчанию ============

    public static final Long DEFAULT_CLIENT_ID = 1L;
    public static final String DEFAULT_PHONE = "+79991234567";
    public static final String DEFAULT_PASSWORD = "secret123";
    public static final String DEFAULT_FIRST_NAME = "Иван";
    public static final String DEFAULT_LAST_NAME = "Иванов";
    public static final String DEFAULT_MIDDLE_NAME = "Иванович";
    public static final String DEFAULT_EMAIL = "ivan@example.com";

    /** BCrypt-хеш-заглушка (не валидный BCrypt, но для тестов подойдёт). */
    public static final String DEFAULT_PASSWORD_HASH = "$2a$10$abcdefghijklmnopqrstuv";

    public static final Long DEFAULT_UNIT_ID = 10L;
    public static final String DEFAULT_UNIT_NUMBER = "A-101";
    public static final Integer DEFAULT_UNIT_AREA = 5;

    public static final Long DEFAULT_ADDRESS_ID = 100L;
    public static final String DEFAULT_CITY = "Москва";
    public static final String DEFAULT_STREET = "ул. Тверская";
    public static final String DEFAULT_BLOCK = "1";
    public static final String DEFAULT_STROENIE = "2";

    public static final Long DEFAULT_REQUEST_ID = 1000L;
    public static final String STATUS_NEW = "NEW";
    public static final String STATUS_NAME_NEW = "Новая";
    public static final String TYPE_RENT = "RENT";
    public static final String TYPE_NAME_RENT = "Аренда";

    public static final String DEFAULT_ADMIN_USERNAME = "admin";
    public static final String DEFAULT_ADMIN_ROLE = "ROLE_ADMIN";

    private TestDataFactory() {
        // утилитный класс — не инстанцируется
    }

    // ============ Client ============

    /** Дефолтный клиент. */
    public static Client client() {
        Client c = new Client();
        c.setId(DEFAULT_CLIENT_ID);
        c.setPhone(DEFAULT_PHONE);
        c.setPassword(DEFAULT_PASSWORD_HASH);
        c.setFirstName(DEFAULT_FIRST_NAME);
        c.setLastName(DEFAULT_LAST_NAME);
        c.setEmail(DEFAULT_EMAIL);
        c.setRegisteredAt(LocalDateTime.now());
        return c;
    }

    /** Клиент с указанным id. */
    public static Client client(Long id) {
        Client c = client();
        c.setId(id);
        return c;
    }

    /** Клиент с указанным телефоном. */
    public static Client client(String phone) {
        Client c = client();
        c.setPhone(phone);
        return c;
    }

    // ============ Address ============

    public static Address address() {
        Address a = new Address();
        a.setId(DEFAULT_ADDRESS_ID);
        a.setCity(DEFAULT_CITY);
        a.setStreet(DEFAULT_STREET);
        a.setBlock(DEFAULT_BLOCK);
        a.setStroenie(DEFAULT_STROENIE);
        return a;
    }

    // ============ StorageUnit ============

    /** Юнит с дефолтным адресом. */
    public static StorageUnit storageUnit() {
        StorageUnit u = new StorageUnit();
        u.setId(DEFAULT_UNIT_ID);
        u.setNumber(DEFAULT_UNIT_NUMBER);
        u.setArea(DEFAULT_UNIT_AREA);
        u.setIsPublished(true);
        u.setAddress(address());
        return u;
    }

    /** Юнит с указанным адресом. */
    public static StorageUnit storageUnit(Address address) {
        StorageUnit u = storageUnit();
        u.setAddress(address);
        return u;
    }

    // ============ Media ============

    public static StorageUnitMedia storageUnitMedia(StorageUnit unit) {
        StorageUnitMedia m = new StorageUnitMedia();
        m.setFileUrl("/uploads/units/uuid-1.jpg");
        m.setStorageUnit(unit);
        return m;
    }

    public static AddressMedia addressMedia(Address address) {
        AddressMedia m = new AddressMedia();
        m.setFileUrl("/uploads/addresses/uuid-1.jpg");
        m.setAddress(address);
        return m;
    }

    // ============ RequestStatus / RequestType ============

    /** Статус «NEW». */
    public static RequestStatus requestStatus() {
        return new RequestStatus(1L, STATUS_NEW, STATUS_NAME_NEW);
    }

    public static RequestStatus requestStatus(String code, String name) {
        return new RequestStatus(1L, code, name);
    }

    /** Тип «RENT». */
    public static RequestType requestType() {
        return new RequestType(1L, TYPE_RENT, TYPE_NAME_RENT);
    }

    public static RequestType requestType(String code, String name) {
        return new RequestType(1L, code, name);
    }

    // ============ Request ============

    /** Заявка со всеми связями (клиент, юнит, статус, тип). */
    public static Request request() {
        Request r = new Request();
        r.setId(DEFAULT_REQUEST_ID);
        r.setClient(client());
        r.setStorageUnit(storageUnit());
        r.setStatus(requestStatus());
        r.setType(requestType());
        r.setCreatedAt(LocalDateTime.now());
        return r;
    }

    // ============ AdminUser ============

    public static AdminUser adminUser() {
        AdminUser a = new AdminUser();
        a.setUsername(DEFAULT_ADMIN_USERNAME);
        a.setPassword(DEFAULT_PASSWORD_HASH);
        a.setRole(DEFAULT_ADMIN_ROLE);
        a.setActive(true);
        return a;
    }

    // ============ DTO (record) ============

    public static ClientCreateDto clientCreateDto() {
        return new ClientCreateDto(
                DEFAULT_PHONE,
                DEFAULT_PASSWORD,
                DEFAULT_FIRST_NAME,
                DEFAULT_LAST_NAME,
                DEFAULT_EMAIL);
    }

    public static ClientCreateDto clientCreateDto(String phone) {
        return new ClientCreateDto(
                phone, DEFAULT_PASSWORD, DEFAULT_FIRST_NAME, DEFAULT_LAST_NAME, DEFAULT_EMAIL);
    }

    public static ClientUpdateDto clientUpdateDto() {
        return new ClientUpdateDto(
                DEFAULT_FIRST_NAME, DEFAULT_LAST_NAME, DEFAULT_MIDDLE_NAME, DEFAULT_EMAIL);
    }

    public static LoginDto loginDto() {
        return new LoginDto(DEFAULT_PHONE, DEFAULT_PASSWORD);
    }

    public static RentalRequestDto rentalRequestDto() {
        return new RentalRequestDto(DEFAULT_UNIT_ID, 3, "CARD");
    }

    // ============ Дополнительные сущности ============

    public static Channel channel() {
        return new Channel(1L, "SITE");
    }

    public static Channel channel(Long id) {
        return new Channel(id, "CHANNEL-" + id);
    }

    public static Period period() {
        return new Period(1L, "01");
    }

    public static Period period(Long id, String month) {
        return new Period(id, month);
    }

    public static Agreement agreement() {
        Agreement a = new Agreement();
        a.setId(500L);
        a.setClient(client());
        a.setStorageUnit(storageUnit());
        a.setNumber("AGR-001");
        a.setStartDate(LocalDateTime.now());
        a.setEndDate(LocalDateTime.now().plusMonths(6));
        a.setStatus("ACTIVE");
        return a;
    }

    public static Payment payment() {
        Payment p = new Payment();
        p.setId(600L);
        p.setAgreement(agreement());
        p.setPaymentDetail(paymentDetail());
        p.setAmount(15000);
        p.setPaidAt(LocalDateTime.now());
        p.setPaymentType("CARD");
        p.setStatus("PAID");
        return p;
    }

    public static PaymentDetail paymentDetail() {
        return new PaymentDetail(
                700L, "CARD", "****1234", "Tinkoff", LocalDateTime.now().plusYears(2));
    }

    public static Tariff tariff() {
        return new Tariff(800L, period(), "Стандарт", 5000, "Описание тарифа");
    }

    public static RequestProperty requestProperty() {
        return new RequestProperty(900L, request(), "months", "3");
    }

    public static WsMessageDto wsMessageDto() {
        return new WsMessageDto("TEST", null, Map.of("k", "v"));
    }
}
