# Депо

Учебное приложение для практики по производительности и наблюдаемости: учёт ремонта грузовых
вагонов. Jmix 3.1.1, Java 21, Spring Boot 4, PostgreSQL 16, Vaadin Flow.

Основная ветка показывает правильные решения; ветки `perf/*` вносят по одному дефекту
производительности.

## Запуск

Нужны JDK 21 и Docker.

```bash
# 1. PostgreSQL 16 на порту 5433 и заглушка «Реестра собственников» на порту 8090
docker compose up -d

# 2. Приложение; при первом старте Liquibase создаёт схему
./gradlew bootRun

# 3. Учебные данные (около полутора минут); повторный запуск пересоздаёт их
./scripts/generate-data.sh        # bash
./scripts/generate-data.ps1       # PowerShell
```

Генератор можно запустить и напрямую:

```bash
docker compose exec -T postgres psql -U depot -d depot -v ON_ERROR_STOP=1 -f /db/generate-data.sql
```

Приложение: <http://localhost:8080>. Пользователи:

| Логин | Пароль | Роль |
|---|---|---|
| `admin` | `admin` | полный доступ |
| `master` | `master` | мастер депо: ведёт ремонты, строит справку, пересчитывает и загружает ремонты; справочники и вагоны просматривает |

Куча приложения при `bootRun` ограничена 1 ГБ (`build.gradle`), чтобы утечка памяти проявлялась
за минуты.

Тесты работают на встроенной HSQLDB и Docker не требуют: `./gradlew test`.

## Запуск с наблюдаемостью

```bash
# 1. База, заглушка реестра и стек grafana/otel-lgtm: Prometheus, Loki, Tempo, Pyroscope, Grafana
docker compose --profile observability up -d

# 2. Приложение с профилем Spring observability
./gradlew bootRun --args='--spring.profiles.active=observability'
```

В IntelliJ IDEA профиль задаётся в конфигурации запуска: *Active profiles* `observability`.

| Что | Где |
|---|---|
| Grafana, дашборды «Jmix 3 Monitoring» и «Jmix 3 Full Observability» в папке Jmix | <http://localhost:3000> (вход не нужен; admin/admin) |
| Prometheus | <http://localhost:9090>, снимает <http://localhost:8080/actuator/prometheus> каждые 15 с |
| Tempo, Loki, Pyroscope | через Grafana, Explore и Drilldown |
| Приём OTLP | `localhost:4318` (HTTP), `localhost:4317` (gRPC) |

Профиль `observability` (`application-observability.properties`) включает наблюдения Jmix
(DataManager, экраны, загрузчики, действия), точку `/actuator/prometheus`, отправку трасс
(все запросы) и журнала в стек по OTLP, имя пользователя в строке журнала. Без профиля
приложение работает и без стека: наблюдения Jmix выключены, по OTLP ничего не отправляется.

Собственные метрики приложения: `depot_repair_close_seconds` (закрытие ремонта, метка `outcome`),
`depot_report_build_seconds` (справка, метка `report_period`: month, quarter, year, over-year),
`cache_gets_total{cache="wagonSummary"}` и `cache_size{cache="wagonSummary"}` (кеш сводки по вагону),
`hikaricp_connections_*` (пул соединений), `http_client_requests_seconds{uri="/api/repairs/closed"}`
(вызовы реестра).

### Профилировщик Pyroscope (необязательно)

Агент в репозиторий не входит. Скачать его в `observability/pyroscope/` (папка в `.gitignore`)
и запустить приложение с переменными окружения:

```bash
mkdir -p observability/pyroscope
curl -L -o observability/pyroscope/pyroscope.jar \
  https://github.com/grafana/pyroscope-java/releases/download/v2.9.2/pyroscope.jar

export PYROSCOPE_AGENT=observability/pyroscope/pyroscope.jar   # build.gradle добавляет -javaagent
export PYROSCOPE_APPLICATION_NAME=depot
export PYROSCOPE_SERVER_ADDRESS=http://localhost:4040
export PYROSCOPE_FORMAT=jfr
# на Windows async-profiler недоступен, агент снимает профиль через JFR:
export PYROSCOPE_PROFILER_TYPE=JFR
# в режиме JFR снимается один вид профиля за запуск: cpu (процессор), alloc (выделение памяти) или lock
export PYROSCOPE_PROFILER_EVENT=cpu
./gradlew bootRun --args='--spring.profiles.active=observability'
```

В PowerShell те же переменные задаются как `$env:PYROSCOPE_AGENT = '...'`. Профили видны в Grafana:
Drilldown, Profiles, сервис `depot`, и в строке Profiles дашборда «Jmix 3 Full Observability».

Без `PYROSCOPE_PROFILER_EVENT` агент в режиме JFR не запускает профилировщик (событие по умолчанию
`itimer` есть только у async-profiler) и пишет в журнал `Unsupported event type: ITIMER`. Переменные
`PYROSCOPE_PROFILER_ALLOC` и `PYROSCOPE_PROFILER_LOCK` в режиме JFR не действуют. Для поиска утечки
памяти приложение перезапускается с `PYROSCOPE_PROFILER_EVENT=alloc`. На Linux и macOS без
`PYROSCOPE_PROFILER_TYPE` агент работает через async-profiler и снимает все виды профиля сразу.

## REST API

Нужен сценариям воспроизведения. HTTP Basic, пользователи приложения, права по ролям Jmix.

| Запрос | Ответ |
|---|---|
| `GET /api/wagons/{номер}/summary` | сводка по ремонтам вагона; 404, если вагона нет |
| `POST /api/repairs/{номер акта}/close` | закрывает ремонт и уведомляет реестр; 404, если акта нет; 409, если уже закрыт |

```bash
curl -u master:master http://localhost:8080/api/wagons/50001999/summary
curl -u master:master -X POST http://localhost:8080/api/repairs/D001-0294009/close
```

Проверка обоих запросов: `./scripts/smoke-api.sh [номер вагона] [номер акта]` или
`./scripts/smoke-api.ps1 -WagonNumber 50001999 [-ActNumber ...]`; без номера акта скрипт берёт
первый открытый ремонт из базы.

Сценарии воспроизведения (номера вагонов и актов берутся из базы через `docker compose exec`):

- `./scripts/repro-05.sh [число ремонтов]` или `./scripts/repro-05.ps1 -Count 10` — закрывает
  открытые ремонты параллельно и в это время печатает время ответа сводки по вагону;
- `./scripts/repro-06.sh [проходов] [параллельно]` или `./scripts/repro-06.ps1 -Passes 5` —
  запрашивает сводки по всем 20 000 вагонам несколько проходов подряд и печатает ход выполнения.

## «Реестр собственников»

Заглушка на WireMock (`docker-compose.yml`, сервис `owner-registry`, порт 8090):
`POST /api/repairs/closed` отвечает 200 через 100–300 мс. Набор ответов лежит в `stub/` и
выбирается переменной `OWNER_REGISTRY_STUB`:

- `owner-registry` — по умолчанию, всегда отвечает быстро;
- `owner-registry-unstable` — акты, номер которых оканчивается на 0 или 5, ждут ответа 60 с.

```bash
OWNER_REGISTRY_STUB=owner-registry-unstable docker compose up -d owner-registry
```

Адрес и таймауты клиента: `depot.owner-registry.*` в `application.properties`. Размер пула
соединений по умолчанию (10); строка `main.datasource.hikari.maximum-pool-size` там же
закомментирована.

## Загрузка ремонтов

Экран «Загрузка ремонтов» принимает CSV в UTF-8 с разделителем `;`:

```
act_number;wagon_number;depot_code;kind;start_date;end_date;work_code;quantity
IMP-000001;54427785;D029;CURRENT;2026-11-08;2026-11-09;W083;4
```

Одна строка — одна работа; строки одного акта образуют один ремонт. Вид ремонта — `DEPOT`,
`CAPITAL` или `CURRENT`; дата окончания может быть пустой, тогда ремонт открыт. Цена работы
берётся из справочника видов работ. Акты, которые уже есть в базе, пропускаются.
Образец: `samples/repairs-sample.csv` (1000 строк, 186 ремонтов на вагоны, депо и виды работ
сгенерированных данных).

## Объём данных

| Таблица | Строк |
|---|---|
| Депо | 30 |
| Собственники | 50 (у трёх крупных половина вагонов) |
| Виды работ | 200 |
| Вагоны | 20 000 |
| Детали | 170 000 |
| Ремонты | около 300 000 за 5 лет |
| Работы по ремонтам | около 2 000 000 |
| Замены деталей | около 600 000 |

## На что посмотреть

Каждое правильное решение помечено в коде комментарием «Правильное решение».

- Список ремонтов: вагон и его собственник входят в план загрузки (`repair-list-view.xml`),
  страница загружается одним запросом.
- Постраничный вывод во всех списках и в истории ремонтов вагона.
- Индексы под фильтры: номер вагона, номер акта, вагон, депо и дата начала ремонта
  (`040-repair.xml`, `030-wagon-part.xml`).
- Вагон получает идентификатор от внешней системы и не имеет `@JmixGeneratedValue`; у такой
  сущности константный `hashCode` ([jmix#5571](https://github.com/jmix-framework/jmix/issues/5571)),
  поэтому массовая обработка вагонов идёт через проекции (`Wagon.java`).
- Справка «Стоимость ремонтов» строится проекцией `loadValues` с группировкой в базе, а не
  сущностями (`RepairCostReportService.java`); загрузка ремонтов тоже берёт вагоны проекцией
  «номер — идентификатор» (`RepairImportService.java`).
- Справка и пересчёт стоимости выполняются фоновой задачей с индикатором и отменой
  (`RepairCostReportView.java`, `RepairCostRecalcView.java`); пересчёт идёт пакетами по 500
  ремонтов, каждый в своей транзакции (`RepairCostRecalcService.java`).
- Загрузка ремонтов сохраняет пакеты по 100 ремонтов через `SaveContext` с
  `setDiscardSaved(true)` (`RepairImportService.java`).
- «Реестр собственников» вызывается после фиксации транзакции (`RepairCloseService.java`),
  клиентом из `RestClient.Builder` с таймаутами соединения и ответа (`OwnerRegistryClient.java`).
- Сводка по вагону считается одним агрегатным запросом и кешируется ограниченным кешем
  Caffeine: размер и время жизни (`WagonSummaryService.java`).
- Собственные наблюдения на закрытии ремонта и построении справки, метки только с малым числом
  значений (`RepairCloseService.java`, `RepairCostReportService.java`).
- Наблюдаемость Jmix 3 в профиле `observability` (`application-observability.properties`,
  `logback-spring.xml`, `docker-compose.yml`, `observability/`).
