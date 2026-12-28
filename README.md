# Kigagne — compteur de points Android

Compteur de points Android pour jeux de société (Kotlin, Jetpack Compose, Android 8+). Données locales, sans compte ni réseau.

- Compteur libre ou par manches, avec historique modifiable, annulation, ordre et couleurs des joueurs.
- Jeux connus, avec leur calcul : Skyjo, Sushi Go!, Skull King, Wizard, Belote (et coinche), Tarot, 6 qui prend !, Flip 7, Flip 7 Vengeance, Odin, Pili Pili, Uno, Dame de pique, Yams.
- Variantes propres à chaque jeu, dans les options de la partie.
- Modèles, dés, minuteur, image à partager, export et import.
- Français et anglais, thèmes clair et sombre.
- Cinq styles d’affichage au choix : classique, podium, bandes de couleur, nuit, feuille de score.

## Compiler

SDK Android 36 et Java 17 ou 21. `local.properties` contient le chemin du SDK et est exclu de Git.

- `gradlew.bat testDebugUnitTest` : tests des calculs de score
- `gradlew.bat assembleRelease` : APK dans `app/build/outputs/apk/release/`

La version release est signée avec la clé de debug locale : créer une vraie clé avant toute publication.

Ajouter un jeu connu : une entrée dans `GAMES` (`Games.kt`), ses textes dans `values/strings.xml` et `values-fr/strings.xml`, un test dans `ScoreTest.kt`.
