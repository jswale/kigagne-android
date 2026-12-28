package fr.kigagne.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DateFormat
import java.util.Date

/** [color] made darker or lighter until a text of that color is readable on [background]. */
fun readable(color: Color, background: Color): Color {
    fun contrast(c: Color) = (maxOf(c.luminance(), background.luminance()) + 0.05f) / (minOf(c.luminance(), background.luminance()) + 0.05f)
    val end = textOn(background)
    return (0..10).map { lerp(color, end, it / 10f) }.first { contrast(it) >= 4.5f || it == end }
}

/** How far [score] is on the way to the target, null without a target. */
private fun Game.share(score: Int): Float? = if (mode == "darts") 1 - score.toFloat() / start.coerceAtLeast(1) else target?.takeIf { it > 0 }?.let { (score.toFloat() / it).coerceIn(0f, 1f) }

@Composable
fun PlayerName(game: Game, player: Player, leads: Boolean, modifier: Modifier = Modifier, textAlign: TextAlign? = null) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (player.id == game.firstPlayerId) Icon(Icons.Default.Star, stringResource(R.string.first_player), Modifier.padding(end = 6.dp).size(20.dp))
        FittedName(player.name, Modifier.weight(1f, fill = false), textAlign = textAlign)
        if (leads) Text("👑", Modifier.padding(start = 6.dp).clearAndSetSemantics {})
        if (game.isOut(player.id)) Icon(Icons.Default.Close, stringResource(R.string.out), Modifier.padding(start = 6.dp).size(20.dp))
    }
}

@Composable
fun StepButton(game: Game, player: Player, delta: Int) {
    val content = LocalContentColor.current
    val label = stringResource(if (delta < 0) R.string.less else R.string.more, player.name)
    FilledIconButton(
        { Store.edit(game.id) { it.addPoints(player.id, delta, System.currentTimeMillis(), stepper = true) } },
        Modifier.size(48.dp).semantics { contentDescription = label },
        colors = IconButtonDefaults.filledIconButtonColors(content.copy(alpha = 0.14f), content),
    ) {
        Text(if (delta < 0) "−" else "+", style = MaterialTheme.typography.headlineSmall)
    }
}

/** On one line, as big as possible up to [max]. */
@Composable
fun BigScore(score: Int, max: TextUnit, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    val shown by animateIntAsState(score, label = "score")
    Text(
        "$shown", modifier, color, maxLines = 1, softWrap = false, textAlign = TextAlign.Center,
        autoSize = TextAutoSize.StepBased(16.sp, max, 2.sp),
        style = MaterialTheme.typography.headlineLarge.copy(lineHeight = TextUnit.Unspecified),
    )
}

@Composable
private fun Bar(share: Float, color: Color, modifier: Modifier = Modifier) {
    val width by animateFloatAsState(share, label = "bar")
    val track = LocalContentColor.current.copy(alpha = 0.12f)
    Canvas(modifier.fillMaxWidth().height(8.dp)) {
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = radius)
        if (width > 0) drawRoundRect(color, size = Size((size.width * width).coerceAtLeast(size.height), size.height), cornerRadius = radius)
    }
}

/** Three quarters of a circle, filled up to [share]; entirely colored without a target. */
@Composable
private fun Ring(share: Float?, color: Color, size: Dp, content: @Composable BoxScope.() -> Unit) {
    val sweep by animateFloatAsState(share ?: 1f, label = "ring")
    val track = LocalContentColor.current.copy(alpha = 0.12f)
    Box(Modifier.size(size), Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = Stroke(this.size.width * 0.07f, cap = StrokeCap.Round)
            val corner = Offset(stroke.width / 2, stroke.width / 2)
            val side = Size(this.size.width - stroke.width, this.size.height - stroke.width)
            drawArc(track, 135f, 270f, false, corner, side, style = stroke)
            if (sweep > 0) drawArc(color, 135f, 270f * sweep, false, corner, side, style = stroke)
        }
        content()
    }
}

/** A player in the game screen, for all the styles but the classic one. [game] includes the round being entered. */
@Composable
fun StyledCard(
    style: Style, game: Game, player: Player, score: Int, leads: Boolean, height: Dp, modifier: Modifier, rounds: @Composable () -> Unit, onClick: () -> Unit,
) {
    val color = playerColor(player.color)
    val colors = MaterialTheme.colorScheme
    val steps = game.def == null
    when (style) {
        Style.BANDS -> Surface(onClick, modifier.fillMaxWidth(), shape = RectangleShape, color = color, contentColor = textOn(color)) {
            Row(Modifier.heightIn(min = height).padding(start = 4.dp, end = 16.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    PlayerName(game, player, leads, Modifier.padding(start = 16.dp))
                    rounds()
                }
                if (steps) StepButton(game, player, -1)
                val max = with(LocalDensity.current) { (height * 0.6f).coerceIn(36.dp, 104.dp).toSp() }
                BigScore(score, max, Modifier.widthIn(min = 56.dp, max = if (steps) 120.dp else 190.dp))
                if (steps) StepButton(game, player, 1)
            }
        }
        Style.NIGHT -> {
            val tint = readable(color, colors.surfaceContainer)
            Surface(
                onClick, modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = colors.surfaceContainer,
                border = BorderStroke(2.dp, if (leads) tint else colors.surfaceContainer),
            ) {
                Column(Modifier.heightIn(min = height).padding(10.dp, 6.dp), Arrangement.SpaceEvenly, Alignment.CenterHorizontally) {
                    // the name, the paddings and the buttons or the rounds
                    val ring = (height - (if (steps || game.maxRounds() != 1) 112.dp else 64.dp)).coerceAtMost(136.dp)
                    if (ring >= 76.dp) {
                        PlayerName(game, player, leads, textAlign = TextAlign.Center)
                        Ring(game.share(score), tint, ring) {
                            BigScore(score, 40.sp, Modifier.widthIn(max = ring * 0.72f))
                            game.target?.let { Text("/ $it", Modifier.align(Alignment.BottomCenter), colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium) }
                        }
                    } else Row(verticalAlignment = Alignment.CenterVertically) {
                        PlayerName(game, player, leads, Modifier.weight(1f).padding(end = 6.dp))
                        BigScore(score, 32.sp, color = tint)
                    }
                    if (steps) Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) { StepButton(game, player, -1); StepButton(game, player, 1) }
                    rounds()
                }
            }
        }
        Style.PODIUM -> Card(onClick, modifier.fillMaxWidth()) {
            Column(Modifier.heightIn(min = height), Arrangement.Center) {
                Row(Modifier.padding(start = 18.dp, end = if (steps) 12.dp else 18.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                    val rank = game.ranking().first { it.second.id == player.id }.first
                    Text("$rank", color = colors.onSurfaceVariant, style = MaterialTheme.typography.titleMedium)
                    Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                        PlayerName(game, player, leads)
                        game.share(score)?.let { Bar(it, color) }
                    }
                    if (steps) StepButton(game, player, -1)
                    BigScore(score, 38.sp, Modifier.widthIn(min = 56.dp, max = 130.dp), readable(color, colors.surfaceContainerHighest))
                    if (steps) StepButton(game, player, 1)
                }
                rounds()
            }
        }
        else -> Surface(onClick, modifier.fillMaxWidth(), color = colors.background) {
            Column {
                Row(Modifier.heightIn(min = height).padding(horizontal = 4.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp, 32.dp).clip(MaterialTheme.shapes.small).background(color))
                    PlayerName(game, player, leads, Modifier.weight(1f))
                    if (steps) StepButton(game, player, -1)
                    BigScore(score, 32.sp, Modifier.widthIn(min = 64.dp, max = 130.dp))
                    if (steps) StepButton(game, player, 1)
                }
                HorizontalDivider()
            }
        }
    }
}

/** The leader of the podium. [leaders] is empty while everybody is level. */
@Composable
fun PodiumHero(game: Game, leaders: List<Player>, height: Dp, rounds: @Composable () -> Unit, onClick: (Player) -> Unit) {
    val scores = game.scores()
    val leader = leaders.singleOrNull()
    val color = leader?.let { playerColor(it.color) } ?: MaterialTheme.colorScheme.primaryContainer
    val score = scores[leaders.firstOrNull()?.id] ?: scores.values.first()
    val target = game.target
    Surface({ leader?.let(onClick) }, Modifier.fillMaxWidth(), enabled = leader != null, shape = MaterialTheme.shapes.medium, color = color, contentColor = textOn(color)) {
        Column(Modifier.heightIn(min = height).padding(vertical = 10.dp), Arrangement.Center) {
            Column(Modifier.padding(horizontal = 22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (leaders.isNotEmpty()) Text("👑", Modifier.padding(end = 8.dp).clearAndSetSemantics {})
                    FittedName(if (leaders.isEmpty()) stringResource(R.string.level) else leaders.joinToString { it.name })
                }
                BigScore(score, if (height > 160.dp) 96.sp else 44.sp)
                game.share(score)?.let { Bar(it, LocalContentColor.current) }
                val best = scores.values.sorted().let { if (game.lowestWins) it.take(2) else it.takeLast(2) }
                val caption = when {
                    game.isOver() -> null
                    target != null && game.lowestWins -> stringResource(R.string.ends_at, target)
                    target != null -> stringResource(R.string.points_to_win, target - score)
                    leader != null -> stringResource(R.string.leads_by, best.max() - best.min())
                    else -> null
                }
                if (caption != null) Text(caption, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium)
            }
            rounds()
        }
    }
}

/** One column per player and one line per round. [current] is the round to enter, -1 when the game is finished. */
@Composable
fun ScoreTable(
    game: Game, players: List<Player>, leaders: List<Player>, points: List<Map<String, Int>>, current: Int, open: (Int, String) -> Unit, edit: (Player) -> Unit,
) {
    val scores = game.scores()
    val count = maxOf(points.size, current + 1)
    val sideways = rememberScrollState()
    val down = rememberScrollState()
    LaunchedEffect(count, down.maxValue) { down.animateScrollTo(down.maxValue) }
    val background = MaterialTheme.colorScheme.background
    BoxWithConstraints(Modifier.padding(end = 4.dp)) {
        val margin = 36.dp
        val cell = ((maxWidth - margin) / players.size).coerceAtLeast(68.dp)

        @Composable
        fun Line(title: String, line: @Composable (Player, Modifier) -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.width(margin), MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
            Row(Modifier.horizontalScroll(sideways)) {
                players.forEach { p ->
                    val tint = if (p in leaders) playerColor(p.color).copy(alpha = 0.12f) else Color.Transparent
                    line(p, Modifier.width(cell).background(tint))
                }
            }
        }

        Column {
            Line("") { p, modifier ->
                Column(modifier.clickable { edit(p) }.height(114.dp).padding(horizontal = 4.dp), Arrangement.Bottom, Alignment.CenterHorizontally) {
                    if (p in leaders) Text("👑", Modifier.clearAndSetSemantics {})
                    if (game.isOut(p.id)) Icon(Icons.Default.Close, stringResource(R.string.out), Modifier.size(18.dp))
                    if (p.id == game.firstPlayerId) Icon(Icons.Default.Star, stringResource(R.string.first_player), Modifier.size(18.dp))
                    Text(
                        p.name, color = readable(playerColor(p.color), background), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    BigScore(scores.getValue(p.id), 36.sp, Modifier.padding(bottom = 6.dp))
                }
            }
            HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.onBackground)
            Column(Modifier.verticalScroll(down)) {
                repeat(count) { i ->
                    val round = points.getOrNull(i).orEmpty()
                    val best = (if (game.lowestWins) round.values.minOrNull() else round.values.maxOrNull())?.takeIf { round.values.distinct().size > 1 }
                    Line("${i + 1}") { p, modifier ->
                        val value = round[p.id]
                        val label = "${p.name}, " + if (i == current) stringResource(R.string.enter_round, "${i + 1}") else stringResource(R.string.round_n, i + 1)
                        Box(
                            modifier.clickable { open(i, p.id) }.height(56.dp).semantics { contentDescription = if (value != null) "$label : $value" else label },
                            Alignment.Center,
                        ) {
                            Text(
                                value?.toString() ?: if (i == current) "+" else "–", Modifier.clearAndSetSemantics {}, maxLines = 1,
                                color = if (value != null && value == best) readable(playerColor(p.color), background) else Color.Unspecified,
                                fontWeight = if (value != null && value == best) FontWeight.Black else FontWeight.Medium,
                                style = MaterialTheme.typography.titleLarge,
                            )
                            if (game.mode == "sushigo" && i < game.rounds.size && p.id in mostMaki(game.rounds[i])) {
                                Image(painterResource(R.drawable.s_maki), stringResource(R.string.most_maki), Modifier.align(Alignment.BottomEnd).size(20.dp))
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
fun gameSubtitle(game: Game): String {
    val mode = stringResource(game.def?.title ?: R.string.g_free)
    val date = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(game.updatedAt))
    return if (mode == game.name) date else "$mode · $date"
}

/** A game in the home screen, for all the styles but the classic one. [first] is the last game played, if it is not finished. */
@Composable
fun StyledGame(style: Style, game: Game, index: Int, first: Boolean, delete: () -> Unit, open: () -> Unit) {
    val live = game.live()
    val scores = live.scores()
    val leaders = live.leaders().takeIf { it.size < game.players.size }.orEmpty()
    val colors = MaterialTheme.colorScheme
    val color = leaders.firstOrNull()?.let { playerColor(it.color) }

    @Composable
    fun Line(icon: Dp, score: TextUnit?, modifier: Modifier = Modifier) = Row(modifier.padding(start = 16.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        GameIcon(game.mode, icon)
        Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
            Text(game.name, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
            Text(gameSubtitle(game), style = MaterialTheme.typography.bodySmall)
        }
        if (score != null && leaders.isNotEmpty()) Column(Modifier.widthIn(max = 120.dp), horizontalAlignment = Alignment.End) {
            BigScore(scores.getValue(leaders[0].id), score)
            Text(live.namesAt(scores.getValue(leaders[0].id)), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
        }
        IconButton(delete) { Icon(Icons.Default.Delete, stringResource(R.string.delete_named, game.name)) }
    }

    when (style) {
        // not the color of the leader: two bands of the same color would look like one
        Style.BANDS -> playerColor(index % MAX_PLAYERS).let { band ->
            Surface(open, Modifier.fillMaxWidth(), shape = RectangleShape, color = band, contentColor = textOn(band)) {
                Line(56.dp, 48.sp, Modifier.heightIn(min = if (first) 168.dp else 116.dp))
            }
        }
        Style.PODIUM -> if (first && color != null) Surface(open, Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = color, contentColor = textOn(color)) {
            Column(Modifier.padding(vertical = 8.dp)) {
                Line(52.dp, null)
                Column(Modifier.padding(20.dp, 0.dp, 20.dp, 12.dp)) {
                    BigScore(scores.getValue(leaders[0].id), 72.sp)
                    Text("👑 " + leaders.joinToString { it.name }, style = MaterialTheme.typography.titleMedium)
                    Button(
                        open, Modifier.fillMaxWidth().padding(top = 14.dp),
                        colors = ButtonDefaults.buttonColors(textOn(color), if (textOn(color) == Color.White) Color.Black else Color.White),
                    ) { Text(stringResource(R.string.resume_game)) }
                }
            }
        } else Card(open) { Line(48.dp, 24.sp) }
        Style.NIGHT -> Card(open) {
            Line(48.dp, if (first) null else 24.sp)
            if (first) FlowRow(Modifier.fillMaxWidth().padding(12.dp, 0.dp, 12.dp, 14.dp), Arrangement.SpaceEvenly, Arrangement.spacedBy(10.dp)) {
                live.ordered(Order.BEST).forEach { p ->
                    Column(Modifier.width(76.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Ring(live.share(scores.getValue(p.id)), readable(playerColor(p.color), colors.surfaceContainerHighest), 64.dp) {
                            BigScore(scores.getValue(p.id), 20.sp, Modifier.widthIn(max = 46.dp))
                        }
                        Text(p.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        else -> Surface(open, Modifier.fillMaxWidth(), shape = RectangleShape, color = colors.background) {
            Column(Modifier.background(if (first && color != null) color.copy(alpha = 0.12f) else Color.Transparent)) {
                Line(48.dp, 28.sp, Modifier.heightIn(min = 80.dp))
                HorizontalDivider()
            }
        }
    }
}

/** Radio buttons with a miniature of each style. */
@Composable
fun StylePicker() {
    val s = Store.data.settings
    Column(Modifier.selectableGroup()) {
        listOf(
            Triple(Style.CLASSIC, R.string.style_classic, R.string.style_classic_hint),
            Triple(Style.PODIUM, R.string.style_podium, R.string.style_podium_hint),
            Triple(Style.BANDS, R.string.style_bands, R.string.style_bands_hint),
            Triple(Style.NIGHT, R.string.style_night, R.string.style_night_hint),
            Triple(Style.SHEET, R.string.style_sheet, R.string.style_sheet_hint),
        ).forEach { (style, name, hint) ->
            Row(
                Modifier.fillMaxWidth().selectable(style == s.style, role = Role.RadioButton) {
                    Store.settings { it.copy(style = style) }
                    applyTheme(Store.data.settings)
                }.padding(vertical = 8.dp),
                Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
            ) {
                RadioButton(style == s.style, null)
                Miniature(style)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(name), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(hint), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun Miniature(style: Style) {
    val players = List(4) { playerColor(it) }
    val line = MaterialTheme.colorScheme.outline
    val paper = if (style.dark) Color.Black else MaterialTheme.colorScheme.background
    Canvas(Modifier.size(40.dp, 60.dp).clip(MaterialTheme.shapes.extraSmall)) {
        val u = size.width / 20 // 20 x 30 units
        fun box(color: Color, x: Float, y: Float, w: Float, h: Float, r: Float = 1.5f) =
            drawRoundRect(color, Offset(x * u, y * u), Size(w * u, h * u), CornerRadius(r * u))
        drawRect(paper)
        when (style) {
            Style.CLASSIC -> players.forEachIndexed { i, c -> box(c, 2f, 3f + 6.5f * i, 16f, 5f) }
            Style.PODIUM -> {
                box(players[0], 2f, 3f, 16f, 11f)
                for (i in 1..3) box(players[i], 2f, 11.5f + 4.5f * i, 16f - 3 * i, 2f, 1f)
            }
            Style.BANDS -> players.forEachIndexed { i, c -> box(c, 0f, 7.5f * i, 20f, 7.5f, 0f) }
            Style.NIGHT -> players.forEachIndexed { i, c ->
                drawArc(c, 135f, 270f - 50 * i, false, Offset((2.5f + 8.5f * (i % 2)) * u, (6.5f + 9.5f * (i / 2)) * u), Size(6.5f * u, 6.5f * u), style = Stroke(1.5f * u, cap = StrokeCap.Round))
            }
            Style.SHEET -> for (y in 0..5) {
                players.forEachIndexed { i, c -> box(if (y == 0) c else line, 2f + 4.3f * i, 3f + 4.2f * y, 3f, if (y == 0) 3f else 1.2f, 0.6f) }
            }
        }
    }
}
