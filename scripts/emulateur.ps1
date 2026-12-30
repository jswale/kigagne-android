# Démarre un émulateur sans modifier son contenu enregistré : ce qui y est fait est perdu à la fermeture.
# Exemple : .\scripts\emulateur.ps1 -Avd arcane
param([string]$Avd = 'arcane', [int]$Port = 5570)
. "$PSScriptRoot\commun.ps1"
$emulateur = Join-Path $Sdk 'emulator\emulator.exe'
$connus = & $emulateur -list-avds
if ($connus -notcontains $Avd) { throw "Émulateur « $Avd » inconnu. Disponibles : $($connus -join ', ')" }
Start-Process $emulateur "-avd $Avd -port $Port -read-only -no-snapshot-save -no-boot-anim"
Write-Host "Démarrage de $Avd (emulator-$Port)..."
$fin = (Get-Date).AddMinutes(3)
do {
    if ((Get-Date) -gt $fin) { throw "L'émulateur n'a pas démarré en 3 minutes." }
    Start-Sleep 2
    $etat = (& $Adb devices) -match "^emulator-$Port\s+device"
    $pret = if ($etat) { "$(& $Adb -s "emulator-$Port" shell getprop sys.boot_completed)".Trim() }
} until ($pret -eq '1')
Write-Host "Prêt : .\scripts\installer.ps1 -Appareil emulator-$Port" -ForegroundColor Green
