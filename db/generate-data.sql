-- Генератор учебных данных приложения "Депо".
--
-- Запускается после того, как приложение один раз стартовало и Liquibase создал таблицы:
--   docker compose exec -T postgres psql -U depot -d depot -v ON_ERROR_STOP=1 -f /db/generate-data.sql
-- или scripts/generate-data.ps1 / scripts/generate-data.sh.
--
-- Повторный запуск безопасен: таблицы предметной области очищаются и заполняются заново.
-- Пользователи и роли (таблицы Jmix) не затрагиваются.
--
-- Объёмы: 30 депо, 50 собственников, 5 типов вагонов, 5 типов деталей, 200 видов работ,
-- 20 000 вагонов, 170 000 деталей, около 300 000 ремонтов за 5 лет,
-- около 2 000 000 работ и 600 000 замен деталей.

\set ON_ERROR_STOP on
\timing on

\echo 'Проверка схемы: таблицы создаёт Liquibase при первом запуске приложения'
DO $$
BEGIN
    IF to_regclass('public.repair_work') IS NULL THEN
        RAISE EXCEPTION 'Таблиц приложения нет. Сначала запустите приложение (./gradlew bootRun), чтобы Liquibase создал схему';
    END IF;
END $$;

\echo 'Очистка таблиц предметной области (данные пересоздаются целиком)'
TRUNCATE part_replacement, repair_work, repair, part, wagon, work_type, part_type, wagon_type, owner, depot;

-- Воспроизводимые случайные числа: одинаковые объёмы и перекосы при каждом запуске
SELECT setseed(0.20261201);

BEGIN;

\echo 'Справочники'
INSERT INTO depot (id, version, code, name, railway)
SELECT gen_random_uuid(), 1,
       'D' || lpad(i::text, 3, '0'),
       'Вагоноремонтное депо ' || city,
       railway
FROM unnest(ARRAY[
        'Лиски', 'Россошь', 'Тамбов', 'Ртищево', 'Батайск', 'Тихорецкая', 'Новороссийск', 'Кавказская',
        'Саратов', 'Пенза', 'Сызрань', 'Кинель', 'Уфа', 'Оренбург', 'Орск', 'Челябинск',
        'Курган', 'Свердловск', 'Пермь', 'Киров', 'Ярославль', 'Вологда', 'Рыбное', 'Брянск',
        'Смоленск', 'Новокузнецк', 'Белово', 'Входная', 'Красноярск', 'Иркутск'],
     ARRAY[
        'Юго-Восточная', 'Юго-Восточная', 'Юго-Восточная', 'Приволжская', 'Северо-Кавказская',
        'Северо-Кавказская', 'Северо-Кавказская', 'Северо-Кавказская', 'Приволжская', 'Куйбышевская',
        'Куйбышевская', 'Куйбышевская', 'Куйбышевская', 'Южно-Уральская', 'Южно-Уральская',
        'Южно-Уральская', 'Южно-Уральская', 'Свердловская', 'Свердловская', 'Горьковская',
        'Северная', 'Северная', 'Московская', 'Московская', 'Московская', 'Западно-Сибирская',
        'Западно-Сибирская', 'Западно-Сибирская', 'Красноярская', 'Восточно-Сибирская'])
     WITH ORDINALITY AS t(city, railway, i);

-- Три первых собственника крупные: у них половина вагонов (см. распределение вагонов ниже)
INSERT INTO owner (id, version, name, inn)
SELECT gen_random_uuid(), 1,
       CASE i
           WHEN 1 THEN 'АО "Первая грузовая компания"'
           WHEN 2 THEN 'АО "Федеральная грузовая компания"'
           WHEN 3 THEN 'ООО "Глобалтранс Вагон"'
           ELSE 'ООО "Транспортная компания ' || i || '"'
       END,
       (7700000000 + i * 7919)::text
FROM generate_series(1, 50) AS i;

INSERT INTO wagon_type (id, version, code, name)
VALUES (gen_random_uuid(), 1, 'ПВ', 'Полувагон'),
       (gen_random_uuid(), 1, 'ЦС', 'Цистерна'),
       (gen_random_uuid(), 1, 'КР', 'Крытый вагон'),
       (gen_random_uuid(), 1, 'ПЛ', 'Платформа'),
       (gen_random_uuid(), 1, 'ХП', 'Хоппер');

INSERT INTO part_type (id, version, code, name)
VALUES (gen_random_uuid(), 1, 'КП', 'Колёсная пара'),
       (gen_random_uuid(), 1, 'БР', 'Боковая рама'),
       (gen_random_uuid(), 1, 'НБ', 'Надрессорная балка'),
       (gen_random_uuid(), 1, 'АС', 'Автосцепка'),
       (gen_random_uuid(), 1, 'ПА', 'Поглощающий аппарат');

-- 200 видов работ: 10 операций на 20 узлов
INSERT INTO work_type (id, version, code, name, norm_hours, price)
SELECT gen_random_uuid(), 1,
       'W' || lpad(((o.i - 1) * 20 + u.j)::text, 3, '0'),
       o.op || ' ' || u.unit,
       round((0.5 + random() * 19.5)::numeric, 2),
       round((500 + random() * 49500)::numeric, 2)
FROM unnest(ARRAY['Осмотр', 'Ремонт', 'Замена', 'Обточка', 'Наплавка', 'Сварка', 'Регулировка',
                  'Дефектоскопия', 'Испытание', 'Окраска']) WITH ORDINALITY AS o(op, i)
CROSS JOIN unnest(ARRAY['колёсной пары', 'боковой рамы', 'надрессорной балки', 'автосцепки',
                        'поглощающего аппарата', 'тормозной рычажной передачи', 'тормозного цилиндра',
                        'воздухораспределителя', 'кузова', 'крышки люка', 'котла цистерны',
                        'сливного прибора', 'пятника', 'скользуна', 'буксового узла',
                        'подшипника', 'клина фрикционного', 'пружинного комплекта', 'хребтовой балки',
                        'торцевой стены']) WITH ORDINALITY AS u(unit, j);

-- Порядковые номера справочников для случайного выбора
CREATE TEMP TABLE t_owner ON COMMIT DROP AS
SELECT id, row_number() OVER (ORDER BY inn) AS rn FROM owner;
CREATE TEMP TABLE t_wagon_type ON COMMIT DROP AS
SELECT id, row_number() OVER (ORDER BY code) AS rn FROM wagon_type;
CREATE TEMP TABLE t_part_type ON COMMIT DROP AS
SELECT id, code, row_number() OVER (ORDER BY code) AS rn FROM part_type;
CREATE TEMP TABLE t_work_type ON COMMIT DROP AS
SELECT id, price, row_number() OVER (ORDER BY code) AS rn FROM work_type;
CREATE TEMP TABLE t_depot ON COMMIT DROP AS
SELECT id, code, row_number() OVER (ORDER BY code) AS rn FROM depot;

\echo 'Вагоны: 20 000, половина у трёх крупных собственников'
CREATE TEMP TABLE t_wagon ON COMMIT DROP AS
SELECT gen_random_uuid() AS id,
       i,
       (50000000 + i * 1999)::text AS number,
       CASE WHEN random() < 0.5
            THEN 1 + floor(random() * 3)::int
            ELSE 4 + floor(random() * 47)::int
       END AS owner_rn,
       1 + floor(random() * 5)::int AS type_rn,
       -- Возраст парка с перекосом в сторону старых вагонов: от 1990 до 2025 года постройки
       2025 - floor(power(random(), 0.7) * 35)::int AS build_year,
       1 + floor(random() * 30)::int AS home_depot_rn
FROM generate_series(1, 20000) AS i;

INSERT INTO wagon (id, version, number, type_id, owner_id, build_year)
SELECT w.id, 1, w.number, wt.id, o.id, w.build_year
FROM t_wagon w
JOIN t_owner o ON o.rn = w.owner_rn
JOIN t_wagon_type wt ON wt.rn = w.type_rn;

\echo 'Детали: 8 на вагоне (4 колёсные пары, 2 боковые рамы, балка, автосцепка) и 10 000 на складе'
CREATE TEMP TABLE t_part ON COMMIT DROP AS
SELECT gen_random_uuid() AS id,
       w.id AS wagon_id,
       k,
       CASE WHEN k <= 4 THEN 1 WHEN k <= 6 THEN 2 WHEN k = 7 THEN 3 ELSE 4 END AS part_type_rn,
       w.build_year + floor(random() * (2026 - w.build_year))::int AS manufacture_year,
       'SERVICEABLE' AS condition
FROM t_wagon w
CROSS JOIN generate_series(1, 8) AS k;

INSERT INTO t_part (id, wagon_id, k, part_type_rn, manufacture_year, condition)
SELECT gen_random_uuid(), NULL, NULL,
       1 + floor(random() * 5)::int,
       2000 + floor(random() * 26)::int,
       CASE WHEN random() < 0.6 THEN 'SERVICEABLE'
            WHEN random() < 0.7 THEN 'NEEDS_REPAIR'
            ELSE 'SCRAPPED' END
FROM generate_series(1, 10000);

INSERT INTO part (id, version, part_type_id, factory_number, manufacture_year, wagon_id, condition_)
SELECT p.id, 1, pt.id,
       pt.code || '-' || p.manufacture_year || '-' || lpad((row_number() OVER ())::text, 6, '0'),
       p.manufacture_year, p.wagon_id, p.condition
FROM t_part p
JOIN t_part_type pt ON pt.rn = p.part_type_rn;

\echo 'Ремонты: около 300 000 за 5 лет, число ремонтов растёт с возрастом вагона'
-- Окно: 2021-12-01 .. 2026-11-30. У вагона ремонтов пропорционально возрасту, минимум один.
CREATE TEMP TABLE t_repair ON COMMIT DROP AS
WITH factor AS (
    SELECT 300000.0 / sum(2026 - build_year) AS f FROM t_wagon
), per_wagon AS (
    SELECT w.*, greatest(1, round((2026 - w.build_year) * f.f))::int AS n_repairs,
           greatest(DATE '2021-12-01', make_date(w.build_year, 1, 1)) AS window_start
    FROM t_wagon w CROSS JOIN factor f
), base AS (
    SELECT gen_random_uuid() AS id,
           pw.id AS wagon_id,
           CASE WHEN random() < 0.7 THEN pw.home_depot_rn ELSE 1 + floor(random() * 30)::int END AS depot_rn,
           pw.window_start + floor(random() * (DATE '2026-11-30' - pw.window_start + 1))::int AS start_date,
           random() AS kind_roll
    FROM per_wagon pw
    CROSS JOIN generate_series(1, pw.n_repairs)
    OFFSET 0
)
SELECT b.*,
       CASE WHEN b.kind_roll < 0.05 THEN 'CAPITAL'
            WHEN b.kind_roll < 0.40 THEN 'DEPOT'
            ELSE 'CURRENT' END AS kind,
       row_number() OVER (ORDER BY b.start_date, b.id) AS seq
FROM base b;

ALTER TABLE t_repair ADD COLUMN duration int, ADD COLUMN n_works int, ADD COLUMN n_replacements int;
UPDATE t_repair SET
    duration = CASE kind WHEN 'CAPITAL' THEN 20 + floor(random() * 41)::int
                         WHEN 'DEPOT' THEN 3 + floor(random() * 8)::int
                         ELSE 1 + floor(random() * 3)::int END,
    -- В среднем 7 работ на ремонт, у капитального до 60
    n_works = CASE kind WHEN 'CAPITAL' THEN 20 + floor(random() * 41)::int
                        WHEN 'DEPOT' THEN 4 + floor(random() * 9)::int
                        ELSE 1 + floor(random() * 6)::int END,
    n_replacements = floor(random() * 5)::int;

INSERT INTO repair (id, version, act_number, wagon_id, depot_id, kind, start_date, end_date, status, cost)
SELECT r.id, 1,
       d.code || '-' || lpad(r.seq::text, 7, '0'),
       r.wagon_id, d.id, r.kind, r.start_date,
       CASE WHEN open_repair THEN NULL ELSE r.start_date + r.duration END,
       CASE WHEN open_repair THEN 'OPEN' ELSE 'CLOSED' END,
       0
FROM (
    SELECT r.*, (r.start_date + r.duration >= DATE '2026-12-01') AS open_repair
    FROM t_repair r
) r
JOIN t_depot d ON d.rn = r.depot_rn;

\echo 'Работы по ремонтам: около 2 000 000'
INSERT INTO repair_work (id, version, repair_id, work_type_id, quantity, price, amount)
SELECT gen_random_uuid(), 1, s.repair_id, wt.id, s.quantity, wt.price, wt.price * s.quantity
FROM (
    SELECT r.id AS repair_id,
           1 + floor(random() * 200)::int AS work_type_rn,
           CASE WHEN random() < 0.8 THEN 1 ELSE 2 + floor(random() * 3)::int END AS quantity
    FROM t_repair r
    CROSS JOIN generate_series(1, r.n_works)
    OFFSET 0
) s
JOIN t_work_type wt ON wt.rn = s.work_type_rn;

\echo 'Стоимость ремонта = сумма работ'
-- Автоанализ может успеть снять статистику по пустым таблицам, пока вставки ещё не зафиксированы;
-- без свежей статистики планировщик выбирает вложенный цикл и пересчитывает суммы часами.
ANALYZE repair, repair_work;
UPDATE repair r
SET cost = s.total
FROM (SELECT repair_id, sum(amount) AS total FROM repair_work GROUP BY repair_id) s
WHERE r.id = s.repair_id;

\echo 'Замены деталей: около 600 000, снимается деталь с ремонтируемого вагона'
CREATE TEMP TABLE t_part_rn ON COMMIT DROP AS
SELECT id, row_number() OVER (ORDER BY id) AS rn FROM t_part;

INSERT INTO part_replacement (id, version, repair_id, removed_part_id, installed_part_id, reason)
SELECT gen_random_uuid(), 1, s.repair_id, removed.id, installed.id, s.reason
FROM (
    SELECT r.id AS repair_id,
           r.wagon_id,
           1 + floor(random() * 8)::int AS removed_k,
           1 + floor(random() * 170000)::int AS installed_rn,
           (ARRAY['Износ', 'Трещина', 'Выработка', 'Истёк срок службы', 'Ползун', 'Неисправность по результатам дефектоскопии'])
               [1 + floor(random() * 6)::int] AS reason
    FROM t_repair r
    CROSS JOIN generate_series(1, r.n_replacements)
    OFFSET 0
) s
JOIN t_part removed ON removed.wagon_id = s.wagon_id AND removed.k = s.removed_k
JOIN t_part_rn installed ON installed.rn = s.installed_rn;

COMMIT;

\echo 'Обновление статистики планировщика'
ANALYZE depot, owner, wagon_type, part_type, work_type, wagon, part, repair, repair_work, part_replacement;

\echo 'Итог'
SELECT 'depot' AS "таблица", count(*) AS "строк" FROM depot
UNION ALL SELECT 'owner', count(*) FROM owner
UNION ALL SELECT 'wagon_type', count(*) FROM wagon_type
UNION ALL SELECT 'part_type', count(*) FROM part_type
UNION ALL SELECT 'work_type', count(*) FROM work_type
UNION ALL SELECT 'wagon', count(*) FROM wagon
UNION ALL SELECT 'part', count(*) FROM part
UNION ALL SELECT 'repair', count(*) FROM repair
UNION ALL SELECT 'repair_work', count(*) FROM repair_work
UNION ALL SELECT 'part_replacement', count(*) FROM part_replacement;
