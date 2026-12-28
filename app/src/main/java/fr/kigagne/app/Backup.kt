package fr.kigagne.app

import android.content.Context
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDate

private const val MAX_BYTES = 20_000_000L

/** Adds the games and templates of [other] that are not already here. The settings are kept. */
fun AppData.merge(other: AppData): AppData {
    val gameIds = games.map { it.id }.toMutableSet()
    val knownGames = games.map { it.copy(id = "") }.toMutableSet()
    val templateIds = templates.map { it.id }.toMutableSet()
    val knownTemplates = templates.map { it.copy(id = "") }.toMutableSet()
    return copy(
        // the same game played further on another phone has the same id: both are kept
        games = games + other.games.filter { knownGames.add(it.copy(id = "")) }.map { if (gameIds.add(it.id)) it else it.copy(id = newId()) },
        templates = templates + other.templates.filter { knownTemplates.add(it.copy(id = "")) }
            .map { if (templateIds.add(it.id)) it else it.copy(id = newId()) },
    )
}

/** A file can hold anything: a game that the screens cannot show must not be stored. */
fun Game.isValid(): Boolean {
    val def = def
    if (def == null && mode != FREE) return false
    // ids are parts of the screen names
    if ((players.map { it.id } + id).any { it.isEmpty() || "/" in it }) return false
    if (players.size > MAX_PLAYERS || players.distinctBy { it.id }.size < players.size) return false
    if (players.any { it.color !in 0 until MAX_PLAYERS } || players.distinctBy { it.color }.size < players.size) return false
    if (def == null) return rounds.isEmpty() && draft == null
    return (rounds + listOfNotNull(draft)).withIndex().all { (i, round) ->
        round.isNotEmpty() && round.values.all { v -> v.size == def.fields.size && v.withIndex().all { (f, value) -> value in def.fields[f].range(cards(i)) } }
    }
}

private fun write(context: Context, uri: Uri, text: String) =
    (context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("No stream")).use { it.write(text.encodeToByteArray()) }

private fun read(context: Context, uri: Uri): AppData {
    val bytes = (context.contentResolver.openAssetFileDescriptor(uri, "r") ?: throw IOException("No file")).use { file ->
        if (file.length > MAX_BYTES) throw IOException("File too large")
        file.createInputStream().use { it.readBytes() }
    }
    val data = Store.decode(bytes.decodeToString())
    require((data.games + data.templates.map { it.game }).all { it.isValid() }) { "Invalid game" }
    return data
}

@Composable
fun BackupButtons() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    /** Runs [work] away from the main thread, then shows the text given by [done]. */
    fun <T> run(work: () -> T, done: (T) -> String) {
        scope.launch {
            val message = try {
                done(withContext(Dispatchers.IO) { work() })
            } catch (e: Exception) { // unreadable file, full disk, revoked access...
                Log.e("Kigagne", "Backup failed", e)
                context.getString(R.string.backup_failed)
            }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val text = Store.encode()
            run({ write(context, uri, text) }) { context.getString(R.string.exported) }
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) run({ read(context, uri) }) { data ->
            val before = Store.data
            Store.update { it.merge(data) }
            context.getString(R.string.imported, Store.data.games.size - before.games.size, Store.data.templates.size - before.templates.size)
        }
    }
    Text(stringResource(R.string.backup_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(8.dp)) {
        OutlinedButton({ export.launch("kigagne-${LocalDate.now()}.json") }, Modifier.weight(1f)) {
            Icon(painterResource(R.drawable.ic_export), null, Modifier.padding(end = 8.dp).size(18.dp))
            Text(stringResource(R.string.export))
        }
        // some file managers do not know the type of a .json file
        OutlinedButton({ import.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }, Modifier.weight(1f)) {
            Icon(painterResource(R.drawable.ic_import), null, Modifier.padding(end = 8.dp).size(18.dp))
            Text(stringResource(R.string.import_file))
        }
    }
}
