package kr.solo.yacht

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight.Companion.Bold
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

val Ink = Color(0xFF091725)
val Panel = Color(0xFF162B3D)
val Mint = Color(0xFF60E6BE)
val Muted = Color(0xFFB4C6D6)
private val Gold = Color(0xFFFFCB69)
private val Paper = Color(0xFFF6F9FF)
private val tile = RoundedCornerShape(13.dp)

@Composable
fun Board(
    game: Game, best: Int, onPause: () -> Unit, onHelp: () -> Unit,
    onDie: (Int) -> Unit, onRoll: () -> Unit, onSlot: (Slot) -> Unit
) {
    Box(Modifier.fillMaxSize().background(Ink).safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("요트 다이스", Modifier.weight(1f), color = Paper, fontSize = 23.sp, fontWeight = Bold)
                TextButton(onClick = onHelp, enabled = !game.rolling) { Text("게임 방법") }
                TextButton(onClick = onPause, enabled = !game.over && game != Game()) { Text("일시정지") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Stat("라운드", "${minOf(12, game.scores.size + 1)} / 12", Paper)
                Stat("내 점수", "${game.total}점", Mint)
                Stat("최고 기록", "${best}점", Gold)
            }
            Column(Modifier.fillMaxWidth().background(
                Brush.linearGradient(listOf(Color(0xFF145458), Color(0xFF123341))),
                RoundedCornerShape(22.dp)).padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(5) { i ->
                        val fixed = i in game.held
                        val moving = game.rolling && !fixed
                        val value = game.visibleDie(i)
                        val blank = value == null
                        val label = if (blank) "굴리기 전" else "${value}점 " + if (fixed) "고정" else "자유"
                        Column(Modifier.weight(1f).clip(tile)
                            .clickable(
                                enabled = game.canToggleHold(i),
                                onClickLabel = if (fixed) "고정 해제" else "고정"
                            ) { onDie(i) }
                            .semantics { contentDescription = "${i + 1}번 주사위 $label" },
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            val tilt = if (!moving) 0f else if ((game.frame + i) % 2 == 0) 9f else -9f
                            val dieSize = Modifier.fillMaxWidth().aspectRatio(1f).padding(2.dp).rotate(tilt)
                            if (value == null) {
                                Box(dieSize.background(Color(0xFF285861), tile)
                                    .border(1.dp, Color(0xFF528089), tile), contentAlignment = Alignment.Center) {
                                    Text("?", color = Paper, fontSize = 22.sp, fontWeight = Bold)
                                }
                            } else Pips(value, if (fixed) Gold else Paper, dieSize)
                            Text(if (fixed) "고정" else " ", color = Gold, fontSize = 12.sp, fontWeight = Bold)
                        }
                    }
                }
                val hint = when {
                    game.over -> "12개 항목을 모두 채웠어요!"
                    game.rolling -> "주사위를 굴리고 있어요"
                    game.rolls == 0 -> "주사위 5개를 굴려 보세요"
                    game.rolls == 3 && game.held.isNotEmpty() -> "금색을 눌러 고정을 풀거나 점수를 기록하세요"
                    game.rolls == 3 -> "점수판에서 기록할 칸을 고르세요"
                    game.held.size == 5 -> "고정을 풀거나 점수를 기록하세요"
                    game.held.isNotEmpty() -> "금색 주사위를 다시 누르면 고정이 풀려요"
                    else -> "주사위를 눌러 고정하거나 점수를 기록하세요"
                }
                Text(hint, color = Paper, fontSize = 13.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                Button(onClick = onRoll, enabled = game.canRoll || game.over,
                    shape = tile, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(when {
                        game.over -> "최종 결과 보기"
                        game.rolling -> "굴리는 중…"
                        game.rolls == 3 -> "굴리기 완료"
                        else -> "주사위 굴리기   ·   ${3 - game.rolls}회 남음"
                    }, fontSize = 16.sp, fontWeight = Bold)
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("점수판", Modifier.weight(1f), color = Paper, fontSize = 18.sp, fontWeight = Bold)
                Text(if (game.bonus == 35) "숫자 합 ${game.upper}   보너스 +35"
                    else "숫자 합 ${game.upper} / 63   보너스 +35",
                    color = if (game.bonus > 0) Gold else Muted, fontSize = 13.sp)
            }
            repeat(6) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (slot in listOf(Slot.entries[row], Slot.entries[row + 6])) {
                        val recorded = game.scores[slot]
                        val available = game.canScore && recorded == null
                        val points = recorded ?: if (available) slot.points(game.dice) else null
                        val bg = when {
                            recorded != null -> Color(0xFF0F202F)
                            available && points != 0 -> Color(0xFF1A393F)
                            else -> Panel
                        }
                        Row(Modifier.weight(1f).heightIn(min = 48.dp).clip(tile).background(bg)
                            .clickable(enabled = available) { onSlot(slot) }
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            slot.face?.let {
                                Pips(it, if (recorded == null) Mint else Muted, Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(slot.label, Modifier.weight(1f), fontSize = 13.sp, lineHeight = 16.sp,
                                color = if (recorded == null) Paper else Muted)
                            Text(when {
                                recorded != null -> "✓ $recorded"
                                points != null -> "+$points"
                                else -> "–"
                            }, fontWeight = Bold, fontSize = 15.sp,
                                color = if (available && points != 0) Mint else Muted)
                        }
                    }
                }
            }
            Text("+ 예상 점수     ✓ 기록한 점수", Modifier.fillMaxWidth().padding(bottom = 8.dp),
                textAlign = TextAlign.Center, fontSize = 12.sp, color = Muted)
        }
    }
}

@Composable
private fun Stat(label: String, value: String, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Muted, fontSize = 12.sp)
        Text(value, fontSize = 22.sp, fontWeight = Bold, color = accent)
    }
}

@Composable
private fun Pips(value: Int, surface: Color, modifier: Modifier) {
    Canvas(modifier.clip(RoundedCornerShape(22)).background(surface)) {
        val side = size.minDimension
        fun pip(x: Float, y: Float) = drawCircle(Ink, side * .077f, Offset(x * side, y * side))
        if (value % 2 == 1) pip(.5f, .5f)
        if (value >= 2) { pip(.25f, .25f); pip(.75f, .75f) }
        if (value >= 4) { pip(.25f, .75f); pip(.75f, .25f) }
        if (value == 6) { pip(.25f, .5f); pip(.75f, .5f) }
    }
}

@Composable
fun Prompt(
    title: String, body: String, ok: String, confirm: () -> Unit,
    cancel: String? = null, onCancel: () -> Unit = {}, dismiss: () -> Unit = if (cancel == null) confirm else onCancel
) {
    AlertDialog(onDismissRequest = dismiss, containerColor = Panel,
        title = { Text(title, fontWeight = Bold) },
        text = { Text(body, Modifier.verticalScroll(rememberScrollState()), lineHeight = 23.sp) },
        confirmButton = { Button(onClick = confirm) { Text(ok) } },
        dismissButton = { if (cancel != null) TextButton(onClick = onCancel) { Text(cancel) } })
}
