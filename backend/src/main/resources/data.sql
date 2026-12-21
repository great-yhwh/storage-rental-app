-- Канал привлечения
INSERT INTO channel (id, name)
VALUES (1, 'Мобильное приложение'), (2, 'Веб-сайт'), (3, 'Рекомендация')
    ON CONFLICT (id) DO NOTHING;

-- Адреса кладовок
INSERT INTO addresses (id, city, street, block, stroenie)
VALUES
    (1, 'Москва', 'ул. Ленина', '10', '1'),
    (2, 'Санкт-Петербург', 'Невский пр.', '45', 'А')
    ON CONFLICT (id) DO NOTHING;

-- Кладовки
INSERT INTO storage_units (id, address_id, number, area, is_published)
VALUES
    (1, 1, 'A-101', 5, true),
    (2, 1, 'A-102', 10, true),
    (3, 1, 'B-201', 15, true),
    (4, 2, 'C-01', 8, true)
    ON CONFLICT (id) DO NOTHING;

-- Периоды
INSERT INTO periods (id, month)
VALUES
    (1, '1'),
    (2, '3'),
    (3, '6'),
    (4, '12')
    ON CONFLICT (id) DO NOTHING;

-- Тарифы
INSERT INTO tariffs (id, period_id, name, monthly_price, description)
VALUES
    (1, 1, 'Базовый (1 мес)', 3000, 'Аренда помесячно без скидки'),
    (2, 2, 'Оптимальный (3 мес)', 2700, 'Скидка 10% при оплате за 3 месяца'),
    (3, 4, 'Выгодный (12 мес)', 2200, 'Скидка 25% при оплате за год')
    ON CONFLICT (id) DO NOTHING;

-- Тестовый клиент
INSERT INTO clients (id, channel_id, first_name, last_name, middle_name, phone, email, password, registered_at)
VALUES
    (1, '1', 'Иван', 'Иванов', 'Иванович', '+79991112233', 'user@example.com', '$2a$10$e.g.hashedpassword', CURRENT_TIMESTAMP)
    ON CONFLICT (id) DO NOTHING;

-- Статусы заявок
INSERT INTO request_status (id, code, name)
VALUES
    (1, 'NEW', 'Новая'),
    (2, 'IN_PROGRESS', 'В обработке'),
    (3, 'APPROVED', 'Одобрена'),
    (4, 'REJECTED', 'Отклонена')
    ON CONFLICT (id) DO NOTHING;

-- Типы заявок
INSERT INTO request_type (id, code, name)
VALUES
    (1, 'RENT', 'Аренда'),
    (2, 'EXTENSION', 'Продление'),
    (3, 'TERMINATION', 'Расторжение')
    ON CONFLICT (id) DO NOTHING;

-- Автоинкремент счетчиков id для postgre, чтобы новые записи из кода не конфликтовали
SELECT setval('addresses_id_seq', (SELECT MAX(id) FROM addresses));
SELECT setval('storage_units_id_seq', (SELECT MAX(id) FROM storage_units));
SELECT setval('periods_id_seq', (SELECT MAX(id) FROM periods));
SELECT setval('tariffs_id_seq', (SELECT MAX(id) FROM tariffs));
SELECT setval('clients_id_seq', (SELECT MAX(id) FROM clients));