package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.BiomeTheme

data class RectBox(
    var x: Float,
    var y: Float,
    var w: Float,
    var h: Float
) {
    val left: Float get() = x
    val right: Float get() = x + w
    val top: Float get() = y
    val bottom: Float get() = y + h
    val centerX: Float get() = x + w * 0.5f
    val centerY: Float get() = y + h * 0.5f

    fun intersects(other: RectBox): Boolean {
        return right > other.left && left < other.right && bottom > other.top && top < other.bottom
    }
}

enum class PowerState {
    NORMAL,
    BIG,
    FIRE,
    ICE
}

enum class PowerUpKind {
    MUSHROOM_BIG,
    FIRE_FLOWER,
    ICE_FLOWER,
    STAR_SHIELD
}

enum class EnemyKind {
    SPORE_WALKER,
    SHELL_BEETLE,
    SKY_WING,
    SPRING_SLIME,
    FLAME_ORB
}

enum class BossKind {
    SPORE_KING,
    SHADOW_OWL,
    DUNE_SCORPION,
    RUBY_GOLEM,
    STORM_BARON,
    VENOM_TOAD,
    FROST_YETI,
    SUN_GUARDIAN,
    IRON_TITAN,
    EMPEROR_WYRM
}

enum class PlatformStyle {
    SOLID_GROUND,
    FLOATING_STONE,
    CRUMBLING,
    MOVING_HORIZONTAL,
    MOVING_VERTICAL,
    QUESTION_BLOCK,
    BRICK_BLOCK,
    PIPE
}

data class Platform(
    val id: Int,
    var x: Float,
    var y: Float,
    val w: Float,
    val h: Float,
    val style: PlatformStyle,
    val originX: Float = x,
    val originY: Float = y,
    val moveRange: Float = 0f,
    val moveSpeed: Float = 0f,
    val movePhase: Float = 0f,
    var prevX: Float = x,
    var prevY: Float = y,
    var broken: Boolean = false,
    var used: Boolean = false,
    var bumpOffset: Float = 0f,
    var crumbleTimer: Float = -1f,
    var respawnTimer: Float = -1f,
    val reward: BlockReward = BlockReward.COIN
) {
    fun rect(): RectBox = RectBox(x, y + bumpOffset, w, h)
}

enum class BlockReward {
    COIN,
    MULTI_COIN,
    POWER_UP,
    STAR_SHIELD
}

data class SpikeHazard(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float = 0.52f
) {
    fun rect(): RectBox = RectBox(x + 0.08f, y + 0.14f, w - 0.16f, h - 0.14f)
}

data class SpringPad(
    val x: Float,
    val y: Float,
    val w: Float = 1.15f,
    val h: Float = 0.45f,
    var compression: Float = 0f
) {
    // Slightly inset gameplay hitbox: avoids damage from barely grazing enemy/spike edges.
    fun rect(): RectBox = RectBox(
        x + 0.10f,
        y + 0.08f,
        (w - 0.20f).coerceAtLeast(0.1f),
        (h - 0.14f).coerceAtLeast(0.1f)
    )
}

data class CheckpointFlag(
    val x: Float,
    val y: Float,
    var activated: Boolean = false,
    var animTime: Float = 0f
)

data class CoinPickup(
    val x: Float,
    val y: Float,
    var collected: Boolean = false,
    val phase: Float = 0f,
    val value: Int = 1
)

data class StarPickup(
    val index: Int,
    val x: Float,
    val y: Float,
    var collected: Boolean = false,
    val phase: Float = 0f
)

data class PowerUpPickup(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val kind: PowerUpKind,
    var collected: Boolean = false
)

data class Enemy(
    val id: Int,
    val kind: EnemyKind,
    var x: Float,
    var y: Float,
    val w: Float = 0.88f,
    val h: Float = 0.80f,
    var vx: Float,
    var vy: Float = 0f,
    val patrolMinX: Float,
    val patrolMaxX: Float,
    val baseY: Float = y,
    var alive: Boolean = true,
    var hp: Int = 1,
    var animTime: Float = 0f,
    var hurtFlash: Float = 0f,
    var frozenTimer: Float = 0f
) {
    fun rect(): RectBox = RectBox(x + 0.06f, y + 0.08f, w - 0.12f, h - 0.08f)
}

data class Boss(
    val kind: BossKind,
    val nameFa: String,
    var x: Float,
    var y: Float,
    val w: Float = 2.35f,
    val h: Float = 2.25f,
    var vx: Float = -2.4f,
    var vy: Float = 0f,
    var hp: Int,
    val maxHp: Int,
    val arenaMinX: Float,
    val arenaMaxX: Float,
    val groundY: Float,
    var phase: Int = 1,
    var attackTimer: Float = 1.6f,
    var telegraphTimer: Float = 0f,
    var actionState: BossAction = BossAction.PATROL,
    var invulnTimer: Float = 0f,
    var defeated: Boolean = false,
    var facingRight: Boolean = false,
    var animTime: Float = 0f,
    var jumpCooldown: Float = 2.6f,
    var dropCooldown: Float = 7.0f
) {
    fun rect(): RectBox = RectBox(x + 0.15f, y + 0.15f, w - 0.30f, h - 0.15f)
}

enum class BossAction {
    PATROL,
    TELEGRAPH_CHARGE,
    CHARGE,
    LEAP_SLAM,
    VOLLEY
}

data class Projectile(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val fromPlayer: Boolean,
    val radius: Float = 0.24f,
    var life: Float = 3.2f,
    var bounces: Int = 2,
    val color: Color = Color(0xFFFF7043),
    val freezesTarget: Boolean = false
)

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    var life: Float,
    val maxLife: Float,
    val color: Color,
    val gravityScale: Float = 1f
)

data class FloatingLabel(
    var x: Float,
    var y: Float,
    var vy: Float,
    var life: Float,
    val maxLife: Float,
    val text: String,
    val color: Color
)

data class AfterImage(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    var life: Float,
    val maxLife: Float
)

data class GoalPortal(
    val x: Float,
    val y: Float,
    var unlocked: Boolean = true
)

data class Player(
    var x: Float = 2f,
    var y: Float = 7f,
    var w: Float = 0.78f,
    var h: Float = 1.02f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var facingRight: Boolean = true,
    var grounded: Boolean = false,
    var powerState: PowerState = PowerState.NORMAL,
    var invulnTimer: Float = 0f,
    var shieldTimer: Float = 0f,
    var coyoteTimer: Float = 0f,
    var jumpBufferTimer: Float = 0f,
    var airJumpsRemaining: Int = 1,
    var dashTimer: Float = 0f,
    var dashCooldown: Float = 0f,
    var fireCooldown: Float = 0f,
    var squashX: Float = 1f,
    var squashY: Float = 1f,
    var runCycle: Float = 0f,
    var checkpointX: Float = 2f,
    var checkpointY: Float = 7f,
    var wallContactTimer: Float = 0f,
    var wallDirection: Int = 0
) {
    fun rect(): RectBox = RectBox(x, y, w, h)
}

data class GameLevel(
    val levelNumber: Int,
    val worldIndex: Int,
    val biome: BiomeTheme,
    val isBossLevel: Boolean,
    val width: Float,
    val height: Float,
    val groundY: Float,
    val spawnX: Float,
    val spawnY: Float,
    val platforms: MutableList<Platform>,
    val spikes: MutableList<SpikeHazard>,
    val springs: MutableList<SpringPad>,
    val checkpoints: MutableList<CheckpointFlag>,
    val coins: MutableList<CoinPickup>,
    val stars: MutableList<StarPickup>,
    val powerUps: MutableList<PowerUpPickup>,
    val enemies: MutableList<Enemy>,
    var boss: Boss?,
    val goal: GoalPortal
)

enum class GameMode {
    PLAYING,
    PAUSED,
    LEVEL_COMPLETE,
    ALL_CLEAR
}

data class ControlInput(
    val left: Boolean = false,
    val right: Boolean = false,
    val jumpHeld: Boolean = false,
    val jumpPressedEdge: Boolean = false,
    val dashPressed: Boolean = false,
    val firePressed: Boolean = false
)

data class HudSnapshot(
    val mode: GameMode = GameMode.PLAYING,
    val levelNumber: Int = 1,
    val worldIndex: Int = 1,
    val worldTitleFa: String = "",
    val isBossLevel: Boolean = false,
    val bossNameFa: String = "",
    val bossHp: Int = 0,
    val bossMaxHp: Int = 0,
    val bossPhase: Int = 1,
    val coinsThisLevel: Int = 0,
    val score: Int = 0,
    val starsCollected: Int = 0,
    val combo: Int = 0,
    val respawnsThisLevel: Int = 0,
    val elapsedSeconds: Int = 0,
    val progressFraction: Float = 0f,
    val powerState: PowerState = PowerState.NORMAL,
    val hasShield: Boolean = false,
    val dashReady: Boolean = true,
    val checkpointBannerTimer: Float = 0f,
    val respawnBannerTimer: Float = 0f
)
