#!/usr/bin/env bash
# Сценарий воспроизведения 05: несколько ремонтов закрываются одновременно через REST, а в это время
# сводка по вагонам запрашивается по одной и печатается время каждого ответа.
# Пример: ./scripts/repro-05.sh [число ремонтов, по умолчанию 10]
# Открытые ремонты берутся из базы (docker compose exec postgres): акты, номер которых оканчивается
# на 0 или 5, - на них заглушка owner-registry-unstable отвечает с задержкой. Каждый прогон
# закрывает новые ремонты; после многих прогонов данные пересоздаются scripts/generate-data.sh.
# Переменные окружения: BASE_URL (http://localhost:8080), API_USER (master), API_PASSWORD (master),
# MIN_SECONDS (20), MAX_SECONDS (150).
set -uo pipefail
cd "$(dirname "$0")/.."

BASE_URL=${BASE_URL:-http://localhost:8080}
API_USER=${API_USER:-master}
API_PASSWORD=${API_PASSWORD:-master}
COUNT=${1:-10}
MIN_SECONDS=${MIN_SECONDS:-20}
MAX_SECONDS=${MAX_SECONDS:-150}

ACTS=$(docker compose exec -T postgres psql -U depot -d depot -tAc \
    "select act_number from repair where status = 'OPEN' and act_number ~ '[05]\$' order by act_number limit $COUNT" | tr -d '\r')
[ -n "$ACTS" ] || { echo "В базе нет открытых ремонтов, пересоздайте данные scripts/generate-data.sh" >&2; exit 1; }
mapfile -t WAGONS < <(docker compose exec -T postgres psql -U depot -d depot -tAc \
    "select number from wagon order by random() limit 500" | tr -d '\r' | sed '/^$/d')

WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

START=$(date +%s.%N)
elapsed() { awk -v s="$START" -v n="$(date +%s.%N)" 'BEGIN { printf "%.1f", n - s }'; }

PIDS=()
for ACT in $ACTS; do
    (
        CODE=$(curl -sS -o /dev/null -w '%{http_code}' --max-time 300 -u "$API_USER:$API_PASSWORD" \
            -X POST "$BASE_URL/api/repairs/$ACT/close" 2>/dev/null || echo "ошибка")
        echo "$ACT  $CODE  $(elapsed) c" > "$WORK/$ACT"
    ) &
    PIDS+=($!)
done
echo "Закрытие ${#PIDS[@]} ремонтов запущено параллельно: $(echo $ACTS | tr ' ' ',')"
echo "Сводка по вагону, по одному запросу (секунда от старта; номер вагона; код ответа; время ответа, с):"

I=0
while true; do
    PENDING=0
    for PID in "${PIDS[@]}"; do
        kill -0 "$PID" 2>/dev/null && PENDING=$((PENDING + 1))
    done
    NOW=$(elapsed)
    if { [ "$PENDING" -eq 0 ] && awk -v e="$NOW" -v m="$MIN_SECONDS" 'BEGIN { exit !(e >= m) }'; } ||
        awk -v e="$NOW" -v m="$MAX_SECONDS" 'BEGIN { exit !(e >= m) }'; then
        break
    fi
    WAGON=${WAGONS[$((I % ${#WAGONS[@]}))]}
    I=$((I + 1))
    RESULT=$(curl -sS -o /dev/null -w '%{http_code}  %{time_total}' --max-time 300 \
        -u "$API_USER:$API_PASSWORD" "$BASE_URL/api/wagons/$WAGON/summary" 2>/dev/null || echo "ошибка")
    printf '%6s c  %s  %s с   закрытий в работе: %s\n' "$NOW" "$WAGON" "$RESULT" "$PENDING"
    sleep 0.5
done

echo
echo "Закрытие ремонтов (номер акта; код ответа; завершено на секунде):"
for ACT in $ACTS; do
    if [ -f "$WORK/$ACT" ]; then cat "$WORK/$ACT"; else echo "$ACT  не завершено за $MAX_SECONDS c"; fi
done
