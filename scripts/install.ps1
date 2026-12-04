param(
    [string]$Repo = "devata/spring-gen",
    [string]$Url = ""
)

$ErrorActionPreference = "Stop"
if ([string]::IsNullOrWhiteSpace($Url)) {
    $Url = "https://github.com/$Repo/releases/latest/download/spring-gen.jar"
}

$tempJar = Join-Path $env:TEMP "spring-gen.jar"
Write-Host "Downloading spring-gen.jar from $Url..."
Invoke-WebRequest -Uri $Url -OutFile $tempJar

Write-Host "Installing spring-gen globally..."
java -jar $tempJar install
Remove-Item $tempJar -Force -ErrorAction SilentlyContinue
