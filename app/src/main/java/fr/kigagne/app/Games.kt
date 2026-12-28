package fr.kigagne.app

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

/** ONE = a single player of the round is selected. CHOICE = index in [Field.options]. PICK = STEP with all its values shown.
 * CARDS = any of [Field.numbers], one bit each. */
enum class Kind { STEP, PICK, CARDS, NUMBER, CHECK, ONE, CHOICE }

class Field(
    @param:StringRes val label: Int,
    val kind: Kind,
    val max: Int = 99,
    val min: Int = 0,
    val step: Int = 1,
    /** The maximum is the round number (tricks of Skull King and Wizard). */
    val maxIsRound: Boolean = false,
    /** Same value for the whole table (contract...): entered once, stored for every player. */
    val shared: Boolean = false,
    /** ONE only: nobody may be selected. */
    val optional: Boolean = false,
    /** Cards of a CARDS, or first labels of a CHOICE. */
    val numbers: List<Int> = emptyList(),
    /** Labels of a CHOICE. */
    val options: List<Int> = emptyList(),
    /** The [options] of a CHOICE come before its [numbers]. */
    val optionsFirst: Boolean = false,
    /** The field only exists with this number of players. */
    val onlyWith: Int? = null,
    /** Picture of a STEP. */
    @param:DrawableRes val image: Int? = null,
    /** Background of the picture. */
    val color: Long = 0,
    /** Points shown under a picture, or sign in front of the [numbers]. */
    val worth: String = "",
    /** The field only exists with these variants. */
    val onlyIf: (Variants) -> Boolean = { true },
    /** No longer entered: only shown in the old rounds that use it. */
    val old: Boolean = false,
) {
    /** Values that can be stored, [cards] being the number of cards dealt. */
    fun range(cards: Int): IntRange = when (kind) {
        Kind.STEP, Kind.PICK -> min..(if (maxIsRound) cards else max)
        Kind.NUMBER -> min..max
        Kind.CARDS -> 0 until (1 shl numbers.size)
        Kind.CHECK, Kind.ONE -> 0..1
        Kind.CHOICE -> 0 until numbers.size + options.size
    }

    /** The cards chosen in the [value] of a CARDS. */
    fun chosen(value: Int): List<Int> = numbers.filterIndexed { i, _ -> value and (1 shl i) != 0 }
}

class GameDef(
    val id: String,
    @param:StringRes val title: Int,
    @param:StringRes val help: Int,
    @param:DrawableRes val icon: Int,
    val fields: List<Field>,
    val lowestWins: Boolean = false,
    val target: Int? = null,
    /** Points of every player at the beginning. */
    val start: Int = 0,
    /** Number of rounds for a number of players, null when the game has no fixed length. */
    val rounds: (Int) -> Int? = { null },
    val players: IntRange = 1..MAX_PLAYERS,
    /** Points scored in round [index] by every player who took part in it. */
    val points: (index: Int, rounds: List<Round>) -> Map<String, Int>,
) {
    /** Games made of pictures only are entered one player at a time. */
    val byPlayer get() = fields.all { it.image != null }
}

private fun perPlayer(score: (index: Int, v: List<Int>) -> Int): (Int, List<Round>) -> Map<String, Int> =
    { i, rounds -> rounds[i].mapValues { score(i, it.value) } }

private fun number(label: Int, min: Int = 0) = Field(label, Kind.NUMBER, max = 999_999, min = min)
private fun step(label: Int, max: Int, image: Int? = null, color: Long = 0) =
    Field(label, Kind.STEP, max, image = image, color = color)
private fun check(label: Int) = Field(label, Kind.CHECK)

private fun choice(label: Int, vararg options: Int) = Field(label, Kind.CHOICE, shared = true, options = options.toList())

private fun bonus(label: Int, max: Int, worth: String, image: Int, step: Int = 1) = Field(label, Kind.STEP, max, step = step, image = image, worth = worth)

private val bid = Field(R.string.f_bid, Kind.STEP, maxIsRound = true)
private val tricks = Field(R.string.f_tricks, Kind.STEP, maxIsRound = true)

private val BIDS = (80..180 step 10).toList()
val FLIP7_NUMBERS = Field(R.string.f_flip7_cards, Kind.CARDS, max = 7, numbers = (0..12).toList())
val FLIP7_BONUSES = Field(R.string.f_modifiers, Kind.CARDS, max = 5, numbers = listOf(2, 4, 6, 8, 10), worth = "+")

// a second 13 is allowed with the Lucky 13
val FLIP7V_NUMBERS = Field(R.string.f_flip7_cards, Kind.CARDS, max = 7, numbers = (0..13).toList() + 13)
val FLIP7V_MINUS = Field(R.string.f_minus, Kind.CARDS, max = 5, numbers = listOf(-2, -4, -6, -8, -10))

// The rounds already saved follow the order of these fields: a change must also be made in AppData.upgraded.
val GAMES: List<GameDef> = listOf(
    GameDef(
        "rounds", R.string.g_rounds, R.string.h_rounds, R.drawable.g_rounds, listOf(number(R.string.f_points, min = -999_999)),
        points = perPlayer { _, v -> v[0] },
    ),
    GameDef(
        "skyjo", R.string.g_skyjo, R.string.h_skyjo, R.drawable.g_skyjo,
        listOf(number(R.string.f_points, min = -99), Field(R.string.f_finisher, Kind.ONE)),
        lowestWins = true, target = 100,
    ) { i, rounds ->
        val r = rounds[i]
        r.mapValues { (id, v) ->
            val beaten = r.any { (other, o) -> other != id && o[0] <= v[0] }
            if (v[1] == 1 && v[0] > 0 && beaten) v[0] * 2 else v[0]
        }
    },
    GameDef(
        "sushigo", R.string.g_sushigo, R.string.h_sushigo, R.drawable.g_sushigo,
        listOf(
            step(R.string.f_maki, 60, R.drawable.s_maki, 0xFF2A9D8F),
            step(R.string.f_tempura, 14, R.drawable.s_tempura, 0xFFB79CED),
            step(R.string.f_sashimi, 14, R.drawable.s_sashimi, 0xFFA7C957),
            step(R.string.f_dumpling, 14, R.drawable.s_dumpling, 0xFF7BA7E0),
            step(R.string.f_egg, 10, R.drawable.s_egg, 0xFFF2B84B),
            step(R.string.f_salmon, 10, R.drawable.s_salmon, 0xFF6EC6CA),
            step(R.string.f_squid, 10, R.drawable.s_squid, 0xFFF28FAD),
            step(R.string.f_egg_w, 6, R.drawable.s_egg_w, 0xFFF2B84B),
            step(R.string.f_salmon_w, 6, R.drawable.s_salmon_w, 0xFF6EC6CA),
            step(R.string.f_squid_w, 6, R.drawable.s_squid_w, 0xFFF28FAD),
            step(R.string.f_pudding, 10, R.drawable.s_pudding, 0xFFD9A066),
        ),
        rounds = { 3 }, points = ::sushiGo,
    ),
    GameDef(
        "skullking", R.string.g_skullking, R.string.h_skullking, R.drawable.g_skullking,
        listOf(
            Field(R.string.f_bid, Kind.PICK, maxIsRound = true),
            Field(R.string.f_tricks, Kind.PICK, maxIsRound = true),
            bonus(R.string.b_fourteen, 3, "+10", R.drawable.b_fourteen),
            bonus(R.string.b_black14, 1, "+20", R.drawable.b_black14),
            bonus(R.string.b_mermaid, 2, "+20", R.drawable.b_mermaid),
            bonus(R.string.b_pirate, 6, "+30", R.drawable.b_pirate),
            bonus(R.string.b_skull_king, 1, "+40", R.drawable.b_skull_king),
            bonus(R.string.b_loot, 2, "+20", R.drawable.b_loot),
            bonus(R.string.b_wager, 20, "± 10 / 20", R.drawable.b_wager, step = 10),
            Field(R.string.b_other, Kind.STEP, max = 500, step = 10),
        ),
        rounds = { 10 },
        points = perPlayer { i, v -> skullKing(i + 1, Variants(), v) },
    ),
    GameDef(
        "wizard", R.string.g_wizard, R.string.h_wizard, R.drawable.g_wizard, listOf(bid, tricks),
        rounds = { players -> if (players > 0) 60 / players else null },
        points = perPlayer { _, (bid, tricks) ->
            if (bid == tricks) 20 + 10 * tricks else -10 * kotlin.math.abs(bid - tricks)
        },
    ),
    GameDef(
        "belote", R.string.g_belote, R.string.h_belote, R.drawable.g_belote,
        listOf(
            Field(R.string.f_taker_team, Kind.ONE),
            Field(R.string.f_taker_points, Kind.NUMBER, max = 162, shared = true),
            Field(R.string.f_belote, Kind.ONE, optional = true),
            Field(R.string.f_capot, Kind.ONE, optional = true),
            number(R.string.f_declarations),
            Field(R.string.f_bid_points, Kind.CHOICE, shared = true, numbers = BIDS, options = listOf(R.string.o_capot), onlyIf = Variants::coinche),
            Field(R.string.f_coinche, Kind.CHOICE, shared = true, options = listOf(R.string.o_no, R.string.o_coinche, R.string.o_surcoinche), onlyIf = Variants::coinche),
        ),
        target = 1000, players = 2..2, points = ::belote,
    ),
    GameDef(
        "tarot", R.string.g_tarot, R.string.h_tarot, R.drawable.g_tarot,
        listOf(
            Field(R.string.f_taker, Kind.ONE),
            Field(R.string.f_partner, Kind.ONE, optional = true, onlyWith = 5),
            choice(R.string.f_contract, R.string.o_petite, R.string.o_garde, R.string.o_garde_sans, R.string.o_garde_contre),
            Field(R.string.f_bouts, Kind.STEP, max = 3, shared = true),
            Field(R.string.f_taker_points, Kind.NUMBER, max = 91, shared = true),
            choice(R.string.f_petit, R.string.o_none, R.string.o_attack, R.string.o_defense),
            choice(R.string.f_handful, R.string.o_none, R.string.o_single, R.string.o_double, R.string.o_triple),
            choice(R.string.f_slam, R.string.o_none, R.string.o_slam_announced, R.string.o_slam_made, R.string.o_slam_failed),
        ),
        players = 3..5, points = ::tarot,
    ),
    GameDef(
        "sixnimmt", R.string.g_sixnimmt, R.string.h_sixnimmt, R.drawable.g_sixnimmt, listOf(number(R.string.f_heads)),
        lowestWins = true, target = 66, points = perPlayer { _, v -> v[0] },
    ),
    GameDef(
        "flip7", R.string.g_flip7, R.string.h_flip7, R.drawable.g_flip7,
        listOf(
            FLIP7_NUMBERS, FLIP7_BONUSES, check(R.string.f_x2), check(R.string.f_bust),
            Field(R.string.f_numbers, Kind.NUMBER, max = 999_999, old = true), Field(R.string.f_modifiers, Kind.STEP, max = 30, old = true),
            Field(R.string.f_flip7, Kind.CHECK, old = true),
        ),
        target = 200,
        points = perPlayer { _, v ->
            val cards = FLIP7_NUMBERS.chosen(v[0])
            val flip7 = cards.size >= 7 || v[6] == 1
            if (v[3] == 1) 0 else (cards.sum() + v[4]) * (1 + v[2]) + FLIP7_BONUSES.chosen(v[1]).sum() + v[5] + if (flip7) 15 else 0
        },
    ),
    GameDef(
        "flip7v", R.string.g_flip7v, R.string.h_flip7v, R.drawable.g_flip7v,
        listOf(
            FLIP7V_NUMBERS, FLIP7V_MINUS, check(R.string.f_half), check(R.string.f_bust),
            Field(R.string.f_hit, Kind.ONE, optional = true, onlyIf = Variants::brutal),
        ),
        target = 200,
    ) { i, rounds -> flip7Vengeance(rounds[i], brutal = false) },
    GameDef(
        "odin", R.string.g_odin, R.string.h_odin, R.drawable.g_odin, listOf(step(R.string.f_hand, 9)),
        lowestWins = true, target = 15, points = perPlayer { _, v -> v[0] },
    ),
    GameDef(
        "pilipili", R.string.g_pilipili, R.string.h_pilipili, R.drawable.g_pilipili,
        listOf(step(R.string.f_bid, 20), step(R.string.f_tricks, 20), Field(R.string.f_mission, Kind.STEP, max = 20, min = -20)),
        lowestWins = true, target = 7, points = ::piliPili,
    ),
    GameDef(
        "uno", R.string.g_uno, R.string.h_uno, R.drawable.g_uno,
        listOf(number(R.string.f_cards_left), Field(R.string.f_winner, Kind.ONE)),
        target = 500,
    ) { i, rounds ->
        val pot = rounds[i].values.sumOf { if (it[1] == 1) 0 else it[0] }
        rounds[i].mapValues { if (it.value[1] == 1) pot else 0 }
    },
    GameDef(
        "hearts", R.string.g_hearts, R.string.h_hearts, R.drawable.g_hearts, listOf(number(R.string.f_points)),
        lowestWins = true, target = 100,
    ) { i, rounds ->
        val moon = rounds[i].values.any { it[0] == 26 }
        rounds[i].mapValues { (_, v) -> if (moon) 26 - v[0] else v[0] }
    },
    GameDef(
        "yams", R.string.g_yams, R.string.h_yams, R.drawable.g_yams,
        listOf(
            step(R.string.f_ones, 5), step(R.string.f_twos, 5), step(R.string.f_threes, 5),
            step(R.string.f_fours, 5), step(R.string.f_fives, 5), step(R.string.f_sixes, 5),
            Field(R.string.f_three_kind, Kind.NUMBER, max = 30), Field(R.string.f_four_kind, Kind.NUMBER, max = 30),
            check(R.string.f_full), check(R.string.f_small), check(R.string.f_large), check(R.string.f_yams),
            Field(R.string.f_chance, Kind.NUMBER, max = 30), step(R.string.f_more_yams, 12),
        ),
        rounds = { 1 },
        points = perPlayer { _, v ->
            val upper = (0..5).sumOf { v[it] * (it + 1) }
            upper + (if (upper >= 63) 35 else 0) + v[6] + v[7] + v[8] * 25 + v[9] * 30 + v[10] * 40 + v[11] * (50 + 100 * v[13]) + v[12]
        },
    ),
    GameDef(
        "molkky", R.string.g_molkky, R.string.h_molkky, R.drawable.g_molkky,
        // a throw not made yet is not a miss
        listOf(Field(R.string.f_throw, Kind.CHOICE, options = listOf(R.string.o_not_yet, R.string.o_miss), numbers = (1..12).toList(), optionsFirst = true)),
        target = 50,
    ) { i, rounds -> molkkyPoints(i, rounds, 50) },
    GameDef(
        "tenthousand", R.string.g_tenthousand, R.string.h_tenthousand, R.drawable.g_tenthousand, listOf(number(R.string.f_turn)),
        target = 10_000,
    ) { i, rounds -> tenThousand(i, rounds, Variants(), 10_000) },
    GameDef(
        "darts", R.string.g_darts, R.string.h_darts, R.drawable.g_darts, listOf(Field(R.string.f_darts, Kind.NUMBER, max = 180)),
        lowestWins = true, start = 501,
    ) { i, rounds -> darts(i, rounds, 501, doubleOut = true) },
    GameDef(
        "sevenwonders", R.string.g_sevenwonders, R.string.h_sevenwonders, R.drawable.g_sevenwonders,
        listOf(
            Field(R.string.f_military, Kind.NUMBER, max = 99, min = -99), Field(R.string.f_coins, Kind.NUMBER, max = 999),
            Field(R.string.f_wonder, Kind.NUMBER, max = 99), Field(R.string.f_civil, Kind.NUMBER, max = 99),
            Field(R.string.f_trade, Kind.NUMBER, max = 99), Field(R.string.f_guilds, Kind.NUMBER, max = 99),
            step(R.string.f_tablets, 9), step(R.string.f_compasses, 9), step(R.string.f_gears, 9), step(R.string.f_any_symbol, 5),
        ),
        rounds = { 1 }, players = 2..7,
        points = perPlayer { _, v -> v[0] + v[1] / 3 + v[2] + v[3] + v[4] + v[5] + science(v[6], v[7], v[8], v[9]) },
    ),
    GameDef(
        "rummikub", R.string.g_rummikub, R.string.h_rummikub, R.drawable.g_rummikub,
        listOf(number(R.string.f_tiles_left), Field(R.string.f_winner, Kind.ONE)),
    ) { i, rounds ->
        // when nobody can play any more, the winner still has tiles: only the difference counts
        val best = rounds[i].values.find { it[1] == 1 }?.get(0) ?: 0
        val lost = rounds[i].mapValues { (_, v) -> if (v[1] == 1) 0 else (v[0] - best).coerceAtLeast(0) }
        rounds[i].mapValues { (id, v) -> if (v[1] == 1) lost.values.sum() else -lost.getValue(id) }
    },
)

/** Points of round [index] when they depend on the total before it: the rounds are replayed from [start]. */
private fun replay(index: Int, rounds: List<Round>, start: Int, play: (total: Int, value: Int) -> Int): Map<String, Int> =
    rounds[index].mapValues { (id, _) ->
        var before = start
        var total = start
        for (round in rounds.take(index + 1)) {
            before = total
            total = play(total, round[id]?.get(0) ?: 0)
        }
        total - before
    }

/** Total of a player, and whether three misses in a row have put them out. */
fun molkky(id: String, rounds: List<Round>, target: Int?): Pair<Int, Boolean> {
    var total = 0
    var misses = 0
    for (round in rounds) {
        val thrown = round[id]?.get(0) ?: 0
        if (thrown == 0 || total == target) continue
        misses = if (thrown == 1) misses + 1 else 0
        if (misses == 3) return 0 to true
        if (thrown > 1) total += thrown - 1
        if (target != null && total > target) total = target / 2
    }
    return total to false
}

fun molkkyPoints(index: Int, rounds: List<Round>, target: Int?): Map<String, Int> =
    rounds[index].mapValues { (id, _) -> molkky(id, rounds.take(index + 1), target).first - molkky(id, rounds.take(index), target).first }

fun tenThousand(index: Int, rounds: List<Round>, variants: Variants, target: Int?): Map<String, Int> = replay(index, rounds, 0) { total, turn ->
    when {
        total == 0 && turn < variants.entry -> 0
        variants.exact && target != null && total + turn > target -> total
        else -> total + turn
    }
}

fun darts(index: Int, rounds: List<Round>, start: Int, doubleOut: Boolean): Map<String, Int> = replay(index, rounds, start) { left, turn ->
    if (left - turn < 0 || (doubleOut && left - turn == 1)) left else left - turn
}

/** Same symbols squared, 7 points per set of three. The symbols of any kind go where they are worth the most. */
fun science(tablets: Int, compasses: Int, gears: Int, any: Int): Int =
    if (any == 0) tablets * tablets + compasses * compasses + gears * gears + 7 * minOf(tablets, compasses, gears)
    else maxOf(science(tablets + 1, compasses, gears, any - 1), science(tablets, compasses + 1, gears, any - 1), science(tablets, compasses, gears + 1, any - 1))

/** Players with the most maki rolls of a Sushi Go! round. */
fun mostMaki(round: Round): Set<String> {
    val most = round.values.maxOfOrNull { it[0] } ?: 0
    return if (most == 0) emptySet() else round.filterValues { it[0] == most }.keys
}

fun skullKing(cards: Int, variants: Variants, v: List<Int>): Int {
    val (bid, tricks) = v
    val missedBy = kotlin.math.abs(bid - tricks)
    val bonus = 10 * v[2] + 20 * v[3] + 20 * v[4] + 30 * v[5] + 40 * v[6] + 20 * v[7] + v[9]
    val points = when {
        variants.rascal -> if (missedBy == 0) 10 * cards else if (missedBy == 1) 5 * cards else 0
        bid == 0 -> if (missedBy == 0) 10 * cards else -10 * cards
        else -> if (missedBy == 0) 20 * tricks else -10 * missedBy
    }
    val kept = when {
        missedBy == 0 || variants.alwaysBonus -> bonus
        variants.rascal && missedBy == 1 -> bonus / 2
        else -> 0
    }
    // the bet of the Rascal is won or lost, whatever the variants
    return points + kept + if (missedBy == 0) v[8] else -v[8]
}

private fun sushiGo(index: Int, rounds: List<Round>): Map<String, Int> {
    val round = rounds[index]

    // Most rolls: 6 points, second: 3, shared between tied players; no second place after a tie for first.
    val maki = round.mapValues { it.value[0] }
    val places = maki.values.filter { it > 0 }.distinct().sortedDescending()
    val first = mostMaki(round)
    val second = if (first.size == 1) maki.filterValues { it == places.getOrNull(1) }.keys else emptySet()

    // Puddings are counted over the whole game, at the end of the third round.
    val puddings = round.keys.associateWith { id -> rounds.sumOf { it[id]?.get(10) ?: 0 } }
    val most = puddings.filterValues { it == puddings.values.max() }.keys
    val least = puddings.filterValues { it == puddings.values.min() }.keys
    val scorePuddings = index == 2 && most.size < puddings.size

    return round.mapValues { (id, v) ->
        var points = v[1] / 2 * 5 + v[2] / 3 * 10 + listOf(0, 1, 3, 6, 10, 15)[v[3].coerceAtMost(5)] +
            v[4] + v[5] * 2 + v[6] * 3 + (v[7] + v[8] * 2 + v[9] * 3) * 3
        if (id in first) points += 6 / first.size
        if (id in second) points += 3 / second.size
        if (scorePuddings && id in most) points += 6 / most.size
        if (scorePuddings && id in least && puddings.size > 2) points -= 6 / least.size
        points
    }
}

/** One counter per team. Deals are replayed from the first one because a tie holds points for the next deal. */
private fun belote(index: Int, rounds: List<Round>): Map<String, Int> {
    var held = 0
    var result = emptyMap<String, Int>()
    for (round in rounds.take(index + 1)) {
        val taker = round.keys.find { round.getValue(it)[0] == 1 }
        val defense = round.keys.find { it != taker }
        if (taker == null || defense == null) {
            result = round.mapValues { 0 }
            continue
        }
        val capot = round.keys.find { round.getValue(it)[3] == 1 }
        val takerCards = round.getValue(taker)[1]
        fun cards(team: String) = when (capot) {
            null -> if (team == taker) takerCards else 162 - takerCards
            team -> 252
            else -> 0
        }
        fun belote(team: String) = 20 * round.getValue(team)[2]
        // a team without any trick loses its declarations, but never its belote
        fun declared(team: String) = if (capot != null && capot != team) 0 else round.getValue(team)[4]
        fun total(team: String) = cards(team) + belote(team) + declared(team)

        val takerTotal = total(taker)
        val defenseTotal = total(defense)
        result = when {
            capot != defense && (takerTotal > defenseTotal || capot == taker) ->
                mapOf(taker to takerTotal + held, defense to defenseTotal).also { held = 0 }
            capot != defense && takerTotal == defenseTotal ->
                mapOf(taker to belote(taker), defense to defenseTotal).also { held += takerTotal - belote(taker) }
            else -> {
                val all = (if (capot == defense) 252 else 162) + round.getValue(taker)[4] + round.getValue(defense)[4]
                mapOf(taker to belote(taker), defense to all + belote(defense) + held).also { held = 0 }
            }
        }
    }
    return result
}

fun flip7Vengeance(round: Round, brutal: Boolean): Map<String, Int> {
    fun flip7(v: List<Int>) = v[3] == 0 && FLIP7V_NUMBERS.chosen(v[0]).size >= 7
    val finisher = round.keys.find { flip7(round.getValue(it)) }
    // in brutal mode, the bonus can be taken off another player instead
    val hit = round.keys.find { brutal && finisher != null && it != finisher && round.getValue(it)[4] == 1 }
    return round.mapValues { (id, v) ->
        val cards = if (v[3] == 1) emptyList() else FLIP7V_NUMBERS.chosen(v[0])
        val points = cards.sum() / (1 + v[2]) + FLIP7V_MINUS.chosen(v[1]).sum()
        // the Zero cancels everything, except with seven cards; a busted player can only lose points in brutal mode
        val kept = if (0 in cards && !flip7(v)) 0 else if (brutal) points else points.coerceAtLeast(0)
        kept + if (id == hit) -15 else if (flip7(v) && hit == null) 15 else 0
    }
}

/** Points made, rounded to ten, and the bid. Only the bid is doubled by a coinche. */
fun coinche(round: Round): Map<String, Int> {
    val taker = round.keys.find { round.getValue(it)[0] == 1 }
    val defense = round.keys.find { it != taker }
    if (taker == null || defense == null) return round.mapValues { 0 }
    val v = round.getValue(taker)
    val capotBid = v[5] == BIDS.size
    val bid = if (capotBid) 250 else BIDS[v[5]]
    val capot = round.keys.find { round.getValue(it)[3] == 1 }
    fun belote(team: String) = 20 * round.getValue(team)[2]
    // a team without any trick loses its declarations, but never its belote
    fun extra(team: String) = belote(team) + if (capot != null && capot != team) 0 else round.getValue(team)[4]
    fun cards(team: String) = when (capot) {
        null -> if (team == taker) v[1] else 162 - v[1]
        team -> 250
        else -> 0
    }
    // a bid of 80 needs 82 points: more than half of the 162
    val made = capot == taker || (!capotBid && capot == null && cards(taker) + extra(taker) >= bid.coerceAtLeast(82))
    val stake = bid * listOf(1, 2, 4)[v[6]]
    fun rounded(points: Int) = (points + 5) / 10 * 10
    return if (made) mapOf(taker to rounded(cards(taker)) + extra(taker) + stake, defense to rounded(cards(defense)) + extra(defense))
    else mapOf(
        taker to belote(taker),
        defense to (if (capotBid || capot == defense) 250 else 160) + v[4] + round.getValue(defense)[4] + belote(defense) + stake,
    )
}

/** ((25 + difference + petit) x contract) + handful + slam, paid by each defender. */
private fun tarot(index: Int, rounds: List<Round>): Map<String, Int> {
    val round = rounds[index]
    val taker = round.keys.find { round.getValue(it)[0] == 1 } ?: return round.mapValues { 0 }
    // a taker who called their own king plays alone
    val partner = round.keys.find { round.size == 5 && it != taker && round.getValue(it)[1] == 1 }
    val v = round.getValue(taker)
    val difference = v[4] - listOf(56, 51, 41, 36)[v[3]]
    val side = if (difference >= 0) 1 else -1
    val base = side * (25 + kotlin.math.abs(difference)) + listOf(0, 10, -10)[v[5]]
    val stake = base * listOf(1, 2, 4, 6)[v[2]] + side * listOf(0, 20, 30, 40)[v[6]] + listOf(0, 400, 200, -200)[v[7]]
    return round.mapValues { (id, _) ->
        when (id) {
            taker -> stake * (if (partner == null) round.size - 1 else 2)
            partner -> stake
            else -> -stake
        }
    }
}

/** One pili per trick away from the bid. Missions may discard some, but nobody goes below zero. */
private fun piliPili(index: Int, rounds: List<Round>): Map<String, Int> = rounds[index].mapValues { (id, _) ->
    var before = 0
    var total = 0
    for (round in rounds.take(index + 1)) {
        val (bid, tricks, mission) = round[id] ?: continue
        before = total
        total = (total + kotlin.math.abs(bid - tricks) + mission).coerceAtLeast(0)
    }
    total - before
}
