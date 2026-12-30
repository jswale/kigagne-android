<img src="docs/icone.svg" width="96" alt="Icône de Kigagne">

# Kigagne — compteur de points Android

**Français** · [English](README.en.md)

[![Version](https://img.shields.io/github/v/release/jswale/kigagne-android?label=version&color=4338CA)](https://github.com/jswale/kigagne-android/releases/latest)
![Android 8+](https://img.shields.io/badge/Android-8%2B-3DDC84?logo=android&logoColor=white)
![Kotlin 2.2](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
[![Licence MIT](https://img.shields.io/badge/licence-MIT-43A047)](LICENSE)

Compteur de points Android pour jeux de société (Kotlin, Jetpack Compose, Android 8+). Données locales, sans compte ni réseau.

**[Télécharger l’APK](https://github.com/jswale/kigagne-android/releases/latest/download/Kigagne.apk)** (dernière version, Android 8 ou plus). Android demande d’autoriser l’installation depuis le navigateur.

Kigagne ne se connecte pas à Internet et ne signale donc pas les nouvelles versions. Pour être prévenu, installez [Obtainium](https://github.com/ImranR98/Obtainium), puis ajoutez-y l’adresse `https://github.com/jswale/kigagne-android` : il surveille les versions publiées et propose leur installation. Les mises à jour conservent vos parties, sauf le passage de la 1.19 ou d’une version plus ancienne à la 1.20, qui demande [un export et une réinstallation](https://github.com/jswale/kigagne-android/releases/tag/1.20).

- Compteur libre ou par manches, avec historique modifiable, annulation, ordre et couleurs des joueurs.
- Jeux connus, avec leur calcul : Skyjo, Sushi Go!, Skull King, Wizard, Belote (et coinche), Tarot, 6 qui prend !, Flip 7, Flip 7 Vengeance, Odin, Pili Pili, Uno, Dame de pique, Yams, Mölkky, 10 000, Fléchettes 301 / 501, 7 Wonders, Rummikub.
- Variantes propres à chaque jeu, dans les options de la partie.
- Joueurs habituels proposés à chaque partie, revanche en un appui, statistiques par joueur et par jeu.
- Modèles, dés, minuteur, image à partager, export et import.
- Français et anglais, thèmes clair et sombre.
- Cinq styles d’affichage au choix : classique, podium, bandes de couleur, nuit, feuille de score.

## Captures d’écran

<table>
<tr><td align="center"><img src="docs/accueil.png" width="240" alt="Liste des parties avec les scores"><br>Accueil</td><td align="center"><img src="docs/jeux.png" width="240" alt="Choix du jeu pour une nouvelle partie"><br>Jeux connus</td><td align="center"><img src="docs/podium.png" width="240" alt="Partie de Flip 7 en style podium"><br>Style podium</td></tr>
<tr><td align="center"><img src="docs/bandes.png" width="240" alt="Partie de Skyjo à huit joueurs en bandes de couleur"><br>Style bandes de couleur</td><td align="center"><img src="docs/nuit.png" width="240" alt="Partie de Flip 7 en style nuit"><br>Style nuit</td><td align="center"><img src="docs/feuille.png" width="240" alt="Partie de Flip 7 en feuille de score"><br>Style feuille de score</td></tr>
</table>

## Compiler

SDK Android 36 et Java 17 ou 21. `local.properties` contient le chemin du SDK et est exclu de Git.

- `gradlew.bat testDebugUnitTest` : tests des calculs de score
- `gradlew.bat assembleRelease` : APK dans `app/build/outputs/apk/release/`
- [`scripts/`](scripts/README.md) : scripts PowerShell pour tester, construire, installer et publier (Windows)

Pour signer la version release, créer `keystore.properties` à la racine (exclu de Git) :

```properties
storeFile=C:/Users/vous/.android/ma-cle.jks
storePassword=…
keyAlias=mon-alias
```

Garder une sauvegarde de la clé et de son mot de passe : sans eux, aucune mise à jour ne peut s’installer par-dessus une version existante.

Ajouter un jeu connu : une entrée dans `GAMES` (`Games.kt`), ses textes dans `values/strings.xml` et `values-fr/strings.xml`, un test dans `ScoreTest.kt`.

## Licence

[MIT](LICENSE). Les noms des jeux appartiennent à leurs éditeurs.
