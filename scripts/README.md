# Quand lancer quel script

À lancer dans PowerShell, depuis la racine du projet : `.\scripts\tester.ps1`

| Situation | Script |
|---|---|
| Vous avez modifié un calcul de score ou ajouté un jeu | `tester.ps1` |
| Vous voulez un APK à essayer ou à envoyer à quelqu’un | `construire.ps1` |
| Vous voulez essayer sans téléphone | `emulateur.ps1`, puis `installer.ps1 -Appareil emulator-5570` |
| Vous voulez essayer sur votre téléphone, branché en USB avec le débogage activé | `installer.ps1` |
| La version est prête pour tout le monde | `publier.ps1` |
| Vous doutez de l’APK en ligne | `verifier.ps1` |

`installer.ps1` installe le dernier APK construit : lancez `construire.ps1` avant, après chaque modification.

`commun.ps1` contient les réglages partagés et ne se lance pas seul.

## Essayer une modification

1. `.\scripts\tester.ps1`
2. `.\scripts\construire.ps1`
3. `.\scripts\installer.ps1`

## Publier une version

1. Essayez la modification comme ci-dessus.
2. Si vous avez créé des fichiers, ajoutez-les : `git add chemin\du\fichier`
3. Écrivez les nouveautés dans `notes.md`. Ce texte s’affiche sur la page de la version.
4. `.\scripts\publier.ps1 -Version 1.22 -Message "ajout de Qwixx" -Notes .\notes.md`
5. Relisez la liste des fichiers modifiés, puis tapez `oui`.

Inutile de lancer `tester.ps1`, `construire.ps1` ou `verifier.ps1` à part : `publier.ps1` le fait. Le numéro de version est changé automatiquement, avant la confirmation : si vous répondez non, il reste changé sur votre PC.

En cas d’échec, corrigez, puis relancez la même commande. Si l’échec vient du dernier contrôle, la version est déjà en ligne : lancez `verifier.ps1`.

## Conditions

- Java 21, SDK Android, et `gh` connecté à GitHub (`gh auth login`) pour publier et vérifier.
- `keystore.properties` à la racine et la clé de signature, pour construire et publier. Voir la partie « Compiler » du [README](../README.md).
