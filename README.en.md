<img src="docs/icone.svg" width="96" alt="Kigagne icon">

# Kigagne — Android score counter

[Français](README.md) · **English**

[![Version](https://img.shields.io/github/v/release/jswale/kigagne-android?label=version&color=4338CA)](https://github.com/jswale/kigagne-android/releases/latest)
![Android 8+](https://img.shields.io/badge/Android-8%2B-3DDC84?logo=android&logoColor=white)
![Kotlin 2.2](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
[![MIT license](https://img.shields.io/badge/license-MIT-43A047)](LICENSE)

Android score counter for board and card games (Kotlin, Jetpack Compose, Android 8+). Data stays on the device: no account, no network.

**[Download the APK](https://github.com/jswale/kigagne-android/releases/latest/download/Kigagne.apk)** (latest version, Android 8 or later). Android asks you to allow installation from your browser.

Kigagne does not connect to the Internet, so it cannot tell you about new versions. To be notified, install [Obtainium](https://github.com/ImranR98/Obtainium), then add the address `https://github.com/jswale/kigagne-android` to it: it watches the published versions and offers to install them. Updates keep your games, except when moving from 1.19 or earlier to 1.20, which requires [an export and a reinstall](https://github.com/jswale/kigagne-android/releases/tag/1.20).

- Free counter or scoring by rounds, with editable history, undo, player order and colors.
- Known games, with their scoring: Skyjo, Sushi Go!, Skull King, Wizard, Belote (and Coinche), French tarot, 6 nimmt! / Take 5, Flip 7, Flip 7 Vengeance, Odin, Pili Pili, Uno, Hearts, Yahtzee, Mölkky, 10,000, Darts 301 / 501, 7 Wonders, Rummikub.
- Variants specific to each game, in the game options.
- Usual players offered in each game, one-tap rematch, statistics by player and by game.
- Templates, dice, timer, shareable image, export and import.
- English and French, light and dark themes.
- Five display styles: classic, podium, color bands, night, score sheet.

## Screenshots

<table>
<tr><td align="center"><img src="docs/en/accueil.png" width="240" alt="List of games with their scores"><br>Home</td><td align="center"><img src="docs/en/jeux.png" width="240" alt="Choosing the game when starting a new one"><br>Known games</td><td align="center"><img src="docs/en/podium.png" width="240" alt="Flip 7 game in the podium style"><br>Podium style</td></tr>
<tr><td align="center"><img src="docs/en/bandes.png" width="240" alt="Skyjo game with eight players in color bands"><br>Color bands style</td><td align="center"><img src="docs/en/nuit.png" width="240" alt="Flip 7 game in the night style"><br>Night style</td><td align="center"><img src="docs/en/feuille.png" width="240" alt="Flip 7 game as a score sheet"><br>Score sheet style</td></tr>
</table>

## Building

Android SDK 36 and Java 17 or 21. `local.properties` holds the SDK path and is excluded from Git.

- `gradlew.bat testDebugUnitTest`: score calculation tests
- `gradlew.bat assembleRelease`: APK in `app/build/outputs/apk/release/`
- [`scripts/`](scripts/README.md): PowerShell scripts to test, build, install and publish (Windows, in French)

To sign the release build, create `keystore.properties` at the project root (excluded from Git):

```properties
storeFile=C:/Users/you/.android/my-key.jks
storePassword=…
keyAlias=my-alias
```

Keep a backup of the key and its password: without them, no update can be installed over an existing version.

To add a known game: an entry in `GAMES` (`Games.kt`), its texts in `values/strings.xml` and `values-fr/strings.xml`, a test in `ScoreTest.kt`.

## License

[MIT](LICENSE). Game names belong to their publishers.
