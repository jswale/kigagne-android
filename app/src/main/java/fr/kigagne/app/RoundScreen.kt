package fr.kigagne.app

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/** Form of a new round (kept as a draft until validated) or of an existing one, opened on [playerId] if any. */
@Composable
fun RoundScreen(game: Game, index: Int, playerId: String, back: () -> Unit) {
    val def = game.def ?: return
    val isNew = index >= game.rounds.size
    var input by remember { mutableStateOf(if (isNew) game.nextRound() else game.rounds[index]) }
    val players = game.players.filter { it.id in input }
    val points = game.points(index, game.rounds.take(index) + input + game.rounds.drop(index + 1))
    val valid = def.fields.withIndex().all { (f, field) -> field.kind != Kind.ONE || field.optional || input.values.any { it[f] == 1 } }

    fun change(new: Round) {
        input = new
        if (isNew) Store.saveDraft(game.id, new)
    }

    /** [player] is null for a field shared by the whole table. */
    fun set(player: Player?, f: Int, value: Int) {
        val one = def.fields[f].kind == Kind.ONE
        change(input.mapValues { (id, values) ->
            val mine = player == null || id == player.id
            if (mine || one) values.toMutableList().also { it[f] = if (mine) value else 0 } else values
        })
    }

    @Composable
    fun Input(player: Player?, f: Int) {
        val field = def.fields[f]
        val label = stringResource(field.label)
        val value = (if (player == null) input.values.first() else input.getValue(player.id))[f]
        when (field.kind) {
            Kind.STEP -> Stepper(label, value, field.min..(if (field.maxIsRound) game.cards(index) else field.max), field.step, image = field.image) { set(player, f, it) }
            Kind.PICK -> NumberPicks(label, value, field.min..(if (field.maxIsRound) game.cards(index) else field.max)) { set(player, f, it) }
            Kind.CARDS -> CardPicks(label, value, field) { set(player, f, it) }
            Kind.CHECK -> SwitchRow(label, value == 1) { set(player, f, if (it) 1 else 0) }
            Kind.NUMBER -> NumberField(value.takeIf { it != 0 }, label, Modifier.fillMaxWidth(), field.min, field.max) { set(player, f, it ?: 0) }
            Kind.ONE -> Row(
                Modifier.fillMaxWidth().then(
                    if (field.optional) Modifier.toggleable(value == 1, role = Role.Checkbox) { set(player, f, if (it) 1 else 0) }
                    else Modifier.selectable(value == 1, role = Role.RadioButton) { set(player, f, 1) }
                ).padding(vertical = 10.dp),
                Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
            ) {
                if (field.optional) Checkbox(value == 1, null) else RadioButton(value == 1, null)
                Text(label)
            }
            Kind.CHOICE -> Column(Modifier.padding(top = 4.dp)) {
                Text(label)
                val numbers = field.numbers.map { "$it" }
                val options = field.options.map { stringResource(it) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (if (field.optionsFirst) options + numbers else numbers + options).forEachIndexed { i, option ->
                        FilterChip(value == i, { set(player, f, i) }, { Text(option) })
                    }
                }
            }
        }
    }

    val fields = def.fields.indices.filter { f ->
        val field = def.fields[f]
        (field.onlyWith == null || field.onlyWith == input.size) && field.onlyIf(game.variants) && (!field.old || input.values.any { it[f] != 0 })
    }
    val grid = Store.data.settings.grid
    val (shared, own) = fields.partition { def.fields[it].shared }
    val cards = game.cards(index)
    /** Total of the bids then of the tricks, for the games where they are compared with the cards dealt. */
    val totals = fields.filter { def.fields[it].maxIsRound }.map { f -> input.values.sumOf { it[f] } }

    fun save() {
        Store.edit(game.id) { g ->
            if (isNew) g.copy(rounds = g.rounds + listOf(input), draft = null)
            else g.copy(rounds = g.rounds.toMutableList().also { it[index] = input })
        }
        back()
    }

    val alone = players.find { it.id == playerId }
    if (def.byPlayer && alone != null) {
        val color = playerColor(alone.color)
        StatusBarOn(color)
        return Scaffold(
            topBar = {
                TopBar(alone.name, back, stringResource(R.string.round_n, index + 1), color) {
                    Text(signed(points[alone.id] ?: 0), Modifier.padding(end = 16.dp), style = MaterialTheme.typography.headlineLarge)
                }
            },
            // a new round is already kept as a draft, it is validated once for the whole table
            bottomBar = { BottomButton(stringResource(if (isNew) R.string.ok else R.string.save), icon = Icons.Default.Check) { if (isNew) back() else save() } },
        ) { padding ->
            LazyVerticalGrid(
                GridCells.Adaptive(150.dp), Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(12.dp, 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(own) { f ->
                    val field = def.fields[f]
                    CountTile(
                        stringResource(field.label), input.getValue(alone.id)[f], field.min..field.max, field.step, field.image!!, Color(field.color),
                    ) { set(alone, f, it) }
                }
            }
        }
    }

    val list = rememberLazyListState(
        // the help and the shared fields come first
        players.indexOf(alone).let { if (it > 0) it + 1 + (if (shared.isEmpty()) 0 else 1) else 0 }
    )
    Scaffold(
        Modifier.imePadding(),
        topBar = {
            val dealt = if (totals.isNotEmpty()) " · " + stringResource(R.string.n_cards, cards) else ""
            TopBar(stringResource(R.string.round_n, index + 1), back, stringResource(def.title) + dealt) {
                if (def.byPlayer) IconButton({ Store.settings { it.copy(grid = !it.grid) } }) {
                    Icon(
                        painterResource(if (grid) R.drawable.ic_list else R.drawable.ic_grid),
                        stringResource(if (grid) R.string.list else R.string.grid),
                    )
                }
            }
        },
        bottomBar = {
            Column {
                if (totals.isNotEmpty()) {
                    val even = game.variants.unevenBids && totals[0] == cards
                    // the Kraken of Skull King may destroy a trick
                    val wrong = game.mode == "wizard" && totals[1] > 0 && totals[1] != cards
                    Text(
                        if (even) stringResource(R.string.bids_even, cards) else stringResource(R.string.bids_total, totals[0], totals[1], cards),
                        Modifier.fillMaxWidth().padding(16.dp, 4.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium,
                        color = if (even || wrong) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                BottomButton(stringResource(R.string.validate_round), valid, Icons.Default.Check) { save() }
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding), list, PaddingValues(16.dp, 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                val variants = listOfNotNull(R.string.v_always_bonus.takeIf { game.variants.alwaysBonus }, R.string.v_rascal.takeIf { game.variants.rascal })
                val help = if (variants.isEmpty()) stringResource(
                    when {
                        game.variants.coinche -> R.string.h_coinche
                        game.variants.keepPoints -> R.string.h_uno_keep
                        game.variants.brutal -> R.string.h_flip7v_brutal
                        else -> def.help
                    },
                )
                else stringResource(R.string.h_skullking_variants, variants.map { stringResource(it) }.joinToString(", "))
                Text(help, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (shared.isNotEmpty()) item {
                Card { Column(Modifier.fillMaxWidth().padding(16.dp, 12.dp), Arrangement.spacedBy(4.dp)) { shared.sortedBy { it < 5 || def.id != "belote" }.forEach { Input(null, it) } } }
            }
            items(players, key = { it.id }) { player ->
                Card {
                    val color = playerColor(player.color)
                    Row(Modifier.fillMaxWidth().background(color).padding(16.dp, 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        FittedName(player.name, Modifier.weight(1f), textOn(color))
                        Text(signed(points[player.id] ?: 0), color = textOn(color), style = MaterialTheme.typography.titleLarge)
                    }
                    Column(Modifier.padding(16.dp, 12.dp), Arrangement.spacedBy(4.dp)) {
                        if (game.copy(rounds = game.rounds.take(index)).isOut(player.id)) {
                            Text(stringResource(R.string.out_hint))
                            return@Column
                        }
                        val pictures = if (grid && def.byPlayer) own.filter { def.fields[it].image != null } else emptyList()
                        pictures.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { f ->
                                    val field = def.fields[f]
                                    StepperCard(
                                        stringResource(field.label), input.getValue(player.id)[f], field.min..field.max, field.step, field.image!!, Modifier.weight(1f),
                                    ) { set(player, f, it) }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                        val tiles = if (def.byPlayer) emptyList() else own.filter { def.fields[it].image != null }
                        val (before, after) = (own - pictures.toSet() - tiles.toSet()).partition { tiles.isEmpty() || it < tiles.first() }
                        before.forEach { Input(player, it) }
                        if (tiles.isNotEmpty()) BoxWithConstraints {
                            val columns = (maxWidth / (84.dp * LocalDensity.current.fontScale)).toInt().coerceIn(2, 4)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.f_bonus), Modifier.padding(top = 4.dp))
                                tiles.chunked(columns).forEach { line ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        line.forEach { f ->
                                            val field = def.fields[f]
                                            BonusTile(
                                                stringResource(field.label), field.worth, input.getValue(player.id)[f], field.min..field.max, field.step, field.image!!, Modifier.weight(1f),
                                            ) { set(player, f, it) }
                                        }
                                        repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                        }
                        after.forEach { Input(player, it) }
                    }
                }
            }
        }
    }
}

/** Readable status bar icons on a colored top bar, until the screen is left. */
@Composable
private fun StatusBarOn(color: Color) {
    val view = LocalView.current
    val window = LocalActivity.current?.window ?: return
    val dark = isSystemInDarkTheme()
    DisposableEffect(color, dark) {
        val bars = WindowCompat.getInsetsController(window, view)
        bars.isAppearanceLightStatusBars = textOn(color) == Color.Black
        onDispose { bars.isAppearanceLightStatusBars = !dark }
    }
}
