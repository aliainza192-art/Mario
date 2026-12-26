package com.nazari.superplatformer

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class Platform(val x: Float, val y: Float, val width: Float, val height: Float = 24f)
data class Coin(val x: Float, val y: Float, var taken: Boolean = false)
data class Enemy(var x: Float, val y: Float, val minX: Float, val maxX: Float, var direction: Float = 1f)

class GameEngine {
    class Controls(var left: Boolean = false, var right: Boolean = false, var jump: Boolean = false)
    val controls = Controls()
    var playerX = 90f; private set
    var playerY = 360f; private set
    var velocityY = 0f; private set
    var cameraX = 0f; private set
    var coins = 0; private set
    var lives = 3; private set
    var level = 1; private set
    var finished = false; private set
    var gameOver = false; private set
    var grounded = false; private set
    private var previousJump = false
    private var invulnerable = 0f
    private val playerWidth = 42f
    private val playerHeight = 54f
    private val gravity = 1650f
    private val moveSpeed = 310f
    private val jumpSpeed = 660f
    private val worldWidth = 3600f
    var platforms: List<Platform> = emptyList(); private set
    var collectibles: List<Coin> = emptyList(); private set
    var enemies: List<Enemy> = emptyList(); private set

    init { loadLevel(1) }

    fun loadLevel(number: Int) {
        level = number.coerceIn(1, 5)
        playerX = 90f; playerY = 360f; velocityY = 0f; cameraX = 0f
        finished = false; gameOver = false; grounded = false
        previousJump = false; invulnerable = 0f
        val base = listOf(
            Platform(0f, 450f, 560f), Platform(650f, 450f, 430f),
            Platform(1170f, 450f, 520f), Platform(1810f, 450f, 480f),
            Platform(2400f, 450f, 470f), Platform(2980f, 450f, 620f)
        )
        val raised = when (level) {
            1 -> listOf(Platform(270f,350f,150f), Platform(770f,330f,160f), Platform(1350f,350f,170f), Platform(2040f,330f,180f), Platform(2600f,345f,170f), Platform(3200f,330f,160f))
            2 -> listOf(Platform(180f,360f,140f), Platform(470f,300f,120f), Platform(850f,360f,150f), Platform(1120f,290f,130f), Platform(1510f,350f,150f), Platform(1900f,290f,140f), Platform(2260f,350f,140f), Platform(2700f,300f,150f), Platform(3150f,350f,140f))
            3 -> listOf(Platform(300f,340f,190f), Platform(690f,270f,170f), Platform(1050f,340f,190f), Platform(1450f,260f,170f), Platform(1850f,330f,180f), Platform(2240f,260f,180f), Platform(2660f,340f,180f), Platform(3100f,270f,180f))
            4 -> listOf(Platform(230f,350f,110f), Platform(480f,290f,110f), Platform(760f,350f,110f), Platform(1040f,280f,110f), Platform(1330f,350f,110f), Platform(1630f,285f,110f), Platform(1950f,350f,110f), Platform(2250f,285f,110f), Platform(2550f,350f,110f), Platform(2860f,285f,110f), Platform(3200f,350f,120f))
            else -> listOf(Platform(250f,350f,180f), Platform(590f,300f,180f), Platform(960f,350f,180f), Platform(1330f,290f,180f), Platform(1710f,350f,180f), Platform(2100f,290f,180f), Platform(2490f,350f,180f), Platform(2880f,290f,180f), Platform(3260f,350f,180f))
        }
        platforms = base + raised
        collectibles = (0 until 26).map { i ->
            Coin(170f + i * 128f, if (i % 3 == 0) 300f else if (i % 3 == 1) 385f else 250f)
        }
        enemies = listOf(Enemy(780f,414f,680f,1030f), Enemy(1510f,414f,1210f,1630f),
            Enemy(2140f,414f,1850f,2240f), Enemy(3020f,414f,2440f,3480f))
    }

    fun update(deltaSeconds: Float, viewWidth: Float) {
        if (finished || gameOver) return
        val dt = deltaSeconds.coerceIn(0f, 0.033f)
        if (controls.left.xor(controls.right)) playerX += (if (controls.right) moveSpeed else -moveSpeed) * dt
        playerX = playerX.coerceIn(0f, worldWidth - playerWidth)
        if (controls.jump && !previousJump && grounded) { velocityY = -jumpSpeed; grounded = false }
        previousJump = controls.jump
        val oldBottom = playerY + playerHeight
        velocityY = min(velocityY + gravity * dt, 950f)
        playerY += velocityY * dt
        grounded = false
        for (platform in platforms) {
            val overlapsX = playerX + playerWidth > platform.x && playerX < platform.x + platform.width
            val newBottom = playerY + playerHeight
            if (overlapsX && velocityY >= 0f && oldBottom <= platform.y + 5f && newBottom >= platform.y) {
                playerY = platform.y - playerHeight; velocityY = 0f; grounded = true
            }
        }
        if (playerY > 760f) loseLife()
        collectibles.forEach { coin ->
            if (!coin.taken && abs(playerX + playerWidth / 2f - coin.x) < 34f &&
                abs(playerY + playerHeight / 2f - coin.y) < 42f) { coin.taken = true; coins++ }
        }
        enemies.forEach { enemy ->
            enemy.x += enemy.direction * 95f * dt
            if (enemy.x < enemy.minX || enemy.x > enemy.maxX) enemy.direction *= -1f
            val hit = playerX + playerWidth > enemy.x && playerX < enemy.x + 42f &&
                playerY + playerHeight > enemy.y && playerY < enemy.y + 38f
            if (hit && invulnerable <= 0f) {
                if (velocityY > 120f && playerY + playerHeight < enemy.y + 22f) {
                    enemy.direction *= -1f; velocityY = -380f
                } else loseLife()
            }
        }
        invulnerable = max(0f, invulnerable - dt)
        cameraX = (playerX - viewWidth * 0.34f).coerceIn(0f, worldWidth - viewWidth)
        if (playerX > worldWidth - 150f) finished = true
    }

    private fun loseLife() {
        lives--
        if (lives <= 0) gameOver = true
        else { playerX = max(70f, playerX - 160f); playerY = 280f; velocityY = 0f; invulnerable = 1.6f }
    }
    fun restart() { lives = 3; coins = 0; loadLevel(1) }
    fun nextLevel() { if (level < 5) loadLevel(level + 1) else restart() }
    fun isInvulnerable() = invulnerable > 0f
}
