package com.storage.rental.controller;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.storage.rental.entity.*;
import com.storage.rental.repository.*;
import com.storage.rental.service.FileStorageService;
import com.storage.rental.service.RedisWsPublisher;

/**
 * Веб-панель администратора (Thymeleaf). Предоставляет полный цикл CRUD-управления всеми сущностями
 * системы.
 */
@Controller
public class AdminController {

    private static final Logger log = LoggerFactory.getLogger(AdminController.class);

    private static final String CACHE_AVAILABLE_UNITS = "units:available";
    private static final String CLIENT_REQUESTS_CACHE_PREFIX = "client:requests:";

    private final RequestRepository requestRepository;
    private final RequestStatusRepository requestStatusRepository;
    private final RequestTypeRepository requestTypeRepository;
    private final StorageUnitRepository storageUnitRepository;
    private final StorageUnitMediaRepository mediaRepository;
    private final AddressRepository addressRepository;
    private final AddressMediaRepository addressMediaRepository;
    private final TariffRepository tariffRepository;
    private final ClientRepository clientRepository;
    private final AgreementRepository agreementRepository;
    private final PaymentRepository paymentRepository;
    private final PeriodRepository periodRepository;
    private final ChannelRepository channelRepository;

    private final RedisWsPublisher wsPublisher;
    private final RedisTemplate<String, Object> redisTemplate;
    private final FileStorageService fileStorageService;

    public AdminController(
            RequestRepository requestRepository,
            RequestStatusRepository requestStatusRepository,
            RequestTypeRepository requestTypeRepository,
            StorageUnitRepository storageUnitRepository,
            StorageUnitMediaRepository mediaRepository,
            AddressRepository addressRepository,
            AddressMediaRepository addressMediaRepository,
            TariffRepository tariffRepository,
            ClientRepository clientRepository,
            AgreementRepository agreementRepository,
            PaymentRepository paymentRepository,
            PeriodRepository periodRepository,
            ChannelRepository channelRepository,
            RedisWsPublisher wsPublisher,
            RedisTemplate<String, Object> redisTemplate,
            FileStorageService fileStorageService) {
        this.requestRepository = requestRepository;
        this.requestStatusRepository = requestStatusRepository;
        this.requestTypeRepository = requestTypeRepository;
        this.storageUnitRepository = storageUnitRepository;
        this.mediaRepository = mediaRepository;
        this.addressRepository = addressRepository;
        this.addressMediaRepository = addressMediaRepository;
        this.tariffRepository = tariffRepository;
        this.clientRepository = clientRepository;
        this.agreementRepository = agreementRepository;
        this.paymentRepository = paymentRepository;
        this.periodRepository = periodRepository;
        this.channelRepository = channelRepository;
        this.wsPublisher = wsPublisher;
        this.redisTemplate = redisTemplate;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/admin-login")
    public String loginPage() {
        return "admin/login";
    }

    @GetMapping("/admin")
    public String adminIndex() {
        return "redirect:/admin/requests";
    }

    // ==========================================
    // ЗАЯВКИ (REQUESTS)
    // ==========================================

    @GetMapping("/admin/requests")
    public String listRequests(
            @RequestParam(value = "statusCode", required = false) String statusCode, Model model) {
        List<Request> requests;
        if (statusCode != null && !statusCode.isBlank()) {
            requests = requestRepository.findAllByStatus_CodeOrderByCreatedAtDesc(statusCode);
        } else {
            requests = requestRepository.findAllByOrderByCreatedAtDesc();
        }

        model.addAttribute("requests", requests);
        model.addAttribute("currentStatus", statusCode);
        model.addAttribute("totalCount", requestRepository.count());
        model.addAttribute("statuses", requestStatusRepository.findAll());
        return "admin/requests/list";
    }

    @GetMapping("/admin/requests/{id}")
    public String getRequestDetail(@PathVariable Long id, Model model) {
        Request request =
                requestRepository
                        .findById(id)
                        .orElseThrow(() -> new NoSuchElementException("Заявка не найдена: " + id));
        model.addAttribute("request", request);
        model.addAttribute("statuses", requestStatusRepository.findAll());
        return "admin/requests/detail";
    }

    @PostMapping("/admin/requests/{id}/update")
    @Transactional
    public String updateRequest(
            @PathVariable Long id,
            @RequestParam("statusCode") String statusCode,
            RedirectAttributes redirectAttributes) {
        Request req = requestRepository.findById(id).orElse(null);
        if (req == null) {
            return "redirect:/admin/requests/" + id;
        }

        RequestStatus status = requestStatusRepository.findByCode(statusCode).orElse(null);
        if (status != null) {
            req.setStatus(status);
            req.setProcessedAt(LocalDateTime.now());
            requestRepository.save(req);

            afterCommit(() -> safeInvalidateClientCache(req.getClient()));
            afterCommit(
                    () ->
                            safeSendWsToUser(
                                    req.getClient(),
                                    "REQUEST_STATUS_CHANGED",
                                    Map.of("requestId", id, "status", statusCode)));

            redirectAttributes.addFlashAttribute("message", "Статус заявки успешно обновлен");
        }
        return "redirect:/admin/requests/" + id;
    }

    @PostMapping("/admin/requests/{id}/approve")
    @Transactional
    public String approveRequest(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        Request req = requestRepository.findById(id).orElseThrow();

        RequestStatus approvedStatus =
                requestStatusRepository
                        .findByCode("APPROVED")
                        .or(() -> requestStatusRepository.findByCode("PAID"))
                        .orElse(null);

        if (approvedStatus != null) {
            req.setStatus(approvedStatus);
        }
        req.setProcessedAt(LocalDateTime.now());
        requestRepository.save(req);

        StorageUnit unit = req.getStorageUnit();
        if (unit != null) {
            unit.setIsPublished(false);
            storageUnitRepository.save(unit);
            afterCommit(() -> safeDeleteCache(CACHE_AVAILABLE_UNITS));
        }

        afterCommit(() -> safeInvalidateClientCache(req.getClient()));
        afterCommit(
                () ->
                        safeBroadcastWs(
                                "STORAGE_UPDATE",
                                Map.of("action", "REQUEST_APPROVED", "requestId", id)));
        afterCommit(
                () ->
                        safeSendWsToUser(
                                req.getClient(),
                                "REQUEST_STATUS_CHANGED",
                                Map.of("requestId", id, "status", "APPROVED")));

        redirectAttributes.addFlashAttribute(
                "message", "Заявка успешно одобрена, бокс забронирован!");
        return "redirect:/admin/requests/" + id;
    }

    @PostMapping("/admin/requests/{id}/reject")
    @Transactional
    public String rejectRequest(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        Request req = requestRepository.findById(id).orElseThrow();

        RequestStatus rejectedStatus =
                requestStatusRepository
                        .findByCode("REJECTED")
                        .or(() -> requestStatusRepository.findByCode("CANCELLED"))
                        .orElse(null);

        if (rejectedStatus != null) {
            req.setStatus(rejectedStatus);
        }
        req.setProcessedAt(LocalDateTime.now());
        requestRepository.save(req);

        StorageUnit unit = req.getStorageUnit();
        if (unit != null) {
            unit.setIsPublished(true);
            storageUnitRepository.save(unit);
            afterCommit(() -> safeDeleteCache(CACHE_AVAILABLE_UNITS));
        }

        afterCommit(() -> safeInvalidateClientCache(req.getClient()));
        afterCommit(
                () ->
                        safeBroadcastWs(
                                "STORAGE_UPDATE",
                                Map.of("action", "REQUEST_REJECTED", "requestId", id)));
        afterCommit(
                () ->
                        safeSendWsToUser(
                                req.getClient(),
                                "REQUEST_STATUS_CHANGED",
                                Map.of("requestId", id, "status", "REJECTED")));

        redirectAttributes.addFlashAttribute("message", "Заявка отклонена.");
        return "redirect:/admin/requests/" + id;
    }

    // ==========================================
    // ЮНИТЫ (STORAGE UNITS)
    // ==========================================

    @GetMapping("/admin/units")
    public String listUnits(Model model) {
        model.addAttribute("units", storageUnitRepository.findAll());
        return "admin/units/list";
    }

    @GetMapping("/admin/units/new")
    public String newUnitForm(Model model) {
        model.addAttribute("unit", new StorageUnit());
        model.addAttribute("addresses", addressRepository.findAll());
        return "admin/units/detail";
    }

    @GetMapping("/admin/units/{id}")
    public String getUnitDetail(@PathVariable Long id, Model model) {
        StorageUnit unit = storageUnitRepository.findById(id).orElseThrow();
        model.addAttribute("unit", unit);
        model.addAttribute("addresses", addressRepository.findAll());
        return "admin/units/detail";
    }

    @PostMapping({"/admin/units/{id}/save", "/admin/units/save"})
    @Transactional
    public String saveUnit(
            @PathVariable(value = "id", required = false) Long pathId,
            @RequestParam(value = "id", required = false) Long formId,
            @RequestParam("number") String number,
            @RequestParam("area") Integer area,
            @RequestParam(value = "isPublished", defaultValue = "false") Boolean isPublished,
            @RequestParam(value = "street", required = false) String street,
            @RequestParam(value = "block", required = false) String block,
            RedirectAttributes redirectAttributes) {

        Long targetId = pathId != null ? pathId : formId;
        StorageUnit unit =
                targetId != null
                        ? storageUnitRepository.findById(targetId).orElse(new StorageUnit())
                        : new StorageUnit();

        unit.setNumber(number.trim());
        unit.setArea(Math.max(1, area));
        unit.setIsPublished(isPublished);

        if (unit.getAddress() != null) {
            if (street != null) unit.getAddress().setStreet(street);
            if (block != null) unit.getAddress().setBlock(block);
        }

        storageUnitRepository.save(unit);

        afterCommit(() -> safeDeleteCache(CACHE_AVAILABLE_UNITS));
        afterCommit(
                () ->
                        safeBroadcastWs(
                                "STORAGE_UPDATE",
                                Map.of("action", "UNIT_UPDATED", "unitId", unit.getId())));

        redirectAttributes.addFlashAttribute("message", "Кладовка успешно сохранена!");
        return "redirect:/admin/units/" + unit.getId();
    }

    @PostMapping("/admin/units/{id}/upload-media")
    public String uploadMedia(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            RedirectAttributes redirectAttributes) {
        try {
            if (!file.isEmpty()) {
                StorageUnit unit = storageUnitRepository.findById(id).orElseThrow();
                String fileUrl = fileStorageService.saveFile(file);

                StorageUnitMedia media = new StorageUnitMedia(fileUrl, unit);
                mediaRepository.save(media);

                safeDeleteCache(CACHE_AVAILABLE_UNITS);
                redirectAttributes.addFlashAttribute("message", "Фотография успешно добавлена!");
            }
        } catch (Exception e) {
            log.error("Failed to upload unit media", e);
            redirectAttributes.addFlashAttribute("error", "Ошибка при загрузке: " + e.getMessage());
        }
        return "redirect:/admin/units/" + id;
    }

    @PostMapping("/admin/units/{unitId}/media/{mediaId}/delete")
    @Transactional
    public String deleteMedia(
            @PathVariable Long unitId,
            @PathVariable Long mediaId,
            RedirectAttributes redirectAttributes) {
        StorageUnitMedia media = mediaRepository.findById(mediaId).orElse(null);
        if (media != null) {
            fileStorageService.deleteFile(media.getFileUrl());
            mediaRepository.delete(media);

            afterCommit(() -> safeDeleteCache(CACHE_AVAILABLE_UNITS));
            redirectAttributes.addFlashAttribute("message", "Фотография удалена.");
        }
        return "redirect:/admin/units/" + unitId;
    }

    // ==========================================
    // АДРЕСА (ADDRESSES)
    // ==========================================

    @GetMapping("/admin/addresses")
    public String listAddresses(Model model) {
        model.addAttribute("addresses", addressRepository.findAll());
        return "admin/addresses/list";
    }

    @GetMapping("/admin/addresses/new")
    public String newAddressForm(Model model) {
        model.addAttribute("address", new Address());
        model.addAttribute("units", List.of());
        return "admin/addresses/detail";
    }

    @GetMapping("/admin/addresses/{id}")
    public String getAddressDetail(@PathVariable Long id, Model model) {
        Address address = addressRepository.findById(id).orElseThrow();
        List<StorageUnit> unitsAtAddress =
                storageUnitRepository.findAll().stream()
                        .filter(u -> u.getAddress() != null && u.getAddress().getId().equals(id))
                        .toList();

        model.addAttribute("address", address);
        model.addAttribute("units", unitsAtAddress);
        return "admin/addresses/detail";
    }

    @PostMapping({"/admin/addresses/{id}/save", "/admin/addresses/save"})
    @Transactional
    public String saveAddress(
            @PathVariable(value = "id", required = false) Long pathId,
            @RequestParam(value = "id", required = false) Long formId,
            @RequestParam("street") String street,
            @RequestParam(value = "block", required = false) String block,
            RedirectAttributes redirectAttributes) {

        Long targetId = pathId != null ? pathId : formId;
        Address address =
                targetId != null
                        ? addressRepository.findById(targetId).orElse(new Address())
                        : new Address();

        address.setStreet(street.trim());
        address.setBlock(block != null ? block.trim() : "");
        addressRepository.save(address);

        afterCommit(() -> safeDeleteCache(CACHE_AVAILABLE_UNITS));
        redirectAttributes.addFlashAttribute("message", "Адрес успешно сохранен!");
        return "redirect:/admin/addresses/" + address.getId();
    }

    @PostMapping("/admin/addresses/{id}/upload-media")
    public String uploadAddressMedia(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            RedirectAttributes redirectAttributes) {
        try {
            if (!file.isEmpty()) {
                Address address = addressRepository.findById(id).orElseThrow();
                String fileUrl = fileStorageService.saveFile(file, "addresses");

                AddressMedia media = new AddressMedia(fileUrl, address);
                addressMediaRepository.save(media);

                safeDeleteCache(CACHE_AVAILABLE_UNITS);
                redirectAttributes.addFlashAttribute(
                        "message", "Фотография здания успешно добавлена!");
            }
        } catch (Exception e) {
            log.error("Failed to upload address media", e);
            redirectAttributes.addFlashAttribute("error", "Ошибка при загрузке: " + e.getMessage());
        }
        return "redirect:/admin/addresses/" + id;
    }

    @PostMapping("/admin/addresses/{addressId}/media/{mediaId}/delete")
    @Transactional
    public String deleteAddressMedia(
            @PathVariable Long addressId,
            @PathVariable Long mediaId,
            RedirectAttributes redirectAttributes) {
        AddressMedia media = addressMediaRepository.findById(mediaId).orElse(null);
        if (media != null) {
            fileStorageService.deleteFile(media.getFileUrl());
            addressMediaRepository.delete(media);

            afterCommit(() -> safeDeleteCache(CACHE_AVAILABLE_UNITS));
            redirectAttributes.addFlashAttribute("message", "Фотография здания удалена.");
        }
        return "redirect:/admin/addresses/" + addressId;
    }

    // ==========================================
    // ТАРИФЫ (TARIFFS)
    // ==========================================

    @GetMapping("/admin/tariffs")
    public String listTariffs(Model model) {
        model.addAttribute("tariffs", tariffRepository.findAllWithPeriod());
        return "admin/tariffs/list";
    }

    @GetMapping("/admin/tariffs/new")
    public String newTariffForm(Model model) {
        model.addAttribute("tariff", new Tariff());
        model.addAttribute("periods", periodRepository.findAll());
        return "admin/tariffs/form";
    }

    @GetMapping("/admin/tariffs/{id}/edit")
    public String editTariffForm(@PathVariable Long id, Model model) {
        Tariff tariff = tariffRepository.findById(id).orElseThrow();
        model.addAttribute("tariff", tariff);
        model.addAttribute("periods", periodRepository.findAll());
        return "admin/tariffs/form";
    }

    @PostMapping("/admin/tariffs/save")
    @Transactional
    public String saveTariff(
            @RequestParam(value = "id", required = false) Long id,
            @RequestParam("name") String name,
            @RequestParam("monthlyPrice") Integer monthlyPrice,
            @RequestParam(value = "periodId", required = false) Long periodId,
            @RequestParam(value = "description", required = false) String description,
            RedirectAttributes redirectAttributes) {

        Tariff tariff =
                (id != null) ? tariffRepository.findById(id).orElse(new Tariff()) : new Tariff();
        tariff.setName(name.trim());
        tariff.setMonthlyPrice(Math.max(0, monthlyPrice));
        tariff.setDescription(description);

        if (periodId != null) {
            periodRepository.findById(periodId).ifPresent(tariff::setPeriod);
        } else {
            tariff.setPeriod(null);
        }

        tariffRepository.save(tariff);
        redirectAttributes.addFlashAttribute("message", "Тариф успешно сохранен!");
        return "redirect:/admin/tariffs";
    }

    @PostMapping("/admin/tariffs/{id}/delete")
    @Transactional
    public String deleteTariff(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            tariffRepository.deleteById(id);
            redirectAttributes.addFlashAttribute("message", "Тариф удален.");
        } catch (Exception e) {
            log.error("Cannot delete tariff {}", id, e);
            redirectAttributes.addFlashAttribute("error", "Нельзя удалить используемый тариф.");
        }
        return "redirect:/admin/tariffs";
    }

    // ==========================================
    // КЛИЕНТЫ (CLIENTS)
    // ==========================================

    @GetMapping("/admin/clients")
    public String listClients(Model model) {
        model.addAttribute("clients", clientRepository.findAll());
        return "admin/clients/list";
    }

    @GetMapping("/admin/clients/new")
    public String newClientForm(Model model) {
        model.addAttribute("client", new Client());
        model.addAttribute("channels", channelRepository.findAll());
        return "admin/clients/form";
    }

    @GetMapping("/admin/clients/{id}/edit")
    public String editClientForm(@PathVariable Long id, Model model) {
        Client client = clientRepository.findById(id).orElseThrow();
        model.addAttribute("client", client);
        model.addAttribute("channels", channelRepository.findAll());
        return "admin/clients/form";
    }

    @PostMapping("/admin/clients/save")
    @Transactional
    public String saveClient(
            @RequestParam(value = "id", required = false) Long id,
            @RequestParam("phone") String phone,
            @RequestParam(value = "firstName", required = false) String firstName,
            @RequestParam(value = "lastName", required = false) String lastName,
            @RequestParam(value = "middleName", required = false) String middleName,
            @RequestParam(value = "email", required = false) String email,
            @RequestParam(value = "channelId", required = false) String channelId,
            RedirectAttributes redirectAttributes) {

        Client client =
                (id != null) ? clientRepository.findById(id).orElse(new Client()) : new Client();
        client.setPhone(phone.trim());
        client.setFirstName(firstName != null ? firstName.trim() : null);
        client.setLastName(lastName != null ? lastName.trim() : null);
        client.setMiddleName(middleName != null ? middleName.trim() : null);
        client.setEmail(email != null && !email.isBlank() ? email.trim() : null);
        client.setChannelId(channelId);

        if (client.getRegisteredAt() == null) {
            client.setRegisteredAt(LocalDateTime.now());
        }

        clientRepository.save(client);
        redirectAttributes.addFlashAttribute("message", "Клиент успешно сохранен!");
        return "redirect:/admin/clients";
    }

    @PostMapping("/admin/clients/{id}/delete")
    @Transactional
    public String deleteClient(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        if (requestRepository.existsByClientId(id) || agreementRepository.existsByClientId(id)) {
            redirectAttributes.addFlashAttribute(
                    "error", "Нельзя удалить клиента с заявками или договорами.");
            return "redirect:/admin/clients";
        }
        clientRepository.deleteById(id);
        safeDeleteCache(CLIENT_REQUESTS_CACHE_PREFIX + id);
        redirectAttributes.addFlashAttribute("message", "Клиент удален.");
        return "redirect:/admin/clients";
    }

    // ==========================================
    // ДОГОВОРЫ (AGREEMENTS)
    // ==========================================

    @GetMapping("/admin/agreements")
    public String listAgreements(Model model) {
        model.addAttribute("agreements", agreementRepository.findAllWithClientAndUnit());
        return "admin/agreements/list";
    }

    @GetMapping("/admin/agreements/new")
    public String newAgreementForm(Model model) {
        model.addAttribute("agreement", new Agreement());
        model.addAttribute("clients", clientRepository.findAll());
        model.addAttribute("units", storageUnitRepository.findAll());
        return "admin/agreements/form";
    }

    @GetMapping("/admin/agreements/{id}/edit")
    public String editAgreementForm(@PathVariable Long id, Model model) {
        Agreement agreement = agreementRepository.findById(id).orElseThrow();
        model.addAttribute("agreement", agreement);
        model.addAttribute("clients", clientRepository.findAll());
        model.addAttribute("units", storageUnitRepository.findAll());
        return "admin/agreements/form";
    }

    @PostMapping("/admin/agreements/save")
    @Transactional
    public String saveAgreement(
            @RequestParam(value = "id", required = false) Long id,
            @RequestParam("number") String number,
            @RequestParam(value = "clientId", required = false) Long clientId,
            @RequestParam(value = "unitId", required = false) Long unitId,
            @RequestParam(value = "status", defaultValue = "ACTIVE") String status,
            @RequestParam(value = "startDateStr", required = false) String startDateStr,
            @RequestParam(value = "endDateStr", required = false) String endDateStr,
            RedirectAttributes redirectAttributes) {

        Agreement agreement =
                (id != null)
                        ? agreementRepository.findById(id).orElse(new Agreement())
                        : new Agreement();
        agreement.setNumber(number.trim());
        agreement.setStatus(status.trim().toUpperCase());

        if (clientId != null) clientRepository.findById(clientId).ifPresent(agreement::setClient);
        if (unitId != null)
            storageUnitRepository.findById(unitId).ifPresent(agreement::setStorageUnit);

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
        if (startDateStr != null && !startDateStr.isBlank()) {
            agreement.setStartDate(LocalDateTime.parse(startDateStr, fmt));
        } else if (agreement.getStartDate() == null) {
            agreement.setStartDate(LocalDateTime.now());
        }

        if (endDateStr != null && !endDateStr.isBlank()) {
            agreement.setEndDate(LocalDateTime.parse(endDateStr, fmt));
        } else {
            agreement.setEndDate(null);
        }

        agreementRepository.save(agreement);
        redirectAttributes.addFlashAttribute("message", "Договор успешно сохранен!");
        return "redirect:/admin/agreements";
    }

    @PostMapping("/admin/agreements/{id}/delete")
    @Transactional
    public String deleteAgreement(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        if (paymentRepository.existsByAgreementId(id)) {
            redirectAttributes.addFlashAttribute(
                    "error", "Нельзя удалить договор с привязанными платежами.");
            return "redirect:/admin/agreements";
        }
        agreementRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("message", "Договор удален.");
        return "redirect:/admin/agreements";
    }

    // ==========================================
    // ПЛАТЕЖИ (PAYMENTS)
    // ==========================================

    @GetMapping("/admin/payments")
    public String listPayments(Model model) {
        model.addAttribute("payments", paymentRepository.findAllWithAgreement());
        return "admin/payments/list";
    }

    @GetMapping("/admin/payments/new")
    public String newPaymentForm(Model model) {
        model.addAttribute("payment", new Payment());
        model.addAttribute("agreements", agreementRepository.findAll());
        return "admin/payments/form";
    }

    @GetMapping("/admin/payments/{id}/edit")
    public String editPaymentForm(@PathVariable Long id, Model model) {
        Payment payment = paymentRepository.findById(id).orElseThrow();
        model.addAttribute("payment", payment);
        model.addAttribute("agreements", agreementRepository.findAll());
        return "admin/payments/form";
    }

    @PostMapping("/admin/payments/save")
    @Transactional
    public String savePayment(
            @RequestParam(value = "id", required = false) Long id,
            @RequestParam("amount") Integer amount,
            @RequestParam(value = "agreementId", required = false) Long agreementId,
            @RequestParam(value = "paymentType", defaultValue = "CARD") String paymentType,
            @RequestParam(value = "status", defaultValue = "PAID") String status,
            RedirectAttributes redirectAttributes) {

        Payment payment =
                (id != null) ? paymentRepository.findById(id).orElse(new Payment()) : new Payment();
        payment.setAmount(Math.max(0, amount));
        payment.setPaymentType(paymentType.trim().toUpperCase());
        payment.setStatus(status.trim().toUpperCase());

        if (agreementId != null) {
            agreementRepository.findById(agreementId).ifPresent(payment::setAgreement);
        }

        if (payment.getPaidAt() == null && "PAID".equalsIgnoreCase(status)) {
            payment.setPaidAt(LocalDateTime.now());
        }

        paymentRepository.save(payment);
        redirectAttributes.addFlashAttribute("message", "Платеж успешно сохранен!");
        return "redirect:/admin/payments";
    }

    @PostMapping("/admin/payments/{id}/delete")
    @Transactional
    public String deletePayment(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        paymentRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("message", "Платеж удален.");
        return "redirect:/admin/payments";
    }

    // ==========================================
    // СПРАВОЧНИКИ (DICTIONARIES)
    // ==========================================

    @GetMapping("/admin/dictionaries")
    public String listDictionaries(Model model) {
        model.addAttribute("periods", periodRepository.findAll());
        model.addAttribute("channels", channelRepository.findAll());
        model.addAttribute("statuses", requestStatusRepository.findAll());
        model.addAttribute("types", requestTypeRepository.findAll());
        return "admin/dictionaries/index";
    }

    @PostMapping("/admin/dictionaries/periods/save")
    @Transactional
    public String savePeriod(
            @RequestParam("month") String month, RedirectAttributes redirectAttributes) {
        if (month != null && !month.isBlank()) {
            String padded = month.trim().length() == 1 ? "0" + month.trim() : month.trim();
            periodRepository
                    .findByMonth(padded)
                    .ifPresentOrElse(
                            p ->
                                    redirectAttributes.addFlashAttribute(
                                            "error", "Период " + padded + " уже существует!"),
                            () -> {
                                periodRepository.save(new Period(null, padded));
                                redirectAttributes.addFlashAttribute("message", "Период добавлен.");
                            });
        }
        return "redirect:/admin/dictionaries";
    }

    @PostMapping("/admin/dictionaries/periods/{id}/delete")
    @Transactional
    public String deletePeriod(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        if (tariffRepository.existsByPeriodId(id)) {
            redirectAttributes.addFlashAttribute(
                    "error", "Нельзя удалить период, используемый в тарифах.");
            return "redirect:/admin/dictionaries";
        }
        periodRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("message", "Период удален.");
        return "redirect:/admin/dictionaries";
    }

    @PostMapping("/admin/dictionaries/channels/save")
    @Transactional
    public String saveChannel(
            @RequestParam("name") String name, RedirectAttributes redirectAttributes) {
        if (name != null && !name.isBlank()) {
            channelRepository.save(new Channel(null, name.trim()));
            redirectAttributes.addFlashAttribute("message", "Канал привлечения добавлен.");
        }
        return "redirect:/admin/dictionaries";
    }

    @PostMapping("/admin/dictionaries/channels/{id}/delete")
    @Transactional
    public String deleteChannel(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        channelRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("message", "Канал удален.");
        return "redirect:/admin/dictionaries";
    }

    // ==========================================
    // SAFE CACHE & WS HELPERS
    // ==========================================

    /**
     * Выполняет действие после успешного коммита активной транзакции.
     *
     * <p>См. Javadoc в {@code StorageService#afterCommit(Runnable)}. Используется для WS-событий и
     * сброса кэша в {@code @Transactional} методах контроллера.
     */
    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            action.run();
                        }
                    });
        } else {
            action.run();
        }
    }

    private void safeDeleteCache(String key) {
        try {
            redisTemplate.delete(key);
        } catch (Exception e) {
            log.warn("Redis cache deletion failed for key: {}", key, e);
        }
    }

    private void safeInvalidateClientCache(Client client) {
        if (client != null && client.getId() != null) {
            safeDeleteCache(CLIENT_REQUESTS_CACHE_PREFIX + client.getId());
        }
    }

    private void safeBroadcastWs(String topic, Object payload) {
        try {
            wsPublisher.broadcast(topic, payload);
        } catch (Exception e) {
            log.warn("WebSocket broadcast failed for topic: {}", topic, e);
        }
    }

    private void safeSendWsToUser(Client client, String event, Object payload) {
        if (client != null && client.getPhone() != null) {
            try {
                wsPublisher.sendToUser(client.getPhone(), event, payload);
            } catch (Exception e) {
                log.warn("WebSocket sendToUser failed for phone: {}", client.getPhone(), e);
            }
        }
    }
}
