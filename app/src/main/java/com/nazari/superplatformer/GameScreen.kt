package com.nazari.superplatformer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun GameScreen() {
    val game = remember { GameEngine() }
    var frame by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            val now = withFrameNanos { it }
            if (last != 0L) game.update((now - last) / 1_000_000_000f, 900f)
            last = now
            frame++
        }
    }
    Box(Modifier.fillMaxSize().background(Color(0xFF101A32))) {
        Canvas(Modifier.fillMaxSize()) {
            val scale = size.width / 900f
            val viewW = size.width / scale
            val viewH = size.height / scale
            drawContext.transform.scale(scale, scale, Offset.Zero)
            drawRect(Brush.verticalGradient(listOf(Color(0xFF4D9FE8), Color(0xFFB7E8F7))), size = Size(viewW, viewH))
            for (i in 0..7) {
                val x = i * 170f - (game.cameraX * 0.22f % 170f)
                drawCircle(Color(0xFF75C58A), 110f, Offset(x + 70f, viewH - 20f))
            }
            for (i in 0..5) {
                val x = i * 210f - (game.cameraX * 0.12f % 210f)
                val cy = 90f + (i % 2) * 35f
                drawCircle(Color.White.copy(alpha = 0.8f), 25f, Offset(x + 45f, cy))
                drawCircle(Color.White.copy(alpha = 0.8f), 34f, Offset(x + 72f, cy - 7f))
                drawCircle(Color.White.copy(alpha = 0.8f), 24f, Offset(x + 102f, cy + 4f))
            }
            game.platforms.forEach { p ->
                val x = p.x - game.cameraX
                if (x + p.width > -10f && x < viewW + 10f) {
                    drawRoundRect(Color(0xFF8A4F2A), Offset(x, p.y), Size(p.width, p.height), CornerRadius(7f))
                    drawRoundRect(Color(0xFF55B947), Offset(x, p.y), Size(p.width, 10f), CornerRadius(5f))
                }
            }
            game.collectibles.filter { !it.taken }.forEach { coin ->
                drawCircle(Color(0xFFFFD34E), 12f, Offset(coin.x - game.cameraX, coin.y))
                drawCircle(Color(0xFFFFF0A6), 7f, Offset(coin.x - game.cameraX, coin.y), style = Stroke(2f))
            }
            game.enemies.forEach { enemy ->
                val ex = enemy.x - game.cameraX
                drawRoundRect(Color(0xFF9B3D32), Offset(ex, enemy.y), Size(42f, 38f), CornerRadius(12f))
                drawCircle(Color.White, 5f, Offset(ex + 12f, enemy.y + 13f))
                drawCircle(Color.White, 5f, Offset(ex + 29f, enemy.y + 13f))
                drawCircle(Color.Black, 2.5f, Offset(ex + 13f, enemy.y + 14f))
                drawCircle(Color.Black, 2.5f, Offset(ex + 30f, enemy.y + 14f))
            }
            val px = game.playerX - game.cameraX
            if (!game.isInvulnerable() || frame % 8 < 4) {
                drawRoundRect(Color(0xFFDC3D3D), Offset(px + 5f, game.playerY), Size(32f, 22f), CornerRadius(8f))
                drawRoundRect(Color(0xFFFFD6A5), Offset(px + 7f, game.playerY + 18f), Size(28f, 23f), CornerRadius(8f))
                drawRoundRect(Color(0xFF3155A4), Offset(px + 6f, game.playerY + 38f), Size(30f, 16f), CornerRadius(5f))
                drawCircle(Color.White, 3f, Offset(px + 25f, game.playerY + 27f))
            }
            val flagX = 3500f - game.cameraX
            drawLine(Color(0xFF493A2B), Offset(flagX, 270f), Offset(flagX, 450f), 6f)
            drawRect(Color(0xFFFFD34E), Offset(flagX + 4f, 270f), Size(58f, 34f))
        }
        Row(Modifier.align(Alignment.TopStart).fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("WORLD  ${game.level}/5", color = Color.White, fontSize = 17.sp)
            Text("🪙 ${game.coins}     ♥ ${game.lives}", color = Color.White, fontSize = 17.sp)
        }
        Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HoldButton("◀", { game.controls.left = true }, { game.controls.left = false })
                HoldButton("▶", { game.controls.right = true }, { game.controls.right = false })
            }
            HoldButton("JUMP", { game.controls.jump = true }, { game.controls.jump = false }, wide = true)
        }
        if (game.finished || game.gameOver) {
            Column(Modifier.align(Alignment.Center).background(Color(0xEE14213D), CircleShape).padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (game.finished) "LEVEL COMPLETE!" else "GAME OVER", color = Color.White, fontSize = 26.sp)
                Spacer(Modifier.height(12.dp))
                Button(onClick = { if (game.finished) game.nextLevel() else game.restart() }) {
                    Text(if (game.finished && game.level < 5) "NEXT WORLD" else "PLAY AGAIN")
                }
            }
        }
    }
}

@Composable
private fun HoldButton(label: String, onDown: () -> Unit, onUp: () -> Unit, wide: Boolean = false) {
    Box(Modifier.width(if (wide) 112.dp else 66.dp).height(66.dp)
        .pointerInput(label) {
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown()
                    onDown()
                    waitForUpOrCancellation()
                    onUp()
                }
            }
        }.background(Color(0xCC17294A), CircleShape), contentAlignment = Alignment.Center) {
        Text(label, color = Color.White, fontSize = if (wide) 17.sp else 28.sp)
    }
}
