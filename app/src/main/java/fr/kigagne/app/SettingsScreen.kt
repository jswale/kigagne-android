package fr.kigagne.app

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat

@Composable
fun SettingsScreen(back: () -> Unit) {
    val s = Store.data.settings
    Scaffold(
        Modifier.imePadding(),
        topBar = { TopBar(stringResource(R.string.settings), back) },
    ) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            GroupTitle(stringResource(R.string.group_display))
            Section(stringResource(R.string.language), R.drawable.ic_language) {
                // the list of languages is also in res/xml/locales_config.xml
                val language = AppCompatDelegate.getApplicationLocales()[0]?.language.orEmpty()
                Segmented(listOf("" to stringResource(R.string.system), "fr" to "Français", "en" to "English"), language) {
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(it))
                }
            }
            Section(stringResource(R.string.style), R.drawable.ic_palette) { StylePicker() }
            Section(stringResource(R.string.appearance), R.drawable.ic_light) {
                if (!s.style.dark) Segmented(
                    listOf(
                        ThemeMode.SYSTEM to stringResource(R.string.system),
                        ThemeMode.LIGHT to stringResource(R.string.light),
                        ThemeMode.DARK to stringResource(R.string.dark),
                    ), s.theme, listOf(R.drawable.ic_system, R.drawable.ic_light, R.drawable.ic_dark),
                ) { theme -> Store.settings { it.copy(theme = theme) }; applyTheme(Store.data.settings) }
                SwitchRow(stringResource(R.string.keep_on), s.keepScreenOn) { on -> Store.settings { it.copy(keepScreenOn = on) } }
            }
            if (s.style == Style.CLASSIC) Section(stringResource(R.string.layout), R.drawable.ic_grid) {
                Segmented(listOf(false to stringResource(R.string.list), true to stringResource(R.string.grid)), s.grid, listOf(R.drawable.ic_list, R.drawable.ic_grid)) { grid ->
                    Store.settings { it.copy(grid = grid) }
                }
            }
            Section(stringResource(R.string.order), R.drawable.ic_best_first) {
                Segmented(
                    listOf(
                        Order.MANUAL to stringResource(R.string.manual),
                        Order.BEST to stringResource(R.string.best_first),
                        Order.LOWEST to stringResource(R.string.lowest_first),
                    ), s.order, listOf(R.drawable.ic_manual, R.drawable.ic_best_first, R.drawable.ic_lowest_first),
                ) { order -> Store.settings { it.copy(order = order) } }
                if (s.order == Order.MANUAL) Text(
                    stringResource(R.string.drag_hint), Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Section(stringResource(R.string.summary), R.drawable.ic_sum) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(s.summary.isEmpty(), { Store.settings { it.copy(summary = emptySet()) } }, { Text(stringResource(R.string.o_none)) })
                    listOf(
                        Summary.HIGHEST to stringResource(R.string.highest),
                        Summary.LOWEST to stringResource(R.string.lowest),
                        Summary.TOTAL to stringResource(R.string.total),
                    ).forEach { (item, label) ->
                        FilterChip(item in s.summary, {
                            Store.settings { it.copy(summary = if (item in it.summary) it.summary - item else it.summary + item) }
                        }, { Text(label) })
                    }
                }
            }
            Section(stringResource(R.string.palette), R.drawable.ic_palette) {
                PALETTES.forEachIndexed { i, (name, colors) ->
                    Row(
                        Modifier.fillMaxWidth().selectable(i == s.palette, role = Role.RadioButton) { Store.settings { it.copy(palette = i) } }.padding(vertical = 10.dp),
                        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
                    ) {
                        RadioButton(i == s.palette, null)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(name))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                colors.forEach { Box(Modifier.size(20.dp).background(it, CircleShape)) }
                            }
                        }
                    }
                }
            }
            GroupTitle(stringResource(R.string.group_games))
            Section(stringResource(R.string.default_options), R.drawable.ic_tune) {
                Text(
                    stringResource(R.string.default_options_hint),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                GameOptions(s.defaults) { new -> Store.settings { it.copy(defaults = new) } }
            }
            Section(stringResource(R.string.quick_values), R.drawable.ic_plus) {
                QuickValues(s.quickValues) { new -> Store.settings { it.copy(quickValues = new) } }
            }
            Section(stringResource(R.string.timer), R.drawable.ic_timer) {
                SwitchRow(stringResource(R.string.silent_timer), s.silentTimer) { on -> Store.settings { it.copy(silentTimer = on) } }
            }
            GroupTitle(stringResource(R.string.group_data))
            Section(stringResource(R.string.backup), R.drawable.ic_export) { BackupButtons() }
        }
    }
}

@Composable
private fun GroupTitle(text: String) {
    Text(text, Modifier.padding(top = 28.dp).semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
}

/** Editable list of the values offered to add points. */
@Composable
fun QuickValues(values: List<Int>, onChange: (List<Int>) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        values.forEach { n ->
            InputChip(
                false, { onChange(values - n) }, { Text("$n") },
                trailingIcon = { Icon(Icons.Default.Close, stringResource(R.string.delete_named, "$n"), Modifier.size(18.dp)) },
            )
        }
    }
    var value by remember { mutableStateOf<Int?>(null) }
    var added by remember { mutableIntStateOf(0) }
    val add = {
        value?.let { onChange((values + it).distinct().sorted()) }
        value = null
        added++
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        key(added) { // empties the field after each value
            NumberField(null, stringResource(R.string.new_value), Modifier.weight(1f), min = 1, onDone = { add() }) { value = it }
        }
        FilledTonalIconButton({ add() }, enabled = value != null) { Icon(Icons.Default.Add, stringResource(R.string.add)) }
    }
}
