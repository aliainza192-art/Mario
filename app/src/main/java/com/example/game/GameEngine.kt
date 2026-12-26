package com.example.game

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

interface GameEventListener {
    fun onJump(isDouble: Boolean) {}
    fun onDash() {}
    fun onCoin(combo: Int) {}
    fun onStar() {}
    fun onStomp() {}
    fun onPowerUp() {}
    fun onFireball() {}
    fun onSpring() {}
    fun onCheckpoint() {}
    fun onRespawn() {}
    fun onBossHit() {}
    fun onBossRoar() {}
    fun onBlockBump() {}
    fun onVictory(isBoss: Boolean, levelNumber: Int, stars: Int, coins: Int, timeSeconds: Int, score: Int) {}
}

class GameEngine(
    private val listener: GameEventListener? = null
) {
    lateinit var level: GameLevel
        private set

    val player = Player()
    val projectiles = mutableListOf<Projectile>()
    val particles = mutableListOf<Particle>()
    val labels = mutableListOf<FloatingLabel>()
    val afterImages = mutableListOf<AfterImage>()

    var mode: GameMode = GameMode.PLAYING
        private set

    var cameraX: Float = 0f
        private set
    var cameraY: Float = 0f
        private set
    var shakeTimer: Float = 0f
        private set
    var shakeIntensity: Float = 0f
        private set
    var hitstopTimer: Float = 0f
        private set
    var worldTime: Float = 0f
        private set

    var coinsThisLevel: Int = 0
        private set
    var score: Int = 0
        private set
    var combo: Int = 0
        private set
    private var comboTimer: Float = 0f
    var respawnsThisLevel: Int = 0
        private set
    private var elapsedSecondsF: Float = 0f
    private var checkpointBannerTimer: Float = 0f
    private var respawnBannerTimer: Float = 0f
    private var lastGroundPlatformId: Int = -1
    private var afterImageTimer: Float = 0f

    private val rng = Random(42)
    private var prevJumpHeld = false
    private var prevDashHeld = false
    private var prevFireHeld = false

    companion object {
        private const val GRAVITY = 28.5f
        private const val FALL_GRAVITY_MULT = 1.28f
        private const val MAX_FALL_SPEED = 18.5f
        private const val MOVE_SPEED = 6.9f
        private const val DASH_SPEED = 13.8f
        private const val DASH_DURATION = 0.16f
        private const val DASH_COOLDOWN = 0.75f
        private const val GROUND_ACCEL = 52f
        private const val AIR_ACCEL = 34f
        private const val GROUND_FRICTION = 44f
        private const val AIR_FRICTION = 14f
        private const val JUMP_VELOCITY = -12.6f
        private const val DOUBLE_JUMP_VELOCITY = -11.4f
        private const val SPRING_VELOCITY = -17.6f
        private const val STOMP_BOUNCE = -11.0f
        private const val COYOTE_TIME = 0.13f
        private const val JUMP_BUFFER_TIME = 0.15f
        private const val MAX_PARTICLES = 220
    }

    fun loadLevel(levelNumber: Int) {
        level = LevelGenerator.generate(levelNumber)
        resetLevelState()
    }

    private fun resetLevelState() {
        player.x = level.spawnX
        player.y = level.spawnY
        player.w = 0.78f
        player.h = 1.02f
        player.vx = 0f
        player.vy = 0f
        player.facingRight = true
        player.grounded = false
        player.powerState = PowerState.NORMAL
        player.invulnTimer = 0.8f
        player.shieldTimer = 0f
        player.coyoteTimer = 0f
        player.jumpBufferTimer = 0f
        player.airJumpsRemaining = 1
        player.wallContactTimer = 0f
        player.wallDirection = 0
        player.dashTimer = 0f
        player.dashCooldown = 0f
        player.fireCooldown = 0f
        player.squashX = 1f
        player.squashY = 1f
        player.runCycle = 0f
        player.checkpointX = level.spawnX
        player.checkpointY = level.spawnY

        projectiles.clear()
        particles.clear()
        labels.clear()
        afterImages.clear()

        mode = GameMode.PLAYING
        cameraX = 0f
        cameraY = 0f
        shakeTimer = 0f
        shakeIntensity = 0f
        hitstopTimer = 0f
        worldTime = 0f
        coinsThisLevel = 0
        score = 0
        combo = 0
        comboTimer = 0f
        respawnsThisLevel = 0
        elapsedSecondsF = 0f
        checkpointBannerTimer = 0f
        respawnBannerTimer = 0f
        lastGroundPlatformId = -1
        afterImageTimer = 0f
        prevJumpHeld = false
        prevDashHeld = false
        prevFireHeld = false
    }

    fun setPaused(paused: Boolean) {
        if (mode == GameMode.PLAYING && paused) {
            mode = GameMode.PAUSED
        } else if (mode == GameMode.PAUSED && !paused) {
            mode = GameMode.PLAYING
        }
    }

    fun step(rawDt: Float, input: ControlInput, viewWidthWorld: Float, viewHeightWorld: Float) {
        if (mode != GameMode.PLAYING) {
            // Keep celebratory particles drifting even on victory overlay
            if (mode == GameMode.LEVEL_COMPLETE || mode == GameMode.ALL_CLEAR) {
                val dt = rawDt.coerceIn(0f, 0.033f)
                worldTime += dt
                updateParticles(dt)
                updateLabels(dt)
            }
            return
        }

        val clampedDt = rawDt.coerceIn(0f, 0.033f)
        val jumpEdge = input.jumpPressedEdge || (input.jumpHeld && !prevJumpHeld)
        val dashEdge = input.dashPressed && !prevDashHeld
        val fireEdge = input.firePressed && !prevFireHeld
        prevJumpHeld = input.jumpHeld
        prevDashHeld = input.dashPressed
        prevFireHeld = input.firePressed

        // Micro-freeze hitstop for juicy stomps / boss hits
        if (hitstopTimer > 0f) {
            hitstopTimer = (hitstopTimer - clampedDt).coerceAtLeast(0f)
            updateScreenShake(clampedDt)
            updateParticles(clampedDt * 0.45f)
            return
        }

        val subSteps = if (clampedDt > 0.018f) 2 else 1
        val subDt = clampedDt / subSteps
        repeat(subSteps) { stepIndex ->
            simulateSubStep(
                dt = subDt,
                input = input,
                jumpEdge = if (stepIndex == 0) jumpEdge else false,
                dashEdge = if (stepIndex == 0) dashEdge else false,
                fireEdge = if (stepIndex == 0) fireEdge else false
            )
        }

        updateCamera(clampedDt, viewWidthWorld, viewHeightWorld)
    }

    private fun simulateSubStep(
        dt: Float,
        input: ControlInput,
        jumpEdge: Boolean,
        dashEdge: Boolean,
        fireEdge: Boolean
    ) {
        worldTime += dt
        elapsedSecondsF += dt

        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) combo = 0
        }
        if (checkpointBannerTimer > 0f) checkpointBannerTimer = (checkpointBannerTimer - dt).coerceAtLeast(0f)
        if (respawnBannerTimer > 0f) respawnBannerTimer = (respawnBannerTimer - dt).coerceAtLeast(0f)
        updateScreenShake(dt)

        // Update moving & crumbling platforms FIRST so we know delta movement
        var platformCarryDx = 0f
        var platformCarryDy = 0f
        for (p in level.platforms) {
            p.prevX = p.x
            p.prevY = p.y
            if (p.bumpOffset < 0f) {
                p.bumpOffset = (p.bumpOffset + dt * 2.8f).coerceAtMost(0f)
            }
            when (p.style) {
                PlatformStyle.MOVING_HORIZONTAL -> {
                    val wave = sin(worldTime * p.moveSpeed + p.movePhase)
                    p.x = p.originX + (wave * 0.5f + 0.5f) * p.moveRange
                }
                PlatformStyle.MOVING_VERTICAL -> {
                    val wave = sin(worldTime * p.moveSpeed + p.movePhase)
                    p.y = p.originY + wave * p.moveRange
                }
                PlatformStyle.CRUMBLING -> {
                    if (p.crumbleTimer > 0f) {
                        p.crumbleTimer -= dt
                        if (p.crumbleTimer <= 0f) {
                            p.broken = true
                            p.respawnTimer = 2.8f
                            spawnBurst(p.x + p.w * 0.5f, p.y + p.h * 0.5f, level.biome.tileBody, 10, 4.5f)
                        }
                    } else if (p.broken && p.respawnTimer > 0f) {
                        p.respawnTimer -= dt
                        if (p.respawnTimer <= 0f) {
                            p.broken = false
                            p.crumbleTimer = -1f
                        }
                    }
                }
                else -> Unit
            }
            if (p.id == lastGroundPlatformId && player.grounded && !p.broken) {
                platformCarryDx = p.x - p.prevX
                platformCarryDy = p.y - p.prevY
            }
        }

        // Carry player cleanly with moving platform
        if (player.grounded && (platformCarryDx != 0f || platformCarryDy != 0f)) {
            player.x += platformCarryDx
            player.y += platformCarryDy
        }

        updatePlayerTimers(dt, jumpEdge)
        updatePlayerMovement(dt, input, dashEdge, fireEdge)
        resolvePlayerCollisions()
        updateSprings(dt)
        updateCheckpoints(dt)
        updateCoinsAndStars()
        updatePowerUps(dt)
        updateEnemies(dt)
        updateBoss(dt)
        updateProjectiles(dt)
        updateParticles(dt)
        updateLabels(dt)
        updateAfterImages(dt)
        checkHazardsAndBounds()
        checkGoal()

        // Smooth squash-and-stretch recovery
        player.squashX += (1f - player.squashX) * min(1f, dt * 14f)
        player.squashY += (1f - player.squashY) * min(1f, dt * 14f)
    }

    private fun updatePlayerTimers(dt: Float, jumpEdge: Boolean) {
        if (player.invulnTimer > 0f) player.invulnTimer = (player.invulnTimer - dt).coerceAtLeast(0f)
        if (player.shieldTimer > 0f) player.shieldTimer = (player.shieldTimer - dt).coerceAtLeast(0f)
        if (player.dashCooldown > 0f) player.dashCooldown = (player.dashCooldown - dt).coerceAtLeast(0f)
        if (player.fireCooldown > 0f) player.fireCooldown = (player.fireCooldown - dt).coerceAtLeast(0f)
        if (player.wallContactTimer > 0f) player.wallContactTimer = (player.wallContactTimer - dt).coerceAtLeast(0f)

        if (player.grounded) {
            player.coyoteTimer = COYOTE_TIME
            player.airJumpsRemaining = 1
        } else {
            player.coyoteTimer = (player.coyoteTimer - dt).coerceAtLeast(0f)
        }

        if (jumpEdge) {
            player.jumpBufferTimer = JUMP_BUFFER_TIME
        } else {
            player.jumpBufferTimer = (player.jumpBufferTimer - dt).coerceAtLeast(0f)
        }
    }

    private fun updatePlayerMovement(dt: Float, input: ControlInput, dashEdge: Boolean, fireEdge: Boolean) {
        val dir = (if (input.right) 1f else 0f) - (if (input.left) 1f else 0f)
        if (dir > 0f) player.facingRight = true
        if (dir < 0f) player.facingRight = false

        // Dash burst
        if (dashEdge && player.dashCooldown <= 0f && player.dashTimer <= 0f) {
            player.dashTimer = DASH_DURATION
            player.dashCooldown = DASH_COOLDOWN
            val dashDir = if (dir != 0f) dir else if (player.facingRight) 1f else -1f
            player.vx = dashDir * DASH_SPEED
            player.vy = min(player.vy, 0f) * 0.2f
            player.squashX = 1.32f
            player.squashY = 0.72f
            spawnBurst(player.x + player.w * 0.5f, player.y + player.h * 0.6f, Color(0xFFBAE6FD), 7, 3.8f)
            listener?.onDash()
        }

        if (player.dashTimer > 0f) {
            player.dashTimer -= dt
            afterImageTimer -= dt
            if (afterImageTimer <= 0f) {
                afterImageTimer = 0.03f
                afterImages += AfterImage(player.x, player.y, player.w, player.h, 0.22f, 0.22f)
            }
        } else {
            val targetVx = dir * MOVE_SPEED
            val accel = if (player.grounded) GROUND_ACCEL else AIR_ACCEL
            val friction = if (player.grounded) GROUND_FRICTION else AIR_FRICTION
            player.vx = if (dir != 0f) {
                approach(player.vx, targetVx, accel * dt)
            } else {
                approach(player.vx, 0f, friction * dt)
            }
        }

        // Fireball shooting (available in Fire mode; in normal mode cooldown pulse still ignored cleanly)
        if (fireEdge && (player.powerState == PowerState.FIRE || player.powerState == PowerState.ICE) && player.fireCooldown <= 0f) {
            player.fireCooldown = 0.30f
            val dirSign = if (player.facingRight) 1f else -1f
            projectiles += Projectile(
                x = if (player.facingRight) player.x + player.w + 0.05f else player.x - 0.15f,
                y = player.y + player.h * 0.45f,
                vx = dirSign * 12.6f,
                vy = -1.6f,
                fromPlayer = true,
                radius = 0.24f,
                life = 2.6f,
                bounces = 3,
                color = if (player.powerState == PowerState.ICE) Color(0xFF67E8F9) else Color(0xFFFF7043),
                freezesTarget = player.powerState == PowerState.ICE
            )
            spawnBurst(player.x + player.w * 0.5f, player.y + player.h * 0.45f, if (player.powerState == PowerState.ICE) Color(0xFF67E8F9) else Color(0xFFFFB74D), 4, 2.5f)
            listener?.onFireball()
        }

        // Execute jump (ground/coyote OR double jump)
        if (player.jumpBufferTimer > 0f) {
            if (player.coyoteTimer > 0f) {
                player.vy = JUMP_VELOCITY
                player.grounded = false
                player.coyoteTimer = 0f
                player.jumpBufferTimer = 0f
                player.squashX = 0.76f
                player.squashY = 1.28f
                spawnDustPuff(player.x + player.w * 0.5f, player.y + player.h)
                listener?.onJump(false)
            } else if (player.wallContactTimer > 0f) {
                player.vy = JUMP_VELOCITY * 1.08f
                player.vx = -player.wallDirection * MOVE_SPEED * 1.18f
                player.facingRight = player.wallDirection < 0
                player.wallContactTimer = 0f
                player.airJumpsRemaining = 1
                player.jumpBufferTimer = 0f
                player.squashX = 0.78f
                player.squashY = 1.24f
                spawnBurst(player.x + player.w * 0.5f, player.y + player.h * 0.5f, Color(0xFFBAE6FD), 10, 3.8f)
                listener?.onJump(true)
            } else if (player.airJumpsRemaining > 0) {
                player.vy = DOUBLE_JUMP_VELOCITY
                player.airJumpsRemaining--
                player.jumpBufferTimer = 0f
                player.squashX = 0.74f
                player.squashY = 1.32f
                spawnBurst(player.x + player.w * 0.5f, player.y + player.h, Color(0xFFFDE68A), 8, 3.2f)
                listener?.onJump(true)
            }
        }

        // Variable jump height cut when player releases jump while rising
        if (!input.jumpHeld && player.vy < -4.2f && player.dashTimer <= 0f) {
            player.vy *= 0.88f
        }

        // Apply gravity
        if (player.dashTimer <= 0f) {
            val gMult = if (player.vy > 0f) FALL_GRAVITY_MULT else 1f
            player.vy = (player.vy + GRAVITY * gMult * dt).coerceAtMost(MAX_FALL_SPEED)
        }

        if (player.grounded && abs(player.vx) > 0.35f) {
            player.runCycle += dt * (abs(player.vx) * 2.1f)
        } else if (!player.grounded) {
            player.runCycle += dt * 4f
        }

        player.x += player.vx * dt
        player.y += player.vy * dt
    }

    private fun resolvePlayerCollisions() {
        val wasGrounded = player.grounded
        player.grounded = false
        lastGroundPlatformId = -1

        // Horizontal pass first (use slightly smaller vertical inset to avoid snagging flat floor seams)
        val pBoxH = RectBox(player.x, player.y + 0.08f, player.w, player.h - 0.16f)
        for (plat in level.platforms) {
            if (plat.broken) continue
            val r = plat.rect()
            if (pBoxH.intersects(r)) {
                // A descending player whose feet are near the platform top is landing,
                // not hitting the platform's side. Let the vertical pass resolve it.
                val descendingOntoTop = player.vy >= 0f &&
                    player.y + player.h - player.vy * 0.04f <= r.top + 0.45f
                if (!descendingOntoTop) {
                    if (player.vx > 0f) {
                        player.x = r.left - player.w
                        player.vx = 0f
                        player.wallContactTimer = 0.14f
                        player.wallDirection = 1
                    } else if (player.vx < 0f) {
                        player.x = r.right
                        player.vx = 0f
                        player.wallContactTimer = 0.14f
                        player.wallDirection = -1
                    }
                    pBoxH.x = player.x
                }
            }
        }

        // Vertical pass
        val pBoxV = RectBox(player.x + 0.06f, player.y, player.w - 0.12f, player.h)
        for (plat in level.platforms) {
            if (plat.broken) continue
            val r = plat.rect()
            if (pBoxV.intersects(r)) {
                if (player.vy >= 0f && pBoxV.bottom - player.vy * 0.04f <= r.top + 0.45f) {
                    player.y = r.top - player.h
                    if (!wasGrounded && player.vy > 4.5f) {
                        player.squashX = 1.24f
                        player.squashY = 0.78f
                        spawnDustPuff(player.x + player.w * 0.5f, player.y + player.h)
                    }
                    player.vy = 0f
                    player.grounded = true
                    lastGroundPlatformId = plat.id
                    if (plat.style == PlatformStyle.CRUMBLING && plat.crumbleTimer < 0f) {
                        plat.crumbleTimer = 0.52f
                    }
                } else if (player.vy < 0f) {
                    // Corner correction: nudge player smoothly around overhead block corners!
                    val overlapLeft = r.right - player.x
                    val overlapRight = (player.x + player.w) - r.left
                    if (overlapLeft in 0.01f..0.28f && plat.style != PlatformStyle.SOLID_GROUND) {
                        player.x += overlapLeft + 0.02f
                    } else if (overlapRight in 0.01f..0.28f && plat.style != PlatformStyle.SOLID_GROUND) {
                        player.x -= overlapRight + 0.02f
                    } else {
                        player.y = r.bottom
                        player.vy = 0.6f
                        onHitBlockFromBelow(plat)
                    }
                }
                pBoxV.x = player.x + 0.06f
                pBoxV.y = player.y
            }
        }
    }

    private fun onHitBlockFromBelow(plat: Platform) {
        if (plat.style == PlatformStyle.QUESTION_BLOCK && !plat.used) {
            plat.used = true
            plat.bumpOffset = -0.32f
            when (plat.reward) {
                BlockReward.COIN -> {
                    addCoin(1, plat.x + 0.5f, plat.y - 0.3f)
                }
                BlockReward.MULTI_COIN -> {
                    addCoin(5, plat.x + 0.5f, plat.y - 0.3f)
                    addFloatingLabel(plat.x + 0.5f, plat.y - 0.5f, "+5", Color(0xFFFFE066))
                }
                BlockReward.POWER_UP -> {
                    val kind = when {
                        level.worldIndex >= 3 && rng.nextFloat() < 0.22f -> PowerUpKind.ICE_FLOWER
                        player.powerState == PowerState.NORMAL -> PowerUpKind.MUSHROOM_BIG
                        else -> PowerUpKind.FIRE_FLOWER
                    }
                    level.powerUps += PowerUpPickup(
                        x = plat.x + 0.1f,
                        y = plat.y - 0.85f,
                        vx = if (kind == PowerUpKind.MUSHROOM_BIG) 2.2f else 0f,
                        vy = -3.8f,
                        kind = kind
                    )
                    listener?.onBlockBump()
                    spawnBurst(plat.x + 0.5f, plat.y, Color(0xFFFFD54F), 8, 3.6f)
                }
                BlockReward.STAR_SHIELD -> {
                    level.powerUps += PowerUpPickup(
                        x = plat.x + 0.1f,
                        y = plat.y - 0.9f,
                        vx = 2.6f,
                        vy = -5.0f,
                        kind = PowerUpKind.STAR_SHIELD
                    )
                    listener?.onPowerUp()
                    spawnBurst(plat.x + 0.5f, plat.y, Color(0xFFFDE047), 12, 4.5f)
                }
            }
        } else if (plat.style == PlatformStyle.BRICK_BLOCK) {
            plat.bumpOffset = -0.24f
            if (player.powerState != PowerState.NORMAL) {
                plat.broken = true
                score += 25
                spawnBurst(plat.x + 0.5f, plat.y + 0.5f, level.biome.tileBody, 12, 5.5f)
                triggerShake(0.10f, 0.16f)
                listener?.onBlockBump()
            } else {
                listener?.onBlockBump()
            }
        }
    }

    private fun updateSprings(dt: Float) {
        val pRect = player.rect()
        for (spring in level.springs) {
            if (spring.compression > 0f) {
                spring.compression = (spring.compression - dt * 5f).coerceAtLeast(0f)
            }
            if (player.vy >= -0.5f && pRect.intersects(spring.rect())) {
                player.y = spring.y - player.h
                player.vy = SPRING_VELOCITY
                player.grounded = false
                player.airJumpsRemaining = 1
                player.squashX = 0.68f
                player.squashY = 1.38f
                spring.compression = 1f
                spawnBurst(spring.x + spring.w * 0.5f, spring.y, Color(0xFFFDE047), 10, 4.5f)
                triggerShake(0.08f, 0.12f)
                listener?.onSpring()
            }
        }
    }

    private fun updateCheckpoints(dt: Float) {
        val pRect = player.rect()
        for (cp in level.checkpoints) {
            if (cp.activated) {
                cp.animTime += dt
                continue
            }
            val cpBox = RectBox(cp.x - 0.6f, cp.y - 2.6f, 1.2f, 2.6f)
            if (pRect.intersects(cpBox)) {
                cp.activated = true
                player.checkpointX = cp.x
                player.checkpointY = cp.y - player.h - 0.1f
                checkpointBannerTimer = 1.9f
                spawnBurst(cp.x, cp.y - 1.8f, Color(0xFF34D399), 18, 5.8f)
                addFloatingLabel(cp.x, cp.y - 2.4f, "ذخیره شد!", Color(0xFF6EE7B7))
                listener?.onCheckpoint()
            }
        }
    }

    private fun updateCoinsAndStars() {
        val pCenterX = player.x + player.w * 0.5f
        val pCenterY = player.y + player.h * 0.5f
        val magnetRadius = if (player.shieldTimer > 0f) 2.6f else 0.95f

        for (coin in level.coins) {
            if (coin.collected) continue
            val dx = coin.x - pCenterX
            val dy = coin.y - pCenterY
            if (dx * dx + dy * dy <= magnetRadius * magnetRadius) {
                coin.collected = true
                addCoin(coin.value, coin.x, coin.y)
            }
        }

        for (star in level.stars) {
            if (star.collected) continue
            val dx = star.x - pCenterX
            val dy = star.y - pCenterY
            if (dx * dx + dy * dy <= 1.25f * 1.25f) {
                star.collected = true
                score += 500
                spawnBurst(star.x, star.y, Color(0xFFFFE066), 22, 6.2f)
                addFloatingLabel(star.x, star.y - 0.4f, "★ +500", Color(0xFFFFE066))
                listener?.onStar()
            }
        }
    }

    private fun addCoin(amount: Int, x: Float, y: Float) {
        coinsThisLevel += amount
        combo = (combo + 1).coerceAtMost(20)
        comboTimer = 2.1f
        val gained = amount * (10 + combo * 2)
        score += gained
        spawnBurst(x, y, Color(0xFFFFD54F), 6, 3.2f)
        if (amount > 1) {
            addFloatingLabel(x, y - 0.25f, "+$gained", Color(0xFFFFE066))
        }
        listener?.onCoin(combo)
    }

    private fun updatePowerUps(dt: Float) {
        val pRect = player.rect()
        for (pu in level.powerUps) {
            if (pu.collected) continue
            pu.vy = (pu.vy + GRAVITY * 0.8f * dt).coerceAtMost(12f)
            pu.x += pu.vx * dt
            pu.y += pu.vy * dt

            // Bounce cleanly against solid platforms
            val box = RectBox(pu.x, pu.y, 0.8f, 0.8f)
            for (plat in level.platforms) {
                if (plat.broken) continue
                val r = plat.rect()
                if (box.intersects(r)) {
                    if (pu.vy >= 0f && box.bottom - pu.vy * dt <= r.top + 0.35f) {
                        pu.y = r.top - 0.8f
                        pu.vy = if (pu.kind == PowerUpKind.STAR_SHIELD) -7.8f else 0f
                    } else {
                        pu.vx = -pu.vx
                    }
                    box.x = pu.x
                    box.y = pu.y
                }
            }

            if (pRect.intersects(RectBox(pu.x, pu.y, 0.8f, 0.8f))) {
                pu.collected = true
                score += 250
                when (pu.kind) {
                    PowerUpKind.MUSHROOM_BIG -> {
                        if (player.powerState == PowerState.NORMAL) {
                            player.powerState = PowerState.BIG
                            player.y -= 0.32f
                            player.h = 1.32f
                            player.w = 0.88f
                        }
                        addFloatingLabel(pu.x + 0.4f, pu.y, "قارچ بزرگ!", Color(0xFFFCA5A5))
                        spawnBurst(pu.x + 0.4f, pu.y + 0.4f, Color(0xFFEF4444), 16, 4.8f)
                    }
                    PowerUpKind.FIRE_FLOWER -> {
                        player.powerState = PowerState.FIRE
                        if (player.h < 1.25f) {
                            player.y -= 0.30f
                            player.h = 1.32f
                            player.w = 0.88f
                        }
                        addFloatingLabel(pu.x + 0.4f, pu.y, "آتش فعال شد!", Color(0xFFFDBA74))
                        spawnBurst(pu.x + 0.4f, pu.y + 0.4f, Color(0xFFFF7043), 18, 5.4f)
                    }
                    PowerUpKind.ICE_FLOWER -> {
                        player.powerState = PowerState.ICE
                        if (player.h < 1.25f) {
                            player.y -= 0.30f
                            player.h = 1.32f
                            player.w = 0.88f
                        }
                        addFloatingLabel(pu.x + 0.4f, pu.y, "یخ فعال شد!", Color(0xFF67E8F9))
                        spawnBurst(pu.x + 0.4f, pu.y + 0.4f, Color(0xFF67E8F9), 20, 5.2f)
                    }
                    PowerUpKind.STAR_SHIELD -> {
                        player.shieldTimer = 10.5f
                        addFloatingLabel(pu.x + 0.4f, pu.y, "سپر ستاره!", Color(0xFFFDE047))
                        spawnBurst(pu.x + 0.4f, pu.y + 0.4f, Color(0xFFFDE047), 24, 6.2f)
                    }
                }
                listener?.onPowerUp()
            }
        }
        level.powerUps.removeAll { it.collected || it.y > level.height + 3f }
    }

    private fun updateEnemies(dt: Float) {
        val pRect = player.rect()
        for (e in level.enemies) {
            if (!e.alive) continue
            e.animTime += dt
            if (e.hurtFlash > 0f) e.hurtFlash = (e.hurtFlash - dt).coerceAtLeast(0f)
            if (e.frozenTimer > 0f) e.frozenTimer = (e.frozenTimer - dt).coerceAtLeast(0f)

            if (e.frozenTimer <= 0f) {
                if (e.kind == EnemyKind.SPORE_WALKER && abs(player.x - e.x) < 4.5f) {
                    e.vx = if (player.x > e.x) 2.15f else -2.15f
                }
                e.x += e.vx * dt
            }
            if (e.x < e.patrolMinX) {
                e.x = e.patrolMinX
                e.vx = abs(e.vx)
            } else if (e.x > e.patrolMaxX) {
                e.x = e.patrolMaxX
                e.vx = -abs(e.vx)
            }

            when (e.kind) {
                EnemyKind.SKY_WING -> {
                    e.y = e.baseY + sin(e.animTime * 3.8f) * 0.85f
                }
                EnemyKind.SPRING_SLIME -> {
                    e.y = e.baseY - abs(sin(e.animTime * 3.6f)) * 1.45f
                }
                EnemyKind.FLAME_ORB -> {
                    e.y = e.baseY + sin(e.animTime * 5.2f) * 0.65f
                }
                else -> Unit
            }

            val eRect = e.rect()
            if (pRect.intersects(eRect)) {
                val stomping = player.vy > 0.2f && (player.y + player.h - player.vy * 0.045f) <= e.y + e.h * 0.52f
                if (player.shieldTimer > 0f) {
                    defeatEnemy(e)
                } else if (stomping && e.kind != EnemyKind.FLAME_ORB) {
                    player.vy = STOMP_BOUNCE
                    player.airJumpsRemaining = 1
                    player.squashX = 1.28f
                    player.squashY = 0.72f
                    e.hp--
                    if (e.hp <= 0) {
                        defeatEnemy(e)
                    } else {
                        e.hurtFlash = 0.25f
                        e.vx *= 1.35f
                        score += 60
                        spawnBurst(e.x + e.w * 0.5f, e.y, Color(0xFFFFFFFF), 8, 3.6f)
                        listener?.onStomp()
                    }
                    hitstopTimer = 0.04f
                    triggerShake(0.08f, 0.14f)
                } else if (player.dashTimer > 0f) {
                    defeatEnemy(e)
                } else {
                    damagePlayer()
                }
            }
        }
    }

    private fun defeatEnemy(e: Enemy) {
        e.alive = false
        combo = (combo + 1).coerceAtMost(20)
        comboTimer = 2.4f
        val pts = 100 + combo * 25
        score += pts
        spawnBurst(e.x + e.w * 0.5f, e.y + e.h * 0.5f, Color(0xFFFFB74D), 14, 5.0f)
        addFloatingLabel(e.x + e.w * 0.5f, e.y, "+$pts", Color(0xFFFFE066))
        listener?.onStomp()
    }

    private fun updateBoss(dt: Float) {
        val boss = level.boss ?: return
        if (boss.defeated) return

        boss.animTime += dt
        if (boss.invulnTimer > 0f) boss.invulnTimer = (boss.invulnTimer - dt).coerceAtLeast(0f)

        val hpRatio = boss.hp.toFloat() / boss.maxHp.toFloat()
        boss.phase = when {
            hpRatio > 0.65f -> 1
            hpRatio > 0.34f -> 2
            else -> 3
        }

        // Fair periodic power-up drops in Boss Arena so player always has fire/shield options!
        boss.dropCooldown -= dt
        if (boss.dropCooldown <= 0f) {
            boss.dropCooldown = if (boss.phase == 3) 7.5f else 10.5f
            val dropX = (4.5f + rng.nextFloat() * (level.width - 9f))
            val kind = when {
                level.worldIndex >= 6 && rng.nextFloat() < 0.30f -> PowerUpKind.ICE_FLOWER
                player.powerState != PowerState.NORMAL && rng.nextFloat() < 0.45f -> PowerUpKind.STAR_SHIELD
                else -> PowerUpKind.FIRE_FLOWER
            }
            level.powerUps += PowerUpPickup(
                x = dropX,
                y = 2.0f,
                vx = 0f,
                vy = 0f,
                kind = kind
            )
            addFloatingLabel(dropX + 0.4f, 2.2f, "هدیه آسمانی!", Color(0xFFBAE6FD))
        }

        val speedScale = when (boss.phase) {
            1 -> 1.0f
            2 -> 1.35f
            else -> 1.65f
        }
        val toPlayerX = (player.x + player.w * 0.5f) - (boss.x + boss.w * 0.5f)
        boss.facingRight = toPlayerX > 0f

        when (boss.actionState) {
            BossAction.PATROL -> {
                boss.x += boss.vx * speedScale * dt
                if (boss.x <= boss.arenaMinX) {
                    boss.x = boss.arenaMinX
                    boss.vx = abs(boss.vx)
                } else if (boss.x >= boss.arenaMaxX) {
                    boss.x = boss.arenaMaxX
                    boss.vx = -abs(boss.vx)
                }
                boss.attackTimer -= dt
                boss.jumpCooldown -= dt
                if (boss.attackTimer <= 0f) {
                    val roll = rng.nextFloat()
                    if (boss.phase >= 2 && roll < 0.45f) {
                        boss.actionState = BossAction.TELEGRAPH_CHARGE
                        boss.telegraphTimer = 0.65f
                        listener?.onBossRoar()
                    } else if (boss.jumpCooldown <= 0f) {
                        boss.actionState = BossAction.LEAP_SLAM
                        boss.vy = -12.8f
                        boss.vx = (if (toPlayerX >= 0f) 1f else -1f) * 4.4f * speedScale
                        boss.jumpCooldown = if (boss.phase == 3) 2.5f else 3.8f
                    } else {
                        boss.actionState = BossAction.VOLLEY
                        boss.telegraphTimer = 0.38f
                    }
                    boss.attackTimer = if (boss.phase == 3) 1.55f else 2.25f
                }
            }

            BossAction.TELEGRAPH_CHARGE -> {
                boss.telegraphTimer -= dt
                if (boss.telegraphTimer <= 0f) {
                    boss.actionState = BossAction.CHARGE
                    boss.vx = (if (toPlayerX >= 0f) 1f else -1f) * 9.8f * speedScale
                    boss.telegraphTimer = 0.95f
                }
            }

            BossAction.CHARGE -> {
                boss.x += boss.vx * dt
                boss.telegraphTimer -= dt
                if (boss.x <= boss.arenaMinX || boss.x >= boss.arenaMaxX) {
                    boss.x = boss.x.coerceIn(boss.arenaMinX, boss.arenaMaxX)
                    triggerShake(0.18f, 0.28f)
                    spawnBurst(boss.x + boss.w * 0.5f, boss.y + boss.h, Color(0xFFF97316), 14, 5.2f)
                    boss.vx = -boss.vx * 0.35f
                    boss.actionState = BossAction.PATROL
                } else if (boss.telegraphTimer <= 0f) {
                    boss.vx = (if (boss.vx >= 0f) 1f else -1f) * 2.8f
                    boss.actionState = BossAction.PATROL
                }
            }

            BossAction.LEAP_SLAM -> {
                boss.x = (boss.x + boss.vx * dt).coerceIn(boss.arenaMinX, boss.arenaMaxX)
                boss.vy += GRAVITY * 0.92f * dt
                boss.y += boss.vy * dt
                if (boss.y >= boss.groundY - boss.h) {
                    boss.y = boss.groundY - boss.h
                    boss.vy = 0f
                    triggerShake(0.24f, 0.32f)
                    spawnBurst(boss.x + boss.w * 0.5f, boss.groundY, Color(0xFFFB923C), 18, 6.2f)
                    // Shockwave orbs outward along ground
                    val waveSpeed = 6.2f + boss.phase * 1.1f
                    projectiles += Projectile(boss.x + 0.2f, boss.groundY - 0.55f, -waveSpeed, 0f, false, 0.30f, 3.0f, 0, level.biome.hazardColor)
                    projectiles += Projectile(boss.x + boss.w - 0.2f, boss.groundY - 0.55f, waveSpeed, 0f, false, 0.30f, 3.0f, 0, level.biome.hazardColor)
                    boss.vx = (if (boss.facingRight) 1f else -1f) * 2.6f
                    boss.actionState = BossAction.PATROL
                }
            }

            BossAction.VOLLEY -> {
                boss.telegraphTimer -= dt
                if (boss.telegraphTimer <= 0f) {
                    val count = when (boss.kind) {
                        BossKind.SHADOW_OWL, BossKind.STORM_BARON, BossKind.EMPEROR_WYRM -> boss.phase + 2
                        BossKind.DUNE_SCORPION, BossKind.VENOM_TOAD -> boss.phase + 1
                        else -> boss.phase
                    }
                    val cx = boss.x + boss.w * 0.5f
                    val cy = boss.y + boss.h * 0.45f
                    val dirSign = if (boss.facingRight) 1f else -1f
                    for (i in 0 until count) {
                        val centered = i - (count - 1) * 0.5f
                        val spreadVy = when (boss.kind) {
                            BossKind.SHADOW_OWL -> 1.2f + i * 1.45f
                            BossKind.DUNE_SCORPION -> centered * 0.55f
                            BossKind.STORM_BARON -> centered * 3.0f
                            BossKind.FROST_YETI -> if (i % 2 == 0) 0.35f else 1.6f
                            BossKind.VENOM_TOAD -> 1.8f + i * 0.75f
                            BossKind.EMPEROR_WYRM -> centered * 3.8f
                            else -> centered * 2.2f
                        }
                        val projectileSpeed = when (boss.kind) {
                            BossKind.IRON_TITAN, BossKind.RUBY_GOLEM -> 5.6f + boss.phase * 0.55f
                            BossKind.STORM_BARON, BossKind.EMPEROR_WYRM -> 7.6f + boss.phase * 0.9f
                            else -> 6.8f + boss.phase * 0.7f
                        }
                        projectiles += Projectile(
                            x = cx,
                            y = cy,
                            vx = dirSign * projectileSpeed,
                            vy = spreadVy,
                            fromPlayer = false,
                            radius = if (boss.kind == BossKind.IRON_TITAN) 0.36f else 0.28f,
                            life = 3.2f,
                            bounces = 0,
                            color = when (boss.kind) {
                                BossKind.FROST_YETI -> Color(0xFF67E8F9)
                                BossKind.VENOM_TOAD -> Color(0xFFA3E635)
                                BossKind.STORM_BARON -> Color(0xFF93C5FD)
                                else -> level.biome.accent
                            }
                        )
                    }
                    boss.actionState = BossAction.PATROL
                }
            }
        }

        // Player vs Boss interaction
        val pRect = player.rect()
        val bRect = boss.rect()
        if (pRect.intersects(bRect)) {
            val stomping = player.vy > 0.2f && (player.y + player.h - player.vy * 0.05f) <= boss.y + boss.h * 0.46f
            if (stomping) {
                player.vy = -13.6f
                player.airJumpsRemaining = 1
                player.squashX = 1.32f
                player.squashY = 0.72f
                if (boss.invulnTimer <= 0f) {
                    damageBoss(boss, 1)
                }
            } else if (player.shieldTimer > 0f && boss.invulnTimer <= 0f) {
                damageBoss(boss, 1)
                player.vy = -9.0f
                player.vx = (if (toPlayerX >= 0f) 1f else -1f) * 6.5f
            } else {
                damagePlayer()
            }
        }
    }

    private fun damageBoss(boss: Boss, amount: Int) {
        boss.hp = (boss.hp - amount).coerceAtLeast(0)
        boss.invulnTimer = 0.62f
        score += 300
        hitstopTimer = 0.06f
        triggerShake(0.22f, 0.30f)
        spawnBurst(boss.x + boss.w * 0.5f, boss.y + boss.h * 0.4f, Color(0xFFFFD54F), 20, 6.8f)
        addFloatingLabel(boss.x + boss.w * 0.5f, boss.y - 0.3f, "-$amount", Color(0xFFFDE047))
        listener?.onBossHit()

        if (boss.hp <= 0) {
            boss.defeated = true
            level.goal.unlocked = true
            level.boss = boss
            score += 2000
            projectiles.clear()
            spawnBurst(boss.x + boss.w * 0.5f, boss.y + boss.h * 0.5f, Color(0xFFFFE066), 48, 8.5f)
            spawnBurst(boss.x + boss.w * 0.5f, boss.y + boss.h * 0.5f, Color(0xFFF43F5E), 32, 7.2f)
            addFloatingLabel(boss.x + boss.w * 0.5f, boss.y, "شکست خورد! دروازه باز شد!", Color(0xFF6EE7B7))
            // Rain bonus coins!
            for (i in 0..8) {
                level.coins += CoinPickup(
                    x = (boss.x - 1.5f + i * 0.7f).coerceIn(1.5f, level.width - 2f),
                    y = level.groundY - 1.4f - (i % 3) * 0.6f,
                    phase = i * 0.3f,
                    value = 2
                )
            }
            listener?.onBossRoar()
            triggerShake(0.35f, 0.42f)
        }
    }

    private fun updateProjectiles(dt: Float) {
        val pRect = player.rect()
        for (proj in projectiles) {
            proj.life -= dt
            if (proj.fromPlayer) {
                proj.vy += GRAVITY * 0.72f * dt
            }
            proj.x += proj.vx * dt
            proj.y += proj.vy * dt

            // Bounce player fireballs on floor
            val pBox = RectBox(proj.x - proj.radius, proj.y - proj.radius, proj.radius * 2, proj.radius * 2)
            for (plat in level.platforms) {
                if (plat.broken) continue
                val r = plat.rect()
                if (pBox.intersects(r)) {
                    if (proj.fromPlayer && proj.bounces > 0 && proj.vy > 0f && proj.y < r.top + 0.35f) {
                        proj.y = r.top - proj.radius
                        proj.vy = -8.2f
                        proj.bounces--
                    } else {
                        proj.life = 0f
                        spawnBurst(proj.x, proj.y, proj.color, 5, 2.8f)
                    }
                    break
                }
            }

            if (proj.life <= 0f) continue

            if (proj.fromPlayer) {
                for (e in level.enemies) {
                    if (!e.alive) continue
                    if (pBox.intersects(e.rect())) {
                        proj.life = 0f
                        if (proj.freezesTarget) {
                            e.frozenTimer = 2.8f
                            spawnBurst(e.x + e.w * 0.5f, e.y + e.h * 0.5f, Color(0xFF67E8F9), 14, 4.2f)
                            addFloatingLabel(e.x + e.w * 0.5f, e.y, "یخ زد!", Color(0xFF67E8F9))
                        } else {
                            defeatEnemy(e)
                        }
                        break
                    }
                }
                val boss = level.boss
                if (proj.life > 0f && boss != null && !boss.defeated && pBox.intersects(boss.rect())) {
                    proj.life = 0f
                    if (boss.invulnTimer <= 0f) {
                        damageBoss(boss, 1)
                    } else {
                        spawnBurst(proj.x, proj.y, proj.color, 6, 3.0f)
                    }
                }
            } else {
                if (pBox.intersects(pRect)) {
                    proj.life = 0f
                    if (player.shieldTimer <= 0f) {
                        damagePlayer()
                    } else {
                        spawnBurst(proj.x, proj.y, Color(0xFFFDE047), 8, 4.0f)
                    }
                }
            }
        }
        projectiles.removeAll { it.life <= 0f || it.x < -3f || it.x > level.width + 3f || it.y > level.height + 3f }
    }

    private fun damagePlayer() {
        if (mode != GameMode.PLAYING) return
        if (player.invulnTimer > 0f || player.shieldTimer > 0f) return
        if (player.powerState == PowerState.FIRE || player.powerState == PowerState.ICE || player.powerState == PowerState.BIG) {
            player.powerState = PowerState.NORMAL
            player.h = 1.02f
            player.w = 0.78f
            player.invulnTimer = 1.55f
            player.vy = -6.8f
            triggerShake(0.16f, 0.24f)
            spawnBurst(player.x + player.w * 0.5f, player.y + player.h * 0.5f, Color(0xFFFCA5A5), 14, 4.5f)
            listener?.onRespawn()
        } else {
            respawnAtCheckpoint()
        }
    }

    private fun checkHazardsAndBounds() {
        // Falling out of the level must always recover, even during invulnerability.
        if (player.y > level.height + 1.8f) {
            respawnAtCheckpoint()
            return
        }

        // Ignore spike contacts during the respawn grace period.
        if (player.invulnTimer > 0f || player.shieldTimer > 0f) return

        val pRect = player.rect()
        for (spike in level.spikes) {
            if (pRect.intersects(spike.rect())) {
                damagePlayer()
                return
            }
        }
    }

    // Unlimited lives ∞: instant, joyful checkpoint recovery with zero game-over screen!
    private fun respawnAtCheckpoint() {
        respawnsThisLevel++
        combo = 0
        player.x = player.checkpointX
        player.y = player.checkpointY

        // If a checkpoint is too close to a spike, lift the respawn point above it.
        // This avoids an endless respawn/blink loop at an unsafe checkpoint.
        repeat(3) {
            val spawnBox = player.rect()
            val overlappingSpike = level.spikes.firstOrNull { spawnBox.intersects(it.rect()) }
            if (overlappingSpike != null) {
                player.y = min(player.y, overlappingSpike.y - player.h - 0.12f)
            }
        }

        player.vx = 0f
        player.vy = -2.0f
        player.invulnTimer = 2.2f
        player.dashTimer = 0f
        player.airJumpsRemaining = 1
        respawnBannerTimer = 1.4f
        triggerShake(0.16f, 0.22f)
        spawnBurst(player.x + player.w * 0.5f, player.y + player.h * 0.5f, Color(0xFF7DD3FC), 20, 5.5f)
        addFloatingLabel(player.x + player.w * 0.5f, player.y - 0.3f, "∞", Color(0xFF7DD3FC))
        // Reset boss position gently if player fell in boss fight, keeping boss HP progress fair!
        level.boss?.let { b ->
            if (!b.defeated) {
                b.actionState = BossAction.PATROL
                b.x = max(b.x, 9.5f)
            }
        }
        listener?.onRespawn()
    }

    private fun checkGoal() {
        if (!level.goal.unlocked) return
        val gBox = RectBox(level.goal.x - 0.6f, level.goal.y - 0.2f, 2.2f, 2.8f)
        if (player.rect().intersects(gBox)) {
            val starsEarned = max(1, level.stars.count { it.collected } + if (level.isBossLevel) 1 else 0).coerceAtMost(3)
            val timeBonus = (2400 - elapsedSecondsF.toInt() * 12).coerceAtLeast(0)
            val cleanRunBonus = if (respawnsThisLevel == 0) 750 else 0
            val bonusScore = starsEarned * 400 + coinsThisLevel * 15 + timeBonus + cleanRunBonus
            score += bonusScore
            val rank = when {
                starsEarned == 3 && respawnsThisLevel == 0 && elapsedSecondsF < 90f -> "S"
                starsEarned >= 2 && respawnsThisLevel <= 1 -> "A"
                starsEarned >= 1 -> "B"
                else -> "C"
            }
            addFloatingLabel(level.goal.x + 0.5f, level.goal.y - 0.5f, "رتبه $rank  +$bonusScore", Color(0xFFFFE066))
            mode = if (level.levelNumber >= LevelGenerator.TOTAL_LEVELS) {
                GameMode.ALL_CLEAR
            } else {
                GameMode.LEVEL_COMPLETE
            }
            spawnBurst(level.goal.x + 0.5f, level.goal.y + 0.6f, Color(0xFFFFE066), 36, 7.8f)
            spawnBurst(level.goal.x + 0.5f, level.goal.y + 0.6f, Color(0xFF34D399), 26, 6.5f)
            listener?.onVictory(
                isBoss = level.isBossLevel,
                levelNumber = level.levelNumber,
                stars = starsEarned,
                coins = coinsThisLevel,
                timeSeconds = elapsedSecondsF.toInt().coerceAtLeast(1),
                score = score
            )
        }
    }

    private fun updateCamera(dt: Float, viewW: Float, viewH: Float) {
        val lookAhead = if (player.facingRight) viewW * 0.22f else -viewW * 0.14f
        val targetX = if (level.isBossLevel) {
            (level.width * 0.5f - viewW * 0.5f).coerceIn(0f, max(0f, level.width - viewW))
        } else {
            (player.x + player.w * 0.5f + lookAhead - viewW * 0.44f).coerceIn(0f, max(0f, level.width - viewW))
        }
        val targetY = (level.groundY - viewH * 0.72f).coerceIn(-2.5f, max(0f, level.height - viewH))
        cameraX += (targetX - cameraX) * min(1f, dt * 6.5f)
        cameraY += (targetY - cameraY) * min(1f, dt * 5.0f)
    }

    private fun updateParticles(dt: Float) {
        for (p in particles) {
            p.life -= dt
            p.vy += GRAVITY * 0.55f * p.gravityScale * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
        }
        particles.removeAll { it.life <= 0f }
    }

    private fun updateLabels(dt: Float) {
        for (l in labels) {
            l.life -= dt
            l.y += l.vy * dt
        }
        labels.removeAll { it.life <= 0f }
    }

    private fun updateAfterImages(dt: Float) {
        for (a in afterImages) {
            a.life -= dt
        }
        afterImages.removeAll { it.life <= 0f }
    }

    private fun updateScreenShake(dt: Float) {
        if (shakeTimer > 0f) {
            shakeTimer = (shakeTimer - dt).coerceAtLeast(0f)
        }
    }

    private fun triggerShake(duration: Float, intensity: Float) {
        shakeTimer = max(shakeTimer, duration)
        shakeIntensity = max(shakeIntensity, intensity)
    }

    private fun spawnBurst(x: Float, y: Float, color: Color, count: Int, speed: Float) {
        if (particles.size >= MAX_PARTICLES) return
        val allowed = min(count, MAX_PARTICLES - particles.size)
        for (i in 0 until allowed) {
            val angle = rng.nextFloat() * 6.28318f
            val mag = speed * (0.35f + rng.nextFloat() * 0.8f)
            val life = 0.35f + rng.nextFloat() * 0.42f
            particles += Particle(
                x = x,
                y = y,
                vx = cos(angle) * mag,
                vy = sin(angle) * mag - 2.2f,
                size = 0.11f + rng.nextFloat() * 0.15f,
                life = life,
                maxLife = life,
                color = color,
                gravityScale = 0.85f
            )
        }
    }

    private fun spawnDustPuff(x: Float, y: Float) {
        spawnBurst(x, y, Color(0xFFE2E8F0), 5, 2.2f)
    }

    private fun addFloatingLabel(x: Float, y: Float, text: String, color: Color) {
        if (labels.size > 18) labels.removeAt(0)
        labels += FloatingLabel(x, y, -1.8f, 0.95f, 0.95f, text, color)
    }

    private fun approach(current: Float, target: Float, delta: Float): Float {
        return when {
            current < target -> min(current + delta, target)
            current > target -> max(current - delta, target)
            else -> target
        }
    }

    fun getHudSnapshot(): HudSnapshot {
        val boss = level.boss
        val progress = if (level.isBossLevel) {
            if (boss == null || boss.defeated) 1f else 1f - (boss.hp.toFloat() / boss.maxHp.toFloat())
        } else {
            ((player.x - level.spawnX) / max(1f, level.goal.x - level.spawnX)).coerceIn(0f, 1f)
        }
        return HudSnapshot(
            mode = mode,
            levelNumber = level.levelNumber,
            worldIndex = level.worldIndex,
            worldTitleFa = level.biome.titleFa,
            isBossLevel = level.isBossLevel,
            bossNameFa = boss?.nameFa ?: "",
            bossHp = boss?.hp ?: 0,
            bossMaxHp = boss?.maxHp ?: 0,
            bossPhase = boss?.phase ?: 1,
            coinsThisLevel = coinsThisLevel,
            score = score,
            starsCollected = level.stars.count { it.collected },
            combo = combo,
            respawnsThisLevel = respawnsThisLevel,
            elapsedSeconds = elapsedSecondsF.toInt(),
            progressFraction = progress,
            powerState = player.powerState,
            hasShield = player.shieldTimer > 0f,
            dashReady = player.dashCooldown <= 0f,
            checkpointBannerTimer = checkpointBannerTimer,
            respawnBannerTimer = respawnBannerTimer
        )
    }

    fun shakeOffset(): Pair<Float, Float> {
        if (shakeTimer <= 0f) return 0f to 0f
        val mag = shakeIntensity * (shakeTimer / 0.25f).coerceIn(0f, 1f)
        return ((rng.nextFloat() * 2f - 1f) * mag) to ((rng.nextFloat() * 2f - 1f) * mag)
    }
}
