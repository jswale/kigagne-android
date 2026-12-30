# Lance tous les tests des calculs de score.
. "$PSScriptRoot\commun.ps1"
Invoke-Gradle testDebugUnitTest --rerun
Write-Host 'Tous les tests passent.' -ForegroundColor Green
