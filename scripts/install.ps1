param(
    [string]$Repo = "04Himanshu/spring-gen",
    [string]$Url = ""
)

$ErrorActionPreference = "Stop"
[Net.ServicePointManager]::SecurityProtocol = [Net.ServicePointManager]::SecurityProtocol -bor [Net.SecurityProtocolType]::Tls12
if ([string]::IsNullOrWhiteSpace($Url)) {
    $Url = "https://github.com/$Repo/releases/latest/download/spring-gen.jar"
}

$tempJar = Join-Path $env:TEMP "spring-gen.jar"
Write-Host "Downloading spring-gen.jar from $Url..."
Invoke-WebRequest -Uri $Url -OutFile $tempJar -UseBasicParsing

Write-Host "Installing spring-gen globally..."
java -jar $tempJar install
Remove-Item $tempJar -Force -ErrorAction SilentlyContinue
