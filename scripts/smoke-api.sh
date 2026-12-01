#!/usr/bin/env bash
# Проверка REST API: сводка по вагону и закрытие одного открытого ремонта.
# Пример: ./scripts/smoke-api.sh 50001999 [номер акта]
# Без номера акта берётся первый открытый ремонт из базы (docker compose exec postgres).
# Переменные окружения: BASE_URL (http://localhost:8080), API_USER (master), API_PASSWORD (master).
set -euo pipefail
cd "$(dirname "$0")/.."

BASE_URL=${BASE_URL:-http://localhost:8080}
API_USER=${API_USER:-master}
API_PASSWORD=${API_PASSWORD:-master}
WAGON_NUMBER=${1:-50001999}
ACT_NUMBER=${2:-}

echo "GET $BASE_URL/api/wagons/$WAGON_NUMBER/summary"
curl -sS --fail-with-body -u "$API_USER:$API_PASSWORD" "$BASE_URL/api/wagons/$WAGON_NUMBER/summary"
echo

if [ -z "$ACT_NUMBER" ]; then
    ACT_NUMBER=$(docker compose exec -T postgres psql -U depot -d depot -tAc \
        "select act_number from repair where status = 'OPEN' order by act_number limit 1" | tr -d '[:space:]')
    [ -n "$ACT_NUMBER" ] || { echo "В базе нет открытых ремонтов" >&2; exit 1; }
fi
echo "POST $BASE_URL/api/repairs/$ACT_NUMBER/close"
curl -sS --fail-with-body -u "$API_USER:$API_PASSWORD" -X POST "$BASE_URL/api/repairs/$ACT_NUMBER/close"
echo
