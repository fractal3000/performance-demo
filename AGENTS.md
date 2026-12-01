<!-- BEGIN jmix-agent-toolkit -->
## Jmix

This is a Jmix 3 application. Before writing or changing Java code, view
descriptors, Liquibase changelogs, or build files, read the `jmix` skill and
follow it. It says which skill covers each artifact, which source wins when
they disagree, and which checks close a task. Edits to documentation only, or
to the text of existing message keys, do not need it.

Your Jmix/Vaadin priors are not reliable here: verify API names as the `jmix`
skill describes, not from memory.

Managed by the Jmix Agent Toolkit. Content between these markers is replaced on
re-install — put your own instructions outside them.
<!-- END jmix-agent-toolkit -->

## О проекте

«Депо» — учебное приложение курса по производительности и наблюдаемости: учёт ремонта грузовых
вагонов. Основная ветка содержит правильные решения, ветки `perf/*` вносят по одному дефекту
производительности. Не исправляй дефект ветки `perf/*` попутно с другой задачей: он там намеренно.

- Запуск: `docker compose up -d`, затем `./gradlew bootRun`, данные — `scripts/generate-data.*`.
  Подробно — `README.md`.
- База — PostgreSQL 16 в Docker на порту **5433** (`depot`/`depot`/`depot`). Порт 5432 на машине
  разработчика занят чужим сервером, его не трогать.
- Тесты — `./gradlew --no-daemon test`, на встроенной HSQLDB, без Docker.
- Наблюдаемость: `docker compose --profile observability up -d` и профиль Spring
  `observability`; Grafana http://localhost:3000, Prometheus http://localhost:9090,
  трассы в Tempo, журнал в Loki, профили в Pyroscope (агент подключается по `README.md`).

Разбирая производительность, опирайся на измерения: метрики и трассы стека наблюдаемости, JFR
или снимок потоков (`jcmd`), журнал SQL (`--logging.level.eclipselink.logging.sql=debug` на
время разбора), `pg_stat_statements` и `EXPLAIN (ANALYZE, BUFFERS)` в базе. Вывод о причине
подтверждай замером до и после исправления на тех же данных, а не только чтением кода.

## Как измерять

Порядок разбора жалобы: воспроизвести и замерить → найти причину по данным → исправить → тем же
замером показать результат. Итог — таблица «до / после» с числами и способом замера.

- **Приложение в фоне:** `./scripts/app.sh start [профили] [аргументы]`, `stop`, `restart`, `pid`;
  журнал — `build/app.log`. Пример с журналом SQL:
  `./scripts/app.sh restart "" --logging.level.eclipselink.logging.sql=debug`.
  После правки кода приложение перезапускать: `bootRun` собирает его заново.
- **Пользователи:** `master`/`master` (мастер депо), `admin`/`admin`. REST API — HTTP Basic:
  `curl -u master:master http://localhost:8080/api/wagons/<номер>/summary`,
  `curl -u master:master -X POST http://localhost:8080/api/repairs/<номер акта>/close`.
- **Нагрузка:** `scripts/repro-05.*` (параллельное закрытие ремонтов и сводки),
  `scripts/repro-06.*` (сводки по всем вагонам); параметры — в шапке скриптов.
- **Метрики** (профиль `observability`): `curl -s http://localhost:8080/actuator/prometheus`
  напрямую или Prometheus API:
  `curl -s -G http://localhost:9090/api/v1/query --data-urlencode 'query=<PromQL>'`.
  Полезные ряды: `jmix_data_load_seconds_count{entity_name,method}` (загрузки сущностей),
  `jmix_ui_views_seconds_*`, `hikaricp_connections_active|pending`,
  `hikaricp_connections_acquire_seconds_*`, `http_server_requests_seconds_*`,
  `jvm_memory_used_bytes{area="heap"}`, `jvm_gc_pause_seconds_*`.
- **Трассы:** Tempo API `http://localhost:3200/api/search?q=<TraceQL>&start=<с>&end=<с>`,
  трасса целиком — `http://localhost:3200/api/v2/traces/<traceId>`; участок загрузки сущности —
  `load entity` с атрибутом `entity.name`.
- **JVM:** `jcmd $(./scripts/app.sh pid) GC.class_histogram | head -n 20`, `Thread.print`,
  `GC.heap_dump build/depot.hprof`; запись JFR —
  `JFR.start name=r settings=profile duration=30s filename=build/r.jfr`. Flame graph из записи —
  `java -jar "$JFR_CONVERTER" --cpu|--alloc|--lock build/r.jfr build/r.html` (jfr-converter из
  релиза async-profiler); для подсчёта долей — `-o collapsed` в текстовый файл (строка: стек
  через `;` и число выборок).
- **База:** `docker compose exec -T postgres psql -U depot -d depot -c "<SQL>"`; включено
  `pg_stat_statements`, планы — `EXPLAIN (ANALYZE, BUFFERS)`.
- Файлы замеров клади в `build/` — каталог не попадает в git.
