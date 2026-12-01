#!/usr/bin/env bash
# Запуск и остановка приложения в фоне — для замеров до и после правки, в том числе ИИ-агентом.
#   ./scripts/app.sh start [профили Spring через запятую] [доп. аргументы Spring]
#   ./scripts/app.sh stop | restart [...] | status | pid
# Журнал приложения — build/app.log. Нужен JAVA_HOME с JDK 21.
# Примеры:
#   ./scripts/app.sh start observability
#   ./scripts/app.sh restart "" --logging.level.eclipselink.logging.sql=debug
set -euo pipefail
cd "$(dirname "$0")/.."

LOG=build/app.log
MAIN=PerformanceDemoApplication

jdk_bin() {
    if [ -n "${JAVA_HOME:-}" ]; then echo "$JAVA_HOME/bin"; else dirname "$(command -v java)"; fi
}

app_pid() {
    "$(jdk_bin)/jps" -l 2>/dev/null | awk -v m="$MAIN" '$2 ~ m {print $1}' | head -n 1
}

start() {
    if [ -n "$(app_pid)" ]; then echo "Приложение уже запущено, PID $(app_pid)"; return 0; fi
    local profiles=${1:-} args=""
    shift || true
    [ -n "$profiles" ] && args="--spring.profiles.active=$profiles"
    args="$args --spring.output.ansi.enabled=never $*"
    mkdir -p build
    nohup ./gradlew --no-daemon bootRun --args="$args" > "$LOG" 2>&1 &
    for _ in $(seq 1 180); do
        if grep -q "Started $MAIN" "$LOG" 2>/dev/null; then
            echo "Запущено, PID $(app_pid): http://localhost:8080 (журнал $LOG)"
            return 0
        fi
        if grep -q -E "APPLICATION FAILED TO START|BUILD FAILED" "$LOG" 2>/dev/null; then
            echo "Не запустилось, конец журнала $LOG:"; tail -n 30 "$LOG"; return 1
        fi
        sleep 1
    done
    echo "Не дождался запуска за 180 с, журнал $LOG"; return 1
}

stop() {
    local pid
    pid=$(app_pid)
    if [ -z "$pid" ]; then echo "Приложение не запущено"; return 0; fi
    if command -v taskkill >/dev/null 2>&1; then taskkill //PID "$pid" //F > /dev/null; else kill "$pid"; fi
    for _ in $(seq 1 30); do [ -z "$(app_pid)" ] && break; sleep 1; done
    echo "Остановлено (PID $pid)"
}

case "${1:-}" in
    start) shift; start "$@" ;;
    stop) stop ;;
    restart) shift; stop; start "$@" ;;
    status) if [ -n "$(app_pid)" ]; then echo "Запущено, PID $(app_pid)"; else echo "Не запущено"; fi ;;
    pid) app_pid ;;
    *) sed -n '2,8p' "$0"; exit 1 ;;
esac
