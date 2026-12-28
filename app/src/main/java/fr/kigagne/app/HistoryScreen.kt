package fr.kigagne.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date

@Composable
fun HistoryScreen(game: Game, go: (String) -> Unit, back: () -> Unit) {
    var editing by remember { mutableStateOf<Entry?>(null) }
    val players = game.players.associateBy { it.id }
    val progress = game.progress()
    Scaffold(topBar = { TopBar(stringResource(R.string.history), back, game.name) }) { padding ->
        if (progress.size < 2) return@Scaffold EmptyState(stringResource(R.string.no_history), Modifier.padding(padding))
        LazyColumn(
            Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp, 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { ScoreChart(game, progress) }
            if (game.def == null) {
                items(game.entries.withIndex().reversed(), key = { it.value.id }) { (i, entry) ->
                    val player = players[entry.playerId] ?: return@items
                    Card({ editing = entry }) {
                        Row(Modifier.padding(start = 16.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                                PlayerLabel(player)
                                val time = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(entry.at))
                                Text(
                                    if (game.countRounds) "$time · " + stringResource(R.string.round_n, entry.round) else time,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            Text(signed(entry.delta), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text("= ${progress[i + 1][player.id]}")
                            IconButton({ Store.edit(game.id) { g -> g.copy(entries = g.entries.filter { it.id != entry.id }) } }) {
                                Icon(Icons.Default.Delete, stringResource(R.string.delete_named, "${player.name} ${signed(entry.delta)}"))
                            }
                        }
                    }
                }
            } else {
                val points = game.roundPoints()
                items(game.rounds.indices.reversed().toList()) { i ->
                    Card({ go("round/${game.id}/$i") }) {
                        Column(Modifier.padding(start = 16.dp, bottom = 12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.round_n, i + 1), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                IconButton({ go("round/${game.id}/$i") }) { Icon(Icons.Default.Edit, stringResource(R.string.edit)) }
                                // only the last one: round numbers matter in some games
                                if (i == game.rounds.lastIndex) IconButton({ Store.edit(game.id) { it.copy(rounds = it.rounds.dropLast(1)) } }) {
                                    Icon(Icons.Default.Delete, stringResource(R.string.delete_named, stringResource(R.string.round_n, i + 1)))
                                }
                            }
                            game.players.forEach { p ->
                                Row(Modifier.padding(end = 16.dp, top = 4.dp), Arrangement.spacedBy(8.dp)) {
                                    PlayerLabel(p, modifier = Modifier.weight(1f))
                                    Text(points[i][p.id]?.let(::signed) ?: "–", fontWeight = FontWeight.Bold)
                                    Text("= ${progress[i + 1][p.id]}")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    editing?.let { entry ->
        var delta by remember { mutableStateOf<Int?>(entry.delta) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(players[entry.playerId]?.name.orEmpty()) },
            text = { NumberField(entry.delta, stringResource(R.string.f_points), min = -999_999) { delta = it } },
            confirmButton = {
                TextButton({
                    val new = delta ?: return@TextButton
                    Store.edit(game.id) { g -> g.copy(entries = g.entries.map { if (it.id == entry.id) it.copy(delta = new) else it }) }
                    editing = null
                }, enabled = delta != null) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton({ editing = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** Score of each player over time. The list below it gives the same data as text. */
@Composable
private fun ScoreChart(game: Game, progress: List<Map<String, Int>>) {
    val measurer = rememberTextMeasurer()
    val label = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val grid = MaterialTheme.colorScheme.outlineVariant
    val halo = MaterialTheme.colorScheme.outline
    val surface = MaterialTheme.colorScheme.surface
    val description = stringResource(R.string.chart)
    val scores = progress.last()
    Column(Modifier.padding(bottom = 8.dp), Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.fillMaxWidth().height(200.dp).semantics { contentDescription = description }) {
            val values = progress.flatMap { it.values }
            val low = values.min()
            val high = values.max().coerceAtLeast(low + 1)
            val ticks = listOf(low, 0, high).filter { it in low..high }.distinct()
                // zero is dropped when its label would touch another one
                .filter { t -> t == low || t == high || minOf(t - low, high - t) * 8 > high - low }
                .associateWith { measurer.measure("$it", label) }
            val left = ticks.values.maxOf { it.size.width } + 8.dp.toPx()
            val top = 8.dp.toPx()
            val plot = size.height - 2 * top
            fun x(i: Int) = left + (size.width - left - 8.dp.toPx()) * i / (progress.size - 1)
            fun y(v: Int) = top + plot * (high - v) / (high - low)
            ticks.forEach { (v, text) ->
                drawLine(grid, Offset(left, y(v)), Offset(size.width, y(v)), 1.dp.toPx())
                drawText(text, topLeft = Offset(0f, y(v) - text.size.height / 2f))
            }
            game.players.forEach { p ->
                val path = Path()
                progress.forEachIndexed { i, step ->
                    val v = y(step.getValue(p.id))
                    if (i == 0) path.moveTo(x(i), v) else path.lineTo(x(i), v)
                }
                // the outline keeps very light or very dark player colors visible on any background
                drawPath(path, halo, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(path, playerColor(p.color), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                val end = Offset(x(progress.lastIndex), y(scores.getValue(p.id)))
                drawCircle(surface, 7.dp.toPx(), end)
                drawCircle(halo, 5.dp.toPx(), end)
                drawCircle(playerColor(p.color), 4.dp.toPx(), end)
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            game.ordered(Order.BEST).forEach { PlayerLabel(it, "${it.name} ${scores[it.id]}") }
        }
    }
}
