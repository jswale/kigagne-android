# Installe l'APK construit sur un téléphone (débogage USB activé) ou un émulateur, puis ouvre Kigagne.
# Les données sont conservées. Exemple : .\scripts\installer.ps1 -Appareil emulator-5570
param([string]$Appareil)
. "$PSScriptRoot\commun.ps1"
if (-not (Test-Path $Apk)) { throw "Pas d'APK : lancez d'abord construire.ps1." }
$appareils = @((& $Adb devices) -match '\tdevice$' -replace '\t.*')
if (-not $Appareil) {
    if ($appareils.Count -ne 1) { throw "Il faut un seul appareil, ou préciser -Appareil. Branchés : $($appareils -join ', ')" }
    $Appareil = $appareils[0]
}
& $Adb -s $Appareil install -r $Apk
Assert-Reussite "installation sur $Appareil"
& $Adb -s $Appareil shell am start -n fr.kigagne.app/.MainActivity
Assert-Reussite 'ouverture de Kigagne'
