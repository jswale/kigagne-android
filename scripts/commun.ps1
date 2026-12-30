# Réglages partagés, chargés par les autres scripts. Ne se lance pas seul.
$ErrorActionPreference = 'Stop'
$Racine = Split-Path $PSScriptRoot
$Depot = 'jswale/kigagne-android'
$Apk = Join-Path $Racine 'app\build\outputs\apk\release\app-release.apk'
# Empreinte publique de votre clé : un APK signé autrement ne peut pas mettre à jour l'application.
$Empreinte = 'b3ddd6dc6a5ea8b5911da0cdbab1aba230118795aa2bd981ab92188b50f92cdd'

$Sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
$Adb = Join-Path $Sdk 'platform-tools\adb.exe'
$jdk = Get-ChildItem "$env:ProgramFiles\Microsoft" -Directory -Filter 'jdk-21*' -ErrorAction SilentlyContinue | Select-Object -Last 1
if ($jdk) { $env:JAVA_HOME = $jdk.FullName }
if (-not $env:JAVA_HOME) { throw 'Java 21 est introuvable : installez-le ou définissez JAVA_HOME.' }

# PowerShell 5.1 ne s'arrête pas quand un programme échoue.
function Assert-Reussite([string]$Etape) {
    if ($LASTEXITCODE -ne 0) { throw "Échec : $Etape (code $LASTEXITCODE)" }
}

function Invoke-Gradle {
    Push-Location $Racine
    try { & .\gradlew.bat @args; Assert-Reussite "gradlew $args" } finally { Pop-Location }
}

function Assert-Signature([string]$Fichier) {
    $jar = Get-ChildItem "$Sdk\build-tools\*\lib\apksigner.jar" | Sort-Object { [version]($_.Directory.Parent.Name -replace '-.*') } | Select-Object -Last 1
    if (-not $jar) { throw "apksigner est introuvable dans $Sdk\build-tools." }
    $sortie = & "$env:JAVA_HOME\bin\java.exe" -jar $jar.FullName verify --print-certs $Fichier
    Assert-Reussite "signature de $Fichier"
    if (-not ($sortie -match $Empreinte)) { throw "$Fichier n'est pas signé avec la clé de Kigagne." }
    Write-Host "Signature correcte : $Fichier" -ForegroundColor Green
}
