# Проверка REST API: сводка по вагону и закрытие одного открытого ремонта.
# Пример: ./scripts/smoke-api.ps1 -WagonNumber 50001999
# Без -ActNumber берётся первый открытый ремонт из базы (docker compose exec postgres).
param(
    [string]$BaseUrl = 'http://localhost:8080',
    [string]$User = 'master',
    [string]$Password = 'master',
    [string]$WagonNumber = '50001999',
    [string]$ActNumber
)
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')

$token = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes("${User}:${Password}"))
$headers = @{ Authorization = "Basic $token" }

Write-Host "GET $BaseUrl/api/wagons/$WagonNumber/summary"
$summary = Invoke-RestMethod -Method Get -Uri "$BaseUrl/api/wagons/$WagonNumber/summary" -Headers $headers
$summary | ConvertTo-Json -Depth 5

if (-not $ActNumber) {
    $ActNumber = (docker compose exec -T postgres psql -U depot -d depot -tAc "select act_number from repair where status = 'OPEN' order by act_number limit 1").Trim()
    if (-not $ActNumber) { throw 'В базе нет открытых ремонтов' }
}
Write-Host "POST $BaseUrl/api/repairs/$ActNumber/close"
$result = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/repairs/$ActNumber/close" -Headers $headers
$result | ConvertTo-Json
