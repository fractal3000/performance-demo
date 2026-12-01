#!/usr/bin/env bash
# Заполняет базу depot учебными данными. Таблицы предметной области очищаются и заполняются заново.
# Перед первым запуском: docker compose up -d и один старт приложения (Liquibase создаёт схему).
set -euo pipefail
cd "$(dirname "$0")/.."
start=$(date +%s)
MSYS_NO_PATHCONV=1 docker compose exec -T postgres psql -U depot -d depot -v ON_ERROR_STOP=1 -f /db/generate-data.sql
echo "Генерация заняла $(( $(date +%s) - start )) с"
