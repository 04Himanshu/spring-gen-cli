param(
    [string]$Repo = "04Himanshu/spring-gen-cli",
    [string]$Url = ""
)

$ErrorActionPreference = "Stop"
try {
    [Net.ServicePointManager]::SecurityProtocol = [Net.ServicePointManager]::SecurityProtocol -bor 3072
} catch {
    # Ignore on older .NET runtimes that do not support TLS 1.2
}
if ([string]::IsNullOrWhiteSpace($Url)) {
    $Url = "https://github.com/$Repo/releases/latest/download/spring-gen.jar"
}

$tempJar = Join-Path $env:TEMP "spring-gen.jar"
Write-Host "Downloading spring-gen.jar from $Url..."
if (Get-Command curl.exe -ErrorAction SilentlyContinue) {
    curl.exe -fsSL $Url -o $tempJar
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to download spring-gen.jar from $Url"
    }
} elseif (Get-Command Invoke-WebRequest -ErrorAction SilentlyContinue) {
    Invoke-WebRequest -Uri $Url -OutFile $tempJar -UseBasicParsing
} else {
    $client = New-Object System.Net.WebClient
    $client.DownloadFile($Url, $tempJar)
}

Write-Host "Installing spring-gen globally..."
java -jar $tempJar install
Remove-Item $tempJar -Force -ErrorAction SilentlyContinue
