param([switch]$SetupOnly)

$ErrorActionPreference = "Stop"

$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$desktop = [Environment]::GetFolderPath("Desktop")
$dataDir = Join-Path $desktop "server von sidequest map"
$configPath = Join-Path $dataDir "server.properties"
$keyStorePath = Join-Path $dataDir "server.p12"

New-Item -ItemType Directory -Force -Path $dataDir | Out-Null

$settings = @{}
if (Test-Path $configPath) {
    Get-Content $configPath | ForEach-Object {
        if ($_ -match "^\s*([^#=]+?)\s*=\s*(.*)$") {
            $settings[$matches[1].Trim()] = $matches[2].Trim()
        }
    }
}

if (-not $settings.ContainsKey("tls.password") -or [string]::IsNullOrWhiteSpace($settings["tls.password"])) {
    $bytes = New-Object byte[] 32
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    $settings["tls.password"] = [Convert]::ToBase64String($bytes).Replace("+", "-").Replace("/", "_").TrimEnd("=")
}

if (-not $settings.ContainsKey("tls.keystore") -or
    [string]::IsNullOrWhiteSpace($settings["tls.keystore"]) -or
    -not (Test-Path -LiteralPath $settings["tls.keystore"])) {
    $settings["tls.keystore"] = $keyStorePath.Replace("\", "/")
} else {
    $settings["tls.keystore"] = $settings["tls.keystore"].Replace("\", "/")
}
if (-not $settings.ContainsKey("smtp.host")) { $settings["smtp.host"] = "" }
if (-not $settings.ContainsKey("smtp.port")) { $settings["smtp.port"] = "587" }
if (-not $settings.ContainsKey("smtp.username")) { $settings["smtp.username"] = "" }
if (-not $settings.ContainsKey("smtp.password")) { $settings["smtp.password"] = "" }
if (-not $settings.ContainsKey("smtp.from")) { $settings["smtp.from"] = "" }

$settings.GetEnumerator() | ForEach-Object {
    if ($_.Value -match "[`r`n]") { throw "Configuration values must not contain line breaks." }
}
$settings.GetEnumerator() | Sort-Object Name | ForEach-Object {
    "{0}={1}" -f $_.Key, $_.Value
} | Set-Content -Path $configPath -Encoding ASCII

$keytool = Join-Path $env:JAVA_HOME "bin\keytool.exe"
if (-not (Test-Path $keytool)) {
    $command = Get-Command keytool.exe -ErrorAction SilentlyContinue
    if ($command) { $keytool = $command.Source }
}
if (-not (Test-Path $keytool)) {
    throw "JDK keytool was not found. Install JDK 17 and set JAVA_HOME."
}

if (-not (Test-Path $keyStorePath)) {
    $privateAddresses = [System.Net.NetworkInformation.NetworkInterface]::GetAllNetworkInterfaces() |
        Where-Object { $_.OperationalStatus -eq "Up" -and $_.NetworkInterfaceType -ne "Loopback" } |
        ForEach-Object { $_.GetIPProperties().UnicastAddresses } |
        Where-Object {
            $_.Address.AddressFamily -eq [System.Net.Sockets.AddressFamily]::InterNetwork -and
            $_.Address.ToString() -notmatch "^(127|169\.254)\."
        } |
        ForEach-Object { $_.Address.ToString() }
    if (-not $privateAddresses) { throw "Connect this laptop to your home Wi-Fi, then start the server again." }
    $san = "SAN=IP:" + ($privateAddresses -join ",IP:")
    $passwordFile = Join-Path $dataDir ".keystore-password.tmp"
    Set-Content -Path $passwordFile -Value $settings["tls.password"] -NoNewline -Encoding ASCII
    try {
        & $keytool -genkeypair -alias sidequest-map -keyalg RSA -keysize 3072 -validity 825 `
            -storetype PKCS12 -keystore $keyStorePath -storepass:file $passwordFile `
            -keypass:file $passwordFile -dname "CN=Sidequest map local server" -ext $san -noprompt
        if ($LASTEXITCODE -ne 0) { throw "Could not create the local TLS certificate." }
    } finally {
        if (Test-Path $passwordFile) { Remove-Item -LiteralPath $passwordFile }
    }
}

Write-Host "Runtime data and SMTP settings: $dataDir"
Write-Host "Before registration, edit server.properties and configure smtp.host, smtp.username, smtp.password and smtp.from."
Write-Host "The app is not connected to this server yet; the account API is being prepared."
if ($SetupOnly) { exit 0 }
$env:SIDEQUEST_DATA_DIR = $dataDir
& (Join-Path $projectRoot "gradlew.bat") -p $projectRoot :server:run --console=plain
exit $LASTEXITCODE
