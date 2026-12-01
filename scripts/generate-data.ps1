# Заполняет базу depot учебными данными. Таблицы предметной области очищаются и заполняются заново.
# Перед первым запуском: docker compose up -d и один старт приложения (Liquibase создаёт схему).
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
$watch = [System.Diagnostics.Stopwatch]::StartNew()
docker compose exec -T postgres psql -U depot -d depot -v ON_ERROR_STOP=1 -f /db/generate-data.sql
if ($LASTEXITCODE -ne 0) { throw "Генерация данных завершилась с ошибкой (код $LASTEXITCODE)" }
Write-Host ("Генерация заняла {0:N0} с" -f $watch.Elapsed.TotalSeconds)
