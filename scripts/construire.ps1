# Construit l'APK signé et contrôle sa signature.
. "$PSScriptRoot\commun.ps1"
if (-not (Test-Path "$Racine\keystore.properties")) { throw 'keystore.properties manque : voir la partie « Compiler » du README.' }
Invoke-Gradle assembleRelease
Assert-Signature $Apk
