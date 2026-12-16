package kr.solo.yacht

import kotlinx.coroutines.delay

const val FRAMES = 15
const val STEP_MS = 80L

// frame 번호는 Game에서 관리한다. 재개하면 남은 단계만 실행한다.
suspend fun rollLoop(
    current: () -> Game,
    update: (Game) -> Unit,
    log: (String) -> Unit,
    stepMs: Long = STEP_MS
) {
    log("START frame=${current().frame} rolls=${current().rolls}")
    var completed = false
    try {
        while (current().rolling && !current().paused) {
            delay(stepMs)
            val before = current()
            if (before.paused || !before.rolling) break
            val after = before.advance(FRAMES)
            update(after)
            log("TICK frame=${before.frame + 1} rolls=${after.rolls}")
            if (!after.rolling) {
                completed = true
                break
            }
        }
    } finally {
        log(if (completed) "END dice=${current().dice}" else "CANCEL frame=${current().frame}")
    }
}
