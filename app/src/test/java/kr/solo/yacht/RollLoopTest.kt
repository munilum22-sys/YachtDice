package kr.solo.yacht

import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RollLoopTest {
    @Test fun pauseAndResume() = runTest {
        var game = Game().startRoll { 4 }
        val lines = mutableListOf<String>()
        fun start() = launch {
            rollLoop({ game }, { game = it }, {
                lines += it
                println("t=$currentTime $it")
            })
        }
        val job = start()
        advanceTimeBy(410)
        game = game.copy(paused = true)
        job.cancelAndJoin()
        val frozen = game
        assertEquals(5, frozen.frame)
        advanceTimeBy(2000)
        assertEquals(frozen, game)
        assertTrue(lines.last().startsWith("CANCEL"))
        println("t=$currentTime paused frame=${game.frame} rolls=${game.rolls}")
        game = game.copy(paused = false)
        start().join()
        assertEquals(1, game.rolls)
        assertEquals(List(5) { 4 }, game.dice)
        assertEquals(15, lines.count { it.startsWith("TICK") })
        assertTrue(lines.last().startsWith("END"))
    }

    @Test fun compareDelays() = runTest {
        for (step in listOf(40L, STEP_MS, 120L)) {
            var game = Game().startRoll { 5 }
            val start = currentTime
            var ticks = 0
            rollLoop({ game }, { game = it }, { if (it.startsWith("TICK")) ticks++ }, step)
            val elapsed = currentTime - start
            println("delay=$step ticks=$ticks virtualMs=$elapsed dice=${game.dice}")
            assertEquals(FRAMES * step, elapsed)
            assertEquals(FRAMES, ticks)
            assertEquals(List(5) { 5 }, game.dice)
        }
    }

    @Test fun compareCancellationOnExit() = runTest {
        for (cancel in listOf(false, true)) {
            var game = Game().startRoll { 2 }
            var ticks = 0
            val job = launch {
                rollLoop({ game }, { game = it }, { if (it.startsWith("TICK")) ticks++ })
            }
            advanceTimeBy(410)
            val atExit = ticks
            if (cancel) job.cancelAndJoin()
            advanceUntilIdle()
            println("cancel=$cancel ticksAtExit=$atExit extraTicks=${ticks - atExit} finished=${!game.rolling}")
            assertEquals(if (cancel) 0 else 10, ticks - atExit)
        }
    }
}
