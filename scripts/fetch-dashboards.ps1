# Скачивает дашборды "Jmix 3 Monitoring" и "Jmix 3 Full Observability" из репозитория
# jmix-framework/jmix-grafana-dashboards в observability/grafana/dashboards.
# В репозитории дашбордов нет файла лицензии, поэтому файлы не хранятся в этом репозитории,
# а скачиваются на машине участника. Версия закреплена коммитом.
# Переменные ${DS_...} заменяются на идентификаторы источников данных стека grafana/otel-lgtm.
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')

$commit = 'dc8861b99d12e74c9aaacd3a9edcc614d4d9821d'
$base = "https://raw.githubusercontent.com/jmix-framework/jmix-grafana-dashboards/$commit"
$target = 'observability/grafana/dashboards'
New-Item -ItemType Directory -Force $target | Out-Null

foreach ($name in 'Jmix 3 Monitoring', 'Jmix 3 Full Observability') {
    $file = Join-Path $target (($name -replace ' ', '-').ToLowerInvariant() + '.json')
    $url = "$base/" + [Uri]::EscapeDataString($name) + '.json'
    $json = (Invoke-WebRequest -UseBasicParsing -Uri $url).Content
    if ($json -is [byte[]]) { $json = [Text.Encoding]::UTF8.GetString($json) }
    $json = $json.Replace('${DS_PROMETHEUS}', 'prometheus').Replace('${DS_TEMPO}', 'tempo').
            Replace('${DS_LOKI}', 'loki').Replace('${DS_PYROSCOPE}', 'pyroscope')
    [IO.File]::WriteAllText((Join-Path (Get-Location) $file), $json, (New-Object Text.UTF8Encoding($false)))
    Write-Host $file
}
Write-Host 'Перезапустите стек, чтобы Grafana подхватила дашборды: docker compose --profile observability restart lgtm'
