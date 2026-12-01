# Сценарий воспроизведения 05: несколько ремонтов закрываются одновременно через REST, а в это время
# сводка по вагонам запрашивается по одной и печатается время каждого ответа.
# Пример: ./scripts/repro-05.ps1 -Count 10
# Открытые ремонты берутся из базы (docker compose exec postgres): акты, номер которых оканчивается
# на 0 или 5, - на них заглушка owner-registry-unstable отвечает с задержкой. Каждый прогон
# закрывает новые ремонты; после многих прогонов данные пересоздаются scripts/generate-data.ps1.
param(
    [string]$BaseUrl = 'http://localhost:8080',
    [string]$User = 'master',
    [string]$Password = 'master',
    [int]$Count = 10,
    [int]$MinSeconds = 20,
    [int]$MaxSeconds = 150
)
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
Add-Type -AssemblyName System.Net.Http
# В Windows PowerShell 5.1 по умолчанию не больше двух одновременных соединений с одним адресом
[System.Net.ServicePointManager]::DefaultConnectionLimit = 100

$acts = @(docker compose exec -T postgres psql -U depot -d depot -tAc `
    "select act_number from repair where status = 'OPEN' and act_number ~ '[05]`$' order by act_number limit $Count" |
    ForEach-Object { $_.Trim() } | Where-Object { $_ })
if ($acts.Count -eq 0) { throw 'В базе нет открытых ремонтов, пересоздайте данные scripts/generate-data.ps1' }
$wagons = @(docker compose exec -T postgres psql -U depot -d depot -tAc `
    "select number from wagon order by random() limit 500" |
    ForEach-Object { $_.Trim() } | Where-Object { $_ })

$client = New-Object System.Net.Http.HttpClient
$client.Timeout = [TimeSpan]::FromMinutes(5)
$token = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes("${User}:${Password}"))
$client.DefaultRequestHeaders.Authorization = New-Object System.Net.Http.Headers.AuthenticationHeaderValue('Basic', $token)

$watch = [System.Diagnostics.Stopwatch]::StartNew()
$closings = @()
foreach ($act in $acts) {
    $closings += [pscustomobject]@{
        Act = $act
        Task = $client.PostAsync("$BaseUrl/api/repairs/$act/close", $null)
        Seconds = $null
    }
}
Write-Host ("Закрытие {0} ремонтов запущено параллельно: {1}" -f $acts.Count, ($acts -join ', '))
Write-Host 'Сводка по вагону, по одному запросу (секунда от старта; номер вагона; код ответа; время ответа, мс):'

$i = 0
while ($true) {
    $elapsed = $watch.Elapsed.TotalSeconds
    foreach ($c in $closings) {
        if ($c.Seconds -eq $null -and $c.Task.IsCompleted) { $c.Seconds = $elapsed }
    }
    $pending = @($closings | Where-Object { $_.Seconds -eq $null }).Count
    if (($pending -eq 0 -and $elapsed -ge $MinSeconds) -or $elapsed -ge $MaxSeconds) { break }

    $wagon = $wagons[$i % $wagons.Count]
    $i++
    $request = [System.Diagnostics.Stopwatch]::StartNew()
    try {
        $response = $client.GetAsync("$BaseUrl/api/wagons/$wagon/summary").GetAwaiter().GetResult()
        $code = [int]$response.StatusCode
        $response.Dispose()
    } catch {
        $code = 'ошибка'
    }
    Write-Host ("{0,6:N1} c  {1}  {2}  {3,7:N0} мс   закрытий в работе: {4}" -f `
        $elapsed, $wagon, $code, $request.Elapsed.TotalMilliseconds, $pending)
    Start-Sleep -Milliseconds 500
}

Write-Host ''
Write-Host 'Закрытие ремонтов (номер акта; код ответа; завершено на секунде):'
foreach ($c in $closings) {
    if ($c.Task.IsCompleted) {
        $code = if ($c.Task.IsFaulted) { 'ошибка' } else { [int]$c.Task.Result.StatusCode }
        Write-Host ("{0}  {1}  {2,6:N1} c" -f $c.Act, $code, $c.Seconds)
    } else {
        Write-Host ("{0}  не завершено за {1} c" -f $c.Act, $MaxSeconds)
    }
}
$client.Dispose()
