package fr.kigagne.app

import android.app.Application
import android.util.AtomicFile
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.load(File(filesDir, "kigagne.json"))
        applyTheme(Store.data.settings)
    }
}

fun applyTheme(settings: Settings) = AppCompatDelegate.setDefaultNightMode(
    when {
        settings.style.dark -> AppCompatDelegate.MODE_NIGHT_YES
        settings.theme == ThemeMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        settings.theme == ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
        else -> AppCompatDelegate.MODE_NIGHT_YES
    }
)

/** All the app data, kept in memory and saved to one JSON file after each change. */
object Store {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
    private val writer = Executors.newSingleThreadExecutor()
    private lateinit var file: AtomicFile
    private val undo = mutableStateMapOf<String, List<Game>>()

    var data by mutableStateOf(AppData())
        private set

    fun encode(): String = json.encodeToString(data)
    fun decode(text: String): AppData = json.decodeFromString<AppData>(text).upgraded()

    fun load(path: File) {
        file = AtomicFile(path)
        if (!path.exists() && !File(path.path + ".bak").exists()) return
        try {
            data = decode(file.readFully().decodeToString())
        } catch (e: Exception) {
            Log.e("Kigagne", "Unreadable data, kept aside", e)
            path.copyTo(File(path.path + ".unreadable"), overwrite = true)
        }
    }

    // shortcut: the whole file is rewritten on each change, move to a database if games reach several MB
    fun update(change: (AppData) -> AppData) {
        val new = change(data)
        data = new
        writer.execute {
            val out = file.startWrite()
            try {
                out.write(json.encodeToString(new).encodeToByteArray())
                file.finishWrite(out)
            } catch (e: IOException) {
                file.failWrite(out)
                Log.e("Kigagne", "Save failed", e)
            }
        }
    }

    fun settings(change: (Settings) -> Settings) = update { it.copy(settings = change(it.settings)) }

    fun game(id: String): Game? = data.games.find { it.id == id }

    /** Adds a new game and returns its id. */
    fun add(game: Game): String {
        update { it.copy(games = it.games + game.copy(updatedAt = System.currentTimeMillis())) }
        return game.id
    }

    private fun replace(game: Game) = update { d ->
        d.copy(games = d.games.map { if (it.id == game.id) game.copy(updatedAt = System.currentTimeMillis()) else it })
    }

    /** Changes a game; can be undone. */
    fun edit(id: String, change: (Game) -> Game) {
        val old = game(id) ?: return
        val new = change(old)
        if (new == old) return
        undo[id] = (undo[id].orEmpty() + old).takeLast(50)
        replace(new)
    }

    /** Keeps an unfinished round; not an action that can be undone. */
    fun saveDraft(id: String, draft: Round) {
        game(id)?.let { replace(it.copy(draft = draft)) }
    }

    fun canUndo(game: Game) = !undo[game.id].isNullOrEmpty() || game.entries.isNotEmpty() || game.rounds.isNotEmpty()

    fun undo(id: String) {
        val current = game(id) ?: return
        val stack = undo[id].orEmpty()
        if (stack.isEmpty()) return replace(current.dropLast())
        undo[id] = stack.dropLast(1)
        replace(current.undoTo(stack.last()))
    }

    fun delete(game: Game) {
        undo.remove(game.id)
        update { d -> d.copy(games = d.games.filter { it.id != game.id }) }
    }
}
