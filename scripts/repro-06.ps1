# Сценарий воспроизведения 06: сводки по всем вагонам через REST, несколько проходов подряд.
# Пример: ./scripts/repro-06.ps1 -Passes 5 -Parallel 8
# Номера вагонов берутся из базы (docker compose exec postgres).
param(
    [string]$BaseUrl = 'http://localhost:8080',
    [string]$User = 'master',
    [string]$Password = 'master',
    [int]$Passes = 5,
    [int]$Parallel = 8,
    [int]$Chunk = 1000
)
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
Add-Type -AssemblyName System.Net.Http
# В Windows PowerShell 5.1 по умолчанию не больше двух одновременных соединений с одним адресом
[System.Net.ServicePointManager]::DefaultConnectionLimit = 100

$wagons = @(docker compose exec -T postgres psql -U depot -d depot -tAc "select number from wagon order by number" |
    ForEach-Object { $_.Trim() } | Where-Object { $_ })
if ($wagons.Count -eq 0) { throw 'В базе нет вагонов, создайте данные scripts/generate-data.ps1' }
Write-Host ("Вагонов: {0}, проходов: {1}, параллельных запросов: {2}" -f $wagons.Count, $Passes, $Parallel)

$client = New-Object System.Net.Http.HttpClient
$client.Timeout = [TimeSpan]::FromMinutes(2)
$token = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes("${User}:${Password}"))
$client.DefaultRequestHeaders.Authorization = New-Object System.Net.Http.Headers.AuthenticationHeaderValue('Basic', $token)

$watch = [System.Diagnostics.Stopwatch]::StartNew()
$done = 0
$failed = 0
for ($pass = 1; $pass -le $Passes; $pass++) {
    for ($start = 0; $start -lt $wagons.Count; $start += $Parallel) {
        $end = [Math]::Min($start + $Parallel, $wagons.Count) - 1
        $tasks = @($wagons[$start..$end] | ForEach-Object { $client.GetAsync("$BaseUrl/api/wagons/$_/summary") })
        foreach ($task in $tasks) {
            try {
                $response = $task.GetAwaiter().GetResult()
                if ([int]$response.StatusCode -ne 200) { $failed++ }
                $response.Dispose()
            } catch {
                $failed++
            }
            $done++
            if ($done % $Chunk -eq 0) {
                Write-Host ("проход {0}: запросов всего {1}, не 200: {2}, прошло {3:N0} c" -f `
                    $pass, $done, $failed, $watch.Elapsed.TotalSeconds)
            }
        }
    }
}
Write-Host ("Готово: {0} запросов за {1:N0} c, не 200: {2}" -f $done, $watch.Elapsed.TotalSeconds, $failed)
$client.Dispose()
