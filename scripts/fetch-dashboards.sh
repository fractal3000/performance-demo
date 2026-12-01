#!/usr/bin/env bash
# Скачивает дашборды "Jmix 3 Monitoring" и "Jmix 3 Full Observability" из репозитория
# jmix-framework/jmix-grafana-dashboards в observability/grafana/dashboards.
# В репозитории дашбордов нет файла лицензии, поэтому файлы не хранятся в этом репозитории,
# а скачиваются на машине участника. Версия закреплена коммитом.
# Переменные ${DS_...} заменяются на идентификаторы источников данных стека grafana/otel-lgtm.
set -euo pipefail
cd "$(dirname "$0")/.."

COMMIT=dc8861b99d12e74c9aaacd3a9edcc614d4d9821d
BASE=https://raw.githubusercontent.com/jmix-framework/jmix-grafana-dashboards/$COMMIT
TARGET=observability/grafana/dashboards
mkdir -p "$TARGET"

for name in "Jmix 3 Monitoring" "Jmix 3 Full Observability"; do
    file="$TARGET/$(echo "$name" | tr ' ' '-' | tr '[:upper:]' '[:lower:]').json"
    curl -sSfL "$BASE/${name// /%20}.json" \
        | sed -e 's/\${DS_PROMETHEUS}/prometheus/g' -e 's/\${DS_TEMPO}/tempo/g' \
              -e 's/\${DS_LOKI}/loki/g' -e 's/\${DS_PYROSCOPE}/pyroscope/g' > "$file"
    echo "$file"
done
echo "Перезапустите стек, чтобы Grafana подхватила дашборды: docker compose --profile observability restart lgtm"
