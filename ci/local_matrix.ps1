param(
    [string]$OnlyPlatform = '',
    [string]$Skip = ''
)
$ErrorActionPreference = 'Continue'
$root = 'D:\JavaYY\InfWh Transplant'
$rows = [System.IO.File]::ReadAllText("$root\ci\versions.json", [System.Text.Encoding]::UTF8) | ConvertFrom-Json
$jdk = @{
    '8' = 'D:\Java\jdk8u504-b01'
    '17' = 'D:\Java\jdk 17'
    '21' = 'D:\Java\jdk-21'
    '25' = 'D:\Java\jdk 25'
}
$logDir = Join-Path $root 'scratch\matrix-logs'
New-Item -ItemType Directory -Force $logDir | Out-Null
$results = Join-Path $root 'scratch\matrix-results.txt'
if (Test-Path $results) { Remove-Item $results -Force }
$count = 0
foreach ($r in $rows) {
    if (-not $r.enabled) { continue }
    if ($OnlyPlatform -and $r.platform -ne $OnlyPlatform) { continue }
    if ($Skip -and $r.path -match $Skip) { continue }
    $count++
    $name = ($r.platform + '_' + $r.minecraft)
    $log = Join-Path $logDir ($name + '.log')
    $javaKey = [string]$r.java
    $javaHome = $jdk[$javaKey]
    if (-not $javaHome) { $javaHome = $jdk['8'] }
    $env:JAVA_HOME = $javaHome
    if (-not $env:JAVA_HOME -or -not (Test-Path $env:JAVA_HOME)) {
        Add-Content $results "$name JDK_MISSING $($r.java)"
        continue
    }
    Push-Location (Join-Path $root $r.path)
    & .\gradlew.bat --no-daemon build --console=plain *> $log
    $code = $LASTEXITCODE
    Pop-Location
    Add-Content $results "$name $code"
    Write-Output "$name => $code"
}
