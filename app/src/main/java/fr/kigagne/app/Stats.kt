package fr.kigagne.app

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** Players have a new id in each game: the same name is the same person. */
private val Player.key get() = name.trim().lowercase()

/** Players of the other [games], the latest first. Teams are only offered for Belote, [unnamed] ones never. */
fun Game.usualPlayers(games: List<Game>, unnamed: List<String> = emptyList()): List<Player> {
    val excluded = players.map { it.key } + unnamed.map { it.lowercase() }
    return games.filter { (it.mode == "belote") == (mode == "belote") }.sortedByDescending { it.updatedAt }
        .flatMap { it.players }.distinctBy { it.key }.filter { it.key !in excluded }
}

/** Adds a player of another game, with the same color if it is free. */
fun Game.join(player: Player): Game {
    val color = player.color.takeIf { it in freeColors() } ?: freeColors().firstOrNull() ?: return this
    return copy(players = players + Player(player.name, color))
}

/** What the statistics are grouped by: the rules, or the name of a game without rules of its own. */
val Game.kind: String get() = if (def == null || mode == "rounds") "$mode/${name.trim().lowercase()}" else mode

/** [best] is null when the scores cannot be compared. */
data class PlayerStats(val player: Player, val played: Int, val won: Int, val best: Int?)

/** Results of the finished games among [games], the most wins first. */
fun stats(games: List<Game>): List<PlayerStats> {
    val finished = games.filter { it.isFinished() }.sortedByDescending { it.updatedAt }
    val comparable = finished.distinctBy { it.kind to it.lowestWins }.size == 1
    val results = finished.flatMap { game ->
        val scores = game.scores()
        // nobody wins alone, nor when everybody is level
        val winners = game.leaders().takeIf { it.size < game.players.size }.orEmpty()
        game.players.map { Triple(it, scores.getValue(it.id), it in winners) }
    }
    return results.groupBy { it.first.key }.values.map { own ->
        val scores = own.map { it.second }
        PlayerStats(own[0].first, own.size, own.count { it.third }, if (!comparable) null else if (finished[0].lowestWins) scores.min() else scores.max())
    }.sortedWith(compareByDescending<PlayerStats> { it.won }.thenBy { it.played }.thenBy { it.player.key })
}

@Composable
fun StatsScreen(back: () -> Unit) {
    var picked by rememberSaveable { mutableStateOf("") }
    val finished = remember(Store.data.games) { Store.data.games.filter { it.isFinished() }.sortedByDescending { it.updatedAt } }
    val kinds = finished.distinctBy { it.kind }
    val rows = remember(finished, picked) { stats(finished.filter { picked.isEmpty() || it.kind == picked }) }
    Scaffold(topBar = { TopBar(stringResource(R.string.stats), back) }) { padding ->
        if (finished.isEmpty()) return@Scaffold EmptyState(stringResource(R.string.no_stats) + "\n\n" + stringResource(R.string.stats_hint), Modifier.padding(padding))
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp)) {
                FilterChip(picked.isEmpty(), { picked = "" }, { Text(stringResource(R.string.all_games)) })
                kinds.forEach { game ->
                    val title = game.def?.title?.takeIf { game.mode != "rounds" }?.let { stringResource(it) } ?: game.name
                    FilterChip(picked == game.kind, { picked = game.kind }, { Text(title) })
                }
            }
            LazyColumn(contentPadding = PaddingValues(16.dp, 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rows) { (player, played, won, best) ->
                    Card {
                        Row(Modifier.fillMaxWidth().padding(16.dp, 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                                PlayerLabel(player)
                                val details = listOfNotNull(
                                    stringResource(R.string.stats_played, played),
                                    if (picked.isEmpty() || best == null) null else stringResource(R.string.stats_best, best),
                                )
                                Text(details.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(stringResource(R.string.stats_won, won), style = MaterialTheme.typography.titleMedium)
                                Text(stringResource(R.string.percent, 100 * won / played), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                item { Text(stringResource(R.string.stats_hint), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }
}
