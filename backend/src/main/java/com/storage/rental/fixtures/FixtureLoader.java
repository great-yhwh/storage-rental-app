package com.storage.rental.fixtures;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.yaml.snakeyaml.Yaml;

import com.storage.rental.entity.*;
import com.storage.rental.repository.*;

/**
 * Загрузчик YAML-фикстур ({@code fixtures/initial.yaml}) при старте приложения.
 *
 * <p>Включается флагом {@code fixtures.enabled=true} (по умолчанию — выключен). Включать только для
 * dev/demo — в prod не нужно (в БД уже есть данные или миграции).
 *
 * <p><b>Формат YAML:</b>
 *
 * <pre>{@code
 * - model: address
 *   pk: 1
 *   fields:
 *     city: "Москва"
 *     street: "ул. Тверская"
 * }</pre>
 *
 * <p>Связи (FK) задаются по {@code pk} целевой модели: например, {@code storage_unit.address: 1} —
 * ссылка на {@code address} с pk=1. Модели должны идти в порядке зависимостей (адреса → юниты →
 * заявки).
 *
 * <p><b>Поддерживаемые модели:</b> {@code channel}, {@code period}, {@code request_status}, {@code
 * request_type}, {@code address}, {@code tariff}, {@code client}, {@code storage_unit}, {@code
 * agreement}, {@code payment_detail}, {@code payment}, {@code request}.
 */
@Component
@ConditionalOnProperty(name = "fixtures.enabled", havingValue = "true")
public class FixtureLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(FixtureLoader.class);
    private static final String FIXTURES_PATH = "fixtures/initial.yaml";

    private final AddressRepository addressRepository;
    private final StorageUnitRepository storageUnitRepository;
    private final ClientRepository clientRepository;
    private final ChannelRepository channelRepository;
    private final PeriodRepository periodRepository;
    private final RequestStatusRepository requestStatusRepository;
    private final RequestTypeRepository requestTypeRepository;
    private final TariffRepository tariffRepository;
    private final RequestRepository requestRepository;
    private final AgreementRepository agreementRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentDetailRepository paymentDetailRepository;

    public FixtureLoader(
            AddressRepository addressRepository,
            StorageUnitRepository storageUnitRepository,
            ClientRepository clientRepository,
            ChannelRepository channelRepository,
            PeriodRepository periodRepository,
            RequestStatusRepository requestStatusRepository,
            RequestTypeRepository requestTypeRepository,
            TariffRepository tariffRepository,
            RequestRepository requestRepository,
            AgreementRepository agreementRepository,
            PaymentRepository paymentRepository,
            PaymentDetailRepository paymentDetailRepository) {
        this.addressRepository = addressRepository;
        this.storageUnitRepository = storageUnitRepository;
        this.clientRepository = clientRepository;
        this.channelRepository = channelRepository;
        this.periodRepository = periodRepository;
        this.requestStatusRepository = requestStatusRepository;
        this.requestTypeRepository = requestTypeRepository;
        this.tariffRepository = tariffRepository;
        this.requestRepository = requestRepository;
        this.agreementRepository = agreementRepository;
        this.paymentRepository = paymentRepository;
        this.paymentDetailRepository = paymentDetailRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        if (clientRepository.count() > 0) {
            log.info("[Fixtures] Skipped — clients already exist in DB");
            return;
        }
        try (InputStream is = new ClassPathResource(FIXTURES_PATH).getInputStream()) {
            List<Map<String, Object>> items = new Yaml().load(is);
            Map<String, Map<Long, Object>> loaded = new HashMap<>();

            for (Map<String, Object> item : items) {
                String model = (String) item.get("model");
                Long pk = ((Number) item.get("pk")).longValue();
                @SuppressWarnings("unchecked")
                Map<String, Object> fields = (Map<String, Object>) item.get("fields");

                Object entity = buildEntity(model, pk, fields, loaded);
                loaded.computeIfAbsent(model, k -> new HashMap<>()).put(pk, entity);
            }

            log.info("[Fixtures] Loaded {} items from {}", items.size(), FIXTURES_PATH);
        }
    }

    private Object buildEntity(
            String model,
            Long pk,
            Map<String, Object> fields,
            Map<String, Map<Long, Object>> loaded) {
        return switch (model) {
            case "channel" -> channelRepository.save(new Channel(pk, (String) fields.get("name")));
            case "period" -> periodRepository.save(new Period(pk, (String) fields.get("month")));
            case "request_status" ->
                    requestStatusRepository.save(
                            new RequestStatus(
                                    pk, (String) fields.get("code"), (String) fields.get("name")));
            case "request_type" ->
                    requestTypeRepository.save(
                            new RequestType(
                                    pk, (String) fields.get("code"), (String) fields.get("name")));
            case "address" -> buildAddress(pk, fields);
            case "tariff" -> buildTariff(pk, fields, loaded);
            case "client" -> buildClient(pk, fields);
            case "storage_unit" -> buildStorageUnit(pk, fields, loaded);
            case "agreement" -> buildAgreement(pk, fields, loaded);
            case "payment_detail" -> buildPaymentDetail(pk, fields);
            case "payment" -> buildPayment(pk, fields, loaded);
            case "request" -> buildRequest(pk, fields, loaded);
            default -> throw new IllegalArgumentException("Unknown model: " + model);
        };
    }

    private Address buildAddress(Long pk, Map<String, Object> f) {
        Address a = new Address();
        a.setId(pk);
        a.setCity((String) f.get("city"));
        a.setStreet((String) f.get("street"));
        a.setBlock((String) f.get("block"));
        a.setStroenie((String) f.get("stroenie"));
        return addressRepository.save(a);
    }

    private Tariff buildTariff(
            Long pk, Map<String, Object> f, Map<String, Map<Long, Object>> loaded) {
        Period period = (Period) resolve(loaded, "period", f.get("period"));
        Tariff t =
                new Tariff(
                        pk,
                        period,
                        (String) f.get("name"),
                        ((Number) f.get("monthlyPrice")).intValue(),
                        (String) f.get("description"));
        return tariffRepository.save(t);
    }

    private Client buildClient(Long pk, Map<String, Object> f) {
        Client c = new Client();
        c.setId(pk);
        c.setChannelId((String) f.get("channelId"));
        c.setFirstName((String) f.get("firstName"));
        c.setLastName((String) f.get("lastName"));
        c.setMiddleName((String) f.get("middleName"));
        c.setPhone((String) f.get("phone"));
        c.setEmail((String) f.get("email"));
        c.setPassword((String) f.get("password"));
        c.setRegisteredAt(parseDateTime(f.get("registeredAt")));
        return clientRepository.save(c);
    }

    private StorageUnit buildStorageUnit(
            Long pk, Map<String, Object> f, Map<String, Map<Long, Object>> loaded) {
        StorageUnit u = new StorageUnit();
        u.setId(pk);
        u.setAddress((Address) resolve(loaded, "address", f.get("address")));
        u.setNumber((String) f.get("number"));
        u.setArea(((Number) f.get("area")).intValue());
        u.setIsPublished(Boolean.TRUE.equals(f.get("isPublished")));
        return storageUnitRepository.save(u);
    }

    private Agreement buildAgreement(
            Long pk, Map<String, Object> f, Map<String, Map<Long, Object>> loaded) {
        Agreement a = new Agreement();
        a.setId(pk);
        a.setClient((Client) resolve(loaded, "client", f.get("client")));
        a.setStorageUnit((StorageUnit) resolve(loaded, "storage_unit", f.get("storageUnit")));
        a.setNumber((String) f.get("number"));
        a.setStartDate(parseDateTime(f.get("startDate")));
        a.setEndDate(parseDateTime(f.get("endDate")));
        a.setStatus((String) f.get("status"));
        return agreementRepository.save(a);
    }

    private PaymentDetail buildPaymentDetail(Long pk, Map<String, Object> f) {
        PaymentDetail pd = new PaymentDetail();
        pd.setId(pk);
        pd.setDetailType((String) f.get("detailType"));
        pd.setAccount((String) f.get("account"));
        pd.setBank((String) f.get("bank"));
        pd.setValidUntil(parseDateTime(f.get("validUntil")));
        return paymentDetailRepository.save(pd);
    }

    private Payment buildPayment(
            Long pk, Map<String, Object> f, Map<String, Map<Long, Object>> loaded) {
        Payment p = new Payment();
        p.setId(pk);
        p.setAgreement((Agreement) resolve(loaded, "agreement", f.get("agreement")));
        p.setPaymentDetail(
                (PaymentDetail) resolve(loaded, "payment_detail", f.get("paymentDetail")));
        p.setAmount(((Number) f.get("amount")).intValue());
        p.setPaidAt(parseDateTime(f.get("paidAt")));
        p.setPaymentType((String) f.get("paymentType"));
        p.setStatus((String) f.get("status"));
        return paymentRepository.save(p);
    }

    private Request buildRequest(
            Long pk, Map<String, Object> f, Map<String, Map<Long, Object>> loaded) {
        Request r = new Request();
        r.setId(pk);
        r.setClient((Client) resolve(loaded, "client", f.get("client")));
        r.setStorageUnit((StorageUnit) resolve(loaded, "storage_unit", f.get("storageUnit")));
        r.setStatus((RequestStatus) resolve(loaded, "request_status", f.get("status")));
        r.setType((RequestType) resolve(loaded, "request_type", f.get("type")));
        r.setCreatedAt(parseDateTime(f.get("createdAt")));
        r.setProcessedAt(parseDateTime(f.get("processedAt")));

        // Опциональные свойства — встраиваем в RequestProperty через addProperty
        if (f.get("months") != null) {
            r.addProperty("months", String.valueOf(((Number) f.get("months")).intValue()));
        }
        if (f.get("paymentType") != null) {
            r.addProperty("paymentType", (String) f.get("paymentType"));
        }
        if (f.get("totalAmount") != null) {
            r.addProperty("totalAmount", (String) f.get("totalAmount"));
        }

        return requestRepository.save(r);
    }

    private Object resolve(Map<String, Map<Long, Object>> loaded, String model, Object pkValue) {
        if (pkValue == null) return null;
        Long pk = ((Number) pkValue).longValue();
        Map<Long, Object> map = loaded.get(model);
        if (map == null) throw new IllegalStateException("Model not loaded yet: " + model);
        Object entity = map.get(pk);
        if (entity == null) {
            throw new IllegalStateException("Not found: " + model + " pk=" + pk);
        }
        return entity;
    }

    private LocalDateTime parseDateTime(Object value) {
        if (value == null) return null;
        return LocalDateTime.parse(value.toString());
    }
}
