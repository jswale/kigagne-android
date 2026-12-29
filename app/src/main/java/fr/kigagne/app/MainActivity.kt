package fr.kigagne.app

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { KigagneTheme { Root() } }
    }

    /** Theme and language changes (see the manifest): recreating the activity would lose the edge-to-edge layout. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        enableEdgeToEdge()
        window.setBackgroundDrawableResource(R.color.window_background)
        window.decorView.dispatchConfigurationChanged(newConfig) // AppCompat does not tell the views
    }
}

/** Screens are plain strings ("game/<id>") so that the back stack survives a restart. */
@Composable
private fun Root() {
    var stack by rememberSaveable { mutableStateOf(listOf("home")) }
    val go = { screen: String -> stack = stack + screen }
    val open = { id: String -> stack = listOf("home", "game/$id") }
    val back = { if (stack.size > 1) stack = stack.dropLast(1) }
    BackHandler(enabled = stack.size > 1) { back() }

    val view = LocalView.current
    val keepOn = Store.data.settings.keepScreenOn
    SideEffect { view.keepScreenOn = keepOn }
    TimerTicker()

    val (screen, id, index, playerId) = stack.last().split("/") + listOf("", "", "")
    val game = Store.game(id)
    when {
        screen == "new" -> NewGameScreen(back, open)
        screen == "settings" -> SettingsScreen(back)
        screen == "stats" -> StatsScreen(back)
        screen == "game" && game != null -> GameScreen(game, go, open, back)
        screen == "options" && game != null -> OptionsScreen(game, back)
        screen == "history" && game != null -> HistoryScreen(game, go, back)
        screen == "round" && game != null -> RoundScreen(game, index.toInt(), playerId, back)
        else -> HomeScreen(go)
    }
}

@Composable
private fun HomeScreen(go: (String) -> Unit) {
    var deleting by remember { mutableStateOf<Game?>(null) }
    Scaffold(
        topBar = {
            TopBar(stringResource(R.string.app_name)) {
                IconButton({ go("stats") }) { Icon(painterResource(R.drawable.ic_stats), stringResource(R.string.stats)) }
                ToolButtons()
                IconButton({ go("settings") }) { Icon(Icons.Default.Settings, stringResource(R.string.settings)) }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { go("new") },
                expanded = Store.data.games.isEmpty(), shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = { Icon(Icons.Default.Add, stringResource(R.string.new_game)) }, // the button hides its text from screen readers
                text = { Text(stringResource(R.string.new_game)) },
            )
        },
    ) { padding ->
        val games = Store.data.games.sortedByDescending { it.updatedAt }
        val style = Store.data.settings.style
        val flat = style == Style.BANDS || style == Style.SHEET
        if (games.isEmpty()) EmptyState(stringResource(R.string.no_games), Modifier.padding(padding))
        else LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = if (flat) PaddingValues(bottom = 96.dp) else PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(if (flat) 0.dp else 12.dp),
        ) {
            items(games, key = { it.id }) { game ->
                if (style != Style.CLASSIC) StyledGame(style, game, games.indexOf(game), game == games[0] && !game.isFinished(), { deleting = game }) { go("game/${game.id}") }
                else Card(onClick = { go("game/${game.id}") }) {
                    Row(Modifier.padding(start = 12.dp, top = 8.dp, bottom = 12.dp), Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.padding(top = 6.dp)) { GameIcon(game.mode, 52.dp) }
                        Column(Modifier.weight(1f).padding(top = 6.dp), Arrangement.spacedBy(8.dp)) {
                            Text(game.name, style = MaterialTheme.typography.titleMedium)
                            Text(gameSubtitle(game), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            val live = game.live()
                            val scores = live.scores()
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                live.ordered(Order.BEST).forEach { PlayerChip(it, scores.getValue(it.id)) }
                            }
                        }
                        IconButton({ deleting = game }) {
                            Icon(Icons.Default.Delete, stringResource(R.string.delete_named, game.name))
                        }
                    }
                }
            }
        }
    }
    deleting?.let { game ->
        ConfirmDialog(stringResource(R.string.delete_game_q, game.name), { deleting = null }) { Store.delete(game) }
    }
}

/** One tap creates the game; its name and options can be changed later. */
@Composable
private fun NewGameScreen(back: () -> Unit, open: (String) -> Unit) {
    var deleting by remember { mutableStateOf<Template?>(null) }
    val create = { game: Game ->
        open(Store.add(game.copy(id = newId())))
    }

    @Composable
    fun Tile(def: GameDef?) {
        val title = stringResource(def?.title ?: R.string.g_free)
        GameTile(def?.id ?: FREE, title) { create(newGame(title, def, Store.data.settings.defaults)) }
    }
    val (generic, known) = GAMES.partition { it.id == "rounds" }

    Scaffold(topBar = { TopBar(stringResource(R.string.new_game), back) }) { padding ->
        val whole: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }
        LazyVerticalGrid(
            GridCells.Adaptive(100.dp), Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp, 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { Tile(null) }
            items(generic) { Tile(it) }
            if (Store.data.templates.isNotEmpty()) item(span = whole) { SectionTitle(stringResource(R.string.templates)) }
            items(Store.data.templates, key = { it.id }) { t ->
                GameTile(t.game.mode, t.name, onDelete = { deleting = t }) { create(t.game.copy(name = t.name)) }
            }
            item(span = whole) { SectionTitle(stringResource(R.string.known_games)) }
            items(known, key = { it.id }) { Tile(it) }
        }
    }
    deleting?.let { t ->
        ConfirmDialog(stringResource(R.string.delete_template_q, t.name), { deleting = null }) {
            Store.update { d -> d.copy(templates = d.templates.filter { it.id != t.id }) }
        }
    }
}

@Composable
private fun GameTile(mode: String, title: String, onDelete: (() -> Unit)? = null, onClick: () -> Unit) {
    Box {
        Surface(
            onClick, Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {
            Column(Modifier.padding(8.dp, 14.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                GameIcon(mode, 56.dp)
                Text(title, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (onDelete != null) IconButton(onDelete, Modifier.align(Alignment.TopEnd)) {
            Icon(Icons.Default.Close, stringResource(R.string.delete_named, title), Modifier.size(18.dp))
        }
    }
}
