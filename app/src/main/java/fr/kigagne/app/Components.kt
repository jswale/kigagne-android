package fr.kigagne.app

import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.semantics.role
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

val PALETTES: List<Pair<Int, List<Color>>> = listOf(
    R.string.p_vivid to listOf(
        0xFFE53935, 0xFF1E88E5, 0xFF43A047, 0xFFFDD835, 0xFF8E24AA, 0xFFFB8C00, 0xFF00ACC1, 0xFFF06292,
        0xFF6D4C41, 0xFF3949AB, 0xFF9CCC65, 0xFF546E7A, 0xFF00897B, 0xFFAD1457, 0xFF212121, 0xFFBCAAA4,
    ),
    R.string.p_pastel to listOf(
        0xFFFFADAD, 0xFFA0C4FF, 0xFFB5E8B0, 0xFFFDFFB6, 0xFFD0BFFF, 0xFFFFD6A5, 0xFF9BF6FF, 0xFFFFC6FF,
        0xFFD7C0AE, 0xFFA3B1E0, 0xFFD9ED92, 0xFFC5CFD6, 0xFF94D2BD, 0xFFE5989B, 0xFF9A9A9A, 0xFFF5EBE0,
    ),
    R.string.p_deep to listOf(
        0xFF9B2226, 0xFF005F73, 0xFF386641, 0xFFCA6702, 0xFF5A189A, 0xFF7F4F24, 0xFF0A9396, 0xFFA4133C,
        0xFF3D405B, 0xFF1D3557, 0xFF6A994E, 0xFF495057, 0xFF2D6A4F, 0xFF6D6875, 0xFF14213D, 0xFFB08968,
    ),
).map { (name, colors) -> name to colors.map { Color(it) } }

fun playerColor(index: Int): Color =
    (PALETTES.getOrNull(Store.data.settings.palette) ?: PALETTES[0]).second[index.coerceIn(0, MAX_PLAYERS - 1)]

fun textOn(color: Color): Color = if (color.luminance() > 0.179f) Color.Black else Color.White

fun signed(n: Int) = if (n > 0) "+$n" else if (n < 0) "−${-n}" else "0"

/** One line, or two smaller ones that are as high as a score when the name is long. */
@Composable
fun FittedName(name: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified, textAlign: TextAlign? = null) {
    Text(
        name.replace("-", "-\u200B"), // a zero-width space, to break lines after a hyphen
        modifier.heightIn(max = with(LocalDensity.current) { 40.sp.toDp() }), color, textAlign = textAlign,
        autoSize = TextAutoSize.StepBased(12.sp, 22.sp, 2.sp), maxLines = 2, overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.titleLarge.copy(lineHeight = 1.2.em),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBar(title: String, back: (() -> Unit)? = null, subtitle: String? = null, color: Color? = null, actions: @Composable RowScope.() -> Unit = {}) {
    TopAppBar(
        colors = if (color == null) TopAppBarDefaults.topAppBarColors()
        else textOn(color).let { TopAppBarDefaults.topAppBarColors(color, color, it, it, it) },
        title = {
            Column {
                FittedName(title)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }
        },
        navigationIcon = {
            if (back != null) IconButton(back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
        },
        actions = actions,
    )
}

@Composable
fun BottomButton(text: String, enabled: Boolean = true, icon: ImageVector, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp, 8.dp), enabled) { IconText(icon, text) }
}

/** Content of a button. */
@Composable
fun IconText(icon: ImageVector, text: String) {
    Icon(icon, null, Modifier.padding(end = 8.dp).size(18.dp))
    Text(text)
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text, Modifier.padding(top = 20.dp, bottom = 4.dp),
        style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(32.dp), Arrangement.spacedBy(20.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        Box(Modifier.size(112.dp).background(colorResource(R.color.logo_background), CircleShape)) {
            Image(painterResource(R.drawable.logo), null, Modifier.fillMaxSize())
        }
        Text(text, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun PlayerLabel(player: Player, text: String = player.name, modifier: Modifier = Modifier) {
    Row(modifier, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        Box(
            Modifier.size(12.dp).background(playerColor(player.color), CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
        )
        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Name and score on the color of the player. */
@Composable
fun PlayerChip(player: Player, score: Int) {
    val color = playerColor(player.color)
    Surface(color = color, contentColor = textOn(color), shape = CircleShape) {
        Row(Modifier.padding(10.dp, 4.dp), Arrangement.spacedBy(6.dp)) {
            Text(player.name, Modifier.widthIn(max = 140.dp), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$score", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black)
        }
    }
}

/** Title followed by a card. */
@Composable
fun Section(title: String, @DrawableRes icon: Int, content: @Composable ColumnScope.() -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icon), null, Modifier.padding(top = 20.dp, bottom = 4.dp, end = 8.dp).size(20.dp), MaterialTheme.colorScheme.primary)
        SectionTitle(title)
    }
    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp, 12.dp), content = content) }
}

@Composable
fun ConfirmDialog(text: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(text) },
        confirmButton = { TextButton({ onConfirm(); onDismiss() }) { Text(stringResource(R.string.confirm)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
fun TextDialog(title: String, initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(text, { text = it.take(40) }, singleLine = true) },
        confirmButton = {
            TextButton({ onConfirm(text.trim()); onDismiss() }, enabled = text.isNotBlank()) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Integer input. [onChange] receives null while the text is not a number in the range. */
@Composable
fun NumberField(
    initial: Int?, label: String, modifier: Modifier = Modifier, min: Int = 0, max: Int = 999_999,
    onDone: (() -> Unit)? = null, onChange: (Int?) -> Unit,
) {
    var text by remember { mutableStateOf(initial?.toString().orEmpty()) }
    fun parse(s: String) = s.toIntOrNull()?.takeIf { it in min..max }
    fun set(s: String) {
        if (!Regex("-?\\d{0,7}").matches(s) || (min >= 0 && s.startsWith("-"))) return
        text = s
        onChange(parse(s))
    }
    OutlinedTextField(
        text, ::set, modifier, singleLine = true, label = { Text(label) },
        isError = text.isNotEmpty() && text != "-" && parse(text) == null,
        // many number keyboards have no minus key
        trailingIcon = if (min < 0) {
            { TextButton({ set(if (text.startsWith("-")) text.drop(1) else "-$text") }) { Text("±") } }
        } else null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = if (onDone != null) ImeAction.Done else ImeAction.Next),
        keyboardActions = if (onDone != null) KeyboardActions(onDone = { onDone() }) else KeyboardActions.Default,
    )
}

/** Icon of the game mode. */
@Composable
fun GameIcon(mode: String, size: Dp = 44.dp) {
    Image(painterResource(GAMES.find { it.id == mode }?.icon ?: R.drawable.g_free), null, Modifier.size(size))
}

@Composable
fun Stepper(
    label: String, value: Int, range: IntRange, step: Int = 1, modifier: Modifier = Modifier, image: Int? = null, onChange: (Int) -> Unit,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (image != null) Image(painterResource(image), null, Modifier.padding(end = 10.dp).size(40.dp))
        Text(label, Modifier.weight(1f))
        StepperButtons(label, value, range, step, onChange)
    }
}

/** Same as [Stepper] with a large picture, for the grid layout. */
@Composable
fun StepperCard(label: String, value: Int, range: IntRange, step: Int, image: Int, modifier: Modifier = Modifier, onChange: (Int) -> Unit) {
    OutlinedCard(modifier) {
        Column(Modifier.fillMaxWidth().padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(image), null, Modifier.size(64.dp))
            Text(label, textAlign = TextAlign.Center, minLines = 2, maxLines = 2, style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically) { StepperButtons(label, value, range, step, onChange) }
        }
    }
}

/** Large picture: a tap adds one, the button removes one. */
@Composable
fun CountTile(label: String, value: Int, range: IntRange, step: Int, image: Int, color: Color, onChange: (Int) -> Unit) {
    val less = stringResource(R.string.less, label)
    val more = stringResource(R.string.more, label)
    Box(Modifier.aspectRatio(1f).clip(MaterialTheme.shapes.medium).background(color)) {
        Column(
            Modifier.fillMaxSize()
                .clickable(enabled = value < range.last, role = Role.Button) { onChange((value + step).coerceIn(range)) }
                .clearAndSetSemantics { contentDescription = more; stateDescription = "$value" },
        ) {
            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                Image(painterResource(image), null, Modifier.fillMaxSize().padding(12.dp))
                if (value != 0) {
                    // sized in dp: it must fit in the tile; the outline keeps it readable on white rice
                    val style = TextStyle(fontSize = with(LocalDensity.current) { 88.dp.toSp() }, fontWeight = FontWeight.Black)
                    Text("$value", color = Color(0xFF2A1A12), style = style.copy(drawStyle = Stroke(20f, join = StrokeJoin.Round)))
                    Text("$value", color = Color.White, style = style)
                }
            }
            Box(Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.62f)).heightIn(min = 40.dp).padding(6.dp, 4.dp), Alignment.Center) {
                Text(label, color = Color.White, textAlign = TextAlign.Center, maxLines = 2, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }
        if (value > range.first) FilledIconButton(
            { onChange((value - step).coerceIn(range)) }, Modifier.align(Alignment.TopEnd).padding(4.dp).semantics { contentDescription = less },
            colors = IconButtonDefaults.filledIconButtonColors(Color.White, Color.Black),
        ) { Text("−", style = MaterialTheme.typography.titleLarge) }
    }
}

/** All the values of a small range, one tap away. */
@Composable
fun NumberPicks(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Column(Modifier.padding(vertical = 4.dp), Arrangement.spacedBy(6.dp)) {
        Text(label)
        FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            range.forEach { n ->
                val selected = n == value
                Box(
                    Modifier.size(48.dp).clip(CircleShape)
                        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer)
                        .selectable(selected, role = Role.RadioButton) { onChange(n) }
                        .semantics { contentDescription = "$label : $n" },
                    Alignment.Center,
                ) {
                    Text(
                        "$n", Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.titleMedium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}

/** Cards to tap, with their total. [Field.max] of them at most. */
@Composable
fun CardPicks(label: String, value: Int, field: Field, onChange: (Int) -> Unit) {
    val chosen = field.chosen(value)
    Column(Modifier.padding(vertical = 4.dp), Arrangement.spacedBy(6.dp)) {
        Text(if (chosen.isEmpty()) label else "$label : ${field.worth}${chosen.sum()}")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            field.numbers.forEachIndexed { i, n ->
                val selected = value and (1 shl i) != 0
                val enabled = selected || chosen.size < field.max
                Box(
                    Modifier.size(48.dp).alpha(if (enabled) 1f else 0.4f).clip(MaterialTheme.shapes.small)
                        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer)
                        .toggleable(selected, enabled = enabled, role = Role.Checkbox) { onChange(value xor (1 shl i)) }
                        .semantics { contentDescription = "$label : ${field.worth}$n" },
                    Alignment.Center,
                ) {
                    Text(
                        "${field.worth}$n", Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.titleMedium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}

/** Small picture with its count and what it is worth: a tap adds one, the button removes one. */
@Composable
fun BonusTile(
    label: String, worth: String, value: Int, range: IntRange, step: Int, image: Int, modifier: Modifier = Modifier, onChange: (Int) -> Unit,
) {
    val less = stringResource(R.string.less, label)
    val more = stringResource(R.string.more, label)
    Box(modifier) {
        Column(
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
                .clickable(enabled = value < range.last, role = Role.Button) { onChange((value + step).coerceIn(range)) }
                .clearAndSetSemantics { contentDescription = "$more ($worth)"; stateDescription = "$value" },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // the pictures are drawn for a light background
            Box(Modifier.fillMaxWidth().height(64.dp).background(Color(0xFFE9ECF6), MaterialTheme.shapes.small), Alignment.Center) {
                Image(painterResource(image), null, Modifier.size(48.dp))
                Box(
                    Modifier.align(Alignment.BottomEnd).padding(4.dp).widthIn(min = 24.dp).background(if (value > 0) MaterialTheme.colorScheme.primary else Color.White, CircleShape)
                        .border(1.dp, Color(0xFF5B5F73), CircleShape).padding(5.dp, 2.dp),
                    Alignment.Center,
                ) {
                    Text("$value", color = if (value > 0) MaterialTheme.colorScheme.onPrimary else Color.Black, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
            Text(worth, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text(label, Modifier.padding(horizontal = 2.dp).padding(bottom = 8.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
        }
        if (value > range.first) FilledIconButton(
            { onChange((value - step).coerceIn(range)) }, Modifier.align(Alignment.TopStart).size(30.dp).semantics { contentDescription = less },
            colors = IconButtonDefaults.filledIconButtonColors(Color(0xFF1C2233), Color.White),
        ) { Text("−", style = MaterialTheme.typography.titleMedium) }
    }
}

@Composable
private fun StepperButtons(label: String, value: Int, range: IntRange, step: Int, onChange: (Int) -> Unit) {
    val less = stringResource(R.string.less, label)
    val more = stringResource(R.string.more, label)
    FilledTonalIconButton(
        { onChange((value - step).coerceIn(range)) }, Modifier.semantics { contentDescription = less }, enabled = value > range.first,
    ) { Text("−", style = MaterialTheme.typography.titleLarge) }
    Text("$value", Modifier.widthIn(min = 44.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
    FilledTonalIconButton(
        { onChange((value + step).coerceIn(range)) }, Modifier.semantics { contentDescription = more }, enabled = value < range.last,
    ) { Text("+", style = MaterialTheme.typography.titleLarge) }
}

@Composable
fun SwitchRow(label: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked, null, enabled = enabled)
    }
}

/**
 * One choice among a few, side by side. The icons are in front of the texts, or above them when a word would be cut.
 * With a very large font, when even that is not enough, the choices become chips on several lines.
 */
@Composable
fun <T> Segmented(options: List<Pair<T, String>>, selected: T, icons: List<Int> = emptyList(), onSelect: (T) -> Unit) {
    val style = MaterialTheme.typography.labelMedium
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val widestWord = options.flatMap { it.second.split(' ') }.maxOf { measurer.measure(it, style).size.width }
        // room for a text, without the padding on both sides
        val room = maxWidth / options.size - 16.dp
        val word = with(LocalDensity.current) { widestWord.toDp() }
        val iconAbove = word + 24.dp > room // the icon and its gap
        if (word > room) {
            FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEachIndexed { i, (value, label) ->
                    FilterChip(
                        value == selected, { onSelect(value) }, { Text(label) },
                        Modifier.semantics { role = Role.RadioButton },
                        leadingIcon = icons.getOrNull(i)?.let { { Icon(painterResource(it), null, Modifier.size(18.dp)) } },
                    )
                }
            }
        } else SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            options.forEachIndexed { i, (value, label) ->
                SegmentedButton(
                    value == selected, { onSelect(value) }, SegmentedButtonDefaults.itemShape(i, options.size), Modifier.fillMaxHeight(),
                    contentPadding = PaddingValues(8.dp), icon = {},
                ) {
                    val content = @Composable {
                        icons.getOrNull(i)?.let { Icon(painterResource(it), null, Modifier.size(18.dp)) }
                        Text(label, textAlign = TextAlign.Center, style = style)
                    }
                    if (iconAbove) Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) { content() }
                    else Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { content() }
                }
            }
        }
    }
}

@Composable
fun ColorPicker(colors: List<Int>, selected: Int, onSelect: (Int) -> Unit) {
    FlowRow {
        colors.forEach { index ->
            val color = playerColor(index)
            val name = stringResource(R.string.color_n, index + 1)
            Box(
                Modifier.size(48.dp).clip(CircleShape)
                    .selectable(index == selected, role = Role.RadioButton) { onSelect(index) }
                    .semantics { contentDescription = name },
                Alignment.Center,
            ) {
                Box(
                    Modifier.size(36.dp).background(color, CircleShape).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    Alignment.Center,
                ) { if (index == selected) Icon(Icons.Default.Check, null, tint = textOn(color)) }
            }
        }
    }
}

/** Victory rule, target and round counter of a game. */
@Composable
fun GameOptions(game: Game, onChange: (Game) -> Unit) {
    // rules of a known game are fixed, only its target can be changed
    val fixedRules = game.def != null && game.mode != "rounds"
    Column {
        if (!fixedRules) {
            Text(stringResource(R.string.victory), Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.labelLarge)
            Segmented(
                listOf(false to stringResource(R.string.highest_wins), true to stringResource(R.string.lowest_wins)), game.lowestWins,
                listOf(R.drawable.ic_up, R.drawable.ic_down),
            ) { onChange(game.copy(lowestWins = it)) }
        }
        if (game.def == null) SwitchRow(stringResource(R.string.round_counter), game.countRounds) { onChange(game.copy(countRounds = it)) }
        if (!fixedRules || game.def?.target != null) {
            SwitchRow(stringResource(R.string.target_points), game.target != null) {
                onChange(game.copy(target = if (it) game.def?.target ?: 100 else null))
            }
            if (game.target != null) NumberField(game.target, stringResource(R.string.f_points), min = 1) { n ->
                if (n != null) onChange(game.copy(target = n))
            }
        }
    }
}
