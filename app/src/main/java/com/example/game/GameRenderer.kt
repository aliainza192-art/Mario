package com.example.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import com.example.data.AmbientType
import com.example.data.BiomeTheme
import com.example.data.HeroSkin
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object GameRenderer {
    // ACES fitted filmic curve, evaluated in linear light and returned in sRGB.
    // This compresses bright highlights while retaining shadow and mid-tone separation.
    private fun acesFilmic(color: Color): Color {
        fun toLinear(channel: Float): Float =
            if (channel <= 0.04045f) channel / 12.92f
            else ((channel + 0.055f) / 1.055f).let { it * it * it }

        fun toSrgb(channel: Float): Float =
            if (channel <= 0.0031308f) channel * 12.92f
            else 1.055f * Math.pow(channel.toDouble(), 1.0 / 2.4).toFloat() - 0.055f

        fun curve(channel: Float): Float {
            val x = toLinear(channel).coerceAtLeast(0f) * 1.08f
            val mapped = (x * (2.51f * x + 0.03f)) /
                (x * (2.43f * x + 0.59f) + 0.14f)
            return toSrgb(mapped.coerceIn(0f, 1f)).coerceIn(0f, 1f)
        }

        return Color(curve(color.red), curve(color.green), curve(color.blue), color.alpha)
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    fun DrawScope.renderWorld(
        engine: GameEngine,
        skin: HeroSkin,
        tilePx: Float
    ) {
        val level = engine.level
        val biome = level.biome
        val t = engine.worldTime
        val (shakeX, shakeY) = engine.shakeOffset()
        val camX = engine.cameraX + shakeX
        val camY = engine.cameraY + shakeY
        val viewW = size.width
        val viewH = size.height

        drawSkyAndParallax(biome, camX, t, viewW, viewH)
        drawAmbientParticles(biome, t, camX, viewW, viewH)

        // Transform world space into screen space
        withTransform({
            translate(left = -camX * tilePx, top = -camY * tilePx)
        }) {
            val minVisX = camX - 2.5f
            val maxVisX = camX + viewW / tilePx + 2.5f
            val minVisY = camY - 2.5f
            val maxVisY = camY + viewH / tilePx + 2.5f
            fun outsideView(x: Float, y: Float, w: Float, h: Float): Boolean =
                x + w < minVisX || x > maxVisX || y + h < minVisY || y > maxVisY

            // Background Goal Portal Castle (drawn behind player)
            if (!outsideView(level.goal.x, level.goal.y, 2.2f, 3.2f)) {
                drawGoalPortal(level.goal, biome, t, tilePx)
            }

            // Checkpoints
            for (cp in level.checkpoints) {
                if (cp.x < minVisX || cp.x > maxVisX || cp.y < minVisY || cp.y > maxVisY) continue
                drawCheckpoint(cp, t, tilePx)
            }

            // Platforms (solid ground, stone, crumbling, moving, bricks, question blocks, pipes)
            for (plat in level.platforms) {
                if (plat.broken) continue
                if (outsideView(plat.x, plat.y, plat.w, plat.h)) continue
                drawPlatform(plat, biome, t, tilePx)
            }

            // Spikes
            for (sp in level.spikes) {
                if (sp.x + sp.w < minVisX || sp.x > maxVisX || sp.y + sp.h < minVisY || sp.y > maxVisY) continue
                drawSpikes(sp, biome, tilePx)
            }

            // Springs
            for (sr in level.springs) {
                if (sr.x + sr.w < minVisX || sr.x > maxVisX || sr.y + sr.h < minVisY || sr.y > maxVisY) continue
                drawSpring(sr, tilePx)
            }

            // Coins
            for (c in level.coins) {
                if (c.collected || outsideView(c.x - 0.5f, c.y - 0.5f, 1f, 1f)) continue
                drawCoin(c, t, tilePx)
            }

            // Stars
            for (s in level.stars) {
                if (s.collected || outsideView(s.x - 0.6f, s.y - 0.6f, 1.2f, 1.2f)) continue
                drawStarPickup(s, t, tilePx)
            }

            // PowerUps
            for (pu in level.powerUps) {
                if (pu.collected || outsideView(pu.x - 0.6f, pu.y - 0.6f, 1.2f, 1.2f)) continue
                drawPowerUp(pu, t, tilePx)
            }

            // Enemies
            for (e in level.enemies) {
                if (!e.alive || outsideView(e.x, e.y, e.w, e.h)) continue
                drawEnemy(e, biome, t, tilePx)
            }

            // Boss
            level.boss?.let { boss ->
                if (!boss.defeated && !outsideView(boss.x, boss.y, boss.w, boss.h)) {
                    drawBoss(boss, biome, t, tilePx)
                }
            }

            // Dash afterimages
            for (a in engine.afterImages) {
                if (outsideView(a.x, a.y, a.w, a.h)) continue
                val alpha = (a.life / a.maxLife).coerceIn(0f, 1f) * 0.42f
                drawRoundRect(
                    color = skin.auraColor.copy(alpha = alpha),
                    topLeft = Offset(a.x * tilePx, a.y * tilePx),
                    size = Size(a.w * tilePx, a.h * tilePx),
                    cornerRadius = CornerRadius(tilePx * 0.35f)
                )
            }

            // Hero Player
            drawHero(engine.player, skin, t, tilePx)

            // Projectiles
            for (proj in engine.projectiles) {
                if (outsideView(proj.x - proj.radius, proj.y - proj.radius, proj.radius * 2f, proj.radius * 2f)) continue
                drawProjectile(proj, t, tilePx)
            }

            // Particles
            for (p in engine.particles) {
                if (p.x < minVisX || p.x > maxVisX || p.y < minVisY || p.y > maxVisY) continue
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = p.size * tilePx * (0.4f + alpha * 0.6f),
                    center = Offset(p.x * tilePx, p.y * tilePx)
                )
            }

            // Floating labels
            for (l in engine.labels) {
                if (l.x < minVisX || l.x > maxVisX || l.y < minVisY || l.y > maxVisY) continue
                val alpha = (l.life / l.maxLife).coerceIn(0f, 1f)
                labelPaint.textSize = tilePx * 0.42f
                val argb = android.graphics.Color.argb(
                    (alpha * 255).toInt(),
                    (l.color.red * 255).toInt(),
                    (l.color.green * 255).toInt(),
                    (l.color.blue * 255).toInt()
                )
                labelPaint.color = android.graphics.Color.argb((alpha * 210).toInt(), 10, 15, 30)
                drawContext.canvas.nativeCanvas.drawText(
                    l.text,
                    l.x * tilePx + 2f,
                    l.y * tilePx + 2f,
                    labelPaint
                )
                labelPaint.color = argb
                drawContext.canvas.nativeCanvas.drawText(
                    l.text,
                    l.x * tilePx,
                    l.y * tilePx,
                    labelPaint
                )
            }
        }

        // Subtle atmospheric vignette for modern cinematic polish
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.15f)),
                center = Offset(viewW * 0.5f, viewH * 0.48f),
                radius = maxOf(viewW, viewH) * 0.78f
            )
        )
    }

    private fun DrawScope.drawSkyAndParallax(
        biome: BiomeTheme,
        camX: Float,
        t: Float,
        viewW: Float,
        viewH: Float
    ) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(acesFilmic(biome.skyTop), acesFilmic(biome.skyMid), acesFilmic(biome.skyBottom)),
                startY = 0f,
                endY = viewH
            )
        )

        // Glowing sun / moon halo
        val sunCenter = Offset(viewW * 0.82f, viewH * 0.61f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    acesFilmic(biome.sunColor).copy(alpha = 0.85f),
                    acesFilmic(biome.sunColor).copy(alpha = 0.25f),
                    Color.Transparent
                ),
                center = sunCenter,
                radius = viewH * 0.22f
            ),
            radius = viewH * 0.22f,
            center = sunCenter
        )
        drawCircle(
            color = acesFilmic(biome.sunColor).copy(alpha = 0.92f),
            radius = viewH * 0.068f,
            center = sunCenter
        )

        // Warm low-angle sunset bounce near the horizon.
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color(0xFFFFD6A0).copy(alpha = 0.055f), Color(0xFFE7A879).copy(alpha = 0.09f)),
                startY = viewH * 0.42f,
                endY = viewH
            )
        )

        // Soft drifting clouds
        val cloudColor = Color(0xFFF5F4EF).copy(alpha = 0.19f)
        for (i in 0..4) {
            val baseX = ((i * viewW * 0.34f - camX * 9f - t * (6f + i * 2f)) % (viewW * 1.45f) + viewW * 1.45f) % (viewW * 1.45f) - viewW * 0.2f
            val cy = viewH * (0.14f + (i % 3) * 0.11f)
            val cw = viewW * (0.20f + (i % 2) * 0.08f)
            drawRoundRect(
                color = cloudColor,
                topLeft = Offset(baseX, cy),
                size = Size(cw, viewH * 0.05f),
                cornerRadius = CornerRadius(viewH * 0.04f)
            )
            drawCircle(
                color = cloudColor,
                radius = viewH * 0.045f,
                center = Offset(baseX + cw * 0.34f, cy)
            )
            drawCircle(
                color = cloudColor,
                radius = viewH * 0.036f,
                center = Offset(baseX + cw * 0.62f, cy + viewH * 0.008f)
            )
        }

        // Volumetric sunset shafts: broad translucent beams fan from the low sun.
        for (i in 0..3) {
            val spread = i - 1.5f
            val endX = viewW * (0.18f + i * 0.17f)
            val endY = viewH * (0.48f + (i % 2) * 0.10f)
            val beam = Path().apply {
                moveTo(sunCenter.x - viewW * 0.018f, sunCenter.y - viewH * 0.012f)
                lineTo(endX - viewW * (0.025f + abs(spread) * 0.008f), endY)
                lineTo(endX + viewW * (0.035f + abs(spread) * 0.012f), endY + viewH * 0.10f)
                lineTo(sunCenter.x + viewW * 0.018f, sunCenter.y + viewH * 0.012f)
                close()
            }
            drawPath(
                path = beam,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFFE8C6).copy(alpha = 0.008f), Color(0xFFFFD9A6).copy(alpha = 0.045f), Color.Transparent),
                    start = sunCenter,
                    end = Offset(endX, endY + viewH * 0.10f)
                )
            )
        }

        // Far mountain silhouette layer
        drawWaveHills(
            color = acesFilmic(biome.farMountain).copy(alpha = 0.55f),
            baseY = viewH * 0.64f,
            amplitude = viewH * 0.11f,
            freq = 0.0045f,
            scroll = camX * 14f,
            viewW = viewW,
            viewH = viewH
        )

        // Near lush rolling hills
        drawWaveHills(
            color = acesFilmic(biome.nearHill).copy(alpha = 0.72f),
            baseY = viewH * 0.76f,
            amplitude = viewH * 0.07f,
            freq = 0.0072f,
            scroll = camX * 30f,
            viewW = viewW,
            viewH = viewH
        )
        
        // Layered valley mist around the mountain bases; slow drift adds depth.
        val fogDrift = sin(t * 0.18f) * viewW * 0.012f
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color(0xFFE7E6D8).copy(alpha = 0.07f), Color(0xFFD8D8C8).copy(alpha = 0.11f), Color.Transparent),
                startY = viewH * 0.49f,
                endY = viewH * 0.83f
            )
        )
        for (i in 0..2) {
            val fogY = viewH * (0.62f + i * 0.055f)
            val fogW = viewW * (0.72f + (i % 2) * 0.18f)
            val fogX = -viewW * 0.08f + fogDrift * (i + 1) + i * viewW * 0.12f
            drawOval(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color(0xFFE8E8DD).copy(alpha = 0.07f + i * 0.012f), Color(0xFFE0E2D8).copy(alpha = 0.10f), Color.Transparent),
                    startX = fogX,
                    endX = fogX + fogW
                ),
                topLeft = Offset(fogX, fogY),
                size = Size(fogW, viewH * (0.10f + i * 0.015f))
            )
        }
    }

    private fun DrawScope.drawWaveHills(
        color: Color,
        baseY: Float,
        amplitude: Float,
        freq: Float,
        scroll: Float,
        viewW: Float,
        viewH: Float
    ) {
        val path = Path()
        path.moveTo(0f, viewH)
        val step = 28f
        var x = 0f
        while (x <= viewW + step) {
            val h = sin((x + scroll) * freq) * amplitude + cos((x + scroll) * freq * 0.48f) * (amplitude * 0.45f)
            path.lineTo(x, baseY - h)
            x += step
        }
        path.lineTo(viewW, viewH)
        path.close()
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(
                    color.copy(alpha = color.alpha * 0.82f),
                    color,
                    color.copy(alpha = minOf(1f, color.alpha * 1.08f))
                ),
                startY = baseY - amplitude * 1.35f,
                endY = viewH
            )
        )
        // A restrained ridge highlight gives the terrain a sunlit, layered silhouette.
        val ridge = Path()
        ridge.moveTo(0f, baseY)
        var ridgeX = 0f
        while (ridgeX <= viewW + step) {
            val ridgeH = sin((ridgeX + scroll) * freq) * amplitude +
                cos((ridgeX + scroll) * freq * 0.48f) * (amplitude * 0.45f)
            ridge.lineTo(ridgeX, baseY - ridgeH + 2f)
            ridgeX += step
        }
        drawPath(ridge, color.copy(alpha = (color.alpha * 0.18f).coerceIn(0f, 0.22f)), style = Stroke(width = 1.5f))
    }

    private fun DrawScope.drawAmbientParticles(
        biome: BiomeTheme,
        t: Float,
        camX: Float,
        viewW: Float,
        viewH: Float
    ) {
        val count = 18
        val color = when (biome.ambientType) {
            AmbientType.SNOW -> Color.White.copy(alpha = 0.65f)
            AmbientType.EMBERS -> Color(0xFFF97316).copy(alpha = 0.75f)
            AmbientType.FIREFLIES -> Color(0xFFBEF264).copy(alpha = 0.7f)
            AmbientType.CRYSTAL_DUST -> Color(0xFFF472B6).copy(alpha = 0.6f)
            AmbientType.SPORES -> Color(0xFFE879F9).copy(alpha = 0.55f)
            else -> acesFilmic(biome.accent).copy(alpha = 0.48f)
        }
        for (i in 0 until count) {
            val seed = i * 97.3f
            val px = ((seed * 13.7f - camX * 22f + sin(t * 0.7f + i) * 32f) % viewW + viewW) % viewW
            val pyBase = ((seed * 7.1f + if (biome.ambientType == AmbientType.SNOW) t * 42f else -t * 18f) % viewH + viewH) % viewH
            val pulse = 0.5f + 0.5f * sin(t * 2.6f + i * 1.3f)
            drawCircle(
                color = color.copy(alpha = color.alpha * (0.4f + pulse * 0.6f)),
                radius = 2.5f + (i % 3) * 1.8f,
                center = Offset(px, pyBase)
            )
        }
    }

    private fun DrawScope.drawPlatform(plat: Platform, biome: BiomeTheme, t: Float, tilePx: Float) {
        val x = plat.x * tilePx
        val y = (plat.y + plat.bumpOffset) * tilePx
        val w = plat.w * tilePx
        val h = plat.h * tilePx

        when (plat.style) {
            PlatformStyle.SOLID_GROUND -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(acesFilmic(biome.tileBody), acesFilmic(biome.tileBodyDark)),
                        startY = y,
                        endY = y + h
                    ),
                    topLeft = Offset(x, y),
                    size = Size(w, h)
                )
                // Lush beveled top turf / ice / sand / lava rim
                val capH = minOf(tilePx * 0.34f, h * 0.4f)
                val industrialAsphalt = biome.worldIndex == 9
                val surfaceColor = if (industrialAsphalt) Color(0xFF45484D) else acesFilmic(biome.tileTop)
                drawRoundRect(
                    color = surfaceColor,
                    topLeft = Offset(x - 1f, y),
                    size = Size(w + 2f, capH),
                    cornerRadius = CornerRadius(tilePx * 0.14f)
                )
                drawRect(
                    color = Color.White.copy(alpha = 0.24f),
                    topLeft = Offset(x, y),
                    size = Size(w, capH * 0.32f)
                )
                // Deterministic procedural surface texture: cached in world-space coordinates
                // so the grain stays still while the camera scrolls and costs no allocations.
                // Tiny on-screen platforms use the base material only; large surfaces retain full detail.
                if (w >= tilePx * 2.5f && h >= tilePx * 0.9f) {
                    drawProceduralGroundTexture(x, y, w, h, tilePx, plat.id, biome)
                }
                if (industrialAsphalt && w >= tilePx * 3f) {
                    drawAsphaltRoughness(x, y, w, capH, tilePx, plat.id, t)
                }

                // Subtle repeating tile stone detail
                val cols = (plat.w / 1.5f).toInt().coerceAtLeast(1)
                for (c in 0 until cols) {
                    val sx = x + (c + 0.35f) * (w / cols)
                    val sy = y + capH + tilePx * 0.45f
                    if (sy < y + h - tilePx * 0.25f) {
                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.16f),
                            topLeft = Offset(sx, sy),
                            size = Size(tilePx * 0.45f, tilePx * 0.28f),
                            cornerRadius = CornerRadius(tilePx * 0.08f)
                        )
                    }
                }
            }

            PlatformStyle.FLOATING_STONE, PlatformStyle.MOVING_HORIZONTAL, PlatformStyle.MOVING_VERTICAL, PlatformStyle.CRUMBLING -> {
                val wobble = if (plat.style == PlatformStyle.CRUMBLING && plat.crumbleTimer > 0f) {
                    sin(t * 52f) * tilePx * 0.08f
                } else 0f
                val alpha = if (plat.style == PlatformStyle.CRUMBLING && plat.crumbleTimer > 0f) 0.72f else 1f
                // Soft directional cast shadow from the low sun at screen-right.
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.10f), Color.Black.copy(alpha = 0.28f)),
                        startY = y + tilePx * 0.08f,
                        endY = y + h + tilePx * 0.22f
                    ),
                    topLeft = Offset(x - tilePx * 0.12f + wobble, y + tilePx * 0.20f),
                    size = Size(w + tilePx * 0.12f, h),
                    cornerRadius = CornerRadius(tilePx * 0.18f)
                )
                drawRoundRect(
                    color = Color(0xFF111827).copy(alpha = 0.16f),
                    topLeft = Offset(x + wobble, y + h - tilePx * 0.10f),
                    size = Size(w, tilePx * 0.16f),
                    cornerRadius = CornerRadius(tilePx * 0.08f)
                )
                val bodyColor = when (plat.style) {
                    PlatformStyle.MOVING_HORIZONTAL, PlatformStyle.MOVING_VERTICAL -> Color(0xFF0EA5E9)
                    PlatformStyle.CRUMBLING -> Color(0xFFD97706)
                    else -> acesFilmic(biome.tileBody)
                }
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(bodyColor.copy(alpha = alpha), acesFilmic(biome.tileBodyDark).copy(alpha = alpha)),
                        startY = y,
                        endY = y + h
                    ),
                    topLeft = Offset(x + wobble, y),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(tilePx * 0.18f)
                )
                val topRim = when (plat.style) {
                    PlatformStyle.MOVING_HORIZONTAL, PlatformStyle.MOVING_VERTICAL -> Color(0xFF7DD3FC)
                    PlatformStyle.CRUMBLING -> Color(0xFFFDE68A)
                    else -> acesFilmic(biome.tileTop)
                }
                drawRoundRect(
                    color = topRim.copy(alpha = alpha),
                    topLeft = Offset(x + wobble, y),
                    size = Size(w, minOf(tilePx * 0.24f, h * 0.4f)),
                    cornerRadius = CornerRadius(tilePx * 0.15f)
                )
                // Fake normal-map relief is limited to natural stone platforms.
                if (plat.style == PlatformStyle.FLOATING_STONE) {
                    drawRockNormalRelief(x + wobble, y, w, h, tilePx, plat.id, alpha)
                }
            }

            PlatformStyle.QUESTION_BLOCK -> {
                val glow = 0.5f + 0.5f * sin(t * 5.2f)
                val bg = if (plat.used) Color(0xFF64748B) else Color(0xFFF59E0B)
                val hi = if (plat.used) Color(0xFF94A3B8) else Color(0xFFFDE047)
                if (!plat.used) {
                    drawRoundRect(
                        color = hi.copy(alpha = 0.22f + glow * 0.2f),
                        topLeft = Offset(x - tilePx * 0.08f, y - tilePx * 0.08f),
                        size = Size(w + tilePx * 0.16f, h + tilePx * 0.16f),
                        cornerRadius = CornerRadius(tilePx * 0.22f)
                    )
                }
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(hi, bg), startY = y, endY = y + h),
                    topLeft = Offset(x, y),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(tilePx * 0.16f)
                )
                drawRoundRect(
                    color = Color(0xFF78350F).copy(alpha = 0.55f),
                    topLeft = Offset(x, y),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(tilePx * 0.16f),
                    style = Stroke(width = tilePx * 0.07f)
                )
                if (!plat.used) {
                    labelPaint.textSize = tilePx * 0.62f
                    labelPaint.color = android.graphics.Color.rgb(120, 53, 15)
                    drawContext.canvas.nativeCanvas.drawText("؟", x + w * 0.5f, y + h * 0.72f, labelPaint)
                }
            }

            PlatformStyle.BRICK_BLOCK -> {
                drawRoundRect(
                    color = Color(0xFF9A3412),
                    topLeft = Offset(x, y),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(tilePx * 0.10f)
                )
                drawLine(Color(0xFF431407), Offset(x, y + h * 0.5f), Offset(x + w, y + h * 0.5f), tilePx * 0.06f)
                drawLine(Color(0xFF431407), Offset(x + w * 0.5f, y), Offset(x + w * 0.5f, y + h * 0.5f), tilePx * 0.06f)
                drawLine(Color(0xFF431407), Offset(x + w * 0.25f, y + h * 0.5f), Offset(x + w * 0.25f, y + h), tilePx * 0.06f)
                drawRect(Color.White.copy(alpha = 0.18f), Offset(x + 2f, y + 2f), Size(w - 4f, h * 0.15f))
            }

            PlatformStyle.PIPE -> {
                val pipeBody = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF15803D), Color(0xFF4ADE80), Color(0xFF166534)),
                    startX = x,
                    endX = x + w
                )
                drawRect(pipeBody, Offset(x + w * 0.08f, y + tilePx * 0.35f), Size(w * 0.84f, h - tilePx * 0.35f))
                drawRoundRect(
                    brush = pipeBody,
                    topLeft = Offset(x, y),
                    size = Size(w, tilePx * 0.44f),
                    cornerRadius = CornerRadius(tilePx * 0.10f)
                )
                drawRoundRect(
                    color = Color(0xFF052E16).copy(alpha = 0.45f),
                    topLeft = Offset(x, y),
                    size = Size(w, tilePx * 0.44f),
                    cornerRadius = CornerRadius(tilePx * 0.10f),
                    style = Stroke(tilePx * 0.05f)
                )
            }
        }
    }



    /**
     * Lightweight 2D normal-map impression: paired shadow/highlight crack edges,
     * chipped facets and pits. Deterministic in world space to prevent shimmer.
     */
    private fun DrawScope.drawRockNormalRelief(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        tilePx: Float,
        seed: Int,
        alpha: Float
    ) {
        if (w <= tilePx * 0.35f || h <= tilePx * 0.3f) return
        val inset = tilePx * 0.16f
        val usableW = (w - inset * 2f).coerceAtLeast(1f)
        val usableH = (h - inset * 2f).coerceAtLeast(1f)
        val crackCount = (w / (tilePx * 1.45f)).toInt().coerceIn(1, 5)

        for (i in 0 until crackCount) {
            val sx = x + inset + proceduralValue(i, seed, 101) * usableW
            val sy = y + inset + proceduralValue(i, seed, 203) * usableH * 0.55f
            val length = tilePx * (0.38f + proceduralValue(i, seed, 307) * 0.72f)
            val direction = if (proceduralValue(i, seed, 409) > 0.5f) 1f else -1f
            val bend = (proceduralValue(i, seed, 503) - 0.5f) * tilePx * 0.42f
            val ex = (sx + direction * length * 0.72f).coerceIn(x + inset, x + w - inset)
            val ey = (sy + length * (0.48f + proceduralValue(i, seed, 601) * 0.35f)).coerceIn(y + inset, y + h - inset)
            val mx = (sx + ex) * 0.5f + bend
            val my = (sy + ey) * 0.5f

            val crack = Path().apply {
                moveTo(sx, sy)
                lineTo(mx, my)
                lineTo(ex, ey)
            }
            // Dark groove, then a thin upper-left highlight to fake depth.
            drawPath(crack, Color(0xFF111827).copy(alpha = 0.48f * alpha), style = Stroke(width = tilePx * 0.075f))
            val highlight = Path().apply {
                moveTo(sx - tilePx * 0.035f, sy - tilePx * 0.045f)
                lineTo(mx - tilePx * 0.035f, my - tilePx * 0.045f)
                lineTo(ex - tilePx * 0.035f, ey - tilePx * 0.045f)
            }
            drawPath(highlight, Color(0xFFE2E8F0).copy(alpha = 0.22f * alpha), style = Stroke(width = tilePx * 0.035f))

            // Short branching fracture.
            if (proceduralValue(i, seed, 709) > 0.28f) {
                val branch = Path().apply {
                    moveTo(mx, my)
                    lineTo(mx + direction * tilePx * 0.16f, my - tilePx * 0.20f)
                    lineTo(mx + direction * tilePx * 0.30f, my - tilePx * 0.24f)
                }
                drawPath(branch, Color(0xFF0F172A).copy(alpha = 0.38f * alpha), style = Stroke(width = tilePx * 0.052f))
            }
        }

        // Faceted chips and shallow pits, placed from stable pseudo-random coordinates.
        val pitCount = (w / (tilePx * 0.72f)).toInt().coerceIn(2, 12)
        for (i in 0 until pitCount) {
            val px = x + inset + proceduralValue(i, seed, 811) * usableW
            val py = y + inset + proceduralValue(i, seed, 907) * usableH
            val r = tilePx * (0.035f + proceduralValue(i, seed, 1009) * 0.045f)
            drawCircle(Color(0xFF0B1220).copy(alpha = 0.25f * alpha), r, Offset(px, py))
            drawCircle(Color.White.copy(alpha = 0.15f * alpha), r * 0.48f, Offset(px - r * 0.35f, py - r * 0.4f))
        }

        // Directional bevel: bright upper edge and a deeper lower edge.
        drawLine(
            Color.White.copy(alpha = 0.16f * alpha),
            Offset(x + inset, y + tilePx * 0.27f),
            Offset(x + w * 0.72f, y + tilePx * 0.27f),
            tilePx * 0.045f
        )
        drawLine(
            Color(0xFF020617).copy(alpha = 0.22f * alpha),
            Offset(x + tilePx * 0.22f, y + h - tilePx * 0.16f),
            Offset(x + w - tilePx * 0.22f, y + h - tilePx * 0.16f),
            tilePx * 0.055f
        )
    }


    /**
     * Procedural roughness mask for industrial asphalt.
     * Dry areas stay granular and matte; low-roughness puddles are dark,
     * irregular and glossy with restrained moving reflections.
     */
    private fun DrawScope.drawAsphaltRoughness(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        tilePx: Float,
        seed: Int,
        time: Float
    ) {
        if (w < tilePx * 0.7f || h < tilePx * 0.12f) return
        val cell = (tilePx * 1.15f).coerceAtLeast(10f)
        val start = kotlin.math.floor(x / cell).toInt()
        val end = kotlin.math.ceil((x + w) / cell).toInt()

        // Matte asphalt grain: sparse aggregate flecks (high roughness).
        for (gx in start..end) {
            val hash = proceduralValue(gx, seed, 1201)
            val px = gx * cell + cell * (0.16f + proceduralValue(gx, seed, 1207) * 0.68f)
            if (px < x || px > x + w || hash < 0.24f) continue
            val py = y + h * (0.22f + proceduralValue(gx, seed, 1213) * 0.58f)
            val radius = tilePx * (0.018f + proceduralValue(gx, seed, 1217) * 0.025f)
            drawCircle(Color(0xFFCBD5E1).copy(alpha = 0.16f), radius, Offset(px, py))
            drawCircle(Color(0xFF111827).copy(alpha = 0.18f), radius * 0.55f, Offset(px + radius, py + radius))
        }

        // A deterministic low-roughness mask selects a few broad puddles.
        val puddleSlots = (w / (tilePx * 3.8f)).toInt().coerceIn(1, 4)
        for (i in 0 until puddleSlots) {
            if (proceduralValue(i, seed, 1223) < 0.34f) continue
            val cx = x + tilePx * 0.45f + proceduralValue(i, seed, 1229) * (w - tilePx * 0.9f).coerceAtLeast(0f)
            val cy = y + h * (0.34f + proceduralValue(i, seed, 1231) * 0.36f)
            val rx = tilePx * (0.48f + proceduralValue(i, seed, 1237) * 0.78f)
            val ry = h * (0.16f + proceduralValue(i, seed, 1249) * 0.19f)
            val bounds = Offset(cx - rx, cy - ry)
            val puddleSize = Size(rx * 2f, ry * 2f)

            // Dark body separates the wet, smoother surface from rough asphalt.
            drawOval(Color(0xFF0B1724).copy(alpha = 0.62f), bounds, puddleSize)
            drawOval(Color(0xFF16445A).copy(alpha = 0.34f),
                Offset(cx - rx * 0.82f, cy - ry * 0.70f),
                Size(rx * 1.64f, ry * 1.40f))

            // Broken edge glint gives the puddle a shallow meniscus.
            drawArc(
                color = Color(0xFFBAE6FD).copy(alpha = 0.48f),
                startAngle = 198f,
                sweepAngle = 142f,
                useCenter = false,
                topLeft = Offset(cx - rx * 0.88f, cy - ry * 0.78f),
                size = Size(rx * 1.76f, ry * 1.56f),
                style = Stroke(width = tilePx * 0.035f)
            )

            // Soft elongated specular streaks drift slowly across the wet patch.
            val drift = ((time * tilePx * 0.10f + i * tilePx * 0.37f) % (rx * 1.15f)) - rx * 0.55f
            drawRoundRect(
                color = Color(0xFFE0F2FE).copy(alpha = 0.42f),
                topLeft = Offset(cx + drift - rx * 0.22f, cy - ry * 0.22f),
                size = Size(rx * 0.42f, maxOf(1.2f, tilePx * 0.035f)),
                cornerRadius = CornerRadius(tilePx * 0.03f)
            )
            drawRoundRect(
                color = Color(0xFF7DD3FC).copy(alpha = 0.22f),
                topLeft = Offset(cx - rx * 0.48f, cy + ry * 0.20f),
                size = Size(rx * 0.28f, maxOf(1f, tilePx * 0.025f)),
                cornerRadius = CornerRadius(tilePx * 0.02f)
            )
        }
    }

    /**
     * Adds low-cost, deterministic grain to ground surfaces.
     * A coarse world-space grid avoids per-frame random generation and shimmer.
     */
    private fun DrawScope.drawProceduralGroundTexture(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        tilePx: Float,
        platformId: Int,
        biome: BiomeTheme
    ) {
        val cell = (tilePx * 0.42f).coerceAtLeast(5f)
        val startX = kotlin.math.floor(x / cell).toInt()
        val endX = kotlin.math.ceil((x + w) / cell).toInt()
        val startY = kotlin.math.floor(y / cell).toInt()
        val endY = kotlin.math.ceil((y + h) / cell).toInt()

        for (gy in startY..endY) {
            for (gx in startX..endX) {
                val hash = proceduralHash(gx, gy, platformId)
                val chance = (hash and 0x7fffffff) / 2147483647f
                if (chance < 0.18f) continue

                val px = gx * cell + cell * (0.12f + proceduralValue(gx, gy, platformId + 17) * 0.68f)
                val py = gy * cell + cell * (0.12f + proceduralValue(gx, gy, platformId + 31) * 0.68f)
                if (px < x || px > x + w || py < y || py > y + h) continue

                val topSurface = py < y + tilePx * 0.34f
                val base = if (topSurface) biome.tileTop else acesFilmic(biome.tileBodyDark)
                val light = proceduralValue(gx, gy, platformId + 53) > 0.52f
                val alpha = if (topSurface) 0.12f else 0.16f
                val tint = if (light) Color.White else Color.Black
                val dot = cell * (0.07f + proceduralValue(gx, gy, platformId + 71) * 0.09f)

                drawCircle(
                    color = tint.copy(alpha = alpha),
                    radius = dot,
                    center = Offset(px, py)
                )
                if (chance > 0.78f) {
                    drawRect(
                        color = base.copy(alpha = 0.10f),
                        topLeft = Offset(px + dot, py - dot * 0.35f),
                        size = Size(dot * 1.8f, dot * 0.55f)
                    )
                }
            }
        }
    }

    private fun proceduralHash(x: Int, y: Int, seed: Int): Int {
        var value = x * 0x1f1f1f1f xor y * 0x45d9f3b xor seed * 0x27d4eb2d
        value = (value xor (value ushr 16)) * 0x45d9f3b
        value = (value xor (value ushr 16)) * 0x45d9f3b
        return value xor (value ushr 16)
    }

    private fun proceduralValue(x: Int, y: Int, seed: Int): Float =
        (proceduralHash(x, y, seed) and 0x7fffffff) / 2147483647f

    private fun DrawScope.drawSpikes(sp: SpikeHazard, biome: BiomeTheme, tilePx: Float) {
        val count = (sp.w / 0.45f).toInt().coerceAtLeast(2)
        val spikeW = (sp.w * tilePx) / count
        val baseY = (sp.y + sp.h) * tilePx
        val tipY = sp.y * tilePx
        for (i in 0 until count) {
            val sx = sp.x * tilePx + i * spikeW
            val path = Path().apply {
                moveTo(sx, baseY)
                lineTo(sx + spikeW * 0.5f, tipY)
                lineTo(sx + spikeW, baseY)
                close()
            }
            drawPath(path, acesFilmic(biome.hazardColor))
            val highlight = Path().apply {
                moveTo(sx + spikeW * 0.5f, tipY)
                lineTo(sx + spikeW * 0.65f, baseY)
                lineTo(sx + spikeW * 0.35f, baseY)
                close()
            }
            drawPath(highlight, Color.White.copy(alpha = 0.25f))
        }
    }

    private fun DrawScope.drawSpring(sr: SpringPad, tilePx: Float) {
        val squash = sr.compression * tilePx * 0.22f
        val x = sr.x * tilePx
        val y = sr.y * tilePx + squash
        val w = sr.w * tilePx
        val h = sr.h * tilePx - squash
        drawRect(Color(0xFFCBD5E1), Offset(x + w * 0.22f, y + h * 0.38f), Size(w * 0.56f, h * 0.62f))
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFEF4444)), y, y + h * 0.48f),
            topLeft = Offset(x, y),
            size = Size(w, h * 0.48f),
            cornerRadius = CornerRadius(tilePx * 0.14f)
        )
    }

    private fun DrawScope.drawCheckpoint(cp: CheckpointFlag, t: Float, tilePx: Float) {
        val x = cp.x * tilePx
        val baseY = cp.y * tilePx
        val poleH = tilePx * 2.4f
        drawRect(Color(0xFFE2E8F0), Offset(x - tilePx * 0.06f, baseY - poleH), Size(tilePx * 0.12f, poleH))
        val flagColor = if (cp.activated) Color(0xFF10B981) else Color(0xFF94A3B8)
        val wave = sin(t * 6f) * tilePx * 0.08f
        val flagPath = Path().apply {
            moveTo(x + tilePx * 0.05f, baseY - poleH + tilePx * 0.1f)
            lineTo(x + tilePx * 0.95f, baseY - poleH + tilePx * 0.36f + wave)
            lineTo(x + tilePx * 0.05f, baseY - poleH + tilePx * 0.72f)
            close()
        }
        drawPath(flagPath, flagColor)
        drawCircle(
            color = if (cp.activated) Color(0xFFFDE047) else Color(0xFFCBD5E1),
            radius = tilePx * 0.14f,
            center = Offset(x, baseY - poleH)
        )
    }

    private fun DrawScope.drawCoin(c: CoinPickup, t: Float, tilePx: Float) {
        val bob = sin(t * 4.5f + c.phase) * tilePx * 0.08f
        val spinW = (0.35f + 0.65f * abs(cos(t * 4.0f + c.phase))) * tilePx * 0.32f
        val rx = c.x * tilePx
        val ry = c.y * tilePx + bob
        val rh = tilePx * 0.32f
        // Subtle glow
        drawCircle(Color(0xFFFFE066).copy(alpha = 0.25f), rh * 1.45f, Offset(rx, ry))
        drawOval(Color(0xFFD97706), Offset(rx - spinW, ry - rh), Size(spinW * 2f, rh * 2f))
        drawOval(Color(0xFFFFD54F), Offset(rx - spinW * 0.82f, ry - rh * 0.84f), Size(spinW * 1.64f, rh * 1.68f))
        drawOval(Color.White.copy(alpha = 0.55f), Offset(rx - spinW * 0.35f, ry - rh * 0.55f), Size(spinW * 0.45f, rh * 0.65f))
    }

    private fun DrawScope.drawStarPickup(s: StarPickup, t: Float, tilePx: Float) {
        val bob = sin(t * 3.8f + s.phase) * tilePx * 0.12f
        val cx = s.x * tilePx
        val cy = s.y * tilePx + bob
        val outerR = tilePx * 0.48f
        val innerR = tilePx * 0.22f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFFE066).copy(alpha = 0.55f), Color.Transparent),
                center = Offset(cx, cy),
                radius = outerR * 1.9f
            ),
            radius = outerR * 1.9f,
            center = Offset(cx, cy)
        )
        val path = Path()
        for (i in 0 until 10) {
            val angle = -PI.toFloat() / 2f + i * (PI.toFloat() / 5f) + sin(t * 1.8f) * 0.16f
            val r = if (i % 2 == 0) outerR else innerR
            val px = cx + cos(angle) * r
            val py = cy + sin(angle) * r
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        drawPath(path, Color(0xFFFFC107))
        drawPath(path, Color(0xFFFFFBEB), style = Stroke(width = tilePx * 0.05f))
    }

    private fun DrawScope.drawPowerUp(pu: PowerUpPickup, t: Float, tilePx: Float) {
        val cx = (pu.x + 0.4f) * tilePx
        val cy = (pu.y + 0.4f) * tilePx
        val pulse = 1f + sin(t * 6f) * 0.08f
        val r = tilePx * 0.36f * pulse
        when (pu.kind) {
            PowerUpKind.MUSHROOM_BIG -> {
                drawCircle(Color(0xFFEF4444).copy(alpha = 0.25f), r * 1.45f, Offset(cx, cy))
                drawRoundRect(Color(0xFFFFF8E1), Offset(cx - r * 0.5f, cy), Size(r, r * 0.9f), CornerRadius(r * 0.3f))
                drawArc(Color(0xFFE53935), 180f, 180f, true, Offset(cx - r, cy - r * 0.85f), Size(r * 2f, r * 1.7f))
                drawCircle(Color(0xFFFFF8E1), r * 0.24f, Offset(cx - r * 0.38f, cy - r * 0.36f))
                drawCircle(Color(0xFFFFF8E1), r * 0.2f, Offset(cx + r * 0.36f, cy - r * 0.28f))
            }
            PowerUpKind.FIRE_FLOWER -> {
                drawCircle(Color(0xFFFF7043).copy(alpha = 0.32f), r * 1.55f, Offset(cx, cy))
                drawRect(Color(0xFF22C55E), Offset(cx - r * 0.14f, cy + r * 0.2f), Size(r * 0.28f, r * 0.72f))
                drawCircle(Color(0xFFFF5722), r * 0.65f, Offset(cx, cy - r * 0.12f))
                drawCircle(Color(0xFFFFC107), r * 0.44f, Offset(cx, cy - r * 0.12f))
                drawCircle(Color(0xFFFFFBEB), r * 0.22f, Offset(cx, cy - r * 0.12f))
            }
            PowerUpKind.STAR_SHIELD -> {
                drawCircle(Color(0xFFFDE047).copy(alpha = 0.40f), r * 1.7f, Offset(cx, cy))
                drawStarPickup(StarPickup(0, pu.x + 0.4f, pu.y + 0.4f, phase = t), t * 1.4f, tilePx * 0.9f)
            }
        }
    }

    private fun DrawScope.drawHero(player: Player, skin: HeroSkin, t: Float, tilePx: Float) {
        // Keep the hero visible during invulnerability; use the aura/shield
        // effects to communicate protection instead of hiding the sprite.

        val cx = (player.x + player.w * 0.5f) * tilePx
        val bottomY = (player.y + player.h) * tilePx
        val w = player.w * tilePx
        val h = player.h * tilePx

        // Soft elongated ground shadow: low sunset light comes from screen-right.
        if (player.grounded) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF111827).copy(alpha = 0.34f), Color(0xFF111827).copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(cx - w * 0.20f, bottomY + tilePx * 0.04f),
                    radius = w * 0.88f
                ),
                topLeft = Offset(cx - w * 0.88f, bottomY - tilePx * 0.04f),
                size = Size(w * 1.55f, tilePx * 0.30f)
            )
            drawOval(
                color = Color(0xFF0B1020).copy(alpha = 0.22f),
                topLeft = Offset(cx - w * 0.34f, bottomY - tilePx * 0.015f),
                size = Size(w * 0.68f, tilePx * 0.10f)
            )
        }

        // Shield / Fire aura
        if (player.shieldTimer > 0f) {
            val auraR = maxOf(w, h) * (0.72f + 0.06f * sin(t * 12f))
            drawCircle(
                color = Color(0xFFFDE047).copy(alpha = 0.26f),
                radius = auraR,
                center = Offset(cx, bottomY - h * 0.5f)
            )
            drawCircle(
                color = Color(0xFFFFFBEB).copy(alpha = 0.72f),
                radius = auraR,
                center = Offset(cx, bottomY - h * 0.5f),
                style = Stroke(width = tilePx * 0.07f)
            )
        } else if (player.powerState == PowerState.FIRE) {
            drawCircle(
                color = Color(0xFFFF7043).copy(alpha = 0.22f),
                radius = maxOf(w, h) * 0.68f,
                center = Offset(cx, bottomY - h * 0.5f)
            )
        }

        withTransform({
            scale(
                scaleX = (if (player.facingRight) 1f else -1f) * player.squashX,
                scaleY = player.squashY,
                pivot = Offset(cx, bottomY)
            )
        }) {
            val runSwing = if (player.grounded && abs(player.vx) > 0.3f) sin(player.runCycle) * tilePx * 0.12f else 0f

            // Shoes / feet
            drawOval(skin.shoeColor, Offset(cx - w * 0.36f + runSwing, bottomY - h * 0.20f), Size(w * 0.34f, h * 0.20f))
            drawOval(skin.shoeColor, Offset(cx + w * 0.02f - runSwing, bottomY - h * 0.20f), Size(w * 0.34f, h * 0.20f))

            // Cute cream body stem
            drawRoundRect(
                color = skin.bodyColor,
                topLeft = Offset(cx - w * 0.34f, bottomY - h * 0.62f),
                size = Size(w * 0.68f, h * 0.48f),
                cornerRadius = CornerRadius(w * 0.26f)
            )

            // Gloves / arms
            drawCircle(skin.gloveColor, w * 0.14f, Offset(cx - w * 0.36f - runSwing * 0.5f, bottomY - h * 0.38f))
            drawCircle(skin.gloveColor, w * 0.14f, Offset(cx + w * 0.36f + runSwing * 0.5f, bottomY - h * 0.38f))

            // Glossy Mushroom Cap (shifts warm orange-gold if Fire state!)
            val capColor = if (player.powerState == PowerState.FIRE) Color(0xFFFF5722) else skin.capPrimary
            val capTop = bottomY - h * 1.02f
            drawArc(
                color = capColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx - w * 0.56f, capTop),
                size = Size(w * 1.12f, h * 0.88f)
            )
            // Rim shade
            drawOval(
                color = Color.Black.copy(alpha = 0.14f),
                topLeft = Offset(cx - w * 0.52f, bottomY - h * 0.64f),
                size = Size(w * 1.04f, h * 0.12f)
            )
            // Classic polka spots
            drawCircle(skin.capSpot, w * 0.14f, Offset(cx - w * 0.16f, capTop + h * 0.22f))
            drawCircle(skin.capSpot, w * 0.11f, Offset(cx + w * 0.24f, capTop + h * 0.28f))
            drawCircle(skin.capSpot, w * 0.08f, Offset(cx + w * 0.06f, capTop + h * 0.10f))
            // Specular gloss highlight
            drawOval(Color.White.copy(alpha = 0.35f), Offset(cx - w * 0.36f, capTop + h * 0.08f), Size(w * 0.28f, h * 0.12f))

            // Expressive eyes
            val blink = ((t * 0.6f) % 1f) > 0.96f
            val eyeH = if (blink) h * 0.02f else h * 0.13f
            drawOval(Color(0xFF1E293B), Offset(cx - w * 0.04f, bottomY - h * 0.48f), Size(w * 0.12f, eyeH))
            drawOval(Color(0xFF1E293B), Offset(cx + w * 0.16f, bottomY - h * 0.48f), Size(w * 0.12f, eyeH))
            if (!blink) {
                drawCircle(Color.White, w * 0.036f, Offset(cx + w * 0.04f, bottomY - h * 0.45f))
                drawCircle(Color.White, w * 0.036f, Offset(cx + w * 0.24f, bottomY - h * 0.45f))
            }
            // Rosy cheek & smile
            drawCircle(Color(0xFFFB7185).copy(alpha = 0.55f), w * 0.06f, Offset(cx + w * 0.26f, bottomY - h * 0.33f))
            drawArc(
                color = Color(0xFF7F1D1D),
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx + w * 0.01f, bottomY - h * 0.38f),
                size = Size(w * 0.22f, h * 0.13f),
                style = Stroke(width = tilePx * 0.04f)
            )
        }
    }

    private fun DrawScope.drawEnemy(e: Enemy, biome: BiomeTheme, t: Float, tilePx: Float) {
        val x = e.x * tilePx
        val y = e.y * tilePx
        val w = e.w * tilePx
        val h = e.h * tilePx
        val cx = x + w * 0.5f
        val cy = y + h * 0.5f
        val bob = sin(t * 10f + e.id) * tilePx * 0.035f
        val stride = sin(t * 13f + e.id) * tilePx * 0.06f
        val flash = e.hurtFlash > 0f
        val ink = Color(0xFF172033)
        val eyeWhite = Color(0xFFFFF8E8)
        val outline = tilePx * 0.055f

        // Contact shadow, soft aura and a dark silhouette edge improve readability on every biome.
        drawOval(
            brush = Brush.radialGradient(
                listOf(Color.Black.copy(alpha = 0.34f), Color.Black.copy(alpha = 0.12f), Color.Transparent),
                center = Offset(cx, y + h * 0.91f), radius = w * 0.62f
            ),
            topLeft = Offset(cx - w * 0.58f, y + h * 0.79f),
            size = Size(w * 1.16f, h * 0.25f)
        )
        val facing = if (e.vx >= 0f) 1f else -1f
        withTransform({ scale(scaleX = facing, scaleY = 1f, pivot = Offset(cx, cy)) }) {
            when (e.kind) {
                EnemyKind.SPORE_WALKER -> {
                    val cap = if (flash) Color.White else Color(0xFF7C3AED)
                    val capHi = if (flash) Color.White else Color(0xFFC4B5FD)
                    val capDark = if (flash) Color.White else Color(0xFF4C1D95)
                    // Feet and body with layered shading.
                    drawRoundRect(capDark, Offset(cx - w * 0.34f + stride, y + h * 0.78f), Size(w * 0.29f, h * 0.17f), CornerRadius(tilePx * 0.12f))
                    drawRoundRect(capDark, Offset(cx + w * 0.05f - stride, y + h * 0.78f), Size(w * 0.29f, h * 0.17f), CornerRadius(tilePx * 0.12f))
                    drawRoundRect(Color(0xFFCBD5E1), Offset(cx - w * 0.34f, y + h * 0.43f + bob), Size(w * 0.68f, h * 0.49f), CornerRadius(w * 0.2f))
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE2E8F0), Color(0xFF94A3B8)), y + h * 0.43f + bob, y + h * 0.92f + bob),
                        topLeft = Offset(cx - w * 0.31f, y + h * 0.44f + bob), size = Size(w * 0.62f, h * 0.46f), cornerRadius = CornerRadius(w * 0.18f)
                    )
                    drawArc(capDark, 180f, 180f, true, Offset(x + w * 0.01f, y + bob), Size(w * 0.98f, h * 0.90f))
                    drawArc(
                        brush = Brush.verticalGradient(listOf(capHi, cap, capDark), y + bob, y + h * 0.88f + bob),
                        startAngle = 180f, sweepAngle = 180f, useCenter = true,
                        topLeft = Offset(x + w * 0.035f, y + h * 0.015f + bob), size = Size(w * 0.93f, h * 0.84f)
                    )
                    drawArc(capHi.copy(alpha = 0.75f), 205f, 105f, false, Offset(x + w * 0.17f, y + h * 0.07f + bob), Size(w * 0.58f, h * 0.36f), style = Stroke(width = outline))
                    for (i in 0..3) {
                        val dotX = x + w * (0.22f + i * 0.18f)
                        drawCircle(Color(0xFFEDE9FE), w * 0.045f, Offset(dotX, y + h * (0.24f + (i % 2) * 0.10f) + bob))
                    }
                    drawOval(eyeWhite, Offset(cx - w * 0.23f, y + h * 0.55f + bob), Size(w * 0.19f, h * 0.20f))
                    drawOval(eyeWhite, Offset(cx + w * 0.04f, y + h * 0.55f + bob), Size(w * 0.19f, h * 0.20f))
                    drawCircle(ink, w * 0.047f, Offset(cx - w * 0.12f, y + h * 0.65f + bob))
                    drawCircle(ink, w * 0.047f, Offset(cx + w * 0.15f, y + h * 0.65f + bob))
                    drawCircle(Color.White, w * 0.018f, Offset(cx - w * 0.135f, y + h * 0.63f + bob))
                    drawCircle(Color.White, w * 0.018f, Offset(cx + w * 0.135f, y + h * 0.63f + bob))
                    drawArc(Color(0xFF7F1D1D), 15f, 150f, false, Offset(cx - w * 0.11f, y + h * 0.71f + bob), Size(w * 0.22f, h * 0.11f), style = Stroke(width = outline * 0.8f))
                }

                EnemyKind.SHELL_BEETLE -> {
                    val shell = if (flash) Color.White else Color(0xFF0F766E)
                    val shellHi = if (flash) Color.White else Color(0xFF99F6E4)
                    val shellDark = if (flash) Color.White else Color(0xFF134E4A)
                    // Jointed legs with moving tips.
                    for (i in 0..2) {
                        val lx = x + w * (0.16f + i * 0.27f)
                        drawLine(shellDark, Offset(lx, y + h * 0.64f + bob), Offset(lx - tilePx * 0.09f, y + h * 0.91f + stride), tilePx * 0.085f)
                        drawLine(shellDark, Offset(lx + w * 0.08f, y + h * 0.64f + bob), Offset(lx + w * 0.15f, y + h * 0.91f - stride), tilePx * 0.085f)
                        drawCircle(shellHi, tilePx * 0.035f, Offset(lx - tilePx * 0.09f, y + h * 0.91f + stride))
                    }
                    drawOval(Color(0xFF064E3B), Offset(x + w * 0.035f, y + h * 0.29f + bob), Size(w * 0.93f, h * 0.62f))
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(shellHi, shell, shellDark), y + h * 0.12f + bob, y + h * 0.80f + bob),
                        topLeft = Offset(x + w * 0.045f, y + h * 0.12f + bob), size = Size(w * 0.91f, h * 0.67f), cornerRadius = CornerRadius(w * 0.34f)
                    )
                    drawArc(shellHi.copy(alpha = 0.86f), 195f, 145f, false, Offset(x + w * 0.15f, y + h * 0.15f + bob), Size(w * 0.65f, h * 0.42f), style = Stroke(width = tilePx * 0.095f))
                    // Natural shell segments and specular glints.
                    drawLine(shellDark.copy(alpha = 0.72f), Offset(cx, y + h * 0.20f + bob), Offset(cx, y + h * 0.70f + bob), tilePx * 0.045f)
                    drawArc(shellDark.copy(alpha = 0.65f), 205f, 125f, false, Offset(x + w * 0.12f, y + h * 0.28f + bob), Size(w * 0.76f, h * 0.42f), style = Stroke(width = tilePx * 0.035f))
                    drawOval(Color.White.copy(alpha = 0.24f), Offset(x + w * 0.19f, y + h * 0.20f + bob), Size(w * 0.22f, h * 0.09f))
                    drawCircle(Color(0xFFFEF3C7), w * 0.105f, Offset(cx, y + h * 0.17f + bob))
                    drawOval(eyeWhite, Offset(cx + w * 0.12f, y + h * 0.54f + bob), Size(w * 0.16f, h * 0.18f))
                    drawCircle(ink, w * 0.042f, Offset(cx + w * 0.21f, y + h * 0.63f + bob))
                    drawCircle(Color(0xFFEF4444), w * 0.065f, Offset(cx + w * 0.39f, y + h * 0.48f + bob))
                }

                EnemyKind.SKY_WING -> {
                    val flap = sin(t * 16f + e.id) * h * 0.34f
                    val wing = if (flash) Color.White else Color(0xFF38BDF8)
                    val wingDark = if (flash) Color.White else Color(0xFF075985)
                    val leftWing = Path().apply {
                        moveTo(cx - w * 0.12f, cy + bob)
                        lineTo(x - w * 0.34f, cy - h * 0.48f + flap)
                        lineTo(x - w * 0.12f, cy + h * 0.24f + bob)
                        close()
                    }
                    val rightWing = Path().apply {
                        moveTo(cx + w * 0.12f, cy + bob)
                        lineTo(x + w * 1.34f, cy - h * 0.48f + flap)
                        lineTo(x + w * 1.12f, cy + h * 0.24f + bob)
                        close()
                    }
                    drawPath(leftWing, wingDark)
                    drawPath(rightWing, wingDark)
                    drawPath(leftWing, wing)
                    drawPath(rightWing, wing)
                    for (i in 0..3) {
                        val featherY = cy - h * 0.20f + i * h * 0.13f
                        drawLine(Color(0xFFBAE6FD), Offset(x - w * 0.08f, featherY), Offset(x - w * 0.25f, featherY - h * 0.10f + flap * 0.32f), tilePx * 0.045f)
                        drawLine(Color(0xFFBAE6FD), Offset(x + w * 1.08f, featherY), Offset(x + w * 1.25f, featherY - h * 0.10f + flap * 0.32f), tilePx * 0.045f)
                    }
                    drawCircle(Color(0xFF0F172A), w * 0.38f, Offset(cx, cy + bob))
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFF64748B), Color(0xFF1E293B), Color(0xFF020617)), center = Offset(cx - w * 0.10f, cy - h * 0.10f + bob), radius = w * 0.52f),
                        radius = w * 0.35f, center = Offset(cx, cy + bob)
                    )
                    drawOval(Color(0xFF0F172A), Offset(cx - w * 0.29f, cy + h * 0.18f + bob), Size(w * 0.58f, h * 0.24f))
                    drawCircle(Color(0xFFFDE047), w * 0.105f, Offset(cx - w * 0.13f, cy - h * 0.08f + bob))
                    drawCircle(Color(0xFFFDE047), w * 0.105f, Offset(cx + w * 0.13f, cy - h * 0.08f + bob))
                    drawCircle(ink, w * 0.045f, Offset(cx - w * 0.10f, cy - h * 0.06f + bob))
                    drawCircle(ink, w * 0.045f, Offset(cx + w * 0.16f, cy - h * 0.06f + bob))
                    drawCircle(Color.White, w * 0.018f, Offset(cx - w * 0.12f, cy - h * 0.085f + bob))
                    val beak = Path().apply { moveTo(cx, cy + h * 0.04f + bob); lineTo(cx - w * 0.12f, cy + h * 0.20f + bob); lineTo(cx + w * 0.12f, cy + h * 0.20f + bob); close() }
                    drawPath(beak, Color(0xFFB45309))
                    drawPath(beak, Color(0xFFFBBF24))
                }

                EnemyKind.SPRING_SLIME -> {
                    val squash = 1f + 0.09f * sin(t * 8f + e.id)
                    val slime = if (flash) Color.White else Color(0xFF22C55E)
                    val slimeDark = if (flash) Color.White else Color(0xFF15803D)
                    drawOval(Color(0xFF14532D).copy(alpha = 0.65f), Offset(x + w * 0.08f, y + h * 0.79f), Size(w * 0.84f, h * 0.15f))
                    withTransform({ scale(scaleX = 1f, scaleY = squash, pivot = Offset(cx, y + h * 0.88f)) }) {
                        drawArc(slimeDark, 180f, 180f, true, Offset(x + w * 0.015f, y + h * 0.04f + bob), Size(w * 0.97f, h * 1.56f))
                        drawArc(
                            brush = Brush.verticalGradient(listOf(Color(0xFFBBF7D0), slime, slimeDark), y + h * 0.08f + bob, y + h * 1.05f + bob),
                            startAngle = 180f, sweepAngle = 180f, useCenter = true,
                            topLeft = Offset(x + w * 0.045f, y + h * 0.07f + bob), size = Size(w * 0.91f, h * 1.47f)
                        )
                        drawArc(Color(0xFFDCFCE7).copy(alpha = 0.88f), 205f, 110f, false, Offset(x + w * 0.19f, y + h * 0.17f + bob), Size(w * 0.58f, h * 0.48f), style = Stroke(width = tilePx * 0.07f))
                        drawOval(Color.White, Offset(cx - w * 0.24f, y + h * 0.50f + bob), Size(w * 0.19f, h * 0.24f))
                        drawOval(Color.White, Offset(cx + w * 0.05f, y + h * 0.50f + bob), Size(w * 0.19f, h * 0.24f))
                        drawCircle(Color(0xFF064E3B), w * 0.052f, Offset(cx - w * 0.14f, y + h * 0.62f + bob))
                        drawCircle(Color(0xFF064E3B), w * 0.052f, Offset(cx + w * 0.15f, y + h * 0.62f + bob))
                        drawCircle(Color.White, w * 0.018f, Offset(cx - w * 0.155f, y + h * 0.60f + bob))
                        drawCircle(Color.White, w * 0.018f, Offset(cx + w * 0.135f, y + h * 0.60f + bob))
                        drawArc(Color(0xFF14532D), 15f, 150f, false, Offset(cx - w * 0.12f, y + h * 0.69f + bob), Size(w * 0.24f, h * 0.11f), style = Stroke(width = outline * 0.8f))
                        drawCircle(Color.White.copy(alpha = 0.48f), w * 0.045f, Offset(cx - w * 0.28f, y + h * 0.39f + bob))
                        drawCircle(Color(0xFF86EFAC).copy(alpha = 0.8f), w * 0.035f, Offset(cx + w * 0.30f, y + h * 0.31f + bob))
                    }
                }

                EnemyKind.FLAME_ORB -> {
                    val flame = if (flash) Color.White else acesFilmic(biome.hazardColor)
                    val pulse = 1f + 0.10f * sin(t * 12f + e.id)
                    drawCircle(
                        brush = Brush.radialGradient(listOf(flame.copy(alpha = 0.55f), flame.copy(alpha = 0.15f), Color.Transparent), center = Offset(cx, cy), radius = w * 0.92f * pulse),
                        radius = w * 0.92f * pulse, center = Offset(cx, cy)
                    )
                    val tongues = Path().apply {
                        moveTo(cx - w * 0.34f, cy + h * 0.20f)
                        lineTo(cx - w * 0.48f, cy - h * 0.30f + sin(t * 9f + e.id) * h * 0.08f)
                        lineTo(cx - w * 0.12f, cy - h * 0.16f)
                        lineTo(cx + w * 0.08f, cy - h * 0.56f + cos(t * 8f + e.id) * h * 0.08f)
                        lineTo(cx + w * 0.27f, cy - h * 0.12f)
                        lineTo(cx + w * 0.48f, cy - h * 0.34f + sin(t * 11f + e.id) * h * 0.06f)
                        lineTo(cx + w * 0.36f, cy + h * 0.25f)
                        close()
                    }
                    drawPath(tongues, Color(0xFF9A3412))
                    drawPath(tongues, flame)
                    drawCircle(Color(0xFFF97316), w * 0.43f * pulse, Offset(cx, cy + h * 0.04f))
                    drawCircle(Color(0xFFFDE047), w * 0.31f * pulse, Offset(cx, cy + h * 0.05f))
                    drawOval(Color(0xFFFFF7ED), Offset(cx - w * 0.22f, cy - h * 0.12f), Size(w * 0.44f, h * 0.42f))
                    drawCircle(ink, w * 0.045f, Offset(cx - w * 0.10f, cy + h * 0.02f))
                    drawCircle(ink, w * 0.045f, Offset(cx + w * 0.10f, cy + h * 0.02f))
                    drawArc(Color(0xFF7F1D1D), 15f, 150f, false, Offset(cx - w * 0.09f, cy + h * 0.13f), Size(w * 0.18f, h * 0.10f), style = Stroke(width = tilePx * 0.04f))
                    for (i in 0..3) {
                        val ang = t * 3f + i * 1.57f
                        drawCircle(Color(0xFFFFE08A), tilePx * (0.035f + (i % 2) * 0.012f), Offset(cx + cos(ang) * w * 0.62f, cy + sin(ang) * h * 0.58f))
                    }
                }
            }
        }
    }

    private fun DrawScope.drawBoss(boss: Boss, biome: BiomeTheme, t: Float, tilePx: Float) {
        if (boss.invulnTimer > 0f && ((t * 18f).toInt() % 2 == 0)) return
        val x = boss.x * tilePx
        val y = boss.y * tilePx
        val w = boss.w * tilePx
        val h = boss.h * tilePx
        val cx = x + w * 0.5f
        val cy = y + h * 0.5f
        val breath = sin(t * (3.5f + boss.phase * 1.5f)) * tilePx * 0.08f

        // Telegraph danger aura before charge/slam
        if (boss.actionState == BossAction.TELEGRAPH_CHARGE || boss.phase == 3) {
            drawCircle(
                color = Color(0xFFEF4444).copy(alpha = 0.28f + 0.16f * sin(t * 20f)),
                radius = maxOf(w, h) * 0.72f,
                center = Offset(cx, cy)
            )
        }

        // Giant ground shadow
        drawOval(Color.Black.copy(alpha = 0.34f), Offset(cx - w * 0.48f, boss.groundY * tilePx - tilePx * 0.14f), Size(w * 0.96f, tilePx * 0.28f))

        // Unique silhouette traits per BossKind across all 10 worlds!
        when (boss.kind) {
            BossKind.SPORE_KING -> {
                drawArc(Color(0xFFDC2626), 180f, 180f, true, Offset(x - w * 0.14f, y - h * 0.14f + breath), Size(w * 1.28f, h * 0.85f))
                drawCircle(Color(0xFFFFF8E1), w * 0.13f, Offset(x + w * 0.25f, y + h * 0.10f + breath))
                drawCircle(Color(0xFFFFF8E1), w * 0.11f, Offset(x + w * 0.72f, y + h * 0.12f + breath))
            }
            BossKind.SHADOW_OWL, BossKind.STORM_BARON, BossKind.EMPEROR_WYRM -> {
                val flap = sin(t * 10f) * h * 0.18f
                val wingColor = when (boss.kind) {
                    BossKind.SHADOW_OWL -> Color(0xFF0F766E)
                    BossKind.STORM_BARON -> Color(0xFF38BDF8)
                    else -> Color(0xFFEF4444)
                }
                val lWing = Path().apply {
                    moveTo(x + w * 0.1f, y + h * 0.42f + breath)
                    lineTo(x - w * 0.46f, y + h * 0.08f + flap)
                    lineTo(x - w * 0.20f, y + h * 0.72f + breath)
                    close()
                }
                val rWing = Path().apply {
                    moveTo(x + w * 0.9f, y + h * 0.42f + breath)
                    lineTo(x + w * 1.46f, y + h * 0.08f + flap)
                    lineTo(x + w * 1.20f, y + h * 0.72f + breath)
                    close()
                }
                drawPath(lWing, wingColor)
                drawPath(rWing, wingColor)
            }
            BossKind.RUBY_GOLEM, BossKind.FROST_YETI -> {
                val shardColor = if (boss.kind == BossKind.RUBY_GOLEM) Color(0xFFF472B6) else Color(0xFF7DD3FC)
                for (i in 0..3) {
                    val ang = t * 2.2f + i * 1.57f
                    val ox = cx + cos(ang) * w * 0.68f
                    val oy = cy + sin(ang) * h * 0.46f
                    drawCircle(shardColor.copy(alpha = 0.85f), tilePx * 0.19f, Offset(ox, oy))
                }
            }
            BossKind.SUN_GUARDIAN -> {
                for (i in 0..7) {
                    val ang = t * 1.6f + i * (PI.toFloat() / 4f)
                    drawLine(
                        color = Color(0xFFFDE047).copy(alpha = 0.75f),
                        start = Offset(cx + cos(ang) * w * 0.48f, cy + sin(ang) * h * 0.48f),
                        end = Offset(cx + cos(ang) * w * 0.72f, cy + sin(ang) * h * 0.72f),
                        strokeWidth = tilePx * 0.10f
                    )
                }
            }
            BossKind.DUNE_SCORPION -> {
                val tailPath = Path().apply {
                    moveTo(x + w * 0.85f, y + h * 0.68f)
                    lineTo(x + w * 1.24f, y + h * 0.28f + breath)
                    lineTo(x + w * 1.05f, y - h * 0.08f + breath)
                }
                drawPath(tailPath, Color(0xFFF59E0B), style = Stroke(width = tilePx * 0.18f))
                drawCircle(Color(0xFFEF4444), tilePx * 0.16f, Offset(x + w * 1.05f, y - h * 0.08f + breath))
            }
            BossKind.VENOM_TOAD -> {
                drawCircle(Color(0xFFA3E635).copy(alpha = 0.42f), w * 0.62f, Offset(cx, y + h * 0.65f + breath))
            }
            BossKind.IRON_TITAN -> {
                drawRoundRect(
                    color = Color(0xFF94A3B8),
                    topLeft = Offset(x + w * 0.12f, y + h * 0.36f + breath),
                    size = Size(w * 0.76f, h * 0.20f),
                    cornerRadius = CornerRadius(tilePx * 0.1f)
                )
            }
        }

        // Main formidable body silhouette tinted by biome
        val primaryBody = when (boss.phase) {
            1 -> Color(0xFF6D28D9)
            2 -> Color(0xFFB91C1C)
            else -> Color(0xFFEA580C)
        }
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(primaryBody, Color(0xFF0F172A)), y, y + h),
            topLeft = Offset(x + w * 0.06f, y + h * 0.18f + breath),
            size = Size(w * 0.88f, h * 0.82f - breath),
            cornerRadius = CornerRadius(w * 0.28f)
        )

        // Boss Horns / Crown
        val leftHorn = Path().apply {
            moveTo(x + w * 0.18f, y + h * 0.26f + breath)
            lineTo(x + w * 0.04f, y - h * 0.08f + breath)
            lineTo(x + w * 0.36f, y + h * 0.18f + breath)
            close()
        }
        val rightHorn = Path().apply {
            moveTo(x + w * 0.82f, y + h * 0.26f + breath)
            lineTo(x + w * 0.96f, y - h * 0.08f + breath)
            lineTo(x + w * 0.64f, y + h * 0.18f + breath)
            close()
        }
        drawPath(leftHorn, acesFilmic(biome.accent))
        drawPath(rightHorn, acesFilmic(biome.accent))

        // Golden Boss Crown
        val crownPath = Path().apply {
            moveTo(cx - w * 0.26f, y + h * 0.2f + breath)
            lineTo(cx - w * 0.26f, y - h * 0.02f + breath)
            lineTo(cx - w * 0.10f, y + h * 0.10f + breath)
            lineTo(cx, y - h * 0.08f + breath)
            lineTo(cx + w * 0.10f, y + h * 0.10f + breath)
            lineTo(cx + w * 0.26f, y - h * 0.02f + breath)
            lineTo(cx + w * 0.26f, y + h * 0.2f + breath)
            close()
        }
        drawPath(crownPath, Color(0xFFFFC107))

        // Glowing fierce eyes
        val eyeShift = if (boss.facingRight) w * 0.07f else -w * 0.07f
        drawOval(Color(0xFFFEF08A), Offset(cx - w * 0.26f + eyeShift, y + h * 0.42f + breath), Size(w * 0.20f, h * 0.14f))
        drawOval(Color(0xFFFEF08A), Offset(cx + w * 0.06f + eyeShift, y + h * 0.42f + breath), Size(w * 0.20f, h * 0.14f))
        drawCircle(Color(0xFFDC2626), w * 0.06f, Offset(cx - w * 0.14f + eyeShift * 1.4f, y + h * 0.49f + breath))
        drawCircle(Color(0xFFDC2626), w * 0.06f, Offset(cx + w * 0.18f + eyeShift * 1.4f, y + h * 0.49f + breath))

        // Fierce grin
        drawRoundRect(
            color = Color(0xFF450A0A),
            topLeft = Offset(cx - w * 0.22f, y + h * 0.66f + breath),
            size = Size(w * 0.44f, h * 0.14f),
            cornerRadius = CornerRadius(tilePx * 0.12f)
        )
        drawRect(Color.White, Offset(cx - w * 0.16f, y + h * 0.66f + breath), Size(w * 0.08f, h * 0.07f))
        drawRect(Color.White, Offset(cx + w * 0.08f, y + h * 0.66f + breath), Size(w * 0.08f, h * 0.07f))
    }

    private fun DrawScope.drawProjectile(proj: Projectile, t: Float, tilePx: Float) {
        val cx = proj.x * tilePx
        val cy = proj.y * tilePx
        val r = proj.radius * tilePx * (1f + 0.12f * sin(t * 18f))
        drawCircle(proj.color.copy(alpha = 0.35f), r * 1.65f, Offset(cx, cy))
        drawCircle(proj.color, r, Offset(cx, cy))
        drawCircle(Color(0xFFFFFBEB), r * 0.46f, Offset(cx, cy))
    }

    private fun DrawScope.drawGoalPortal(goal: GoalPortal, biome: BiomeTheme, t: Float, tilePx: Float) {
        val cx = (goal.x + 0.65f) * tilePx
        val baseY = (goal.y + 2.4f) * tilePx
        val castleW = tilePx * 2.1f
        val castleH = tilePx * 2.4f

        // Castle stone arch
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF1E293B)), baseY - castleH, baseY),
            topLeft = Offset(cx - castleW * 0.5f, baseY - castleH),
            size = Size(castleW, castleH),
            cornerRadius = CornerRadius(tilePx * 0.25f)
        )
        // Battlements
        for (i in 0..2) {
            drawRect(
                color = Color(0xFF64748B),
                topLeft = Offset(cx - castleW * 0.48f + i * castleW * 0.36f, baseY - castleH - tilePx * 0.28f),
                size = Size(castleW * 0.24f, tilePx * 0.3f)
            )
        }
        // Portal door glow + animated swirling energy rings
        val doorColor = if (goal.unlocked) acesFilmic(biome.accent) else Color(0xFF0F172A)
        if (goal.unlocked) {
            val pulse = 0.5f + 0.5f * sin(t * 5f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFFE066).copy(alpha = 0.55f + pulse * 0.25f), Color.Transparent),
                    center = Offset(cx, baseY - castleH * 0.38f),
                    radius = tilePx * 1.45f
                ),
                radius = tilePx * 1.45f,
                center = Offset(cx, baseY - castleH * 0.38f)
            )
        }
        drawRoundRect(
            color = doorColor,
            topLeft = Offset(cx - tilePx * 0.48f, baseY - tilePx * 1.38f),
            size = Size(tilePx * 0.96f, tilePx * 1.38f),
            cornerRadius = CornerRadius(tilePx * 0.48f)
        )
        if (goal.unlocked) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.7f),
                topLeft = Offset(cx - tilePx * 0.34f, baseY - tilePx * 1.24f),
                size = Size(tilePx * 0.68f, tilePx * 1.24f),
                cornerRadius = CornerRadius(tilePx * 0.34f)
            )
            // Orbiting golden portal sparks
            for (i in 0..3) {
                val ang = t * 4.2f + i * 1.57f
                drawCircle(
                    color = Color(0xFFFFE066),
                    radius = tilePx * 0.08f,
                    center = Offset(
                        cx + cos(ang) * tilePx * 0.52f,
                        baseY - tilePx * 0.7f + sin(ang) * tilePx * 0.58f
                    )
                )
            }
        }
    }
}
