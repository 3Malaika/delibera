$ErrorActionPreference = 'Stop'

$bundleDirectory = Split-Path -Parent $MyInvocation.MyCommand.Path
$java = Join-Path $bundleDirectory 'jre\bin\java.exe'
$jar = Join-Path $bundleDirectory 'delibera-api.jar'
$dataDirectory = Join-Path $bundleDirectory 'data'
$secretFile = Join-Path $dataDirectory '.jwt-secret'

if (-not (Test-Path $java -PathType Leaf)) {
    throw "Bundled Java runtime not found: $java"
}
if (-not (Test-Path $jar -PathType Leaf)) {
    throw "Delibera API JAR not found: $jar"
}

New-Item -ItemType Directory -Path $dataDirectory -Force | Out-Null
Set-Location $bundleDirectory
$env:DELIBERA_SERVER_ADDRESS = '127.0.0.1'
$env:DELIBERA_DEMO = 'true'

if (-not $env:DELIBERA_JWT_SECRET) {
    if (Test-Path $secretFile -PathType Leaf) {
        $env:DELIBERA_JWT_SECRET = (Get-Content $secretFile -Raw).Trim()
    } else {
        $secretBytes = New-Object byte[] 48
        $random = [System.Security.Cryptography.RandomNumberGenerator]::Create()
        try {
            $random.GetBytes($secretBytes)
        } finally {
            $random.Dispose()
        }
        $env:DELIBERA_JWT_SECRET = [Convert]::ToBase64String($secretBytes)
        [System.IO.File]::WriteAllText($secretFile, $env:DELIBERA_JWT_SECRET)
    }
}

Write-Host 'Starting the Delibera API at http://127.0.0.1:4000'
Write-Host 'Keep this window open while using the desktop app.'
& $java '-XX:MaxRAMPercentage=70' '-Duser.timezone=UTC' '-jar' $jar
exit $LASTEXITCODE
