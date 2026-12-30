# Publie une version sur GitHub : numéro, tests, APK signé, commit, envoi, release, contrôle.
# En cas d'échec, corrigez puis relancez la même commande : les étapes déjà faites sont sautées.
# Exemple : .\scripts\publier.ps1 -Version 1.22 -Message "ajout de Qwixx" -Notes .\notes.md
param(
    [Parameter(Mandatory)][ValidatePattern('^\d+\.\d+$')][string]$Version,
    [Parameter(Mandatory)][string]$Message,
    # Fichier Markdown affiché sur la page de la version.
    [Parameter(Mandatory)][string]$Notes,
    # Publie sans demander de confirmation.
    [switch]$Oui
)
. "$PSScriptRoot\commun.ps1"
$Notes = (Resolve-Path $Notes).Path
Push-Location $Racine
try {
    if ((git branch --show-current) -ne 'main') { throw 'Placez-vous sur la branche main.' }
    $publiees = gh release list --repo $Depot --limit 200 --json tagName --jq '.[].tagName'
    Assert-Reussite 'lecture des versions publiées'
    if ($publiees -contains $Version) { throw "La version $Version est déjà publiée." }

    # Un fichier oublié donnerait un code public qui ne compile pas.
    $nouveaux = @(git ls-files --others --exclude-standard) | Where-Object { $_ -notlike 'design/*' -and (Join-Path $Racine $_) -ne $Notes }
    if ($nouveaux) { throw "Fichiers inconnus de Git, à ajouter (git add) ou à déplacer :`n$($nouveaux -join "`n")" }
    $secrets = @(git ls-files) -match '(\.jks|\.keystore|(keystore|local)\.properties)$'
    if ($secrets) { throw "Fichiers secrets suivis par Git : $($secrets -join ', ')" }

    $gradle = Join-Path $Racine 'app\build.gradle.kts'
    $texte = [IO.File]::ReadAllText($gradle)
    if ($texte -notmatch 'versionName = "([^"]+)"') { throw 'versionName est introuvable.' }
    $actuelle = $Matches[1]
    if ([version]$Version -lt [version]$actuelle) { throw "La version $Version est plus ancienne que $actuelle." }
    if ($Version -ne $actuelle) {
        if ($texte -notmatch 'versionCode = (\d+)') { throw 'versionCode est introuvable.' }
        $code = [int]$Matches[1] + 1
        $texte = $texte -replace 'versionCode = \d+', "versionCode = $code" -replace 'versionName = "[^"]+"', "versionName = `"$Version`""
        [IO.File]::WriteAllText($gradle, $texte)
    }

    & "$PSScriptRoot\tester.ps1"
    & "$PSScriptRoot\construire.ps1"

    git status --short
    if (-not $Oui -and (Read-Host "Publier la $Version sur $Depot ? (oui/non)") -ne 'oui') { Write-Host 'Rien n''a été publié.'; return }

    git add -u
    Assert-Reussite 'git add'
    git diff --cached --quiet
    if ($LASTEXITCODE -ne 0) {
        $texteCommit = Join-Path $env:TEMP 'kigagne-commit.txt'
        [IO.File]::WriteAllText($texteCommit, "${Version}: $Message")
        git commit -F $texteCommit
        Assert-Reussite 'git commit'
    }
    git push origin main
    Assert-Reussite 'git push'

    # Le lien de téléchargement du README a besoin de ce nom.
    $envoi = Join-Path (Split-Path $Apk) 'Kigagne.apk'
    Copy-Item $Apk $envoi -Force
    gh release create $Version $envoi --repo $Depot --target (git rev-parse HEAD) --title $Version --notes-file $Notes
    Assert-Reussite 'création de la release'
    & "$PSScriptRoot\verifier.ps1" -Version $Version -Reference $envoi
} finally { Pop-Location }
