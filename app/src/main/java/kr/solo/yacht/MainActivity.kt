package kr.solo.yacht

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

private const val TAG = "YachtRoll"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 게임 배경은 기기의 화면 모드와 무관하게 항상 어둡다.
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val prefs = getSharedPreferences("records", MODE_PRIVATE)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Mint, onPrimary = Ink, surface = Panel,
                onSurface = Color.White, onSurfaceVariant = Muted
            )) {
                YachtApp(prefs.getInt("best", 0)) { score ->
                    prefs.edit().putInt("best", score).apply()
                }
            }
        }
    }
}

@Composable
private fun YachtApp(savedBest: Int, saveBest: (Int) -> Unit) {
    var game by rememberSaveable { mutableStateOf(Game()) }
    var best by rememberSaveable { mutableIntStateOf(savedBest) }
    var previousBest by rememberSaveable { mutableIntStateOf(savedBest) }
    var selection by rememberSaveable { mutableStateOf<Slot?>(null) }
    var help by rememberSaveable { mutableStateOf(false) }
    var result by rememberSaveable { mutableStateOf(false) }
    var reset by rememberSaveable { mutableStateOf(false) }

    fun pause(reason: String) {
        if (game.paused || game.over || game == Game()) return
        Log.d(TAG, "PAUSE reason=$reason frame=${game.frame}")
        selection = null
        game = game.copy(paused = true)
    }

    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) pause("background")
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    // frame은 키에서 제외한다. 한 번 굴리는 동안 같은 코루틴을 유지한다.
    if (game.rolling && !game.paused) {
        LaunchedEffect(game.scores.size, game.rolls) {
            rollLoop({ game }, { game = it }, { Log.d(TAG, it) })
        }
    }

    fun newGame() {
        previousBest = best
        game = Game()
        result = false
        reset = false
    }

    BackHandler(enabled = game != Game() && !game.over && !game.paused && !help && selection == null) {
        pause("back")
    }
    Board(game, best,
        onPause = { pause("button") },
        onHelp = { help = true },
        onDie = { game = game.hold(it) },
        onRoll = { if (game.over) result = true else game = game.startRoll() },
        onSlot = { if (game.canScore && it !in game.scores) selection = it }
    )

    val slot = selection
    when {
        reset -> Prompt("새로 시작할까요?", "이번 판의 점수와 주사위가 초기화됩니다. 최고 기록은 유지됩니다.",
            "새로 시작", { newGame() }, "돌아가기", { reset = false })
        help -> Prompt("게임 방법", helpText, "확인", { help = false })
        game.paused -> Prompt("일시정지", "현재 ${game.total}점  ·  ${game.scores.size + 1} / 12 라운드\n이어서 같은 주사위로 진행해요.",
            "계속하기", {
                Log.d(TAG, "RESUME frame=${game.frame}")
                game = game.copy(paused = false)
            }, "처음부터", { reset = true }, dismiss = {})
        result -> Prompt(if (game.total > previousBest) "최고 기록 달성!" else "한 판 완료!",
            "최종 점수   ${game.total}점\n숫자 합계   ${game.upper}점   ·   보너스   ${game.bonus}점\n조합 합계   ${game.total - game.upper - game.bonus}점\n이전 최고   ${previousBest}점",
            "다시 도전", { newGame() }, "점수판 보기", { result = false })
        slot != null -> {
            val score = slot.points(game.dice)
            Prompt("${slot.label}  ·  ${score}점",
                slot.rule + if (score == 0) "\n\n0점을 기록하면 이 칸은 다시 쓸 수 없어요." else "\n\n이 점수를 기록할까요?",
                "기록하기", {
                    game = game.record(slot)
                    selection = null
                    if (game.over) {
                        if (game.total > best) {
                            best = game.total
                            saveBest(best)
                        }
                        result = true
                    }
                }, "취소", { selection = null })
        }
    }
}

private val helpText = """
    한 판은 12라운드예요. 한 라운드에 최대 3번까지 굴릴 수 있어요.

    주사위를 눌러 고정하고 다시 누르면 풀려요. 원하는 칸을 눌러 점수를 기록하면 다음 라운드가 시작돼요. 각 칸은 한 번만 쓸 수 있어요.

    숫자 1~6의 합계가 63점 이상이면 보너스 35점을 받아요.

""".trimIndent() + "\n" + Slot.entries.drop(6).joinToString("\n") { "${it.label} · ${it.rule}" }
