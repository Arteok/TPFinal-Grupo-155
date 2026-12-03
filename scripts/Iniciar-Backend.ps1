$ErrorActionPreference = 'Stop'
$raizProyecto = Split-Path -Parent $PSScriptRoot
$archivoEntorno = Join-Path $raizProyecto '.env'
if (-not (Test-Path $archivoEntorno)) { throw 'Copiá .env.example como .env y completá sus valores.' }
Get-Content -LiteralPath $archivoEntorno -Encoding UTF8 | ForEach-Object {
    $linea = $_.Trim()
    if ($linea -and -not $linea.StartsWith('#')) {
        $partes = $linea -split '=', 2
        if ($partes.Length -eq 2 -and $partes[0] -match '^[A-Z][A-Z0-9_]*$') {
            [Environment]::SetEnvironmentVariable($partes[0], $partes[1], 'Process')
        }
    }
}
Push-Location (Join-Path $raizProyecto 'backend')
try { & .\gradlew.bat bootRun; if ($LASTEXITCODE -ne 0) { throw 'No se pudo iniciar el backend. Revisá el mensaje anterior.' } }
finally { Pop-Location }
