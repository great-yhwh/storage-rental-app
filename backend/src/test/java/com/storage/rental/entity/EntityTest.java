package com.storage.rental.entity;

import static org.assertj.core.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.storage.rental.factory.TestDataFactory;

import io.qameta.allure.*;

/**
 * Тесты сущностей: геттеры/сеттеры, equals/hashCode, конструкторы, {@code @PrePersist},
 * helper-методы.
 */
@Epic("Entities")
class EntityTest {

    @Nested
    @DisplayName("RequestStatus")
    class RequestStatusTest {
        @Test
        void allAccessorsAndConstructors() {
            RequestStatus a = new RequestStatus();
            a.setId(1L);
            a.setCode("C");
            a.setName("N");
            assertThat(a.getId()).isEqualTo(1L);
            assertThat(a.getCode()).isEqualTo("C");
            assertThat(a.getName()).isEqualTo("N");
            RequestStatus b = new RequestStatus(2L, "C2", "N2");
            assertThat(b.getId()).isEqualTo(2L);
        }

        @Test
        void equalsAndHashCode() {
            RequestStatus a = new RequestStatus(1L, "C", "N");
            RequestStatus same = new RequestStatus(1L, "C2", "N2");
            RequestStatus diff = new RequestStatus(2L, "C", "N");
            assertThat(a.equals(a)).isTrue();
            assertThat(a.equals(null)).isFalse();
            assertThat(a.equals("str")).isFalse();
            assertThat(a.equals(same)).isTrue();
            assertThat(a.equals(diff)).isFalse();
            assertThat(a.hashCode()).isEqualTo(same.hashCode());
        }
    }

    @Nested
    @DisplayName("RequestType")
    class RequestTypeTest {
        @Test
        void allAccessorsAndConstructors() {
            RequestType a = new RequestType();
            a.setId(1L);
            a.setCode("C");
            a.setName("N");
            assertThat(a.getId()).isEqualTo(1L);
            assertThat(a.getCode()).isEqualTo("C");
            assertThat(a.getName()).isEqualTo("N");
            assertThat(new RequestType(2L, "C2", "N2").getId()).isEqualTo(2L);
        }

        @Test
        void equalsAndHashCode() {
            RequestType a = new RequestType(1L, "C", "N");
            RequestType same = new RequestType(1L, "X", "Y");
            RequestType diff = new RequestType(2L, "C", "N");
            assertThat(a.equals(a)).isTrue();
            assertThat(a.equals(null)).isFalse();
            assertThat(a.equals("str")).isFalse();
            assertThat(a.equals(same)).isTrue();
            assertThat(a.equals(diff)).isFalse();
            assertThat(a.hashCode()).isEqualTo(same.hashCode());
        }
    }

    @Nested
    @DisplayName("Channel")
    class ChannelTest {
        @Test
        void allAccessorsAndConstructors() {
            Channel a = new Channel();
            a.setId(1L);
            a.setName("SITE");
            assertThat(a.getId()).isEqualTo(1L);
            assertThat(a.getName()).isEqualTo("SITE");
            assertThat(new Channel(2L, "APP").getName()).isEqualTo("APP");
        }

        @Test
        void equalsAndHashCode() {
            Channel a = new Channel(1L, "SITE");
            Channel same = new Channel(1L, "OTHER");
            Channel diff = new Channel(2L, "SITE");
            assertThat(a.equals(a)).isTrue();
            assertThat(a.equals(null)).isFalse();
            assertThat(a.equals("str")).isFalse();
            assertThat(a.equals(same)).isTrue();
            assertThat(a.equals(diff)).isFalse();
            assertThat(a.hashCode()).isEqualTo(same.hashCode());
        }
    }

    @Nested
    @DisplayName("Period")
    class PeriodTest {
        @Test
        void allAccessorsAndConstructors() {
            Period a = new Period();
            a.setId(1L);
            a.setMonth("01");
            assertThat(a.getId()).isEqualTo(1L);
            assertThat(a.getMonth()).isEqualTo("01");
            assertThat(new Period(2L, "02").getMonth()).isEqualTo("02");
        }

        @Test
        void equalsAndHashCode() {
            Period a = new Period(1L, "01");
            Period same = new Period(1L, "12");
            Period diff = new Period(2L, "01");
            assertThat(a.equals(a)).isTrue();
            assertThat(a.equals(null)).isFalse();
            assertThat(a.equals("str")).isFalse();
            assertThat(a.equals(same)).isTrue();
            assertThat(a.equals(diff)).isFalse();
            assertThat(a.hashCode()).isEqualTo(same.hashCode());
        }
    }

    @Nested
    @DisplayName("Address")
    class AddressTest {
        @Test
        void allAccessorsAndConstructors() {
            Address a = new Address();
            a.setId(1L);
            a.setCity("M");
            a.setStreet("S");
            a.setBlock("B");
            a.setStroenie("St");
            assertThat(a.getId()).isEqualTo(1L);
            assertThat(a.getCity()).isEqualTo("M");
            assertThat(a.getStreet()).isEqualTo("S");
            assertThat(a.getBlock()).isEqualTo("B");
            assertThat(a.getStroenie()).isEqualTo("St");
            Address b = new Address(2L, "M2", "S2", "B2", "St2");
            assertThat(b.getId()).isEqualTo(2L);
        }

        @Test
        void equalsAndHashCode() {
            Address a = new Address(1L, "M", "S", "B", "St");
            Address same = new Address(1L, "X", "Y", "Z", "W");
            Address diff = new Address(2L, "M", "S", "B", "St");
            assertThat(a.equals(a)).isTrue();
            assertThat(a.equals(null)).isFalse();
            assertThat(a.equals("str")).isFalse();
            assertThat(a.equals(same)).isTrue();
            assertThat(a.equals(diff)).isFalse();
            assertThat(a.hashCode()).isEqualTo(same.hashCode());
        }

        @Test
        void addMedia_setsBackRef() {
            Address a = TestDataFactory.address();
            AddressMedia m = new AddressMedia();
            m.setFileUrl("/uploads/addresses/x.jpg");
            a.addMedia(m);
            assertThat(a.getMedia()).contains(m);
            assertThat(m.getAddress()).isSameAs(a);
        }

        @Test
        void removeMedia_clearsBackRef() {
            Address a = TestDataFactory.address();
            AddressMedia m = new AddressMedia();
            m.setAddress(a);
            a.getMedia().add(m);
            a.removeMedia(m);
            assertThat(a.getMedia()).doesNotContain(m);
            assertThat(m.getAddress()).isNull();
        }
    }

    @Nested
    @DisplayName("AddressMedia")
    class AddressMediaTest {
        @Test
        void allAccessorsAndConstructors() {
            Address addr = TestDataFactory.address();
            AddressMedia m = new AddressMedia();
            m.setFileUrl("/u.jpg");
            m.setAddress(addr);
            assertThat(m.getId()).isNull();
            assertThat(m.getFileUrl()).isEqualTo("/u.jpg");
            assertThat(m.getAddress()).isSameAs(addr);
            AddressMedia m2 = new AddressMedia("/u2.jpg", addr);
            assertThat(m2.getFileUrl()).isEqualTo("/u2.jpg");
        }

        @Test
        void prePersist_setsCreatedAt() {
            AddressMedia m = new AddressMedia();
            assertThat(m.getCreatedAt()).isNull();
            m.onCreate();
            assertThat(m.getCreatedAt()).isNotNull();
        }
    }

    @Nested
    @DisplayName("StorageUnit")
    class StorageUnitTest {
        @Test
        void allAccessorsAndConstructors() {
            StorageUnit u = new StorageUnit();
            Address addr = TestDataFactory.address();
            u.setId(1L);
            u.setAddress(addr);
            u.setNumber("A");
            u.setArea(5);
            u.setIsPublished(true);
            assertThat(u.getId()).isEqualTo(1L);
            assertThat(u.getAddress()).isSameAs(addr);
            assertThat(u.getNumber()).isEqualTo("A");
            assertThat(u.getArea()).isEqualTo(5);
            assertThat(u.getIsPublished()).isTrue();
            StorageUnit u2 = new StorageUnit(2L, addr, "B", 10, false);
            assertThat(u2.getId()).isEqualTo(2L);
        }

        @Test
        void equalsAndHashCode() {
            StorageUnit a = new StorageUnit(1L, null, "A", 5, true);
            StorageUnit same = new StorageUnit(1L, null, "B", 10, false);
            StorageUnit diff = new StorageUnit(2L, null, "A", 5, true);
            assertThat(a.equals(a)).isTrue();
            assertThat(a.equals(null)).isFalse();
            assertThat(a.equals("str")).isFalse();
            assertThat(a.equals(same)).isTrue();
            assertThat(a.equals(diff)).isFalse();
            assertThat(a.hashCode()).isEqualTo(same.hashCode());
        }

        @Test
        void addMedia_setsBackRef() {
            StorageUnit u = TestDataFactory.storageUnit();
            StorageUnitMedia m = new StorageUnitMedia();
            m.setFileUrl("/u.jpg");
            u.addMedia(m);
            assertThat(u.getMedia()).contains(m);
            assertThat(m.getStorageUnit()).isSameAs(u);
        }

        @Test
        void removeMedia_clearsBackRef() {
            StorageUnit u = TestDataFactory.storageUnit();
            StorageUnitMedia m = new StorageUnitMedia();
            m.setStorageUnit(u);
            u.getMedia().add(m);
            u.removeMedia(m);
            assertThat(u.getMedia()).doesNotContain(m);
            assertThat(m.getStorageUnit()).isNull();
        }
    }

    @Nested
    @DisplayName("StorageUnitMedia")
    class StorageUnitMediaTest {
        @Test
        void allAccessorsAndConstructors() {
            StorageUnit u = TestDataFactory.storageUnit();
            StorageUnitMedia m = new StorageUnitMedia();
            m.setFileUrl("/u.jpg");
            m.setStorageUnit(u);
            assertThat(m.getId()).isNull();
            assertThat(m.getFileUrl()).isEqualTo("/u.jpg");
            assertThat(m.getStorageUnit()).isSameAs(u);
            StorageUnitMedia m2 = new StorageUnitMedia("/u2.jpg", u);
            assertThat(m2.getFileUrl()).isEqualTo("/u2.jpg");
        }

        @Test
        void prePersist_setsCreatedAt() {
            StorageUnitMedia m = new StorageUnitMedia();
            m.onCreate();
            assertThat(m.getCreatedAt()).isNotNull();
        }
    }

    @Nested
    @DisplayName("Client")
    class ClientTest {
        @Test
        void allAccessorsAndConstructors() {
            Client c = new Client();
            c.setId(1L);
            c.setChannelId("CH");
            c.setFirstName("F");
            c.setLastName("L");
            c.setMiddleName("M");
            c.setPhone("+7");
            c.setEmail("e@e.com");
            c.setPassword("h");
            c.setRegisteredAt(LocalDateTime.now());
            assertThat(c.getId()).isEqualTo(1L);
            assertThat(c.getChannelId()).isEqualTo("CH");
            assertThat(c.getFirstName()).isEqualTo("F");
            assertThat(c.getLastName()).isEqualTo("L");
            assertThat(c.getMiddleName()).isEqualTo("M");
            assertThat(c.getPhone()).isEqualTo("+7");
            assertThat(c.getEmail()).isEqualTo("e@e.com");
            assertThat(c.getPassword()).isEqualTo("h");
            assertThat(c.getRegisteredAt()).isNotNull();
            Client c2 = new Client(2L, "CH", "F", "L", "M", "+7", "e", "h", LocalDateTime.now());
            assertThat(c2.getId()).isEqualTo(2L);
        }

        @Test
        void equalsAndHashCode() {
            Client a = new Client(1L, null, null, null, null, "+7", null, null, null);
            Client same = new Client(1L, null, null, null, null, "+8", null, null, null);
            Client diff = new Client(2L, null, null, null, null, "+7", null, null, null);
            assertThat(a.equals(a)).isTrue();
            assertThat(a.equals(null)).isFalse();
            assertThat(a.equals("str")).isFalse();
            assertThat(a.equals(same)).isTrue();
            assertThat(a.equals(diff)).isFalse();
            assertThat(a.hashCode()).isEqualTo(same.hashCode());
        }
    }

    @Nested
    @DisplayName("AdminUser")
    class AdminUserTest {
        @Test
        void allAccessorsAndConstructors() {
            AdminUser a = new AdminUser();
            a.setUsername("root");
            a.setPassword("h");
            a.setRole("R");
            a.setActive(false);
            assertThat(a.getUsername()).isEqualTo("root");
            assertThat(a.getPassword()).isEqualTo("h");
            assertThat(a.getRole()).isEqualTo("R");
            assertThat(a.isActive()).isFalse();
            assertThat(a.getId()).isNull();
            AdminUser b = new AdminUser("u", "p", "ROLE_ADMIN");
            assertThat(b.isActive()).isTrue();
            assertThat(b.getUsername()).isEqualTo("u");
        }

        @Test
        void prePersist_setsCreatedAtAndDefaultRole() {
            AdminUser a = new AdminUser();
            a.setRole(null); // явно
            a.onCreate();
            assertThat(a.getCreatedAt()).isNotNull();
            assertThat(a.getRole()).isEqualTo("ROLE_ADMIN");
        }

        @Test
        void prePersist_keepsExistingRole() {
            AdminUser a = new AdminUser();
            a.setRole("ROLE_SUPER");
            a.onCreate();
            assertThat(a.getRole()).isEqualTo("ROLE_SUPER");
        }
    }

    @Nested
    @DisplayName("Request")
    class RequestTest {
        @Test
        void allAccessorsAndConstructors() {
            Request r = new Request();
            Client c = TestDataFactory.client();
            StorageUnit u = TestDataFactory.storageUnit();
            RequestStatus s = TestDataFactory.requestStatus();
            RequestType t = TestDataFactory.requestType();
            LocalDateTime now = LocalDateTime.now();
            r.setId(1L);
            r.setClient(c);
            r.setStorageUnit(u);
            r.setStatus(s);
            r.setType(t);
            r.setCreatedAt(now);
            r.setProcessedAt(now);
            assertThat(r.getId()).isEqualTo(1L);
            assertThat(r.getClient()).isSameAs(c);
            assertThat(r.getStorageUnit()).isSameAs(u);
            assertThat(r.getStatus()).isSameAs(s);
            assertThat(r.getType()).isSameAs(t);
            assertThat(r.getCreatedAt()).isNotNull();
            assertThat(r.getProcessedAt()).isNotNull();
            Request r2 = new Request(2L, c, u, s, t, now, now);
            assertThat(r2.getId()).isEqualTo(2L);
        }

        @Test
        void equalsAndHashCode() {
            Request a = new Request(1L, null, null, null, null, null, null);
            Request same = new Request(1L, null, null, null, null, null, null);
            Request diff = new Request(2L, null, null, null, null, null, null);
            assertThat(a.equals(a)).isTrue();
            assertThat(a.equals(null)).isFalse();
            assertThat(a.equals("str")).isFalse();
            assertThat(a.equals(same)).isTrue();
            assertThat(a.equals(diff)).isFalse();
            assertThat(a.hashCode()).isEqualTo(same.hashCode());
        }

        @Test
        void addProperty_createsAndLinks() {
            Request r = TestDataFactory.request();
            r.addProperty("k", "v");
            assertThat(r.getProperties()).hasSize(1);
            assertThat(r.getProperties().get(0).getName()).isEqualTo("k");
            assertThat(r.getProperties().get(0).getRequest()).isSameAs(r);
        }
    }

    @Nested
    @DisplayName("RequestProperty")
    class RequestPropertyTest {
        @Test
        void allAccessorsAndConstructors() {
            Request r = TestDataFactory.request();
            RequestProperty p = new RequestProperty();
            p.setId(1L);
            p.setRequest(r);
            p.setName("n");
            p.setValue("v");
            assertThat(p.getId()).isEqualTo(1L);
            assertThat(p.getRequest()).isSameAs(r);
            assertThat(p.getName()).isEqualTo("n");
            assertThat(p.getValue()).isEqualTo("v");
            RequestProperty p2 = new RequestProperty(2L, r, "n2", "v2");
            assertThat(p2.getName()).isEqualTo("n2");
        }

        @Test
        void equalsAndHashCode() {
            RequestProperty a = new RequestProperty(1L, null, null, null);
            RequestProperty same = new RequestProperty(1L, null, null, null);
            RequestProperty diff = new RequestProperty(2L, null, null, null);
            assertThat(a.equals(a)).isTrue();
            assertThat(a.equals(null)).isFalse();
            assertThat(a.equals("str")).isFalse();
            assertThat(a.equals(same)).isTrue();
            assertThat(a.equals(diff)).isFalse();
            assertThat(a.hashCode()).isEqualTo(same.hashCode());
        }
    }

    @Nested
    @DisplayName("Agreement")
    class AgreementTest {
        @Test
        void allAccessorsAndConstructors() {
            Client c = TestDataFactory.client();
            StorageUnit u = TestDataFactory.storageUnit();
            LocalDateTime now = LocalDateTime.now();
            Agreement a = new Agreement();
            a.setId(1L);
            a.setClient(c);
            a.setStorageUnit(u);
            a.setNumber("N");
            a.setStartDate(now);
            a.setEndDate(now);
            a.setStatus("ACTIVE");
            assertThat(a.getId()).isEqualTo(1L);
            assertThat(a.getClient()).isSameAs(c);
            assertThat(a.getStorageUnit()).isSameAs(u);
            assertThat(a.getNumber()).isEqualTo("N");
            assertThat(a.getStartDate()).isNotNull();
            assertThat(a.getEndDate()).isNotNull();
            assertThat(a.getStatus()).isEqualTo("ACTIVE");
            Agreement a2 = new Agreement(2L, c, u, "N", now, now, "ACTIVE");
            assertThat(a2.getId()).isEqualTo(2L);
        }

        @Test
        void equalsAndHashCode() {
            Agreement a = new Agreement(1L, null, null, null, null, null, null);
            Agreement same = new Agreement(1L, null, null, null, null, null, null);
            Agreement diff = new Agreement(2L, null, null, null, null, null, null);
            assertThat(a.equals(a)).isTrue();
            assertThat(a.equals(null)).isFalse();
            assertThat(a.equals("str")).isFalse();
            assertThat(a.equals(same)).isTrue();
            assertThat(a.equals(diff)).isFalse();
            assertThat(a.hashCode()).isEqualTo(same.hashCode());
        }
    }

    @Nested
    @DisplayName("Payment")
    class PaymentTest {
        @Test
        void allAccessorsAndConstructors() {
            Agreement agr = TestDataFactory.agreement();
            PaymentDetail pd = TestDataFactory.paymentDetail();
            LocalDateTime now = LocalDateTime.now();
            Payment p = new Payment();
            p.setId(1L);
            p.setAgreement(agr);
            p.setPaymentDetail(pd);
            p.setAmount(100);
            p.setPaidAt(now);
            p.setPaymentType("CARD");
            p.setStatus("PAID");
            assertThat(p.getId()).isEqualTo(1L);
            assertThat(p.getAgreement()).isSameAs(agr);
            assertThat(p.getPaymentDetail()).isSameAs(pd);
            assertThat(p.getAmount()).isEqualTo(100);
            assertThat(p.getPaidAt()).isNotNull();
            assertThat(p.getPaymentType()).isEqualTo("CARD");
            assertThat(p.getStatus()).isEqualTo("PAID");
            Payment p2 = new Payment(2L, agr, pd, 200, now, "CASH", "PAID");
            assertThat(p2.getId()).isEqualTo(2L);
        }

        @Test
        void equalsAndHashCode() {
            Payment a = new Payment(1L, null, null, null, null, null, null);
            Payment same = new Payment(1L, null, null, null, null, null, null);
            Payment diff = new Payment(2L, null, null, null, null, null, null);
            assertThat(a.equals(a)).isTrue();
            assertThat(a.equals(null)).isFalse();
            assertThat(a.equals("str")).isFalse();
            assertThat(a.equals(same)).isTrue();
            assertThat(a.equals(diff)).isFalse();
            assertThat(a.hashCode()).isEqualTo(same.hashCode());
        }
    }

    @Nested
    @DisplayName("PaymentDetail")
    class PaymentDetailTest {
        @Test
        void allAccessorsAndConstructors() {
            LocalDateTime now = LocalDateTime.now();
            PaymentDetail pd = new PaymentDetail();
            pd.setId(1L);
            pd.setDetailType("CARD");
            pd.setAccount("1234");
            pd.setBank("T");
            pd.setValidUntil(now);
            assertThat(pd.getId()).isEqualTo(1L);
            assertThat(pd.getDetailType()).isEqualTo("CARD");
            assertThat(pd.getAccount()).isEqualTo("1234");
            assertThat(pd.getBank()).isEqualTo("T");
            assertThat(pd.getValidUntil()).isNotNull();
            PaymentDetail pd2 = new PaymentDetail(2L, "CARD", "1234", "T", now);
            assertThat(pd2.getId()).isEqualTo(2L);
        }

        @Test
        void equalsAndHashCode() {
            PaymentDetail a = new PaymentDetail(1L, null, null, null, null);
            PaymentDetail same = new PaymentDetail(1L, null, null, null, null);
            PaymentDetail diff = new PaymentDetail(2L, null, null, null, null);
            assertThat(a.equals(a)).isTrue();
            assertThat(a.equals(null)).isFalse();
            assertThat(a.equals("str")).isFalse();
            assertThat(a.equals(same)).isTrue();
            assertThat(a.equals(diff)).isFalse();
            assertThat(a.hashCode()).isEqualTo(same.hashCode());
        }
    }

    @Nested
    @DisplayName("Tariff")
    class TariffTest {
        @Test
        void allAccessorsAndConstructors() {
            Period p = TestDataFactory.period();
            Tariff t = new Tariff();
            t.setId(1L);
            t.setPeriod(p);
            t.setName("N");
            t.setMonthlyPrice(5000);
            t.setDescription("D");
            assertThat(t.getId()).isEqualTo(1L);
            assertThat(t.getPeriod()).isSameAs(p);
            assertThat(t.getName()).isEqualTo("N");
            assertThat(t.getMonthlyPrice()).isEqualTo(5000);
            assertThat(t.getDescription()).isEqualTo("D");
            Tariff t2 = new Tariff(2L, p, "N", 5000, "D");
            assertThat(t2.getId()).isEqualTo(2L);
        }

        @Test
        void equalsAndHashCode() {
            Tariff a = new Tariff(1L, null, null, null, null);
            Tariff same = new Tariff(1L, null, null, null, null);
            Tariff diff = new Tariff(2L, null, null, null, null);
            assertThat(a.equals(a)).isTrue();
            assertThat(a.equals(null)).isFalse();
            assertThat(a.equals("str")).isFalse();
            assertThat(a.equals(same)).isTrue();
            assertThat(a.equals(diff)).isFalse();
            assertThat(a.hashCode()).isEqualTo(same.hashCode());
        }
    }
}
