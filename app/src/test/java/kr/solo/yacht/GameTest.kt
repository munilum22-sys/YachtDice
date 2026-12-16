package kr.solo.yacht

import org.junit.Assert.*
import org.junit.Test

class GameTest {
    @Test fun hidePlaceholderBeforeEachRound() {
        val start = Game()
        assertTrue((0..4).all { start.visibleDie(it) == null })
        val rolled = start.startRoll { 4 }.advance(1)
        assertTrue((0..4).all { rolled.visibleDie(it) == 4 })
        val reroll = rolled.hold(1).startRoll { 6 }.advance(15)
        assertEquals(4, reroll.visibleDie(1))
        val next = rolled.record(Slot.FOURS)
        assertTrue((0..4).all { next.visibleDie(it) == null })
    }

    @Test fun straightIgnoresOrderAndDuplicates() {
        val hand = listOf(5, 2, 2, 3, 4)
        assertEquals(15, Slot.SMALL.points(hand))
        assertEquals(0, Slot.LARGE.points(hand))
        assertEquals(30, Slot.LARGE.points(listOf(6, 4, 3, 2, 5)))
        assertEquals(0, Slot.SMALL.points(listOf(1, 2, 3, 5, 6)))
    }

    @Test fun fullHouseRequiresTwoValues() {
        val same = List(5) { 6 }
        assertEquals(50, Slot.YATZY.points(same))
        assertEquals(30, Slot.FOUR.points(same))
        assertEquals(0, Slot.FULL.points(same))
        assertEquals(17, Slot.FULL.points(listOf(5, 1, 5, 1, 5)))
    }

    @Test fun bonusStartsAt63() {
        val upper = Slot.entries.take(6).associateWith { it.face!! * 3 }
        assertEquals(98, Game(scores = upper).total)
        assertEquals(62, Game(scores = upper + (Slot.ONES to 2)).total)
    }

    @Test fun heldDieAndRollLimit() {
        val first = Game().startRoll { 1 }.advance(1).hold(2)
        val second = first.startRoll { 4 }.advance(1)
        assertEquals(listOf(4, 4, 1, 4, 4), second.dice)
        val third = second.startRoll().advance(1)
        assertFalse(third.canRoll)
        assertEquals(third, third.startRoll())
        assertTrue(third.hold(2).held.isEmpty())
        assertFalse((0..4).fold(first.copy(held = emptySet())) { g, i -> g.hold(i) }.canRoll)
    }

    @Test fun releaseFirstHeldDieAfterLastRoll() {
        val first = Game().startRoll { 6 }.advance(1).hold(1).hold(3)
        val last = first.startRoll { 4 }.advance(1).startRoll { 2 }.advance(1)
        assertTrue(last.canToggleHold(1))
        val released = last.hold(1)
        assertEquals(setOf(3), released.held)
        assertEquals(last.dice, released.dice)
        assertEquals(3, released.rolls)
        assertFalse(released.canToggleHold(1))
        assertEquals(released, released.hold(1))
        val clear = released.hold(3)
        assertTrue(clear.held.isEmpty())
        assertFalse(clear.canRoll)
        assertEquals(clear, clear.startRoll())
        assertEquals(last.record(Slot.TRIPLE), clear.record(Slot.TRIPLE))
    }

    @Test fun releasedDieParticipatesInNextRoll() {
        val one = Game().startRoll { 1 }.advance(1)
        assertEquals(one, one.hold(0).hold(0))
        val two = one.hold(0).hold(4).startRoll { 2 }.advance(1)
        val three = two.hold(0).startRoll { 3 }.advance(1)
        assertEquals(listOf(3, 3, 3, 3, 1), three.dice)
    }

    @Test fun noReleaseWhileRollingOrPaused() {
        val first = Game().startRoll { 5 }.advance(1).hold(0)
        val busy = first.startRoll()
        val paused = first.copy(paused = true)
        assertEquals(busy, busy.hold(0))
        assertEquals(paused, paused.hold(0))
    }

    @Test fun noDoubleRollOrPrematureScore() {
        val initial = Game()
        assertEquals(initial, initial.record(Slot.ONES))
        val busy = initial.startRoll()
        assertEquals(busy, busy.startRoll())
        assertEquals(busy, busy.record(Slot.TRIPLE))
        val paused = busy.copy(paused = true)
        assertEquals(paused, paused.advance(1))
    }

    @Test fun scorecardOrderMatchesBothColumns() {
        assertEquals(
            listOf("1", "2", "3", "4", "5", "6", "트리플", "포카드", "풀하우스",
                "스몰 스트레이트", "라지 스트레이트", "YATZY"),
            Slot.entries.map { it.label }
        )
    }

    @Test fun numericThreeAndTripleScoreIndependently() {
        val hand = listOf(3, 5, 3, 6, 3)
        val first = Game(dice = hand, rolls = 1).record(Slot.THREES)
        val next = first.copy(dice = hand, rolls = 1).record(Slot.TRIPLE)
        assertEquals(9, next.upper)
        assertEquals(20, next.scores[Slot.TRIPLE])
        assertEquals(29, next.total)
    }

    @Test fun tripleRequiresAtLeastThreeMatchingDice() {
        assertEquals(0, Slot.TRIPLE.points(listOf(1, 1, 2, 2, 3)))
        assertEquals(15, Slot.TRIPLE.points(listOf(4, 4, 4, 1, 2)))
        assertEquals(16, Slot.TRIPLE.points(listOf(4, 4, 4, 2, 2)))
        assertEquals(21, Slot.TRIPLE.points(listOf(5, 5, 5, 5, 1)))
        assertEquals(30, Slot.TRIPLE.points(List(5) { 6 }))
        assertEquals(0, Slot.YATZY.points(listOf(5, 5, 5, 5, 1)))
    }

    @Test fun completeGameWithZeroScores() {
        var g = Game()
        for (slot in Slot.entries) {
            g = g.startRoll { 6 }.advance(1)
            if (slot != Slot.ONES) assertEquals(g, g.record(Slot.ONES))
            g = g.record(slot)
            assertEquals(0, g.rolls)
            assertTrue(g.held.isEmpty())
        }
        assertTrue(g.over)
        assertEquals(140, g.total)
        assertFalse(g.canRoll)
    }
}
