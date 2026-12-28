package fr.kigagne.app

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/** Dice and timer buttons, shown in the top bar of the home and game screens. */
@Composable
fun ToolButtons() {
    var open by rememberSaveable { mutableStateOf("") }
    IconButton({ open = "dice" }) { Icon(painterResource(R.drawable.ic_dice), stringResource(R.string.dice)) }
    if (Timer.remaining > 0) TextButton({ open = "timer" }) { Text(Timer.text()) }
    else IconButton({ open = "timer" }) { Icon(painterResource(R.drawable.ic_timer), stringResource(R.string.timer)) }
    when (open) {
        "dice" -> DiceDialog { open = "" }
        "timer" -> TimerDialog { open = "" }
    }
}

@Composable
private fun DiceDialog(onDismiss: () -> Unit) {
    var count by rememberSaveable { mutableIntStateOf(2) }
    var sides by rememberSaveable { mutableIntStateOf(6) }
    var custom by rememberSaveable { mutableStateOf(false) }
    var results by rememberSaveable { mutableStateOf(emptyList<Int>()) }
    val progress = remember { Animatable(1f) }
    val rolling = progress.isRunning
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val roll: () -> Unit = {
        scope.launch {
            progress.snapTo(0f)
            results = List(count) { (1..sides).random() }
            progress.animateTo(1f, tween(1100, easing = LinearEasing))
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dice)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                Stepper(stringResource(R.string.dice_count), count, 1..20) { count = it; results = emptyList() }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4, 6, 8, 10, 12, 20, 100).forEach { n ->
                        FilterChip(!custom && sides == n, { custom = false; sides = n; results = emptyList() }, { Text(stringResource(R.string.die_type, n)) })
                    }
                    FilterChip(custom, { custom = true; results = emptyList() }, { Text(stringResource(R.string.other)) })
                }
                if (custom) NumberField(sides, stringResource(R.string.sides), min = 2, max = 1000) { if (it != null) { sides = it; results = emptyList() } }
                if (results.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        results.forEachIndexed { i, result ->
                            // thrown together, the dice stop one after the other
                            Die(result, sides, i) { (progress.value / (0.6f + 0.4f * (i + 1) / results.size)).coerceAtMost(1f) }
                        }
                    }
                    Text(
                        stringResource(R.string.total_n, if (rolling) "…" else "${results.sum()}"),
                        Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.headlineSmall,
                    )
                }
            }
        },
        confirmButton = { Button(roll, enabled = !rolling) { Text(stringResource(R.string.roll)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

/** [progress] goes from 0 (thrown) to 1 (stopped on [result]). */
@Composable
private fun Die(result: Int, sides: Int, index: Int, progress: () -> Float) {
    // changes 12 times while rolling, quicker at the beginning
    val step by remember(result, index) { derivedStateOf { progress().let { if (it < 1f) ((1 - (1 - it) * (1 - it)) * 12).toInt() else null } } }
    val face = step?.let { Random(result * 31 + index * 101 + it).nextInt(1, sides + 1) } ?: result
    Surface(
        Modifier.graphicsLayer {
            val left = 1 - progress()
            rotationZ = left * left * if (index % 2 == 0) 720f else -720f
            translationY = -abs(sin(left * 3 * PI.toFloat())) * left * 28.dp.toPx()
        }.clearAndSetSemantics { if (step == null) contentDescription = "$result" },
        color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.small,
    ) {
        if (sides == 6) {
            val ink = LocalContentColor.current
            Canvas(Modifier.size(52.dp)) {
                for (row in 0..2) for (column in 0..2) {
                    val pip = when {
                        row == 1 && column == 1 -> face % 2 == 1
                        row == 1 -> face == 6
                        column == 1 -> false
                        row == column -> face >= 4 // one diagonal
                        else -> face >= 2
                    }
                    if (pip) drawCircle(ink, size.width * 0.09f, Offset(size.width * (0.25f + 0.25f * column), size.height * (0.25f + 0.25f * row)))
                }
            }
        } else Box(Modifier.heightIn(min = 52.dp).widthIn(min = 52.dp).padding(horizontal = 8.dp), Alignment.Center) {
            Text("$face", style = MaterialTheme.typography.titleLarge)
        }
    }
}

object Timer {
    var remaining by mutableLongStateOf(0L)
    var running by mutableStateOf(false)
    /** Shown until the player closes it. */
    var timeUp by mutableStateOf(false)
    var alarm: Job? = null
    private var endAt = 0L

    fun start(millis: Long) {
        remaining = millis
        endAt = SystemClock.elapsedRealtime() + millis
        running = millis > 0
    }

    fun pause() { running = false }
    fun stop() { running = false; remaining = 0 }
    fun stopAlarm() { alarm?.cancel(); timeUp = false }

    /** Returns true when the time is up. */
    fun tick(): Boolean {
        remaining = (endAt - SystemClock.elapsedRealtime()).coerceAtLeast(0)
        if (remaining > 0) return false
        running = false
        return true
    }

    fun text(): String = ((remaining + 999) / 1000).let { "%d:%02d".format(it / 60, it % 60) }
}

// shortcut: only rings while the app is alive, use AlarmManager and a notification to ring with the screen off
@Composable
fun TimerTicker() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Timer.running) {
        while (Timer.running) {
            // in its own coroutine: this effect is cancelled as soon as the timer stops running
            if (Timer.tick()) {
                Timer.timeUp = true
                Timer.alarm = scope.launch { ring(context) }
            }
            delay(100)
        }
    }
    if (Timer.timeUp) AlertDialog(
        onDismissRequest = Timer::stopAlarm,
        icon = { Icon(painterResource(R.drawable.ic_timer), null) },
        title = { Text(stringResource(R.string.time_up)) },
        confirmButton = { Button(Timer::stopAlarm) { Text(stringResource(R.string.stop)) } },
    )
}

private suspend fun ring(context: Context) {
    val vibrator = context.getSystemService(Vibrator::class.java)
    vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 400, 200, 400, 200, 400), -1))
    val tone = try { ToneGenerator(AudioManager.STREAM_ALARM, 90) } catch (_: RuntimeException) { null } // no audio available
    try {
        repeat(3) { // this tone lasts less than a second
            if (!Store.data.settings.silentTimer) tone?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD)
            delay(1100)
        }
    } finally {
        // also when the player stops the alarm
        tone?.release()
        vibrator?.cancel()
    }
}

@Composable
private fun TimerDialog(onDismiss: () -> Unit) {
    var minutes by rememberSaveable { mutableIntStateOf(2) }
    var seconds by rememberSaveable { mutableIntStateOf(0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.timer)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
                if (Timer.remaining > 0) {
                    Text(Timer.text(), Modifier.fillMaxWidth(), style = MaterialTheme.typography.displayLarge, textAlign = TextAlign.Center)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (Timer.running) Button(Timer::pause) { Text(stringResource(R.string.pause)) }
                        else Button({ Timer.start(Timer.remaining) }) { Text(stringResource(R.string.resume)) }
                        OutlinedButton(Timer::stop) { Text(stringResource(R.string.stop)) }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 3, 5).forEach { n ->
                            Button({ Timer.start(n * 60_000L) }) { Text(stringResource(R.string.minutes_n, n)) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberField(minutes, stringResource(R.string.minutes), Modifier.weight(1f), max = 999) { minutes = it ?: 0 }
                        NumberField(seconds, stringResource(R.string.seconds), Modifier.weight(1f), max = 59) { seconds = it ?: 0 }
                    }
                    OutlinedButton({ Timer.start((minutes * 60 + seconds) * 1000L) }, enabled = minutes + seconds > 0) {
                        Text(stringResource(R.string.start))
                    }
                }
                SwitchRow(stringResource(R.string.silent), Store.data.settings.silentTimer) { on -> Store.settings { it.copy(silentTimer = on) } }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text(stringResource(R.string.close)) } },
    )
}
