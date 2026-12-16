package kr.solo.yacht

import java.io.Serializable

enum class Slot(val label: String, val rule: String) {
    ONES("1", "1의 합"), TWOS("2", "2의 합"),
    THREES("3", "3의 합"), FOURS("4", "4의 합"),
    FIVES("5", "5의 합"), SIXES("6", "6의 합"),
    TRIPLE("트리플", "같은 눈 3개 이상이면 모든 눈의 합"),
    FOUR("포카드", "같은 눈 4개 이상이면 모든 눈의 합"),
    FULL("풀하우스", "두 종류의 눈이 3개와 2개면 모든 눈의 합"),
    SMALL("스몰 스트레이트", "연속한 눈 4개 이상이면 15점"),
    LARGE("라지 스트레이트", "연속한 눈 5개면 30점"),
    YATZY("YATZY", "같은 눈 5개면 50점");

    val face get() = (ordinal + 1).takeIf { it <= 6 }

    fun points(dice: List<Int>): Int {
        face?.let { value -> return dice.count { it == value } * value }
        val counts = dice.groupingBy { it }.eachCount().values
        fun runOf(length: Int) = (1..7 - length).any { start ->
            (start until start + length).all { it in dice }
        }
        return when (this) {
            TRIPLE -> if (counts.any { it >= 3 }) dice.sum() else 0
            FOUR -> if (counts.any { it >= 4 }) dice.sum() else 0
            FULL -> if (3 in counts && 2 in counts) dice.sum() else 0
            SMALL -> if (runOf(4)) 15 else 0
            LARGE -> if (runOf(5)) 30 else 0
            YATZY -> if (5 in counts) 50 else 0
            else -> error("숫자 항목은 위에서 계산")
        }
    }
}

// dice는 확정된 눈, target은 굴리기가 시작될 때 한 번만 뽑는 결과다.
data class Game(
    val dice: List<Int> = listOf(1, 2, 3, 4, 5),
    val held: Set<Int> = emptySet(),
    val scores: Map<Slot, Int> = emptyMap(),
    val rolls: Int = 0,
    val target: List<Int>? = null,
    val frame: Int = 0,
    val paused: Boolean = false
) : Serializable {
    val over get() = scores.size == Slot.entries.size
    val rolling get() = target != null
    val ready get() = !paused && !rolling && !over
    val canRoll get() = ready && rolls < 3 && held.size < 5
    val canScore get() = ready && rolls > 0
    val upper get() = scores.filterKeys { it.face != null }.values.sum()
    val bonus get() = if (upper >= 63) 35 else 0
    val total get() = scores.values.sum() + bonus

    // 초기값 1~5가 스트레이트로 보이지 않도록 첫 굴림 전에는 눈을 숨긴다.
    fun visibleDie(index: Int): Int? = when {
        rolls == 0 -> null
        rolling && index !in held -> (frame * 5 + index * 3 + index / 2) % 6 + 1
        else -> dice[index]
    }

    // 마지막 굴림 후에도 기존 고정은 해제할 수 있다. 굴림 횟수는 바뀌지 않는다.
    fun canToggleHold(index: Int) =
        canScore && index in dice.indices && (rolls < 3 || index in held)

    fun hold(index: Int): Game {
        if (!canToggleHold(index)) return this
        return copy(held = if (index in held) held - index else held + index)
    }

    fun startRoll(draw: () -> Int = { (1..6).random() }): Game {
        if (!canRoll) return this
        val result = dice.mapIndexed { i, old -> if (i in held) old else draw() }
        return copy(target = result, rolls = rolls + 1, frame = 0)
    }

    fun advance(frames: Int): Game {
        if (paused || target == null) return this
        return if (frame + 1 < frames) copy(frame = frame + 1)
        else copy(dice = target, target = null, frame = 0)
    }

    fun record(slot: Slot): Game {
        if (!canScore || slot in scores) return this
        return Game(scores = scores + (slot to slot.points(dice)))
    }
}
