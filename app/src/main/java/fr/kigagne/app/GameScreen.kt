package fr.kigagne.app

import androidx.compose.runtime.key
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp

@Composable
fun GameScreen(game: Game, go: (String) -> Unit, openGame: (String) -> Unit, back: () -> Unit) {
    val settings = Store.data.settings
    val allowed = game.def?.players
    val playing = game.isPlaying
    val live = game.live()
    val scores = live.scores()
    val roundPoints = live.roundPoints()
    // no crown while everybody is level
    val leaders = live.leaders().takeIf { it.size < game.players.size }.orEmpty()
    val context = LocalContext.current
    /** Open dialog: "", its name, or "score/<player>" and "player/<player>". */
    var dialog by rememberSaveable { mutableStateOf(if (game.players.isEmpty()) "player/" else "") }
    val close = { dialog = "" }
    val rematch = { openGame(Store.add(game.rematch())) }

    val finish = { g: Game -> g.copy(rounds = g.rounds + listOf(g.nextRound()), draft = null) }
    val missing = game.nextRound().let { round -> game.players.filter { p -> round.getValue(p.id).all { it == 0 } } }

    val summary = listOf(
        Triple(Summary.HIGHEST, "▲", scores.values.maxOrNull()),
        Triple(Summary.LOWEST, "▼", scores.values.minOrNull()),
        Triple(Summary.TOTAL, "Σ", scores.values.sum()),
    ).mapNotNull { (item, sign, score) ->
        val names = if (item == Summary.TOTAL || score == null) "" else live.namesAt(score)
        if (item !in settings.summary || score == null) null else if (names.isEmpty()) "$sign $score" else "$sign $score · $names"
    }

    Scaffold(
        topBar = {
            Column {
                TopBar(game.name, back) {
                    IconButton({ Store.undo(game.id) }, enabled = Store.canUndo(game)) {
                        Icon(painterResource(R.drawable.ic_undo), stringResource(R.string.undo))
                    }
                    ToolButtons()
                    GameMenu(game, { dialog = it }, rematch, go)
                }
                if (summary.isNotEmpty()) FlowRow(Modifier.padding(horizontal = 16.dp), Arrangement.spacedBy(16.dp)) {
                    summary.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        },
        bottomBar = {
            Row(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp, 8.dp),
                Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
            ) {
                if (game.players.size < (game.def?.players?.last ?: MAX_PLAYERS)) OutlinedButton({ dialog = "player/" }) {
                    IconText(Icons.Default.Add, stringResource(R.string.player))
                }
                if (allowed != null && game.players.size !in allowed) {
                    Text(
                        if (allowed.first == allowed.last) stringResource(R.string.need_counters, allowed.first)
                        else stringResource(R.string.need_players, allowed.first, allowed.last),
                        Modifier.weight(1f),
                    )
                } else if (game.isFinished() && !game.countRounds) { // a free game can go on, with its round counter
                    Button(rematch, Modifier.weight(1f)) { IconText(Icons.Default.Refresh, stringResource(R.string.rematch)) }
                } else if (allowed != null) {
                    val max = game.maxRounds()
                    val byPlayer = game.def?.byPlayer == true
                    val label = if (game.draft == null) R.string.enter_round else if (byPlayer) R.string.finish_round else R.string.resume_round
                    Button({
                        if (!byPlayer) go("round/${game.id}/${game.rounds.size}")
                        else if (game.draft == null) go("round/${game.id}/${game.rounds.size}/${game.players.first().id}")
                        else if (missing.isEmpty()) Store.edit(game.id, finish) else dialog = "finish"
                    }, Modifier.weight(1f)) {
                        val number = game.rounds.size + 1
                        IconText(if (label == R.string.finish_round) Icons.Default.Check else Icons.Default.Edit, stringResource(label, if (max != null) "$number/$max" else "$number"))
                    }
                } else if (game.countRounds) {
                    Stepper(stringResource(R.string.round), game.round, 1..999, modifier = Modifier.weight(1f)) { n ->
                        Store.edit(game.id) { it.copy(round = n) }
                    }
                }
            }
        },
    ) { padding ->
        if (game.players.isEmpty()) return@Scaffold EmptyState(stringResource(R.string.no_players), Modifier.padding(padding))
        val grid = rememberLazyGridState()
        val haptic = LocalHapticFeedback.current
        val reorder = remember(game.id) {
            Reorder(grid, { Store.game(game.id)?.players.orEmpty().map { it.id } }) { ids ->
                Store.edit(game.id) { g -> g.copy(players = g.players.sortedBy { ids.indexOf(it.id) }) }
            }
        }
        val style = settings.style
        val hasRounds = game.def != null && game.maxRounds() != 1
        // with rounds, the podium is always sorted; otherwise its players would move under the finger that adds points
        val order = if (style == Style.PODIUM && hasRounds && settings.order == Order.MANUAL) Order.BEST else settings.order
        val ordered = live.ordered(order)
        val current = if (!playing) -1 else game.rounds.size
        val open = { player: Player -> dialog = (if (game.def == null) "score/" else "player/") + player.id }
        if (style == Style.SHEET && hasRounds) {
            Column(Modifier.padding(padding)) {
                if (game.isOver()) WinnerCard(game, Modifier.padding(16.dp, 8.dp))
                ScoreTable(live, ordered, leaders, roundPoints, current, { i, id -> go("round/${game.id}/$i/$id") }, open)
            }
            return@Scaffold
        }
        val hidden = leaders.singleOrNull().takeIf { style == Style.PODIUM && hasRounds } // already at the top
        val shown = (reorder.order?.let { ids -> ordered.sortedBy { ids.indexOf(it.id) } } ?: ordered) - setOfNotNull(hidden)
        BoxWithConstraints(Modifier.padding(padding)) {
            // cards shrink, down to a size still easy to tap, when they do not all fit
            val edge = if (style == Style.BANDS) 0.dp else 16.dp
            val room = maxHeight - edge - if (game.isOver()) 70.dp else 0.dp
            val tiles = if (style == Style.CLASSIC) settings.grid else style == Style.NIGHT
            val columns = if (tiles) ((maxWidth - 22.dp) / 160.dp).toInt().coerceAtLeast(1) else 1
            val lines = ((shown.size + columns - 1) / columns).coerceAtLeast(1)
            // the +/- buttons or the rounds
            val controls = if (game.def == null || hasRounds) 48.dp else 0.dp
            val normal = when {
                style == Style.BANDS -> room / lines
                style == Style.NIGHT -> 200.dp + controls
                tiles -> 108.dp + controls
                game.def == null -> 80.dp
                hasRounds -> 120.dp
                else -> 64.dp
            }
            val smallest = if (tiles) 48.dp + controls else if (game.def == null) 52.dp else if (hasRounds) 88.dp else 48.dp
            val hero = if (style != Style.PODIUM) 0.dp else (if (hasRounds) 48.dp else 0.dp) + if ((normal + 10.dp) * lines + 270.dp <= room) 210.dp else 120.dp
            val left = room - if (hero > 0.dp) hero + 10.dp else 0.dp
            val gap = if (style == Style.BANDS || style == Style.SHEET) 0.dp else if ((normal + 10.dp) * lines - 10.dp <= left) 10.dp else 6.dp
            val height = ((left + gap) / lines - gap).coerceIn(smallest, maxOf(smallest, normal))
            val bubbles: @Composable (Player, Color) -> Unit = { player, content ->
                if (hasRounds) RoundBubbles(live, player, content, roundPoints, current, tiles) { go("round/${game.id}/$it/${player.id}") }
            }
            LazyVerticalGrid(
                if (tiles) GridCells.Adaptive(150.dp) else GridCells.Fixed(1),
                Modifier.fillMaxSize(), grid,
                contentPadding = PaddingValues(edge, edge / 2),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                if (game.isOver()) item(span = { GridItemSpan(maxLineSpan) }) { WinnerCard(game) }
                if (hero > 0.dp) item {
                    PodiumHero(live, leaders, hero, { leaders.singleOrNull()?.let { bubbles(it, textOn(playerColor(it.color))) } }, open)
                }
                items(shown, key = { it.id }) { player ->
                    val modifier = (if (reorder.dragged == player.id) Modifier else Modifier.animateItem()).then(
                        if (order != Order.MANUAL) Modifier
                        else reorder.modifier(player.id) { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                    )
                    val score = scores.getValue(player.id)
                    if (style == Style.CLASSIC) CounterCard(
                        game, player, score, player in leaders, tiles, height, stacked = height >= 88.dp + controls, modifier,
                        rounds = { bubbles(player, textOn(playerColor(player.color))) },
                    ) { open(player) }
                    else StyledCard(style, live, player, score, player in leaders, height, modifier, rounds = { bubbles(player, LocalContentColor.current) }) { open(player) }
                }
            }
        }
    }

    val confirm: @Composable (Int, (Game) -> Game) -> Unit = { text, change ->
        ConfirmDialog(stringResource(text), close) { Store.edit(game.id, change) }
    }
    when (dialog) {
        "finish" -> ConfirmDialog(stringResource(R.string.finish_q, missing.joinToString { it.name }), close) { Store.edit(game.id, finish) }
        "restart" -> confirm(R.string.restart_q, Game::restart)
        "reset" -> confirm(R.string.reset_q, Game::resetScores)
        "clear" -> confirm(R.string.remove_all_q, Game::removeAllPlayers)
        "first" -> FirstPlayerDialog(game, close)
        "style" -> AlertDialog(
            onDismissRequest = close,
            title = { Text(stringResource(R.string.style)) },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) { StylePicker() } },
            confirmButton = { TextButton(close) { Text(stringResource(R.string.close)) } },
        )
        "template" -> TextDialog(stringResource(R.string.save_template), game.name, close) { name ->
            Store.update { it.copy(templates = it.templates + Template(name, game.restart())) }
        }
    }
    val player = game.players.find { it.id == dialog.substringAfter("/", "") }
    if (dialog == "player/" || (dialog.startsWith("player/") && player != null)) PlayerDialog(game, player, close)
    if (dialog.startsWith("score/") && player != null) {
        ScoreSheet(game, player, scores.getValue(player.id), { dialog = "player/${player.id}" }, close)
    }
}

@Composable
private fun WinnerCard(game: Game, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Card(modifier, colors = CardDefaults.cardColors(MaterialTheme.colorScheme.tertiaryContainer)) {
        Row(Modifier.fillMaxWidth().padding(16.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "🏆 " + stringResource(R.string.winner, game.leaders().joinToString { it.name }),
                Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
            )
            IconButton({ shareResult(context, game) }) { Icon(Icons.Default.Share, stringResource(R.string.share)) }
        }
    }
}

@Composable
private fun GameMenu(game: Game, open: (String) -> Unit, rematch: () -> Unit, go: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    IconButton({ expanded = true }) { Icon(Icons.Default.MoreVert, stringResource(R.string.menu)) }
    DropdownMenu(expanded, { expanded = false }) {
        @Composable
        fun Item(label: Int, icon: Painter, enabled: Boolean = true, onClick: () -> Unit) =
            DropdownMenuItem({ Text(stringResource(label)) }, { expanded = false; onClick() }, leadingIcon = { Icon(icon, null) }, enabled = enabled)

        val hasPlayers = game.players.isNotEmpty()
        Item(R.string.history, painterResource(R.drawable.ic_history)) { go("history/${game.id}") }
        Item(R.string.first_player, rememberVectorPainter(Icons.Default.Star), hasPlayers) { open("first") }
        Item(R.string.share, rememberVectorPainter(Icons.Default.Share), hasPlayers) { shareResult(context, game) }
        Item(R.string.save_template, painterResource(R.drawable.ic_template)) { open("template") }
        Item(R.string.game_options, painterResource(R.drawable.ic_tune)) { go("options/${game.id}") }
        Item(R.string.style, painterResource(R.drawable.ic_palette)) { open("style") }
        val grid = Store.data.settings.grid
        if (Store.data.settings.style == Style.CLASSIC) Item(if (grid) R.string.show_list else R.string.show_grid, painterResource(if (grid) R.drawable.ic_list else R.drawable.ic_grid)) {
            Store.settings { it.copy(grid = !grid) }
        }
        HorizontalDivider()
        Item(R.string.rematch, rememberVectorPainter(Icons.Default.Add), hasPlayers, rematch)
        Item(R.string.restart, rememberVectorPainter(Icons.Default.Refresh)) { open("restart") }
        Item(R.string.reset, painterResource(R.drawable.ic_zero), hasPlayers) { open("reset") }
        Item(R.string.remove_all, rememberVectorPainter(Icons.Default.Delete), hasPlayers) { open("clear") }
        HorizontalDivider()
        Item(R.string.settings, rememberVectorPainter(Icons.Default.Settings)) { go("settings") }
    }
}

@Composable
private fun CounterCard(
    game: Game, player: Player, score: Int, leads: Boolean, grid: Boolean, height: Dp, stacked: Boolean, modifier: Modifier, rounds: @Composable () -> Unit, onClick: () -> Unit,
) {
    val color = playerColor(player.color)
    val content = textOn(color)
    val shown by animateIntAsState(score, label = "score")

    @Composable
    fun Score(modifier: Modifier = Modifier) = Text(
        "$shown", modifier, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center, maxLines = 1,
    )

    val steps = game.def == null
    Card(onClick, modifier.fillMaxWidth(), colors = CardDefaults.cardColors(color, content)) {
        if (grid) Column(Modifier.fillMaxWidth().heightIn(min = height).padding(10.dp, 4.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            if (stacked) {
                PlayerName(game, player, leads, textAlign = TextAlign.Center)
                Score()
            } else Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                PlayerName(game, player, leads, Modifier.weight(1f).padding(end = 6.dp))
                Score()
            }
            if (steps) Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) { StepButton(game, player, -1); StepButton(game, player, 1) }
            rounds()
        } else Column(Modifier.heightIn(min = height), Arrangement.Center) {
            Row(Modifier.padding(start = 20.dp, end = if (steps) 12.dp else 20.dp), verticalAlignment = Alignment.CenterVertically) {
                PlayerName(game, player, leads, Modifier.weight(1f).padding(end = 8.dp))
                if (steps) StepButton(game, player, -1)
                Score(Modifier.widthIn(min = 64.dp))
                if (steps) StepButton(game, player, 1)
            }
            rounds()
        }
    }
}

/** Points of each round; a tap opens the round. The one to enter, [current], stands out, the next ones are empty. */
@Composable
private fun RoundBubbles(game: Game, player: Player, content: Color, points: List<Map<String, Int>>, current: Int, grid: Boolean, open: (Int) -> Unit) {
    val count = maxOf(points.size, current + 1, game.maxRounds() ?: 0)
    val focused = ((if (current >= 0) current else points.lastIndex) - 1).coerceAtLeast(0)
    val state = rememberLazyListState(focused)
    LaunchedEffect(focused) { state.animateScrollToItem(focused) }
    LazyRow(
        Modifier.fillMaxWidth(), state, PaddingValues(horizontal = if (grid) 0.dp else 16.dp),
        horizontalArrangement = if (grid) Arrangement.Center else Arrangement.Start,
    ) {
        items(count) { i ->
            val value = points.getOrNull(i)?.get(player.id)
            val label = "${player.name}, " + if (i == current) stringResource(R.string.enter_round, "${i + 1}") else stringResource(R.string.round_n, i + 1)
            Box(Modifier.height(48.dp).widthIn(min = 48.dp), Alignment.Center) {
                if (i >= points.size && i != current) Box(Modifier.size(40.dp).background(content.copy(alpha = 0.08f), CircleShape))
                else Surface(
                    { open(i) }, Modifier.semantics { contentDescription = if (value != null) "$label : $value" else label },
                    shape = CircleShape, color = if (i == current) Color.White else content.copy(alpha = 0.16f), contentColor = if (i == current) Color.Black else content,
                    // the border keeps white visible on light player colors
                    border = if (i == current) BorderStroke(2.dp, content) else null,
                ) {
                    Box(Modifier.height(40.dp).widthIn(min = 40.dp).padding(horizontal = 6.dp), Alignment.Center) {
                        Text(value?.toString() ?: if (i == current) "+" else "–", Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    }
                }
                if (game.mode == "sushigo" && i < points.size && player.id in mostMaki(game.rounds[i])) {
                    Image(painterResource(R.drawable.s_maki), stringResource(R.string.most_maki), Modifier.align(Alignment.BottomEnd).size(20.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScoreSheet(game: Game, player: Player, score: Int, edit: () -> Unit, close: () -> Unit) {
    var sign by rememberSaveable { mutableIntStateOf(1) }
    var value by remember { mutableStateOf<Int?>(null) }
    val add = { n: Int ->
        Store.edit(game.id) { it.addPoints(player.id, sign * n, System.currentTimeMillis()) }
        close()
    }
    ModalBottomSheet(close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 20.dp), Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlayerLabel(player, "${player.name} · $score", Modifier.weight(1f))
                IconButton(edit) { Icon(Icons.Default.Edit, stringResource(R.string.edit_player)) }
            }
            Segmented(listOf(1 to stringResource(R.string.add_points), -1 to stringResource(R.string.remove_points)), sign) { sign = it }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (game.quickValues ?: Store.data.settings.quickValues).forEach { n ->
                    FilledTonalButton({ add(n) }) { Text(signed(sign * n), style = MaterialTheme.typography.titleMedium) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(null, stringResource(R.string.other_value), Modifier.weight(1f), min = 1, onDone = { value?.let(add) }) { value = it }
                Button({ value?.let(add) }, enabled = value != null) { Text(stringResource(R.string.ok)) }
            }
        }
    }
}

/** Adds a player when [player] is null, else edits it. */
@Composable
private fun PlayerDialog(game: Game, player: Player?, close: () -> Unit) {
    val colors = game.freeColors() + listOfNotNull(player?.color)
    var name by rememberSaveable { mutableStateOf(player?.name.orEmpty()) }
    var picked by rememberSaveable { mutableIntStateOf(player?.color ?: -1) }
    val color = if (picked in colors) picked else colors.firstOrNull() ?: return close()
    val defaultName = stringResource(if (game.mode == "belote") R.string.team_n else R.string.player_n, game.players.size + 1)
    val focus = remember { FocusRequester() }
    val unnamed = (1..MAX_PLAYERS).flatMap { listOf(stringResource(R.string.player_n, it), stringResource(R.string.team_n, it)) }
    val usual = if (player != null) emptyList() else remember(Store.data.games, game) { game.usualPlayers(Store.data.games, unnamed) }
    // the keyboard would hide the usual players
    if (player == null) LaunchedEffect(Unit) { if (usual.isEmpty()) focus.requestFocus() }
    val full = game.players.size + 1 >= (game.def?.players?.last ?: MAX_PLAYERS)

    val save = { next: Boolean ->
        val finalName = name.trim().ifEmpty { player?.name ?: defaultName }
        Store.edit(game.id) { g ->
            if (player == null) g.copy(players = g.players + Player(finalName, color))
            else g.copy(players = g.players.map { if (it.id == player.id) it.copy(name = finalName, color = color) else it })
        }
        name = ""
        if (!next || full) close()
    }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(stringResource(if (player == null) R.string.add_player else R.string.edit_player)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
                val matching = usual.filter { it.name.contains(name.trim(), ignoreCase = true) }.take(12)
                if (matching.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    matching.forEach { p ->
                        val color = playerColor(p.color)
                        AssistChip(
                            { Store.edit(game.id) { it.join(p) }; name = ""; if (full) close() },
                            { Text(p.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = AssistChipDefaults.assistChipColors(color, textOn(color)), border = null,
                        )
                    }
                }
                OutlinedTextField(
                    name, { name = it.take(30) }, Modifier.fillMaxWidth().focusRequester(focus), singleLine = true,
                    label = { Text(stringResource(R.string.name)) }, placeholder = { Text(player?.name ?: defaultName) },
                    keyboardOptions = KeyboardOptions(KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { save(player == null) }),
                )
                ColorPicker(colors.sorted(), color) { picked = it }
                if (player == null) OutlinedButton({ save(true) }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.add_next)) }
                else Row {
                    val index = game.players.indexOfFirst { it.id == player.id }
                    IconButton({ Store.edit(game.id) { it.movePlayer(player.id, -1) } }, enabled = index > 0) {
                        Icon(Icons.Default.KeyboardArrowUp, stringResource(R.string.move_up))
                    }
                    IconButton({ Store.edit(game.id) { it.movePlayer(player.id, 1) } }, enabled = index < game.players.lastIndex) {
                        Icon(Icons.Default.KeyboardArrowDown, stringResource(R.string.move_down))
                    }
                    IconButton({ close(); Store.edit(game.id) { it.removePlayer(player.id) } }) {
                        Icon(Icons.Default.Delete, stringResource(R.string.delete_named, player.name))
                    }
                }
            }
        },
        confirmButton = { TextButton({ save(false) }) { Text(stringResource(if (player == null) R.string.add else R.string.save)) } },
        dismissButton = { TextButton(close) { Text(stringResource(R.string.close)) } },
    )
}

@Composable
private fun FirstPlayerDialog(game: Game, close: () -> Unit) {
    val choose = { id: String -> Store.edit(game.id) { it.copy(firstPlayerId = id) } }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(stringResource(R.string.first_player)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                game.players.forEach { p ->
                    TextButton({ choose(p.id); close() }, Modifier.fillMaxWidth()) {
                        PlayerLabel(p, modifier = Modifier.weight(1f))
                        if (p.id == game.firstPlayerId) Icon(Icons.Default.Star, stringResource(R.string.first_player))
                    }
                }
            }
        },
        confirmButton = { Button({ choose(game.players.random().id) }) { Text(stringResource(R.string.random)) } },
        dismissButton = { TextButton(close) { Text(stringResource(R.string.close)) } },
    )
}

/** Name and rules of a game. */
@Composable
fun OptionsScreen(game: Game, back: () -> Unit) {
    var edited by remember { mutableStateOf(game) }
    Scaffold(
        Modifier.imePadding(),
        topBar = { TopBar(stringResource(R.string.game_options), back) },
        bottomBar = {
            BottomButton(stringResource(R.string.save), icon = Icons.Default.Check) {
                Store.edit(game.id) {
                    it.copy(
                        name = edited.name.trim().ifEmpty { it.name }, lowestWins = edited.lowestWins,
                        target = edited.target, countRounds = edited.countRounds,
                        start = edited.start, roundLimit = edited.roundLimit, quickValues = edited.quickValues,
                    ).withVariants(edited.variants)
                }
                back()
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp, 8.dp)) {
            OutlinedTextField(edited.name, { edited = edited.copy(name = it.take(40)) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.game_name)) })
            // the variant also changes the target
            key(edited.variants.coinche) { GameOptions(edited) { edited = it } }
            if (game.def == null) {
                SwitchRow(stringResource(R.string.own_quick_values), edited.quickValues != null) {
                    edited = edited.copy(quickValues = if (it) Store.data.settings.quickValues else null)
                }
                edited.quickValues?.let { values -> QuickValues(values) { edited = edited.copy(quickValues = it) } }
            }
            if (game.mode == "rounds") {
                SwitchRow(stringResource(R.string.round_limit), edited.roundLimit != null) { edited = edited.copy(roundLimit = if (it) 10 else null) }
                if (edited.roundLimit != null) NumberField(edited.roundLimit, stringResource(R.string.rounds), min = 1, max = 99) { n ->
                    if (n != null) edited = edited.copy(roundLimit = n)
                }
            }
            val variants = edited.variants
            when (game.mode) {
                "uno" -> Variant(R.string.v_keep_points, R.string.v_keep_points_hint, variants.keepPoints) {
                    edited = edited.copy(variants = variants.copy(keepPoints = it), lowestWins = it)
                }
                "flip7v" -> Variant(R.string.v_brutal, R.string.v_brutal_hint, variants.brutal) {
                    edited = edited.copy(variants = variants.copy(brutal = it))
                }
                "wizard" -> Variant(R.string.v_uneven_bids, R.string.v_uneven_bids_hint, variants.unevenBids) {
                    edited = edited.copy(variants = variants.copy(unevenBids = it))
                }
                "tenthousand" -> Variant(R.string.v_exact, R.string.v_exact_hint, variants.exact) {
                    edited = edited.copy(variants = variants.copy(exact = it))
                }
                "darts" -> Variant(R.string.v_double_out, R.string.v_double_out_hint, variants.doubleOut) {
                    edited = edited.copy(variants = variants.copy(doubleOut = it))
                }
                // the rounds already played have no bid
                "belote" -> Variant(R.string.v_coinche, if (game.rounds.isEmpty()) R.string.v_coinche_hint else R.string.v_deal_locked, variants.coinche, game.rounds.isEmpty()) {
                    edited = edited.copy(variants = variants.copy(coinche = it), target = if (it) 2000 else game.def?.target)
                }
            }
            if (game.mode == "darts") {
                Text(stringResource(R.string.start_points), Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.labelLarge)
                Segmented(listOf(301, 501, 701).map { it to "$it" }, edited.start) { edited = edited.copy(start = it) }
            }
            if (game.mode == "tenthousand") {
                Text(stringResource(R.string.v_entry), Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.labelLarge)
                Segmented(listOf(0 to stringResource(R.string.o_none), 500 to "500", 750 to "750", 1000 to "1000"), variants.entry) {
                    edited = edited.copy(variants = variants.copy(entry = it))
                }
            }
            if (game.mode == "skullking") SkullKingVariants(edited.variants, game.rounds.isEmpty()) { edited = edited.copy(variants = it) }
            if (game.def == null || game.mode == "rounds") NumberField(
                edited.start, stringResource(R.string.start_points), Modifier.fillMaxWidth().padding(top = 8.dp),
            ) { edited = edited.copy(start = it ?: 0) }
        }
    }
}

@Composable
private fun Variant(label: Int, hint: Int, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    SectionTitle(stringResource(R.string.variants))
    SwitchRow(stringResource(label), checked, enabled, onChange)
    Text(stringResource(hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** The cards dealt can only be chosen before the end of the first round. */
@Composable
private fun SkullKingVariants(variants: Variants, canDeal: Boolean, onChange: (Variants) -> Unit) {
    val small = MaterialTheme.typography.bodySmall
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    SectionTitle(stringResource(R.string.variants))
    SwitchRow(stringResource(R.string.v_always_bonus), variants.alwaysBonus) { onChange(variants.copy(alwaysBonus = it)) }
    Text(stringResource(R.string.v_always_bonus_hint), style = small, color = muted)
    SwitchRow(stringResource(R.string.v_rascal), variants.rascal) { onChange(variants.copy(rascal = it)) }
    Text(stringResource(R.string.v_rascal_hint), style = small, color = muted)
    SectionTitle(stringResource(R.string.v_deal))
    if (!canDeal) Text(stringResource(R.string.v_deal_locked), style = small, color = muted)
    Column(Modifier.selectableGroup()) {
        Deal.entries.forEach { deal ->
            Row(
                Modifier.fillMaxWidth().selectable(deal == variants.deal, canDeal, Role.RadioButton) { onChange(variants.copy(deal = deal)) }
                    .alpha(if (canDeal || deal == variants.deal) 1f else 0.5f).padding(vertical = 8.dp),
                Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
            ) {
                RadioButton(deal == variants.deal, null, enabled = canDeal)
                Column {
                    Text(stringResource(deal.label))
                    Text(stringResource(R.string.v_cards, deal.cards.joinToString(" ")), style = small, color = muted)
                }
            }
        }
    }
}

private val Deal.label get() = when (this) {
    Deal.CLASSIC -> R.string.v_classic
    Deal.EVEN -> R.string.v_even
    Deal.BRAWL -> R.string.v_brawl
    Deal.SKIRMISH -> R.string.v_skirmish
    Deal.BARRAGE -> R.string.v_barrage
    Deal.WHIRLPOOL -> R.string.v_whirlpool
    Deal.BEDTIME -> R.string.v_bedtime
    Deal.TEN_TO_ONE -> R.string.v_ten_to_one
}
