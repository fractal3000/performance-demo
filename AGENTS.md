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
