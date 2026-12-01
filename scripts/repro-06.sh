#!/usr/bin/env bash
# Сценарий воспроизведения 06: сводки по всем вагонам через REST, несколько проходов подряд.
# Пример: ./scripts/repro-06.sh [число проходов, по умолчанию 5] [параллельных запросов, по умолчанию 8]
# Номера вагонов берутся из базы (docker compose exec postgres). Нужен curl 7.68 или новее (--parallel).
# Переменные окружения: BASE_URL (http://localhost:8080), API_USER (master), API_PASSWORD (master),
# CHUNK (1000, запросов между строками хода).
set -euo pipefail
cd "$(dirname "$0")/.."

BASE_URL=${BASE_URL:-http://localhost:8080}
API_USER=${API_USER:-master}
API_PASSWORD=${API_PASSWORD:-master}
PASSES=${1:-5}
PARALLEL=${2:-8}
CHUNK=${CHUNK:-1000}

WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

docker compose exec -T postgres psql -U depot -d depot -tAc "select number from wagon order by number" \
    | tr -d '\r' | sed '/^$/d' > "$WORK/wagons.txt"
TOTAL=$(wc -l < "$WORK/wagons.txt")
echo "Вагонов: $TOTAL, проходов: $PASSES, параллельных запросов: $PARALLEL"

START=$(date +%s)
DONE=0
for PASS in $(seq 1 "$PASSES"); do
    split -l "$CHUNK" "$WORK/wagons.txt" "$WORK/chunk-"
    for FILE in "$WORK"/chunk-*; do
        sed "s|.*|url = \"$BASE_URL/api/wagons/&/summary\"|" "$FILE" > "$WORK/curl.cfg"
        # Тела ответов уходят в stdout и отбрасываются; коды ответов и ошибки curl идут в stderr
        FAILED=$(curl -sS --parallel --parallel-max "$PARALLEL" -u "$API_USER:$API_PASSWORD" \
            -w '%{stderr}%{http_code}\n' -K "$WORK/curl.cfg" 2>&1 >/dev/null | grep -vc '^200$' || true)
        DONE=$((DONE + $(wc -l < "$FILE")))
        NOW=$(date +%s)
        echo "проход $PASS: запросов всего $DONE, не 200: $FAILED, прошло $((NOW - START)) c"
        rm -f "$FILE"
    done
done
echo "Готово: $DONE запросов за $(( $(date +%s) - START )) c"
