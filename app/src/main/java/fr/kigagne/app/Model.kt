package fr.kigagne.app

import kotlinx.serialization.Serializable
import java.util.UUID

const val FREE = "free"
const val MAX_PLAYERS = 16 // one per palette color, so that two players never share one

fun newId(): String = UUID.randomUUID().toString()

/** [color] is an index in the palette chosen in the settings. */
@Serializable
data class Player(val name: String, val color: Int, val id: String = newId())

/** One score change in a free game. */
@Serializable
data class Entry(
    val playerId: String,
    val delta: Int,
    val round: Int,
    val at: Long,
    val stepper: Boolean = false,
    val id: String = newId(),
)

/** One round of a game played by rounds: player id -> value of each field of the [GameDef]. */
typealias Round = Map<String, List<Int>>

@Serializable
data class Game(
    val name: String = "",
    val mode: String = FREE,
    val players: List<Player> = emptyList(),
    val entries: List<Entry> = emptyList(),
    val rounds: List<Round> = emptyList(),
    val draft: Round? = null,
    val round: Int = 1,
    val countRounds: Boolean = false,
    val target: Int? = null,
    val lowestWins: Boolean = false,
    val firstPlayerId: String? = null,
    /** Points of every player at the beginning. */
    val start: Int = 0,
    /** Number of rounds of a game without rules of its own. */
    val roundLimit: Int? = null,
    /** Replace the quick values of the settings. */
    val quickValues: List<Int>? = null,
    val variants: Variants = Variants(),
    val updatedAt: Long = 0,
    val id: String = newId(),
)

/** Variants of the known games, each of them for a single game. */
@Serializable
data class Variants(
    /** Uno: everybody keeps the points left in hand, the lowest wins. */
    val keepPoints: Boolean = false,
    /** Flip 7 Vengeance: rounds below zero, bonus taken off another player. */
    val brutal: Boolean = false,
    /** Wizard: the bids may not add up to the number of tricks. */
    val unevenBids: Boolean = false,
    /** Belote: with a bid, which counts if it is made. */
    val coinche: Boolean = false,
    /** Skull King: the bonuses count even if the bid is missed. */
    val alwaysBonus: Boolean = false,
    /** Skull King: same potential for everybody: all of it, half of it if the bid is missed by one, or nothing. */
    val rascal: Boolean = false,
    val deal: Deal = Deal.CLASSIC,
    /** 10,000: points needed in a single turn to start scoring. */
    val entry: Int = 500,
    /** 10,000: the target must be reached exactly. */
    val exact: Boolean = false,
    /** Darts: the last one must be a double. */
    val doubleOut: Boolean = true,
)

/** Cards dealt in each round of Skull King. */
enum class Deal(val cards: List<Int>) {
    CLASSIC((1..10).toList()),
    EVEN(listOf(2, 2, 4, 4, 6, 6, 8, 8, 10, 10)),
    BRAWL((6..10).toList()),
    SKIRMISH(List(5) { 5 }),
    BARRAGE(List(10) { 10 }),
    WHIRLPOOL(listOf(9, 9, 7, 7, 5, 5, 3, 3, 1, 1)),
    BEDTIME(listOf(1)),
    TEN_TO_ONE((10 downTo 1).toList()),
}

@Serializable
data class Template(val name: String, val game: Game, val id: String = newId())

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Look of the home and game screens. A [dark] one ignores the light theme. */
enum class Style(val dark: Boolean = false) { CLASSIC, PODIUM, BANDS(true), NIGHT(true), SHEET }
enum class Order { MANUAL, BEST, LOWEST }
enum class Summary { HIGHEST, LOWEST, TOTAL }

@Serializable
data class Settings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val style: Style = Style.CLASSIC,
    val keepScreenOn: Boolean = true,
    /** Classic style only. */
    val grid: Boolean = false,
    val order: Order = Order.MANUAL,
    val summary: Set<Summary> = emptySet(),
    val quickValues: List<Int> = listOf(5, 10, 20, 50, 100, 200),
    val palette: Int = 0,
    val silentTimer: Boolean = false,
    /** Only its options are used, for new games without rules of their own. */
    val defaults: Game = Game(),
)

@Serializable
data class AppData(
    val games: List<Game> = emptyList(),
    val templates: List<Template> = emptyList(),
    val settings: Settings = Settings(),
)

/** Known games have their own rules, the others start with the default options. */
fun newGame(name: String, def: GameDef?, defaults: Game): Game {
    val known = def != null && def.id != "rounds"
    return Game(
        name, def?.id ?: FREE,
        lowestWins = if (known) def.lowestWins else defaults.lowestWins,
        target = if (known) def.target else defaults.target,
        countRounds = def == null && defaults.countRounds,
        start = def?.start ?: 0,
    )
}

val Game.def: GameDef? get() = GAMES.find { it.id == mode }

/** Points of each round, for games played by rounds. */
fun Game.roundPoints(): List<Map<String, Int>> =
    rounds.indices.map { points(it, rounds) }

/** Points of round [index] among [rounds], with the variants of this game. */
fun Game.points(index: Int, rounds: List<Round>): Map<String, Int> =
    when {
        mode == "skullking" -> rounds[index].mapValues { skullKing(cards(index), variants, it.value) }
        mode == "belote" && variants.coinche -> coinche(rounds[index])
        mode == "flip7v" -> flip7Vengeance(rounds[index], variants.brutal)
        mode == "uno" && variants.keepPoints -> rounds[index].mapValues { (_, v) -> if (v[1] == 1) 0 else v[0] }
        mode == "molkky" -> molkkyPoints(index, rounds, target)
        mode == "tenthousand" -> tenThousand(index, rounds, variants, target)
        mode == "darts" -> darts(index, rounds, start, variants.doubleOut)
        else -> def?.points(index, rounds).orEmpty()
    }

/** Cards dealt in round [index], for the games where they change. */
fun Game.cards(index: Int): Int = if (mode == "skullking") variants.deal.cards.let { it.getOrElse(index) { _ -> it.last() } } else index + 1

/** The bids already entered for the first round must fit in the new [deal]. */
fun Game.withVariants(new: Variants): Game {
    val changed = copy(variants = new)
    val max = changed.cards(rounds.size)
    return if (new.deal == variants.deal) changed
    else changed.copy(draft = draft?.mapValues { (_, v) -> v.mapIndexed { f, n -> if (f < 2) n.coerceAtMost(max) else n } })
}

/** Rounds saved by an older version, when these games had other fields. */
fun AppData.upgraded(): AppData = copy(games = games.map { g ->
    fun upgrade(v: List<Int>) = when {
        g.mode == "skullking" && v.size == 3 -> v.take(2) + List(7) { 0 } + v[2]
        g.mode == "flip7" && v.size == 5 -> listOf(0, 0, v[2], v[4], v[0], v[1], v[3])
        g.mode == "belote" && v.size == 5 -> v + listOf(0, 0)
        g.mode == "flip7v" && v.size == 4 -> v + 0
        g.mode == "yams" && v.size == 13 -> v + 0
        else -> v
    }
    fun Round.upgraded() = mapValues { upgrade(it.value) }
    g.copy(rounds = g.rounds.map { it.upgraded() }, draft = g.draft?.upgraded())
})

/** The round being entered: its draft, zeros where nothing is entered yet. */
fun Game.nextRound(): Round {
    val fields = def?.fields.orEmpty().indices
    return players.associate { p -> p.id to fields.map { draft?.get(p.id)?.getOrNull(it) ?: 0 } }
}

fun Game.scores(): Map<String, Int> {
    val perRound = roundPoints()
    return players.associate { p ->
        p.id to start + entries.filter { it.playerId == p.id }.sumOf { it.delta } + perRound.sumOf { it[p.id] ?: 0 }
    }
}

/** Cumulative scores after each step (start, then every entry or every round). */
fun Game.progress(): List<Map<String, Int>> {
    val steps = if (def != null) roundPoints() else entries.map { mapOf(it.playerId to it.delta) }
    return steps.runningFold(players.associate { it.id to start }) { sum, step ->
        sum.mapValues { (id, score) -> score + (step[id] ?: 0) }
    }
}

fun Game.leaders(): List<Player> {
    val scores = scores()
    val best = (if (lowestWins) scores.values.minOrNull() else scores.values.maxOrNull())
    val tied = players.filter { scores[it.id] == best }
    val ties = tieBreak()
    val most = tied.maxOfOrNull { ties[it.id] ?: 0 }
    return tied.filter { (ties[it.id] ?: 0) == most }
}

/** Out of a Mölkky game. */
fun Game.isOut(id: String): Boolean = mode == "molkky" && molkky(id, rounds, target).second

/** What decides between equal scores, the most wins. */
private fun Game.tieBreak(): Map<String, Int> = when {
    // the puddings, at the end
    mode == "sushigo" && rounds.size >= 3 -> players.associate { p -> p.id to rounds.sumOf { it[p.id]?.get(10) ?: 0 } }
    // the coins
    mode == "sevenwonders" && rounds.isNotEmpty() -> players.associate { p -> p.id to (rounds[0][p.id]?.get(1) ?: 0) }
    mode == "molkky" -> players.associate { p -> p.id to if (isOut(p.id)) 0 else 1 }
    else -> emptyMap()
}

fun Game.maxRounds(): Int? = if (mode == "skullking") variants.deal.cards.size else def?.rounds?.invoke(players.size) ?: roundLimit.takeIf { mode == "rounds" }

fun Game.isOver(): Boolean {
    if (players.isEmpty() || (entries.isEmpty() && rounds.isEmpty())) return false
    if (mode == "darts") return 0 in scores().values
    if (mode == "molkky" && players.count { !isOut(it.id) } <= (if (players.size > 1) 1 else 0)) return true
    val target = target
    return (target != null && scores().values.any { it >= target }) || maxRounds()?.let { rounds.size >= it } == true
}

/** The target cannot be exceeded: nothing can be played after it. */
private val Game.endsExactly get() = mode == "molkky" || mode == "darts" || (mode == "tenthousand" && variants.exact)

/** No more round to play. A tie after reaching the target can still be broken by another round. */
fun Game.isFinished(): Boolean = isOver() && (leaders().size == 1 || endsExactly || maxRounds()?.let { rounds.size >= it } == true)

/** A round can be entered: known game, right number of players, not finished. */
val Game.isPlaying: Boolean get() = def?.let { players.size in it.players } == true && !isFinished()

/** The game as shown: the round being entered already counts. */
fun Game.live(): Game = if (draft != null && isPlaying) copy(rounds = rounds + listOf(nextRound())) else this

/** Names of the players who have [score], short enough for the title. Empty while everybody is level. */
fun Game.namesAt(score: Int): String {
    val scores = scores()
    val names = players.filter { scores[it.id] == score }.map { it.name }
    return when {
        names.size == players.size -> ""
        names.size > 2 -> "${names[0]} +${names.size - 1}"
        else -> names.joinToString(", ")
    }
}

fun Game.ordered(order: Order): List<Player> {
    val scores = scores()
    return when {
        order == Order.MANUAL -> players
        order == Order.LOWEST || lowestWins -> players.sortedBy { scores[it.id] }
        else -> players.sortedByDescending { scores[it.id] }
    }
}

/** Rank of each player, equal scores share the same rank. */
fun Game.ranking(): List<Triple<Int, Player, Int>> {
    val scores = scores()
    val ties = tieBreak()
    // the higher the better, whatever the game
    val worth = players.associate { p -> p.id to Pair(scores.getValue(p.id) * (if (lowestWins) -1 else 1), ties[p.id] ?: 0) }
    val order = compareBy<Pair<Int, Int>>({ it.first }, { it.second })
    return players.sortedWith { a, b -> order.compare(worth.getValue(b.id), worth.getValue(a.id)) }.map { p ->
        Triple(1 + worth.values.count { order.compare(it, worth.getValue(p.id)) > 0 }, p, scores.getValue(p.id))
    }
}

fun Game.freeColors(): List<Int> = (0 until MAX_PLAYERS) - players.map { it.color }.toSet()

/** Adds points; quick taps on +/- are merged into a single history line. */
fun Game.addPoints(playerId: String, delta: Int, now: Long, stepper: Boolean = false): Game {
    val last = entries.lastOrNull()
    if (stepper && last != null && last.stepper && last.playerId == playerId && last.round == round && now - last.at < 3000) {
        val sum = last.delta + delta
        return copy(entries = entries.dropLast(1) + if (sum == 0) emptyList() else listOf(last.copy(delta = sum, at = now)))
    }
    return copy(entries = entries + Entry(playerId, delta, round, now, stepper))
}

fun Game.removePlayer(id: String) = copy(
    players = players.filter { it.id != id },
    entries = entries.filter { it.playerId != id },
    // rounds are kept: other players' points may depend on this player's cards
    firstPlayerId = firstPlayerId.takeIf { it != id },
)

fun Game.movePlayer(id: String, by: Int): Game {
    val from = players.indexOfFirst { it.id == id }
    val to = from + by
    if (from < 0 || to !in players.indices) return this
    return copy(players = players.toMutableList().apply { add(to, removeAt(from)) })
}

fun Game.resetScores() = copy(entries = emptyList(), rounds = emptyList(), draft = null)
fun Game.restart() = resetScores().copy(round = 1, firstPlayerId = null)

/** Another game with the same players and options, this one is kept. */
fun Game.rematch() = restart().copy(id = newId())
fun Game.removeAllPlayers() = restart().copy(players = emptyList())

/** Undoing keeps the round being entered, unless it is another round than the one of [previous]. */
fun Game.undoTo(previous: Game): Game =
    if (rounds.size == previous.rounds.size) previous.copy(draft = draft ?: previous.draft) else previous

/** What "undo" does when the in-memory undo stack is empty (after an app restart). */
fun Game.dropLast(): Game =
    if (rounds.isNotEmpty()) copy(rounds = rounds.dropLast(1), draft = rounds.last())
    else copy(entries = entries.dropLast(1))
