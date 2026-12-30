# Télécharge le dernier APK publié et contrôle sa signature. Avec -Reference, le compare aussi à un fichier local.
param([string]$Version, [string]$Reference)
. "$PSScriptRoot\commun.ps1"
$dossier = Join-Path $env:TEMP "kigagne-$([guid]::NewGuid())"
New-Item -ItemType Directory $dossier | Out-Null
try {
    $tag = if ($Version) { @($Version) } else { @() }
    gh release download @tag --repo $Depot --pattern Kigagne.apk --dir $dossier
    Assert-Reussite 'téléchargement'
    $recu = Join-Path $dossier 'Kigagne.apk'
    Assert-Signature $recu
    if ($Reference) {
        if ((Get-FileHash $recu).Hash -ne (Get-FileHash $Reference).Hash) { throw "L'APK en ligne est différent de $Reference." }
        Write-Host 'APK en ligne identique au fichier local.' -ForegroundColor Green
    }
} finally { Remove-Item $dossier -Recurse -Force }
