package fr.kigagne.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScoreTest {
    private fun points(game: String, vararg rounds: Round) =
        GAMES.first { it.id == game }.points(rounds.lastIndex, rounds.toList())

    private fun sushi(vararg values: Pair<Int, Int>) = List(11) { i -> values.toMap()[i] ?: 0 }

    @Test fun skyjo() {
        assertEquals(mapOf("a" to 20, "b" to 10), points("skyjo", mapOf("a" to listOf(10, 1), "b" to listOf(10, 0))))
        assertEquals(mapOf("a" to 9, "b" to 10), points("skyjo", mapOf("a" to listOf(9, 1), "b" to listOf(10, 0))))
        assertEquals(mapOf("a" to -1, "b" to -5), points("skyjo", mapOf("a" to listOf(-1, 1), "b" to listOf(-5, 0))))
    }

    @Test fun skullKing() {
        val rounds = arrayOf<Round>(emptyMap(), emptyMap(), mapOf(
            "a" to skull(2, 2, 9 to 30), "b" to skull(0, 0), "c" to skull(0, 1, 9 to 20), "d" to skull(3, 1)))
        assertEquals(mapOf("a" to 70, "b" to 30, "c" to -30, "d" to -20), points("skullking", *rounds))
    }

    private fun skull(bid: Int, tricks: Int, vararg values: Pair<Int, Int>) =
        List(10) { i -> if (i == 0) bid else if (i == 1) tricks else values.toMap()[i] ?: 0 }

    @Test fun skullKingBonuses() {
        val all = arrayOf(2 to 3, 3 to 1, 4 to 2, 5 to 1, 6 to 1, 7 to 1) // 30 + 20 + 40 + 30 + 40 + 20
        fun score(v: List<Int>, variants: Variants = Variants()) = skullKing(6, variants, v)
        assertEquals(40 + 180, score(skull(2, 2, *all)))
        assertEquals(-10, score(skull(2, 1, *all)))
        assertEquals(-10 + 180, score(skull(2, 1, *all), Variants(alwaysBonus = true)))
        // the bet is won with the bid, lost otherwise
        assertEquals(60, score(skull(2, 2, 8 to 20)))
        assertEquals(-30, score(skull(2, 1, 8 to 20), Variants(alwaysBonus = true)))
        val rascal = Variants(rascal = true)
        assertEquals(60 + 180, score(skull(2, 2, *all), rascal))
        assertEquals(30 + 90, score(skull(0, 1, *all), rascal))
        assertEquals(0, score(skull(3, 1, *all), rascal))
    }

    @Test fun skullKingDeals() {
        val g = Game(mode = "skullking", players = listOf(Player("A", 0, "a")), variants = Variants(deal = Deal.WHIRLPOOL))
        assertEquals(listOf(9, 9, 7), (0..2).map { g.cards(it) })
        assertEquals(10, g.maxRounds())
        assertEquals(90, g.copy(rounds = listOf(mapOf("a" to skull(0, 0)))).scores()["a"])
        assertEquals(5, g.withVariants(Variants(deal = Deal.SKIRMISH)).maxRounds())
        val bid = g.copy(draft = mapOf("a" to skull(9, 0, 9 to 50)))
        assertEquals(skull(1, 0, 9 to 50), bid.withVariants(Variants(deal = Deal.BEDTIME)).draft!!["a"])
        assertEquals(true, bid.isValid())
    }

    @Test fun oldSkullKingGamesAreKept() {
        val old = """{"games":[{"mode":"skullking","players":[{"name":"A","color":0,"id":"a"}],"rounds":[{"a":[1,1,30]}],"draft":{"a":[2,0,10]}}]}"""
        val g = Store.decode(old).games.single()
        assertEquals(50, g.scores()["a"])
        assertEquals(skull(2, 0, 9 to 10), g.draft!!["a"])
        assertEquals(true, g.isValid())
    }

    @Test fun sushiGoSets() {
        val p = points("sushigo", mapOf(
            "a" to sushi(0 to 5, 1 to 3, 2 to 3, 3 to 6),
            "b" to sushi(0 to 3, 4 to 1, 5 to 1, 6 to 1, 9 to 1),
            "c" to sushi(0 to 3, 10 to 4)))
        assertEquals(mapOf("a" to 36, "b" to 16, "c" to 1), p)
    }

    @Test fun sushiGoMakiTieForFirstCancelsSecond() {
        assertEquals(mapOf("a" to 3, "b" to 3, "c" to 0),
            points("sushigo", mapOf("a" to sushi(0 to 4), "b" to sushi(0 to 4), "c" to sushi(0 to 2))))
    }

    @Test fun sushiGoPuddings() {
        val first = mapOf("a" to sushi(10 to 2), "b" to sushi(), "c" to sushi())
        val none = mapOf("a" to sushi(), "b" to sushi(), "c" to sushi())
        assertEquals(mapOf("a" to 6, "b" to -3, "c" to -3), points("sushigo", first, none, none))
        assertEquals(mapOf("a" to 0, "b" to 0, "c" to 0), points("sushigo", none, none, none))
        assertEquals(mapOf("a" to 6, "b" to 0), points("sushigo", first - "c", none - "c", none - "c"))
    }

    @Test fun otherGames() {
        assertEquals(mapOf("a" to 40, "b" to -10), points("wizard", mapOf("a" to listOf(2, 2), "b" to listOf(1, 0))))
        assertEquals(mapOf("a" to 79, "b" to 0), points("flip7", mapOf("a" to listOf(0, 0, 1, 0, 30, 4, 1), "b" to listOf(0, 0, 1, 1, 30, 4, 0))))
        assertEquals(mapOf("a" to 32, "b" to 0, "c" to 0), points("uno", mapOf("a" to listOf(0, 1), "b" to listOf(12, 0), "c" to listOf(20, 0))))
        assertEquals(mapOf("a" to 0, "b" to 26), points("hearts", mapOf("a" to listOf(26), "b" to listOf(0))))
        assertEquals(mapOf("a" to 63 + 35 + 50), points("yams", mapOf("a" to listOf(3, 3, 3, 3, 3, 3, 0, 0, 0, 0, 0, 1, 0, 0))))
    }

    @Test fun flip7Cards() {
        fun mask(vararg n: Int) = n.sumOf { 1 shl it }
        fun score(vararg v: Int) = points("flip7", mapOf("a" to v.toList() + List(7 - v.size) { 0 }))["a"]
        assertEquals(22, score(mask(0, 10, 12)))
        assertEquals(44 + 12, score(mask(0, 10, 12), mask(0, 4), 1)) // +2 and +10 are not doubled
        assertEquals(21 + 15, score(mask(0, 1, 2, 3, 4, 5, 6)))
        assertEquals(0, score(mask(0, 1, 2, 3, 4, 5, 6), 0, 0, 1))
    }

    @Test fun flip7Vengeance() {
        /** [cards] by position: 13 and 14 are the two 13s. */
        fun score(cards: List<Int>, minus: Int = 0, half: Int = 0, bust: Int = 0) =
            points("flip7v", mapOf("a" to listOf(cards.sumOf { 1 shl it }, minus, half, bust, 0)))["a"]
        assertEquals(24 - 6, score(listOf(13, 14, 12, 11), 0b100, 1)) // 49, halved and rounded down, then -6
        assertEquals(0, score(listOf(5), 0b10000)) // never below zero
        assertEquals(0, score(listOf(0, 13, 12)))
        assertEquals(21 + 15, score(listOf(0, 1, 2, 3, 4, 5, 6)))
        assertEquals(0, score(listOf(5), bust = 1))
    }

    @Test fun flip7VengeanceBrutal() {
        val seven = (0..6).sumOf { 1 shl it }
        fun score(brutal: Boolean, a: List<Int>, b: List<Int>) = flip7Vengeance(mapOf("a" to a, "b" to b), brutal).values.toList()
        val low = listOf(1 shl 5, 0b10000, 0, 0, 0) // 5 - 10
        val bust = listOf(1 shl 5, 0b1, 0, 1, 0) // busted, then -2
        assertEquals(listOf(-5, -2), score(true, low, bust))
        assertEquals(listOf(0, 0), score(false, low, bust))
        val finisher = listOf(seven, 0, 0, 0, 0)
        assertEquals(listOf(36, -5), score(true, finisher, low))
        assertEquals(listOf(21, -20), score(true, finisher, low.dropLast(1) + 1))
        // the choice is ignored without a Flip 7, on the finisher, or outside of the brutal mode
        assertEquals(listOf(-5, -5), score(true, low, low.dropLast(1) + 1))
        assertEquals(listOf(36, -5), score(true, finisher.dropLast(1) + 1, low))
        assertEquals(listOf(36, 0), score(false, finisher, low.dropLast(1) + 1))
    }

    @Test fun playerColorsAreReadable() {
        for (background in listOf(Color.White, Color.Black, Color(0xFF17171F), Color(0xFFF4F4F8))) for ((_, colors) in PALETTES) for (color in colors) {
            val text = readable(color, background).luminance() + 0.05f
            val behind = background.luminance() + 0.05f
            assertTrue("$color on $background", maxOf(text, behind) / minOf(text, behind) >= 4.5f)
        }
    }

    /** One round per value, for a single player. */
    private fun turns(vararg values: Int) = values.map { mapOf("a" to listOf(it)) }

    @Test fun molkky() {
        fun total(vararg v: Int) = molkky("a", turns(*v), 50)
        assertEquals(23 to false, total(13, 12)) // 12 + 11
        assertEquals(50 to false, total(13, 13, 13, 13, 3, 5)) // 50, the last throw does not exist any more
        assertEquals(25 to false, total(13, 13, 13, 13, 4))
        assertEquals(12 to false, total(1, 1, 13, 1, 0, 1)) // a throw not made yet is not a miss
        assertEquals(0 to true, total(13, 1, 0, 1, 1, 13))
        val two = listOf(Player("A", 0, "a"), Player("B", 1, "b"))
        val game = Game(mode = "molkky", target = 50, players = two, rounds = List(3) { mapOf("a" to listOf(1), "b" to listOf(0)) })
        assertTrue(game.isFinished())
        assertEquals(listOf("b"), game.leaders().map { it.id })
        assertFalse(game.copy(rounds = game.rounds.drop(1)).isOver())
        assertEquals(mapOf("a" to -12), points("molkky", *turns(13, 1, 1, 1).toTypedArray()))
    }

    @Test fun tenThousand() {
        fun total(variants: Variants, vararg v: Int) =
            Game(mode = "tenthousand", target = 10_000, variants = variants, players = listOf(Player("A", 0, "a")), rounds = turns(*v)).scores()["a"]
        assertEquals(550, total(Variants(), 450, 500, 50))
        assertEquals(1000, total(Variants(entry = 0), 450, 500, 50))
        assertEquals(10_100, total(Variants(), 9900, 200))
        assertEquals(10_000, total(Variants(exact = true), 9900, 200, 100, 50))
    }

    @Test fun darts() {
        fun game(doubleOut: Boolean, vararg v: Int) =
            newGame("", GAMES.first { it.id == "darts" }, Game()).copy(variants = Variants(doubleOut = doubleOut), players = listOf(Player("A", 0, "a")), rounds = turns(*v))
        assertEquals(501, game(true).scores()["a"])
        assertEquals(21, game(true, 180, 180, 120, 60, 20).scores()["a"])
        assertEquals(1, game(false, 180, 180, 120, 60, 20).scores()["a"])
        assertFalse(game(true, 180, 180, 120).isOver())
        assertTrue(game(true, 180, 180, 120, 21).isFinished())
    }

    @Test fun sevenWonders() {
        assertEquals(18, science(3, 1, 1, 0))
        assertEquals(10, science(1, 1, 0, 1)) // 3 + 7 rather than 5
        assertEquals(16, science(3, 0, 0, 1))
        assertEquals(mapOf("a" to 6 + 2 + 7 + 10), points("sevenwonders", mapOf("a" to listOf(6, 8, 7, 0, 0, 0, 1, 1, 1, 0))))
        val row = listOf(0, 0, 0, 3, 0, 0, 0, 0, 0, 0)
        val game = Game(
            mode = "sevenwonders", players = listOf(Player("A", 0, "a"), Player("B", 1, "b")),
            rounds = listOf(mapOf("a" to row, "b" to row.toMutableList().also { it[1] = 2 })),
        )
        assertEquals(listOf("b"), game.leaders().map { it.id })
    }

    @Test fun rummikub() {
        fun round(vararg v: List<Int>) = v.withIndex().associate { (i, values) -> "abc"[i].toString() to values }
        assertEquals(mapOf("a" to 41, "b" to -11, "c" to -30), points("rummikub", round(listOf(0, 1), listOf(11, 0), listOf(30, 0))))
        assertEquals(mapOf("a" to 31, "b" to -6, "c" to -25), points("rummikub", round(listOf(5, 1), listOf(11, 0), listOf(30, 0))))
    }

    @Test fun moreYams() {
        fun score(yams: Int, more: Int) = points("yams", mapOf("a" to List(11) { 0 } + listOf(yams, 0, more)))["a"]
        assertEquals(250, score(1, 2))
        assertEquals(0, score(0, 2)) // only after a first one
    }

    @Test fun unoLowestWins() {
        val g = Game(mode = "uno", players = listOf(Player("A", 0, "a"), Player("B", 1, "b")), variants = Variants(keepPoints = true), lowestWins = true,
            rounds = listOf(mapOf("a" to listOf(0, 1), "b" to listOf(12, 0))))
        assertEquals(mapOf("a" to 0, "b" to 12), g.scores())
        assertEquals("A", g.leaders().single().name)
    }

    @Test fun sushiGoTieGoesToThePuddings() {
        val round = mapOf("a" to sushi(4 to 6), "b" to sushi(10 to 1))
        val none = mapOf("a" to sushi(), "b" to sushi())
        val g = Game(mode = "sushigo", players = listOf(Player("A", 0, "a"), Player("B", 1, "b")), rounds = listOf(round, none, none))
        assertEquals(mapOf("a" to 6, "b" to 6), g.scores())
        assertEquals(listOf("B"), g.leaders().map { it.name })
        assertEquals(listOf(1 to "B", 2 to "A"), g.ranking().map { it.first to it.second.name })
        // before the end, equal scores stay equal
        assertEquals(listOf(1, 1), g.copy(rounds = listOf(none)).ranking().map { it.first })
    }

    @Test fun coincheScores() {
        /** [bid] is an index: 80, 90, 100... then capot. */
        fun score(points: Int, bid: Int, coinche: Int = 0, belote: String = "", capot: String = "") = coinche(mapOf("a" to 1, "b" to 0).mapValues { (id, taker) ->
            listOf(taker, points, if (belote == id) 1 else 0, if (capot == id) 1 else 0, 0, bid, coinche)
        }).values.toList()
        assertEquals(listOf(110 + 100, 50), score(110, 2))
        assertEquals(listOf(90 + 80, 80), score(85, 0)) // 5 is rounded up
        assertEquals(listOf(0, 160 + 80), score(81, 0)) // 80 needs 82
        assertEquals(listOf(90 + 20 + 100, 70), score(90, 2, belote = "a")) // the belote helps to reach the bid
        assertEquals(listOf(20, 160 + 200), score(70, 2, 1, "a"))
        assertEquals(listOf(110 + 400, 50), score(110, 2, 2))
        assertEquals(listOf(500, 0), score(0, 11, capot = "a"))
        assertEquals(listOf(0, 500), score(150, 11))
        assertEquals(listOf(250 + 100, 20), score(0, 2, belote = "b", capot = "a"))
        assertEquals(listOf(0, 250 + 100), score(0, 2, capot = "b"))
    }

    @Test fun oldRoundsAreKept() {
        fun score(mode: String, vararg v: String) = Store.decode(
            """{"games":[{"mode":"$mode","players":[{"name":"A","color":0,"id":"a"},{"name":"B","color":1,"id":"b"}],"rounds":[{"a":[${v[0]}],"b":[${v[1]}]}]}]}""",
        ).games.single().also { assertTrue(it.isValid()) }.scores().values.toList()
        assertEquals(listOf(79, 0), score("flip7", "30,4,1,1,0", "30,4,1,0,1"))
        assertEquals(listOf(12, 0), score("flip7v", "4096,0,0,0", "0,0,0,0"))
        assertEquals(listOf(100, 62), score("belote", "1,100,0,0,0", "0,100,0,0,0"))
        assertEquals(listOf(50, 0), score("yams", "0,0,0,0,0,0,0,0,0,0,0,1,0", "0,0,0,0,0,0,0,0,0,0,0,0,0"))
    }

    @Test fun defaultOptionsOnlyForGamesWithoutRules() {
        val defaults = Game(lowestWins = true, target = 50, countRounds = true)
        fun new(id: String) = newGame("x", GAMES.find { it.id == id }, defaults).run { listOf(mode, lowestWins, target, countRounds) }
        assertEquals(listOf(FREE, true, 50, true), new(FREE))
        assertEquals(listOf("rounds", true, 50, false), new("rounds"))
        assertEquals(listOf("flip7", false, 200, false), new("flip7"))
    }

    @Test fun undoKeepsTheRightRound() {
        val before = Game(mode = "odin", players = listOf(Player("A", 0, "a"), Player("B", 1, "b")), draft = mapOf("a" to listOf(3), "b" to listOf(4)))
        val finished = before.copy(rounds = listOf(before.nextRound()), draft = null)
        val next = finished.copy(draft = mapOf("a" to listOf(9), "b" to listOf(0)))
        // undoing the end of round 1 brings its values back, even if round 2 is started
        assertEquals(before, finished.undoTo(before))
        assertEquals(before, next.undoTo(before))
        assertEquals(before, next.dropLast())
        // undoing anything else keeps the round being entered
        assertEquals(next, next.copy(name = "x").undoTo(finished))
        // a cleared draft comes back
        assertEquals(before, before.restart().undoTo(before))
    }

    @Test fun startingPointsAndRoundLimit() {
        val a = Player("A", 0, "a")
        val free = Game(players = listOf(a), start = 501).addPoints("a", -60, 0)
        assertEquals(441, free.scores()["a"])
        assertEquals(listOf(501, 441), free.progress().map { it["a"] })
        assertEquals(501, free.resetScores().scores()["a"])
        val golf = Game(mode = "rounds", players = listOf(a), roundLimit = 2, rounds = listOf(mapOf("a" to listOf(4))))
        assertEquals(false, golf.isOver())
        assertEquals(true, golf.copy(rounds = golf.rounds + golf.rounds).isFinished())
        assertEquals(3, golf.copy(mode = "sushigo").maxRounds())
    }

    @Test fun importAddsOnlyWhatIsMissing() {
        val mine = Game("x", players = listOf(Player("A", 0, "a")), id = "1")
        val further = mine.addPoints("a", 5, 0)
        val here = AppData(listOf(mine), listOf(Template("t", mine, "t")), Settings(grid = true))
        val file = AppData(listOf(mine, further, Game("y", id = "2")), here.templates)
        val merged = here.merge(file)
        assertEquals(listOf("x", "x", "y"), merged.games.map { it.name })
        assertEquals(3, merged.games.map { it.id }.toSet().size)
        assertEquals(1, merged.templates.size)
        assertEquals(true, merged.settings.grid)
        assertEquals(merged, merged.merge(file))
        assertEquals(merged, merged.merge(Store.decode(kotlinx.serialization.json.Json.encodeToString(merged))))
    }

    @Test fun importedGamesAreChecked() {
        val a = Player("A", 0, "a")
        fun rounds(mode: String, vararg v: Int) = Game(mode = mode, players = listOf(a), rounds = listOf(mapOf("a" to v.toList())))
        assertEquals(true, rounds("skullking", 1, 1, 0, 0, 0, 0, 0, 0, 0, 0).isValid())
        assertEquals(false, rounds("skullking", 1, 1).isValid()) // a field is missing
        assertEquals(false, rounds("skullking", 5, 1, 0, 0, 0, 0, 0, 0, 0, 0).isValid()) // only one trick in round 1
        assertEquals(false, rounds("tarot", 1, 0, 9, 1, 51, 0, 0, 0).isValid()) // unknown contract
        assertEquals(false, rounds("unknown", 1).isValid())
        assertEquals(false, Game(players = listOf(a, a.copy(id = "b"))).isValid()) // same color twice
        assertEquals(false, Game(id = "a/b").isValid())
    }

    @Test fun roundBeingEnteredCountsInWhatIsShown() {
        val g = Game(mode = "odin", players = listOf(Player("A", 0, "a")), draft = mapOf("a" to listOf(3)), target = 15)
        assertEquals(3, g.live().scores()["a"])
        assertEquals(0, g.scores()["a"])
        val over = g.copy(rounds = listOf(mapOf("a" to listOf(15))))
        assertEquals(over, over.live())
    }

    @Test fun roundBeingEntered() {
        val g = Game(mode = "odin", players = listOf(Player("A", 0, "a"), Player("B", 1, "b")), draft = mapOf("a" to listOf(3), "gone" to listOf(9)))
        assertEquals(mapOf("a" to listOf(3), "b" to listOf(0)), g.nextRound())
        assertEquals(emptySet<String>(), mostMaki(mapOf("a" to listOf(0), "b" to listOf(0))))
        assertEquals(setOf("a", "b"), mostMaki(mapOf("a" to listOf(4), "b" to listOf(4), "c" to listOf(1))))
    }

    @Test fun odinAndPiliPili() {
        assertEquals(mapOf("a" to 0, "b" to 4), points("odin", mapOf("a" to listOf(0), "b" to listOf(4))))
        val first = mapOf("a" to listOf(1, 3, 0), "b" to listOf(2, 2, 0), "c" to listOf(4, 3, 1))
        assertEquals(mapOf("a" to 2, "b" to 0, "c" to 2), points("pilipili", first))
        // missions discard pilis, never below zero
        val second = mapOf("a" to listOf(1, 1, -1), "b" to listOf(2, 2, -2), "c" to listOf(3, 3, -3))
        assertEquals(mapOf("a" to -1, "b" to 0, "c" to -2), points("pilipili", first, second))
        // tricks after a discard limited to zero count in full
        val third = mapOf("a" to listOf(0, 0, 0), "b" to listOf(0, 1, 0), "c" to listOf(0, 2, 0))
        assertEquals(mapOf("a" to 0, "b" to 1, "c" to 2), points("pilipili", first, second, third))
    }

    private fun deal(a: List<Int>, b: List<Int>): Round = mapOf("a" to a, "b" to b)

    @Test fun belote() {
        // taker, taker's card points, belote, capot, declarations
        fun score(vararg r: Round) = points("belote", *r)
        assertEquals(mapOf("a" to 100, "b" to 82), score(deal(listOf(1, 100, 0, 0, 0), listOf(0, 100, 1, 0, 0))))
        // the belote saves the contract
        assertEquals(mapOf("a" to 95, "b" to 87), score(deal(listOf(1, 75, 1, 0, 0), listOf(0, 75, 0, 0, 0))))
        // contract lost: the defense takes everything but the belote
        assertEquals(mapOf("a" to 20, "b" to 212), score(deal(listOf(1, 40, 1, 0, 20), listOf(0, 40, 0, 0, 30))))
        assertEquals(mapOf("a" to 252, "b" to 20), score(deal(listOf(1, 0, 0, 1, 0), listOf(0, 0, 1, 0, 50))))
        assertEquals(mapOf("a" to 0, "b" to 252), score(deal(listOf(1, 0, 0, 0, 0), listOf(0, 0, 0, 1, 0))))
        // even with more declarations, a taker without any trick loses
        assertEquals(mapOf("a" to 0, "b" to 552), score(deal(listOf(1, 0, 0, 0, 300), listOf(0, 0, 0, 1, 0))))
    }

    @Test fun beloteTieIsHeldForTheNextDeal() {
        val tie = deal(listOf(1, 81, 0, 0, 0), listOf(0, 81, 0, 0, 0))
        val won = deal(listOf(1, 100, 0, 0, 0), listOf(0, 100, 0, 0, 0))
        val lost = deal(listOf(1, 60, 0, 0, 0), listOf(0, 60, 0, 0, 0))
        assertEquals(mapOf("a" to 0, "b" to 81), points("belote", tie))
        assertEquals(mapOf("a" to 181, "b" to 62), points("belote", tie, won))
        assertEquals(mapOf("a" to 0, "b" to 324), points("belote", tie, tie, lost))
        assertEquals(mapOf("a" to 100, "b" to 62), points("belote", tie, won, won))
    }

    /** taker "a", partner, contract, bouts, points, petit, handful, slam */
    private fun tarot(players: Int, partner: String?, vararg shared: Int): Map<String, Int> =
        points("tarot", ('a'..'e').take(players).map { "$it" }.associateWith { id ->
            listOf(if (id == "a") 1 else 0, if (id == partner) 1 else 0) + shared.toList()
        })

    @Test fun tarot() {
        // garde, 2 bouts, 49 points, petit au bout, single handful: (25 + 8 + 10) x 2 + 20 = 106
        assertEquals(mapOf("a" to 318, "b" to -106, "c" to -106, "d" to -106), tarot(4, null, 1, 2, 49, 1, 1, 0))
        // lost by 5, petit for the taker, handful for the defense: -(25 + 5) + 10 - 20 = -40
        assertEquals(mapOf("a" to -80, "b" to 40, "c" to 40), tarot(3, null, 0, 1, 46, 1, 1, 0))
        assertEquals(mapOf("a" to 50, "b" to 25, "c" to -25, "d" to -25, "e" to -25), tarot(5, "b", 0, 3, 36, 0, 0, 0))
        assertEquals(100, tarot(5, "a", 0, 3, 36, 0, 0, 0)["a"])
        assertEquals(0, tarot(5, "c", 3, 0, 91, 2, 3, 1).values.sum())
        assertEquals(3 * (60 * 6 + 400), tarot(4, null, 3, 0, 91, 0, 0, 1)["a"])
    }

    private val game = Game(players = listOf(Player("A", 0, "a"), Player("B", 1, "b")))

    @Test fun freeGameScoresAndWinner() {
        val g = game.addPoints("a", 50, 0).addPoints("b", 20, 0).addPoints("a", -10, 0)
        assertEquals(mapOf("a" to 40, "b" to 20), g.scores())
        assertEquals("a", g.leaders().single().id)
        assertEquals("b", g.copy(lowestWins = true).ordered(Order.BEST).first().id)
        assertEquals(mapOf("a" to 40, "b" to 20), g.progress().last())
        assertFalse(g.isOver())
        assertTrue(g.copy(target = 40).isOver())
    }

    @Test fun noMoreRoundOnceWon() {
        fun flip7(a: Int, b: Int) = game.copy(mode = "flip7", target = 200,
            rounds = listOf(mapOf("a" to listOf(0, 0, 0, 0, a, 0, 0), "b" to listOf(0, 0, 0, 0, b, 0, 0))))
        assertFalse(flip7(199, 50).isFinished())
        assertTrue(flip7(200, 50).isFinished())
        assertFalse(flip7(210, 210).isFinished())
        val yams = mapOf("a" to List(14) { 0 }, "b" to List(14) { 0 })
        assertTrue(game.copy(mode = "yams", rounds = listOf(yams)).isFinished())
    }

    @Test fun quickTapsAreMerged() {
        val g = game.addPoints("a", 1, 0, true).addPoints("a", 1, 1000, true)
        assertEquals(2, g.entries.single().delta)
        assertEquals(2, g.addPoints("a", 1, 9000, true).entries.size)
        assertTrue(g.addPoints("a", -2, 2000, true).entries.isEmpty())
    }

    @Test fun removedPlayerStillCountsInPlayedRounds() {
        val g = game.copy(mode = "uno", rounds = listOf(mapOf("a" to listOf(0, 1), "b" to listOf(12, 0)))).removePlayer("b")
        assertEquals(mapOf("a" to 12), g.scores())
    }

    @Test fun namesOfTheBestAndLowest() {
        val g = Game(players = "ABCD".mapIndexed { i, c -> Player("$c", i, "$c") })
        assertEquals("", g.namesAt(0)) // everybody is level
        val one = g.addPoints("B", 5, 0)
        assertEquals("B", one.namesAt(5))
        assertEquals("A +2", one.namesAt(0))
        assertEquals("B, D", one.addPoints("D", 5, 0).namesAt(5))
    }

    @Test fun rematchKeepsPlayersAndOptions() {
        val g = game.copy(target = 40).addPoints("a", 50, 0)
        assertTrue(g.rematch().id != g.id)
        assertEquals(g.copy(id = "", entries = emptyList()), g.rematch().copy(id = ""))
    }

    @Test fun usualPlayersComeFromOtherGames() {
        val old = Game(players = listOf(Player("Zoé", 1), Player("a ", 2), Player("Joueur 1", 3)), updatedAt = 1)
        val recent = Game(players = listOf(Player("zoé", 5)), updatedAt = 2)
        val teams = Game(mode = "belote", players = listOf(Player("Nous", 0)), updatedAt = 3)
        val usual = game.usualPlayers(listOf(old, recent, teams, game), listOf("Joueur 1"))
        assertEquals(listOf("zoé" to 5), usual.map { it.name to it.color })
        assertEquals(5, game.join(usual[0]).players.last().color)
        assertEquals(2, game.join(Player("Zoé", 1)).players.last().color) // taken by B
    }

    @Test fun statistics() {
        val free = game.copy(name = "Rami", target = 40)
        val won = free.addPoints("a", 50, 0)
        val lost = free.addPoints("b", 60, 0).copy(players = listOf(Player("A ", 0, "a"), Player("B", 1, "b"), Player("C", 2, "c")))
        val going = free.addPoints("a", 10, 0)
        val alone = Game("Rami", players = listOf(Player("C", 0, "c")), target = 40).addPoints("c", 70, 0)
        fun List<PlayerStats>.short() = map { listOf(it.player.key(), it.played, it.won, it.best) }
        assertEquals(listOf(listOf("a", 2, 1, 50), listOf("b", 2, 1, 60), listOf("c", 2, 0, 70)), stats(listOf(won, lost, going, alone)).short())
        // the lowest score is the best, and scores of different games are not compared
        val lowest = won.copy(lowestWins = true)
        assertEquals(listOf(listOf("b", 1, 1, 0), listOf("a", 1, 0, 50)), stats(listOf(lowest)).short())
        assertTrue(stats(listOf(won, won.copy(name = "Autre"))).all { it.best == null })
    }

    private fun Player.key() = name.trim().lowercase()

    @Test fun colorsAreUnique() = assertEquals((2 until MAX_PLAYERS).toList(), game.freeColors())
}
