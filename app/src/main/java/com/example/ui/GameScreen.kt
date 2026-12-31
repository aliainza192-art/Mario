package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.ControlInput
import com.example.game.GameMode
import com.example.game.GameRenderer.renderWorld
import com.example.game.HudSnapshot
import com.example.game.PowerState
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DangerRose
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MushroomCrimson
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.TwilightIndigo
import kotlin.math.max
import kotlin.math.min

private fun gameTileSize(width: Float, height: Float, isBossLevel: Boolean): Float {
    val normal = max(28f, height / 12.6f)
    // Boss arenas span 26 world units. Fit a wide enough view on narrow phones
    // so the player and boss remain visible together in portrait orientation.
    return if (isBossLevel) min(normal, width / 20f).coerceAtLeast(16f) else normal
}

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    onExitToMenu: () -> Unit,
    onOpenLevels: () -> Unit
) {
    val hud by viewModel.hud.collectAsStateWithLifecycle()
    // Snapshot state is read only by Canvas, invalidating drawing without recomposing the HUD.
    val frameTick = remember { mutableLongStateOf(0L) }
    val skin = viewModel.currentSkin()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Touch input states (read directly inside frame loop for zero-latency responsiveness)
    var leftHeld by remember { mutableStateOf(false) }
    var rightHeld by remember { mutableStateOf(false) }
    var jumpHeld by remember { mutableStateOf(false) }
    var downHeld by remember { mutableStateOf(false) }
    var dashHeld by remember { mutableStateOf(false) }
    var fireHeld by remember { mutableStateOf(false) }
    var pendingJumpEdge by remember { mutableStateOf(false) }

    var canvasWidthPx by remember { mutableStateOf(1080f) }
    var canvasHeightPx by remember { mutableStateOf(1400f) }

    BackHandler {
        if (hud.mode == GameMode.PLAYING) {
            viewModel.pauseGame()
        } else if (hud.mode == GameMode.PAUSED) {
            viewModel.resumeGame()
        } else {
            onOpenLevels()
        }
    }

    // Never carry touch input across pause/resume or a screen-mode transition.
    LaunchedEffect(hud.mode) {
        if (hud.mode != GameMode.PLAYING) {
            leftHeld = false
            rightHeld = false
            jumpHeld = false
            downHeld = false
            dashHeld = false
            fireHeld = false
            pendingJumpEdge = false
        }
    }

    // Lifecycle-safe pause so music and simulation never run in background
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                if (viewModel.engine.mode == GameMode.PLAYING) {
                    viewModel.pauseGame()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 60 FPS frame loop using Choreographer frame clock
    LaunchedEffect(viewModel.engine.level.levelNumber) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) lastNanos = now
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.033f)
                lastNanos = now
                val tilePx = gameTileSize(canvasWidthPx, canvasHeightPx, viewModel.engine.level.isBossLevel)
                val viewWWorld = canvasWidthPx / tilePx
                val viewHWorld = canvasHeightPx / tilePx
                val edge = pendingJumpEdge
                pendingJumpEdge = false
                viewModel.onFrame(
                    dt = dt,
                    input = ControlInput(
                        left = leftHeld,
                        right = rightHeld,
                        jumpHeld = jumpHeld,
                        jumpPressedEdge = edge,
                        down = downHeld,
                        dashPressed = dashHeld,
                        firePressed = fireHeld
                    ),
                    viewWWorld = viewWWorld,
                    viewHWorld = viewHWorld
                )
                frameTick.longValue++
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090D16))
    ) {
        val isLandscape = maxWidth > maxHeight
        val density = LocalDensity.current

        if (isLandscape) {
            // Fullscreen landscape canvas with crisp corner translucent overlays
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("game_canvas")
                ) {
                    canvasWidthPx = size.width
                    canvasHeightPx = size.height
                    // Read snapshot state in the draw phase: redraw Canvas without recomposing overlays.
                    @Suppress("UNUSED_EXPRESSION") frameTick.longValue
                    val tilePx = gameTileSize(size.width, size.height, viewModel.engine.level.isBossLevel)
                    renderWorld(viewModel.engine, skin, tilePx)
                }

                GameHudOverlay(
                    hud = hud,
                    onPause = { viewModel.pauseGame() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )

                if (hud.isBossLevel && hud.bossMaxHp > 0 && hud.bossHp > 0) {
                    BossHealthBar(
                        hud = hud,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(0.72f)
                            .padding(bottom = 112.dp)
                    )
                }

                TouchControllerBar(
                    isLandscape = true,
                    powerState = hud.powerState,
                    dashReady = hud.dashReady,
                    leftHeld = leftHeld,
                    rightHeld = rightHeld,
                    jumpHeld = jumpHeld,
                    downHeld = downHeld,
                    dashHeld = dashHeld,
                    fireHeld = fireHeld,
                    onMoveChanged = { l, r ->
                        leftHeld = l
                        rightHeld = r
                    },
                    onJumpChanged = { held ->
                        if (held && !jumpHeld) pendingJumpEdge = true
                        jumpHeld = held
                    },
                    onDownChanged = { downHeld = it },
                    onDashChanged = { dashHeld = it },
                    onFireChanged = { fireHeld = it },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                )
            }
        } else {
            // Portrait layout: crisp dedicated viewport + tactile bottom arcade deck
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("game_canvas")
                    ) {
                        canvasWidthPx = size.width
                        canvasHeightPx = size.height
                        @Suppress("UNUSED_EXPRESSION") frameTick.longValue
                        val tilePx = gameTileSize(size.width, size.height, viewModel.engine.level.isBossLevel)
                        renderWorld(viewModel.engine, skin, tilePx)
                    }

                    GameHudOverlay(
                        hud = hud,
                        onPause = { viewModel.pauseGame() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )

                    // Status toast banners (Checkpoint / Instant Respawn)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = hud.checkpointBannerTimer > 0f,
                            enter = fadeIn() + scaleIn(),
                            exit = fadeOut()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = EmeraldGlow.copy(alpha = 0.92f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Flag, contentDescription = null, tint = Color(0xFF064E3B), modifier = Modifier.size(18.dp))
                                    Text(
                                        stringResource(id = R.string.label_checkpoint_saved),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFF064E3B)
                                    )
                                }
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = hud.respawnBannerTimer > 0f && hud.checkpointBannerTimer <= 0f,
                            enter = fadeIn() + scaleIn(),
                            exit = fadeOut()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SkyCyan.copy(alpha = 0.90f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.AllInclusive, contentDescription = null, tint = TwilightIndigo, modifier = Modifier.size(18.dp))
                                    Text(
                                        stringResource(id = R.string.label_respawn),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TwilightIndigo
                                    )
                                }
                            }
                        }
                    }
                }

                // Boss health bar sits below the playfield and above the touch controls.
                if (hud.isBossLevel && hud.bossMaxHp > 0 && hud.bossHp > 0) {
                    BossHealthBar(
                        hud = hud,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                // Bottom arcade controller deck in portrait
                Surface(
                    color = Color(0xFF0F172A),
                    tonalElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                ) {
                    TouchControllerBar(
                        isLandscape = false,
                        powerState = hud.powerState,
                        dashReady = hud.dashReady,
                        leftHeld = leftHeld,
                        rightHeld = rightHeld,
                        jumpHeld = jumpHeld,
                        downHeld = downHeld,
                        dashHeld = dashHeld,
                        fireHeld = fireHeld,
                        onMoveChanged = { l, r ->
                            leftHeld = l
                            rightHeld = r
                        },
                        onJumpChanged = { held ->
                            if (held && !jumpHeld) pendingJumpEdge = true
                            jumpHeld = held
                        },
                        onDownChanged = { downHeld = it },
                        onDashChanged = { dashHeld = it },
                        onFireChanged = { fireHeld = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 18.dp, vertical = 18.dp)
                    )
                }
            }
        }

        // Pause Modal
        AnimatedVisibility(
            visible = hud.mode == GameMode.PAUSED,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut()
        ) {
            OverlayModal(
                title = stringResource(id = R.string.label_paused),
                accent = SkyCyan
            ) {
                Text(
                    text = "${stringResource(id = R.string.label_level, hud.levelNumber)} • ${hud.worldTitleFa}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFCBD5E1)
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = { viewModel.resumeGame() },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGlow, contentColor = TwilightIndigo),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("resume_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(id = R.string.action_resume), style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilledTonalButton(
                        onClick = { viewModel.restartCurrentLevel() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(id = R.string.action_restart))
                    }
                    FilledTonalButton(
                        onClick = onExitToMenu,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(id = R.string.action_home))
                    }
                }
            }
        }

        // Victory / Boss Defeated Modal
        AnimatedVisibility(
            visible = hud.mode == GameMode.LEVEL_COMPLETE || hud.mode == GameMode.ALL_CLEAR,
            enter = fadeIn() + scaleIn(initialScale = 0.88f),
            exit = fadeOut()
        ) {
            val earnedStars = max(1, hud.starsCollected + if (hud.isBossLevel) 1 else 0).coerceAtMost(3)
            val titleText = when {
                hud.mode == GameMode.ALL_CLEAR -> stringResource(id = R.string.label_all_cleared)
                hud.isBossLevel -> stringResource(id = R.string.label_boss_defeated)
                else -> stringResource(id = R.string.label_level_complete)
            }
            OverlayModal(title = titleText, accent = CoinGold) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (s in 1..3) {
                        Icon(
                            imageVector = if (s <= earnedStars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = null,
                            tint = if (s <= earnedStars) CoinGold else Color.White.copy(alpha = 0.35f),
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatBadge(label = stringResource(id = R.string.label_coins), value = "${hud.coinsThisLevel}", color = CoinGold)
                    StatBadge(label = stringResource(id = R.string.label_score), value = "${hud.score}", color = Color(0xFF7DD3FC))
                    StatBadge(label = "زمان", value = "${hud.elapsedSeconds}ث", color = EmeraldGlow)
                }
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = { viewModel.nextLevel() },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MushroomCrimson, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("next_level_button")
                ) {
                    Text(
                        text = if (hud.mode == GameMode.ALL_CLEAR) stringResource(id = R.string.action_levels) else stringResource(id = R.string.action_next_level),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilledTonalButton(
                        onClick = { viewModel.restartCurrentLevel() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(stringResource(id = R.string.action_restart))
                    }
                    FilledTonalButton(
                        onClick = onOpenLevels,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(stringResource(id = R.string.action_levels))
                    }
                }
            }
        }
    }
}

@Composable
private fun GameHudOverlay(
    hud: HudSnapshot,
    onPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left group: Pause + Level badge
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = CircleShape,
                    color = TwilightIndigo.copy(alpha = 0.72f),
                    modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                ) {
                    IconButton(onClick = onPause, modifier = Modifier.testTag("pause_button")) {
                        Icon(Icons.Rounded.Pause, contentDescription = stringResource(id = R.string.cd_pause), tint = Color.White)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = TwilightIndigo.copy(alpha = 0.72f),
                    modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.label_level, hud.levelNumber),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                        if (hud.hasShield) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = CoinGold, modifier = Modifier.size(16.dp))
                        }
                        if (hud.powerState == PowerState.FIRE) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFFFB923C), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Right group: Coins + Stars + Infinite lives ∞ badge
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = TwilightIndigo.copy(alpha = 0.72f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = CoinGold, modifier = Modifier.size(17.dp))
                        Text("${hud.coinsThisLevel}", style = MaterialTheme.typography.labelLarge, color = CoinGold)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = TwilightIndigo.copy(alpha = 0.72f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        for (s in 1..3) {
                            Icon(
                                imageVector = if (s <= hud.starsCollected) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = null,
                                tint = if (s <= hud.starsCollected) CoinGold else Color.White.copy(alpha = 0.35f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = EmeraldGlow.copy(alpha = 0.25f),
                    modifier = Modifier.border(1.dp, EmeraldGlow.copy(alpha = 0.75f), RoundedCornerShape(50))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.AllInclusive, contentDescription = "جان بی‌نهایت", tint = Color(0xFF6EE7B7), modifier = Modifier.size(17.dp))
                    }
                }
            }
        }

        // Keep the normal level progress indicator in the top HUD.
        if (!hud.isBossLevel) {
            LinearProgressIndicator(
                progress = { hud.progressFraction },
                color = EmeraldGlow,
                trackColor = Color.White.copy(alpha = 0.22f),
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .height(5.dp)
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(50))
            )
        }

        AnimatedVisibility(
            visible = hud.combo >= 2,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = CoinGold.copy(alpha = 0.90f)
            ) {
                Text(
                    text = stringResource(id = R.string.label_combo, hud.combo),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = TwilightIndigo,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun BossHealthBar(
    hud: HudSnapshot,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF450A0A).copy(alpha = 0.92f),
        modifier = modifier
            .widthIn(max = 420.dp)
            .border(1.dp, DangerRose.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${hud.bossNameFa} • فاز ${hud.bossPhase}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFFDE68A)
                )
                Text(
                    text = "${hud.bossHp} / ${hud.bossMaxHp}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFFDA4AF)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { (hud.bossHp.toFloat() / hud.bossMaxHp.toFloat()).coerceIn(0f, 1f) },
                color = DangerRose,
                trackColor = Color.Black.copy(alpha = 0.4f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )
        }
    }
}

@Composable
private fun TouchControllerBar(
    isLandscape: Boolean,
    powerState: PowerState,
    dashReady: Boolean,
    leftHeld: Boolean,
    rightHeld: Boolean,
    jumpHeld: Boolean,
    downHeld: Boolean,
    dashHeld: Boolean,
    fireHeld: Boolean,
    onMoveChanged: (Boolean, Boolean) -> Unit,
    onJumpChanged: (Boolean) -> Unit,
    onDownChanged: (Boolean) -> Unit,
    onDashChanged: (Boolean) -> Unit,
    onFireChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    // Keep physical directional pad in LTR regardless of Persian RTL menus!
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val alphaBg = if (isLandscape) 0.56f else 0.94f
        val padSize = if (isLandscape) 66.dp else 74.dp

        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Sliding multi-touch directional pad (smooth thumb glide between Left & Right!)
            Box(
                modifier = Modifier
                    .height(padSize)
                    .width(padSize * 2.25f)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0xFF1E293B).copy(alpha = alphaBg))
                    .border(1.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(26.dp))
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.isEmpty()) break
                                    var l = false
                                    var r = false
                                    for (change in pressed) {
                                        if (change.position.x < size.width * 0.5f) l = true else r = true
                                        change.consume()
                                    }
                                    onMoveChanged(l, r)
                                }
                            } finally {
                                // Always release movement if Android cancels the touch gesture.
                                onMoveChanged(false, false)
                            }
                        }
                    }
                    .testTag("dpad_move")
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(if (leftHeld) SkyCyan.copy(alpha = 0.34f) else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(id = R.string.cd_move_left),
                            tint = if (leftHeld) Color.White else Color(0xFFCBD5E1),
                            modifier = Modifier.size(38.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight(0.6f)
                            .align(Alignment.CenterVertically)
                            .background(Color.White.copy(alpha = 0.14f))
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(if (rightHeld) SkyCyan.copy(alpha = 0.34f) else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(id = R.string.cd_move_right),
                            tint = if (rightHeld) Color.White else Color(0xFFCBD5E1),
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
            }

            // Action cluster: Fire, Dash, Down and big Jump buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (powerState == PowerState.FIRE) {
                    HoldActionButton(
                        icon = Icons.Rounded.LocalFireDepartment,
                        contentDescription = stringResource(id = R.string.cd_fire),
                        sizeDp = if (isLandscape) 56.dp else 60.dp,
                        baseColor = Color(0xFFEA580C).copy(alpha = alphaBg),
                        activeColor = Color(0xFFFB923C),
                        pressed = fireHeld,
                        onPressedChange = onFireChanged,
                        testTag = "fire_button"
                    )
                }

                HoldActionButton(
                    icon = Icons.Rounded.Bolt,
                    contentDescription = stringResource(id = R.string.cd_dash),
                    sizeDp = if (isLandscape) 56.dp else 60.dp,
                    baseColor = (if (dashReady) Color(0xFF0284C7) else Color(0xFF334155)).copy(alpha = alphaBg),
                    activeColor = SkyCyan,
                    pressed = dashHeld,
                    onPressedChange = onDashChanged,
                    testTag = "dash_button"
                )

                HoldActionButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Move down",
                    sizeDp = if (isLandscape) 48.dp else 54.dp,
                    baseColor = Color(0xFF0F766E).copy(alpha = alphaBg),
                    activeColor = Color(0xFF2DD4BF),
                    pressed = downHeld,
                    onPressedChange = onDownChanged,
                    testTag = "down_button"
                )

                HoldActionButton(
                    icon = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = stringResource(id = R.string.cd_jump),
                    sizeDp = padSize,
                    baseColor = MushroomCrimson.copy(alpha = if (isLandscape) 0.72f else 0.96f),
                    activeColor = Color(0xFFFB7185),
                    pressed = jumpHeld,
                    onPressedChange = onJumpChanged,
                    testTag = "jump_button"
                )
            }
        }
    }
}

@Composable
private fun HoldActionButton(
    icon: ImageVector,
    contentDescription: String,
    sizeDp: Dp,
    baseColor: Color,
    activeColor: Color,
    pressed: Boolean,
    onPressedChange: (Boolean) -> Unit,
    testTag: String
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(if (pressed) activeColor else baseColor)
            .border(2.dp, Color.White.copy(alpha = if (pressed) 0.75f else 0.25f), CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val anyPressed = event.changes.any { it.pressed }
                            event.changes.forEach { it.consume() }
                            onPressedChange(anyPressed)
                            if (!anyPressed) break
                        }
                    } finally {
                        // Prevent stuck jump/dash/fire buttons after interrupted gestures.
                        onPressedChange(false)
                    }
                }
            }
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(sizeDp * 0.50f)
        )
    }
}

@Composable
private fun OverlayModal(
    title: String,
    accent: Color,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF1E293B),
            tonalElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .padding(horizontal = 24.dp)
                .border(2.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(28.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    fontFamily = DisplayFontFamily,
                    fontSize = 34.sp,
                    color = accent
                )
                Spacer(modifier = Modifier.height(10.dp))
                content()
            }
        }
    }
}

@Composable
private fun StatBadge(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFCBD5E1)
        )
    }
}
