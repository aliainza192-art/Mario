package com.example.game

import com.example.data.biomeForLevel
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

object LevelGenerator {
    const val TOTAL_LEVELS = 100
    const val GROUND_Y = 10.5f
    const val WORLD_HEIGHT = 14.0f

    fun isBossLevel(levelNumber: Int): Boolean = levelNumber in 1..TOTAL_LEVELS && levelNumber % 10 == 0

    fun bossKindForWorld(worldIndex: Int): BossKind = when (worldIndex.coerceIn(1, 10)) {
        1 -> BossKind.SPORE_KING
        2 -> BossKind.SHADOW_OWL
        3 -> BossKind.DUNE_SCORPION
        4 -> BossKind.RUBY_GOLEM
        5 -> BossKind.STORM_BARON
        6 -> BossKind.VENOM_TOAD
        7 -> BossKind.FROST_YETI
        8 -> BossKind.SUN_GUARDIAN
        9 -> BossKind.IRON_TITAN
        else -> BossKind.EMPEROR_WYRM
    }

    fun generate(levelNumber: Int): GameLevel {
        val clamped = levelNumber.coerceIn(1, TOTAL_LEVELS)
        return when {
            clamped == 1 -> generateFirstLevel()
            clamped == 2 -> generateSecondLevel()
            clamped == 3 -> generateThirdLevel()
            clamped == 4 -> generateFourthLevel()
            clamped == 5 -> generateFifthLevel()
            clamped == 6 -> generateSixthLevel()
            clamped == 7 -> generateSeventhLevel()
            clamped == 8 -> generateEighthLevel()
            clamped == 9 -> generateNinthLevel()
            isBossLevel(clamped) -> generateBossLevel(clamped)
            else -> generateStandardLevel(clamped)
        }
    }

    /**
     * Hand-crafted introduction stage. It teaches movement, jumping, collecting,
     * the question block, crouching under a low ceiling, and the first enemy
     * without mixing in moving or crumbling platforms.
     */
    private fun generateFirstLevel(): GameLevel {
        val levelNumber = 1
        val biome = biomeForLevel(levelNumber)
        val platforms = mutableListOf<Platform>()
        val spikes = mutableListOf<SpikeHazard>()
        val springs = mutableListOf<SpringPad>()
        val checkpoints = mutableListOf<CheckpointFlag>()
        val coins = mutableListOf<CoinPickup>()
        val stars = mutableListOf<StarPickup>()
        val powerUps = mutableListOf<PowerUpPickup>()
        val enemies = mutableListOf<Enemy>()
        var id = 1

        // Safe opening stretch: room to learn movement and collect the first coins.
        platforms += Platform(id++, 0f, GROUND_Y, 17f, 4f, PlatformStyle.SOLID_GROUND)
        for (i in 0..5) {
            val arc = sin(i / 5f * PI.toFloat())
            coins += CoinPickup(4.0f + i * 0.9f, GROUND_Y - 1.35f - arc * 0.75f, phase = i * 0.28f)
        }
        platforms += Platform(
            id = id++, x = 8.0f, y = GROUND_Y - 2.8f, w = 1.0f, h = 1.0f,
            style = PlatformStyle.QUESTION_BLOCK, reward = BlockReward.POWER_UP
        )
        powerUps += PowerUpPickup(
            x = 11.8f, y = GROUND_Y - 1.1f, vx = 0f, vy = 0f,
            kind = PowerUpKind.MUSHROOM_BIG
        )
        stars += StarPickup(0, 13.7f, GROUND_Y - 2.7f, phase = 0.2f)

        // First small gap: a forgiving jump with a wide landing.
        platforms += Platform(id++, 19.0f, GROUND_Y, 12.5f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(18.0f, GROUND_Y - 1.3f, phase = 0.5f)
        coins += CoinPickup(19.0f, GROUND_Y - 1.9f, phase = 0.8f)
        coins += CoinPickup(20.0f, GROUND_Y - 1.3f, phase = 1.1f)
        stars += StarPickup(1, 25.0f, GROUND_Y - 2.6f, phase = 0.9f)

        // Low-ceiling passage: crouch to walk underneath the brick roof.
        platforms += Platform(id++, 22.0f, GROUND_Y - 1.8f, 4.2f, 0.82f, PlatformStyle.BRICK_BLOCK)
        platforms += Platform(
            id = id++, x = 27.1f, y = GROUND_Y - 2.8f, w = 1.0f, h = 1.0f,
            style = PlatformStyle.QUESTION_BLOCK, reward = BlockReward.COIN
        )
        checkpoints += CheckpointFlag(x = 30.0f, y = GROUND_Y)

        // A broad safe platform introduces the first slow ground enemy.
        platforms += Platform(id++, 33.0f, GROUND_Y, 14.0f, 4f, PlatformStyle.SOLID_GROUND)
        enemies += spawnEnemy(
            id = 1, kind = EnemyKind.SPORE_WALKER, x = 40.0f, groundY = GROUND_Y,
            minX = 35.0f, maxX = 45.0f, worldIdx = 1
        )
        coins += CoinPickup(36.5f, GROUND_Y - 1.5f, phase = 1.4f)
        coins += CoinPickup(38.0f, GROUND_Y - 2.0f, phase = 1.7f)
        coins += CoinPickup(39.5f, GROUND_Y - 1.5f, phase = 2.0f)
        stars += StarPickup(2, 44.0f, GROUND_Y - 2.7f, phase = 1.6f)

        // Final easy stepping stones lead to the finish portal.
        platforms += Platform(id++, 49.0f, GROUND_Y, 4.0f, 4f, PlatformStyle.SOLID_GROUND)
        platforms += Platform(id++, 54.0f, GROUND_Y - 1.0f, 3.0f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 58.0f, GROUND_Y, 12.0f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(55.5f, GROUND_Y - 2.2f, phase = 2.3f)
        coins += CoinPickup(57.0f, GROUND_Y - 1.5f, phase = 2.6f)

        val goal = GoalPortal(x = 66.0f, y = GROUND_Y - 2.4f, unlocked = true)
        return GameLevel(
            levelNumber = levelNumber,
            worldIndex = 1,
            biome = biome,
            isBossLevel = false,
            width = 70f,
            height = WORLD_HEIGHT,
            groundY = GROUND_Y,
            spawnX = 2.0f,
            spawnY = GROUND_Y - 1.2f,
            platforms = platforms,
            spikes = spikes,
            springs = springs,
            checkpoints = checkpoints,
            coins = coins,
            stars = stars,
            powerUps = powerUps,
            enemies = enemies,
            boss = null,
            goal = goal
        )
    }

    /**
     * Second hand-crafted stage: continues the first world's green trail,
     * but changes the rhythm with raised ledges, pipes, short gaps and a
     * slightly more active enemy section.
     */
    private fun generateSecondLevel(): GameLevel {
        val levelNumber = 2
        val biome = biomeForLevel(levelNumber)
        val platforms = mutableListOf<Platform>()
        val spikes = mutableListOf<SpikeHazard>()
        val springs = mutableListOf<SpringPad>()
        val checkpoints = mutableListOf<CheckpointFlag>()
        val coins = mutableListOf<CoinPickup>()
        val stars = mutableListOf<StarPickup>()
        val powerUps = mutableListOf<PowerUpPickup>()
        val enemies = mutableListOf<Enemy>()
        var id = 1

        // Continue from the same grassy world with a different opening layout.
        platforms += Platform(id++, 0f, GROUND_Y, 13f, 4f, PlatformStyle.SOLID_GROUND)
        platforms += Platform(
            id = id++, x = 5.2f, y = GROUND_Y - 2.5f, w = 1f, h = 1f,
            style = PlatformStyle.QUESTION_BLOCK, reward = BlockReward.COIN
        )
        for (i in 0..4) {
            coins += CoinPickup(2.8f + i * 1.15f, GROUND_Y - 1.45f - (i % 2) * 0.55f, phase = i * 0.32f)
        }

        // Two offset stepping ledges make the player vary jump timing.
        platforms += Platform(id++, 15.0f, GROUND_Y - 0.9f, 3.2f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 20.0f, GROUND_Y - 1.8f, 3.4f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 25.0f, GROUND_Y, 10.5f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(16.6f, GROUND_Y - 2.25f, phase = 0.4f)
        coins += CoinPickup(21.7f, GROUND_Y - 3.1f, phase = 0.8f)
        stars += StarPickup(0, 21.7f, GROUND_Y - 4.0f, phase = 0.6f)

        // Pipe pair on the next safe stretch; the second is taller.
        platforms += Platform(id++, 28.6f, GROUND_Y - 1.55f, 1.45f, 1.55f, PlatformStyle.PIPE)
        platforms += Platform(id++, 32.0f, GROUND_Y - 2.15f, 1.45f, 2.15f, PlatformStyle.PIPE)
        platforms += Platform(
            id = id++, x = 35.1f, y = GROUND_Y - 2.7f, w = 1f, h = 1f,
            style = PlatformStyle.QUESTION_BLOCK, reward = BlockReward.POWER_UP
        )
        coins += CoinPickup(30.7f, GROUND_Y - 3.0f, phase = 1.0f)
        coins += CoinPickup(34.0f, GROUND_Y - 3.5f, phase = 1.3f)
        checkpoints += CheckpointFlag(x = 38.0f, y = GROUND_Y)

        // A short canyon crossing, with a low central stepping stone.
        platforms += Platform(id++, 38.0f, GROUND_Y, 5.0f, 4f, PlatformStyle.SOLID_GROUND)
        platforms += Platform(id++, 44.6f, GROUND_Y - 1.25f, 3.0f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 49.0f, GROUND_Y, 11.0f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(45.9f, GROUND_Y - 2.55f, phase = 1.5f)
        coins += CoinPickup(47.0f, GROUND_Y - 2.2f, phase = 1.8f)
        stars += StarPickup(1, 46.0f, GROUND_Y - 3.7f, phase = 1.2f)

        // One patrol enemy on a wide platform, followed by a raised reward route.
        enemies += spawnEnemy(
            id = 1, kind = EnemyKind.SPORE_WALKER, x = 55.0f, groundY = GROUND_Y,
            minX = 51.0f, maxX = 59.0f, worldIdx = 1
        )
        platforms += Platform(id++, 53.0f, GROUND_Y - 2.4f, 2.8f, 0.72f, PlatformStyle.FLOATING_STONE)
        coins += CoinPickup(54.4f, GROUND_Y - 3.55f, phase = 2.0f)
        stars += StarPickup(2, 55.0f, GROUND_Y - 4.2f, phase = 1.9f)

        // Final alternating platforms return to a broad, forgiving finish.
        platforms += Platform(id++, 62.0f, GROUND_Y - 1.0f, 3.0f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 67.0f, GROUND_Y - 1.8f, 3.2f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 72.0f, GROUND_Y, 7.0f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(63.5f, GROUND_Y - 2.35f, phase = 2.3f)
        coins += CoinPickup(68.6f, GROUND_Y - 3.1f, phase = 2.6f)

        val goal = GoalPortal(x = 75.0f, y = GROUND_Y - 2.4f, unlocked = true)
        return GameLevel(
            levelNumber = levelNumber,
            worldIndex = 1,
            biome = biome,
            isBossLevel = false,
            width = 80f,
            height = WORLD_HEIGHT,
            groundY = GROUND_Y,
            spawnX = 2.0f,
            spawnY = GROUND_Y - 1.2f,
            platforms = platforms,
            spikes = spikes,
            springs = springs,
            checkpoints = checkpoints,
            coins = coins,
            stars = stars,
            powerUps = powerUps,
            enemies = enemies,
            boss = null,
            goal = goal
        )
    }

    /**
     * Third stage of world one. Keeps the grassy setting and adds a gentle
     * moving-platform crossing plus a higher optional treasure route.
     */
    private fun generateThirdLevel(): GameLevel {
        val levelNumber = 3
        val biome = biomeForLevel(levelNumber)
        val platforms = mutableListOf<Platform>()
        val spikes = mutableListOf<SpikeHazard>()
        val springs = mutableListOf<SpringPad>()
        val checkpoints = mutableListOf<CheckpointFlag>()
        val coins = mutableListOf<CoinPickup>()
        val stars = mutableListOf<StarPickup>()
        val powerUps = mutableListOf<PowerUpPickup>()
        val enemies = mutableListOf<Enemy>()
        var id = 1

        platforms += Platform(id++, 0f, GROUND_Y, 12f, 4f, PlatformStyle.SOLID_GROUND)
        for (i in 0..4) {
            coins += CoinPickup(3.0f + i * 1.25f, GROUND_Y - 1.5f - (i % 2) * 0.45f, phase = i * 0.3f)
        }
        platforms += Platform(
            id = id++, x = 7.8f, y = GROUND_Y - 2.7f, w = 1f, h = 1f,
            style = PlatformStyle.QUESTION_BLOCK, reward = BlockReward.MULTI_COIN
        )

        // Low staircase and a broad landing.
        platforms += Platform(id++, 14.0f, GROUND_Y - 0.8f, 3.0f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 18.5f, GROUND_Y - 1.6f, 3.0f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 23.0f, GROUND_Y, 10.0f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(15.5f, GROUND_Y - 2.1f, phase = 0.5f)
        coins += CoinPickup(20.0f, GROUND_Y - 2.9f, phase = 0.9f)
        stars += StarPickup(0, 20.0f, GROUND_Y - 4.0f, phase = 0.7f)

        // Moving platform over a short gap; stable ground is provided on both sides.
        platforms += Platform(id++, 33.0f, GROUND_Y, 3.0f, 4f, PlatformStyle.SOLID_GROUND)
        platforms += Platform(
            id = id++, x = 36.5f, y = GROUND_Y - 1.0f, w = 2.8f, h = 0.68f,
            style = PlatformStyle.MOVING_HORIZONTAL, moveRange = 1.2f,
            moveSpeed = 1.15f, movePhase = 0.7f
        )
        platforms += Platform(id++, 41.0f, GROUND_Y, 9.0f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(37.8f, GROUND_Y - 2.25f, phase = 1.1f)
        coins += CoinPickup(39.0f, GROUND_Y - 2.0f, phase = 1.4f)
        checkpoints += CheckpointFlag(x = 44.0f, y = GROUND_Y)

        // A pipe and a small enemy patrol introduce a timing challenge.
        platforms += Platform(id++, 46.0f, GROUND_Y - 1.7f, 1.5f, 1.7f, PlatformStyle.PIPE)
        enemies += spawnEnemy(
            id = 1, kind = EnemyKind.SHELL_BEETLE, x = 47.8f, groundY = GROUND_Y,
            minX = 42.0f, maxX = 49.0f, worldIdx = 1
        )
        platforms += Platform(id++, 52.0f, GROUND_Y - 2.0f, 3.0f, 0.72f, PlatformStyle.FLOATING_STONE)
        coins += CoinPickup(53.5f, GROUND_Y - 3.1f, phase = 1.8f)
        stars += StarPickup(1, 53.5f, GROUND_Y - 4.3f, phase = 1.6f)
        platforms += Platform(id++, 57.0f, GROUND_Y, 8.0f, 4f, PlatformStyle.SOLID_GROUND)

        // Spring-assisted optional upper route, followed by a safe finish.
        springs += SpringPad(x = 60.0f, y = GROUND_Y - 0.45f)
        platforms += Platform(id++, 66.5f, GROUND_Y - 3.2f, 3.2f, 0.72f, PlatformStyle.FLOATING_STONE)
        coins += CoinPickup(68.0f, GROUND_Y - 4.35f, phase = 2.1f)
        stars += StarPickup(2, 68.0f, GROUND_Y - 5.2f, phase = 2.0f)
        platforms += Platform(id++, 71.0f, GROUND_Y, 10.0f, 4f, PlatformStyle.SOLID_GROUND)

        val goal = GoalPortal(x = 77.0f, y = GROUND_Y - 2.4f, unlocked = true)
        return GameLevel(
            levelNumber = levelNumber, worldIndex = 1, biome = biome, isBossLevel = false,
            width = 82f, height = WORLD_HEIGHT, groundY = GROUND_Y,
            spawnX = 2.0f, spawnY = GROUND_Y - 1.2f,
            platforms = platforms, spikes = spikes, springs = springs,
            checkpoints = checkpoints, coins = coins, stars = stars,
            powerUps = powerUps, enemies = enemies, boss = null, goal = goal
        )
    }

    /**
     * Fourth stage of world one. The route remains in the same world but
     * shifts to staggered ground islands, a short crumble section and a
     * spring-assisted jump. Hazards are clearly separated from landing zones.
     */
    private fun generateFourthLevel(): GameLevel {
        val levelNumber = 4
        val biome = biomeForLevel(levelNumber)
        val platforms = mutableListOf<Platform>()
        val spikes = mutableListOf<SpikeHazard>()
        val springs = mutableListOf<SpringPad>()
        val checkpoints = mutableListOf<CheckpointFlag>()
        val coins = mutableListOf<CoinPickup>()
        val stars = mutableListOf<StarPickup>()
        val powerUps = mutableListOf<PowerUpPickup>()
        val enemies = mutableListOf<Enemy>()
        var id = 1

        // Safe starting field with a raised block pair.
        platforms += Platform(id++, 0f, GROUND_Y, 14f, 4f, PlatformStyle.SOLID_GROUND)
        platforms += Platform(
            id = id++, x = 4.5f, y = GROUND_Y - 2.6f, w = 1f, h = 1f,
            style = PlatformStyle.QUESTION_BLOCK, reward = BlockReward.POWER_UP
        )
        platforms += Platform(id++, 9.0f, GROUND_Y - 1.0f, 2.8f, 0.72f, PlatformStyle.FLOATING_STONE)
        for (i in 0..4) {
            coins += CoinPickup(2.5f + i * 1.1f, GROUND_Y - 1.4f - (i % 2) * 0.6f, phase = i * 0.35f)
        }
        stars += StarPickup(0, 10.4f, GROUND_Y - 2.5f, phase = 0.4f)

        // Two small islands with a safe ground landing between them.
        platforms += Platform(id++, 17.0f, GROUND_Y, 5.0f, 4f, PlatformStyle.SOLID_GROUND)
        platforms += Platform(id++, 24.0f, GROUND_Y - 1.4f, 3.0f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 29.0f, GROUND_Y, 8.0f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(24.8f, GROUND_Y - 2.65f, phase = 0.8f)
        coins += CoinPickup(26.0f, GROUND_Y - 2.2f, phase = 1.1f)

        // Short crumbling bridge: each stone is separated but close enough to jump.
        platforms += Platform(id++, 38.0f, GROUND_Y, 3.0f, 4f, PlatformStyle.SOLID_GROUND)
        platforms += Platform(id++, 42.0f, GROUND_Y - 0.45f, 2.4f, 0.72f, PlatformStyle.CRUMBLING)
        platforms += Platform(id++, 45.3f, GROUND_Y - 0.45f, 2.4f, 0.72f, PlatformStyle.CRUMBLING)
        platforms += Platform(id++, 48.6f, GROUND_Y - 0.45f, 2.4f, 0.72f, PlatformStyle.CRUMBLING)
        platforms += Platform(id++, 52.0f, GROUND_Y, 9.0f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(43.2f, GROUND_Y - 1.8f, phase = 1.4f)
        coins += CoinPickup(46.5f, GROUND_Y - 1.8f, phase = 1.7f)
        coins += CoinPickup(49.8f, GROUND_Y - 1.8f, phase = 2.0f)
        checkpoints += CheckpointFlag(x = 55.0f, y = GROUND_Y)

        // A single ground enemy on the broad landing area.
        enemies += spawnEnemy(
            id = 1, kind = EnemyKind.SPORE_WALKER, x = 57.0f, groundY = GROUND_Y,
            minX = 53.0f, maxX = 60.0f, worldIdx = 1
        )

        // Spring jump to a high ledge; the next island is a safe landing.
        platforms += Platform(id++, 63.0f, GROUND_Y, 4.0f, 4f, PlatformStyle.SOLID_GROUND)
        springs += SpringPad(x = 65.0f, y = GROUND_Y - 0.45f)
        platforms += Platform(id++, 69.0f, GROUND_Y - 3.0f, 3.2f, 0.72f, PlatformStyle.FLOATING_STONE)
        coins += CoinPickup(70.5f, GROUND_Y - 4.15f, phase = 2.3f)
        stars += StarPickup(1, 70.5f, GROUND_Y - 5.0f, phase = 2.1f)
        platforms += Platform(id++, 74.0f, GROUND_Y, 8.0f, 4f, PlatformStyle.SOLID_GROUND)
        platforms += Platform(id++, 84.0f, GROUND_Y - 1.1f, 3.0f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 89.0f, GROUND_Y, 8.0f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(85.5f, GROUND_Y - 2.25f, phase = 2.6f)
        stars += StarPickup(2, 85.5f, GROUND_Y - 3.6f, phase = 2.5f)

        val goal = GoalPortal(x = 94.0f, y = GROUND_Y - 2.4f, unlocked = true)
        return GameLevel(
            levelNumber = levelNumber, worldIndex = 1, biome = biome, isBossLevel = false,
            width = 98f, height = WORLD_HEIGHT, groundY = GROUND_Y,
            spawnX = 2.0f, spawnY = GROUND_Y - 1.2f,
            platforms = platforms, spikes = spikes, springs = springs,
            checkpoints = checkpoints, coins = coins, stars = stars,
            powerUps = powerUps, enemies = enemies, boss = null, goal = goal
        )
    }


    /**
     * Fifth stage: a flowing grassland route with staggered islands,
     * a moving bridge, and a short enemy encounter.
     */
    private fun generateFifthLevel(): GameLevel {
        val levelNumber = 5
        val biome = biomeForLevel(levelNumber)
        val platforms = mutableListOf<Platform>()
        val spikes = mutableListOf<SpikeHazard>()
        val springs = mutableListOf<SpringPad>()
        val checkpoints = mutableListOf<CheckpointFlag>()
        val coins = mutableListOf<CoinPickup>()
        val stars = mutableListOf<StarPickup>()
        val powerUps = mutableListOf<PowerUpPickup>()
        val enemies = mutableListOf<Enemy>()
        var id = 1

        platforms += Platform(id++, 0f, GROUND_Y, 14f, 4f, PlatformStyle.SOLID_GROUND)
        platforms += Platform(id++, 6.0f, GROUND_Y - 2.5f, 1f, 1f, PlatformStyle.QUESTION_BLOCK, reward = BlockReward.COIN)
        for (i in 0..5) coins += CoinPickup(2.8f + i * 1.25f, GROUND_Y - 1.5f - (i % 2) * 0.45f, phase = i * 0.3f)
        stars += StarPickup(0, 10.5f, GROUND_Y - 3.2f, phase = 0.4f)

        // Raised stepping stones cross the first shallow gap.
        platforms += Platform(id++, 16f, GROUND_Y - 0.9f, 3.0f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 20.5f, GROUND_Y - 1.7f, 3.0f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 25f, GROUND_Y, 9f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(17.5f, GROUND_Y - 2.2f, phase = 0.7f)
        coins += CoinPickup(22f, GROUND_Y - 3.0f, phase = 1.0f)

        // Two pipes form a timing obstacle on a wide landing.
        platforms += Platform(id++, 27.5f, GROUND_Y - 1.45f, 1.4f, 1.45f, PlatformStyle.PIPE)
        platforms += Platform(id++, 32f, GROUND_Y - 2.0f, 1.4f, 2.0f, PlatformStyle.PIPE)
        enemies += spawnEnemy(1, EnemyKind.SPORE_WALKER, 36f, GROUND_Y, 34f, 40f, 1)
        checkpoints += CheckpointFlag(x = 39f, y = GROUND_Y)
        platforms += Platform(id++, 34f, GROUND_Y, 9f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(29.5f, GROUND_Y - 3.0f, phase = 1.3f)
        coins += CoinPickup(33.5f, GROUND_Y - 3.2f, phase = 1.6f)
        stars += StarPickup(1, 40f, GROUND_Y - 2.8f, phase = 1.2f)

        // Moving bridge over a wider canyon, with safe ground at both ends.
        platforms += Platform(id++, 45f, GROUND_Y, 3f, 4f, PlatformStyle.SOLID_GROUND)
        platforms += Platform(
            id = id++, x = 49f, y = GROUND_Y - 1.1f, w = 3.0f, h = 0.7f,
            style = PlatformStyle.MOVING_HORIZONTAL, moveRange = 1.0f,
            moveSpeed = 1.0f, movePhase = 0.8f
        )
        platforms += Platform(id++, 55f, GROUND_Y, 8f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(50.5f, GROUND_Y - 2.5f, phase = 1.9f)
        stars += StarPickup(2, 57.5f, GROUND_Y - 2.8f, phase = 2.0f)

        // A final low staircase returns to the finish runway.
        platforms += Platform(id++, 65f, GROUND_Y - 0.8f, 2.8f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 69.5f, GROUND_Y - 1.5f, 2.8f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 74f, GROUND_Y, 9f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(66.4f, GROUND_Y - 2.0f, phase = 2.3f)
        coins += CoinPickup(71f, GROUND_Y - 2.8f, phase = 2.6f)

        val goal = GoalPortal(x = 80f, y = GROUND_Y - 2.4f, unlocked = true)
        return GameLevel(
            levelNumber = levelNumber, worldIndex = 1, biome = biome, isBossLevel = false,
            width = 84f, height = WORLD_HEIGHT, groundY = GROUND_Y,
            spawnX = 2f, spawnY = GROUND_Y - 1.2f,
            platforms = platforms, spikes = spikes, springs = springs,
            checkpoints = checkpoints, coins = coins, stars = stars,
            powerUps = powerUps, enemies = enemies, boss = null, goal = goal
        )
    }

    /**
     * Sixth stage: a more vertical route with spring-assisted jumps,
     * crumbling stepping stones, and a tougher beetle encounter.
     */
    private fun generateSixthLevel(): GameLevel {
        val levelNumber = 6
        val biome = biomeForLevel(levelNumber)
        val platforms = mutableListOf<Platform>()
        val spikes = mutableListOf<SpikeHazard>()
        val springs = mutableListOf<SpringPad>()
        val checkpoints = mutableListOf<CheckpointFlag>()
        val coins = mutableListOf<CoinPickup>()
        val stars = mutableListOf<StarPickup>()
        val powerUps = mutableListOf<PowerUpPickup>()
        val enemies = mutableListOf<Enemy>()
        var id = 1

        platforms += Platform(id++, 0f, GROUND_Y, 12f, 4f, PlatformStyle.SOLID_GROUND)
        platforms += Platform(id++, 5.2f, GROUND_Y - 2.6f, 1f, 1f, PlatformStyle.QUESTION_BLOCK, reward = BlockReward.POWER_UP)
        for (i in 0..4) coins += CoinPickup(2.5f + i * 1.2f, GROUND_Y - 1.4f - (i % 2) * 0.5f, phase = i * 0.35f)

        // A spring launches the player to a high, optional reward ledge.
        springs += SpringPad(x = 9f, y = GROUND_Y - 0.45f)
        platforms += Platform(id++, 14f, GROUND_Y - 3.4f, 3.2f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 19f, GROUND_Y - 2.0f, 3.0f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 24f, GROUND_Y, 8f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(15.5f, GROUND_Y - 4.6f, phase = 0.6f)
        coins += CoinPickup(20.5f, GROUND_Y - 3.2f, phase = 0.9f)
        stars += StarPickup(0, 15.5f, GROUND_Y - 5.5f, phase = 0.7f)

        // Short crumble run: each stone is close enough for a deliberate jump.
        platforms += Platform(id++, 34f, GROUND_Y, 3.0f, 4f, PlatformStyle.SOLID_GROUND)
        platforms += Platform(id++, 38f, GROUND_Y - 0.4f, 2.4f, 0.72f, PlatformStyle.CRUMBLING)
        platforms += Platform(id++, 41.3f, GROUND_Y - 0.4f, 2.4f, 0.72f, PlatformStyle.CRUMBLING)
        platforms += Platform(id++, 44.6f, GROUND_Y - 0.4f, 2.4f, 0.72f, PlatformStyle.CRUMBLING)
        platforms += Platform(id++, 48f, GROUND_Y, 10f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(39.2f, GROUND_Y - 1.8f, phase = 1.2f)
        coins += CoinPickup(42.5f, GROUND_Y - 1.8f, phase = 1.5f)
        coins += CoinPickup(45.8f, GROUND_Y - 1.8f, phase = 1.8f)
        checkpoints += CheckpointFlag(x = 51f, y = GROUND_Y)
        enemies += spawnEnemy(1, EnemyKind.SHELL_BEETLE, 55f, GROUND_Y, 51f, 57f, 1)
        stars += StarPickup(1, 56.5f, GROUND_Y - 2.8f, phase = 1.4f)

        // Alternating ledges lead to the last safe island.
        platforms += Platform(id++, 61f, GROUND_Y - 1.0f, 3.0f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 65.5f, GROUND_Y - 2.0f, 3.0f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 70f, GROUND_Y, 7f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(62.5f, GROUND_Y - 2.2f, phase = 2.1f)
        coins += CoinPickup(67f, GROUND_Y - 3.2f, phase = 2.4f)
        stars += StarPickup(2, 67f, GROUND_Y - 4.2f, phase = 2.2f)

        // Finish with a broad landing and a final portal approach.
        platforms += Platform(id++, 79f, GROUND_Y - 1.0f, 3.0f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 84f, GROUND_Y, 10f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(80.5f, GROUND_Y - 2.2f, phase = 2.7f)

        val goal = GoalPortal(x = 91f, y = GROUND_Y - 2.4f, unlocked = true)
        return GameLevel(
            levelNumber = levelNumber, worldIndex = 1, biome = biome, isBossLevel = false,
            width = 96f, height = WORLD_HEIGHT, groundY = GROUND_Y,
            spawnX = 2f, spawnY = GROUND_Y - 1.2f,
            platforms = platforms, spikes = spikes, springs = springs,
            checkpoints = checkpoints, coins = coins, stars = stars,
            powerUps = powerUps, enemies = enemies, boss = null, goal = goal
        )
    }


    /**
     * Seventh stage: a winding route through grassy platforms, with a
     * moving lift and a pair of carefully spaced enemy encounters.
     */
    private fun generateSeventhLevel(): GameLevel {
        val levelNumber = 7
        val biome = biomeForLevel(levelNumber)
        val platforms = mutableListOf<Platform>()
        val spikes = mutableListOf<SpikeHazard>()
        val springs = mutableListOf<SpringPad>()
        val checkpoints = mutableListOf<CheckpointFlag>()
        val coins = mutableListOf<CoinPickup>()
        val stars = mutableListOf<StarPickup>()
        val powerUps = mutableListOf<PowerUpPickup>()
        val enemies = mutableListOf<Enemy>()
        var id = 1

        platforms += Platform(id++, 0f, GROUND_Y, 13f, 4f, PlatformStyle.SOLID_GROUND)
        platforms += Platform(id++, 5.5f, GROUND_Y - 2.6f, 1f, 1f, PlatformStyle.QUESTION_BLOCK, reward = BlockReward.MULTI_COIN)
        for (i in 0..5) coins += CoinPickup(2.5f + i * 1.15f, GROUND_Y - 1.4f - (i % 2) * 0.5f, phase = i * 0.32f)

        // Alternating ledges lead down to a wide resting island.
        platforms += Platform(id++, 15f, GROUND_Y - 1.0f, 3f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 19.5f, GROUND_Y - 2.0f, 3f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 24f, GROUND_Y - 0.8f, 3f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 29f, GROUND_Y, 8f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(16.5f, GROUND_Y - 2.3f, phase = 0.5f)
        coins += CoinPickup(21f, GROUND_Y - 3.2f, phase = 0.8f)
        stars += StarPickup(0, 21f, GROUND_Y - 4.1f, phase = 0.7f)

        // Moving lift crosses the middle gap; both ends have safe landings.
        platforms += Platform(id++, 39f, GROUND_Y, 3.2f, 4f, PlatformStyle.SOLID_GROUND)
        platforms += Platform(
            id = id++, x = 43.2f, y = GROUND_Y - 1.2f, w = 3.0f, h = 0.7f,
            style = PlatformStyle.MOVING_VERTICAL, moveRange = 1.0f,
            moveSpeed = 1.0f, movePhase = 0.5f
        )
        platforms += Platform(id++, 48f, GROUND_Y, 9f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(44.7f, GROUND_Y - 3.0f, phase = 1.2f)
        coins += CoinPickup(46.0f, GROUND_Y - 2.5f, phase = 1.5f)
        checkpoints += CheckpointFlag(x = 52f, y = GROUND_Y)
        enemies += spawnEnemy(1, EnemyKind.SPORE_WALKER, 54f, GROUND_Y, 50f, 56f, 1)

        // A spring launches an optional high route before the finish.
        platforms += Platform(id++, 59f, GROUND_Y, 5f, 4f, PlatformStyle.SOLID_GROUND)
        springs += SpringPad(x = 61.5f, y = GROUND_Y - 0.45f)
        platforms += Platform(id++, 67f, GROUND_Y - 3.2f, 3.2f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 72f, GROUND_Y - 1.2f, 3.2f, 0.72f, PlatformStyle.FLOATING_STONE)
        coins += CoinPickup(68.6f, GROUND_Y - 4.4f, phase = 1.9f)
        stars += StarPickup(1, 68.6f, GROUND_Y - 5.2f, phase = 1.8f)
        platforms += Platform(id++, 77f, GROUND_Y, 9f, 4f, PlatformStyle.SOLID_GROUND)
        enemies += spawnEnemy(2, EnemyKind.SHELL_BEETLE, 82f, GROUND_Y, 79f, 85f, 1)
        coins += CoinPickup(79f, GROUND_Y - 1.7f, phase = 2.2f)
        stars += StarPickup(2, 84f, GROUND_Y - 2.8f, phase = 2.4f)

        val goal = GoalPortal(x = 84f, y = GROUND_Y - 2.4f, unlocked = true)
        return GameLevel(
            levelNumber = levelNumber, worldIndex = 1, biome = biome, isBossLevel = false,
            width = 88f, height = WORLD_HEIGHT, groundY = GROUND_Y,
            spawnX = 2f, spawnY = GROUND_Y - 1.2f,
            platforms = platforms, spikes = spikes, springs = springs,
            checkpoints = checkpoints, coins = coins, stars = stars,
            powerUps = powerUps, enemies = enemies, boss = null, goal = goal
        )
    }

    /**
     * Eighth stage: a longer challenge with a low passage, short crumble
     * bridge and a spring-assisted upper shortcut. The main route stays fair.
     */
    private fun generateEighthLevel(): GameLevel {
        val levelNumber = 8
        val biome = biomeForLevel(levelNumber)
        val platforms = mutableListOf<Platform>()
        val spikes = mutableListOf<SpikeHazard>()
        val springs = mutableListOf<SpringPad>()
        val checkpoints = mutableListOf<CheckpointFlag>()
        val coins = mutableListOf<CoinPickup>()
        val stars = mutableListOf<StarPickup>()
        val powerUps = mutableListOf<PowerUpPickup>()
        val enemies = mutableListOf<Enemy>()
        var id = 1

        platforms += Platform(id++, 0f, GROUND_Y, 15f, 4f, PlatformStyle.SOLID_GROUND)
        platforms += Platform(id++, 7f, GROUND_Y - 1.9f, 4.5f, 0.82f, PlatformStyle.BRICK_BLOCK)
        platforms += Platform(id++, 12.2f, GROUND_Y - 2.8f, 1f, 1f, PlatformStyle.QUESTION_BLOCK, reward = BlockReward.POWER_UP)
        for (i in 0..5) coins += CoinPickup(3f + i * 1.15f, GROUND_Y - 1.5f - (i % 2) * 0.55f, phase = i * 0.34f)
        stars += StarPickup(0, 12.8f, GROUND_Y - 4.0f, phase = 0.5f)

        // Two wide stepping platforms cross a shallow canyon.
        platforms += Platform(id++, 17f, GROUND_Y - 0.9f, 3.4f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 22f, GROUND_Y - 1.8f, 3.4f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 27f, GROUND_Y, 10f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(18.7f, GROUND_Y - 2.2f, phase = 0.8f)
        coins += CoinPickup(23.7f, GROUND_Y - 3.1f, phase = 1.1f)
        stars += StarPickup(1, 23.7f, GROUND_Y - 4.0f, phase = 0.9f)

        // Short crumble bridge; checkpoint is placed on the landing island.
        platforms += Platform(id++, 39f, GROUND_Y, 3.2f, 4f, PlatformStyle.SOLID_GROUND)
        platforms += Platform(id++, 43.2f, GROUND_Y - 0.45f, 2.5f, 0.72f, PlatformStyle.CRUMBLING)
        platforms += Platform(id++, 46.5f, GROUND_Y - 0.45f, 2.5f, 0.72f, PlatformStyle.CRUMBLING)
        platforms += Platform(id++, 49.8f, GROUND_Y - 0.45f, 2.5f, 0.72f, PlatformStyle.CRUMBLING)
        platforms += Platform(id++, 53.2f, GROUND_Y, 9f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(44.4f, GROUND_Y - 1.8f, phase = 1.4f)
        coins += CoinPickup(47.7f, GROUND_Y - 1.8f, phase = 1.7f)
        coins += CoinPickup(51f, GROUND_Y - 1.8f, phase = 2.0f)
        checkpoints += CheckpointFlag(x = 56f, y = GROUND_Y)
        enemies += spawnEnemy(1, EnemyKind.SHELL_BEETLE, 59f, GROUND_Y, 55f, 61f, 1)

        // Spring route rewards precise timing but a broad ground route follows.
        platforms += Platform(id++, 64f, GROUND_Y, 5f, 4f, PlatformStyle.SOLID_GROUND)
        springs += SpringPad(x = 66.5f, y = GROUND_Y - 0.45f)
        platforms += Platform(id++, 72f, GROUND_Y - 3.4f, 3.2f, 0.72f, PlatformStyle.FLOATING_STONE)
        coins += CoinPickup(73.5f, GROUND_Y - 4.6f, phase = 2.3f)
        stars += StarPickup(2, 73.5f, GROUND_Y - 5.3f, phase = 2.2f)
        platforms += Platform(id++, 78f, GROUND_Y, 12f, 4f, PlatformStyle.SOLID_GROUND)
        platforms += Platform(id++, 85f, GROUND_Y - 1.0f, 2.8f, 0.72f, PlatformStyle.FLOATING_STONE)
        coins += CoinPickup(86.4f, GROUND_Y - 2.2f, phase = 2.6f)

        val goal = GoalPortal(x = 88f, y = GROUND_Y - 2.4f, unlocked = true)
        return GameLevel(
            levelNumber = levelNumber, worldIndex = 1, biome = biome, isBossLevel = false,
            width = 92f, height = WORLD_HEIGHT, groundY = GROUND_Y,
            spawnX = 2f, spawnY = GROUND_Y - 1.2f,
            platforms = platforms, spikes = spikes, springs = springs,
            checkpoints = checkpoints, coins = coins, stars = stars,
            powerUps = powerUps, enemies = enemies, boss = null, goal = goal
        )
    }


    /**
     * Ninth stage: a final varied grassland challenge before the first boss.
     * Alternates low passages, staggered platforms and a moving bridge.
     */
    private fun generateNinthLevel(): GameLevel {
        val levelNumber = 9
        val biome = biomeForLevel(levelNumber)
        val platforms = mutableListOf<Platform>()
        val spikes = mutableListOf<SpikeHazard>()
        val springs = mutableListOf<SpringPad>()
        val checkpoints = mutableListOf<CheckpointFlag>()
        val coins = mutableListOf<CoinPickup>()
        val stars = mutableListOf<StarPickup>()
        val powerUps = mutableListOf<PowerUpPickup>()
        val enemies = mutableListOf<Enemy>()
        var id = 1

        // Opening run: a low roof teaches the player to crouch.
        platforms += Platform(id++, 0f, GROUND_Y, 16f, 4f, PlatformStyle.SOLID_GROUND)
        platforms += Platform(id++, 7.5f, GROUND_Y - 1.65f, 4.2f, 0.82f, PlatformStyle.BRICK_BLOCK)
        platforms += Platform(id++, 13f, GROUND_Y - 2.4f, 1f, 1f, PlatformStyle.QUESTION_BLOCK, reward = BlockReward.COIN)
        for (i in 0..5) coins += CoinPickup(2.5f + i * 1.25f, GROUND_Y - 1.4f - (i % 2) * 0.45f, phase = i * 0.3f)
        stars += StarPickup(0, 13.5f, GROUND_Y - 3.8f, phase = 0.4f)

        // A three-step ascent across the first gap.
        platforms += Platform(id++, 18f, GROUND_Y - 0.8f, 3.0f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 22.5f, GROUND_Y - 1.8f, 3.0f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 27f, GROUND_Y - 0.8f, 3.0f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 32f, GROUND_Y, 9f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(19.5f, GROUND_Y - 2.1f, phase = 0.7f)
        coins += CoinPickup(24f, GROUND_Y - 3.0f, phase = 1.0f)
        stars += StarPickup(1, 24f, GROUND_Y - 4.0f, phase = 0.9f)
        enemies += spawnEnemy(1, EnemyKind.SPORE_WALKER, 36f, GROUND_Y, 33f, 40f, 1)

        // Moving bridge over a wider gap, with safe landing islands.
        platforms += Platform(id++, 43f, GROUND_Y, 3.2f, 4f, PlatformStyle.SOLID_GROUND)
        platforms += Platform(
            id = id++, x = 47.2f, y = GROUND_Y - 1.2f, w = 3.0f, h = 0.7f,
            style = PlatformStyle.MOVING_HORIZONTAL, moveRange = 1.25f,
            moveSpeed = 1.0f, movePhase = 1.1f
        )
        platforms += Platform(id++, 53f, GROUND_Y, 9f, 4f, PlatformStyle.SOLID_GROUND)
        coins += CoinPickup(48.7f, GROUND_Y - 3.0f, phase = 1.4f)
        checkpoints += CheckpointFlag(x = 57f, y = GROUND_Y)
        enemies += spawnEnemy(2, EnemyKind.SHELL_BEETLE, 59f, GROUND_Y, 55f, 61f, 1)

        // Spring-assisted upper route offers the last hidden star.
        platforms += Platform(id++, 64f, GROUND_Y, 5f, 4f, PlatformStyle.SOLID_GROUND)
        springs += SpringPad(x = 66.5f, y = GROUND_Y - 0.45f)
        platforms += Platform(id++, 72f, GROUND_Y - 3.5f, 3.2f, 0.72f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(id++, 77f, GROUND_Y - 1.7f, 3.2f, 0.72f, PlatformStyle.FLOATING_STONE)
        coins += CoinPickup(73.5f, GROUND_Y - 4.7f, phase = 1.9f)
        stars += StarPickup(2, 73.5f, GROUND_Y - 5.4f, phase = 2.0f)

        // Final safe runway before the stage exit.
        platforms += Platform(id++, 82f, GROUND_Y, 12f, 4f, PlatformStyle.SOLID_GROUND)
        platforms += Platform(id++, 87f, GROUND_Y - 1.0f, 2.8f, 0.72f, PlatformStyle.FLOATING_STONE)
        coins += CoinPickup(88.4f, GROUND_Y - 2.2f, phase = 2.3f)

        val goal = GoalPortal(x = 91f, y = GROUND_Y - 2.4f, unlocked = true)
        return GameLevel(
            levelNumber = levelNumber, worldIndex = 1, biome = biome, isBossLevel = false,
            width = 96f, height = WORLD_HEIGHT, groundY = GROUND_Y,
            spawnX = 2f, spawnY = GROUND_Y - 1.2f,
            platforms = platforms, spikes = spikes, springs = springs,
            checkpoints = checkpoints, coins = coins, stars = stars,
            powerUps = powerUps, enemies = enemies, boss = null, goal = goal
        )
    }

    private fun generateBossLevel(levelNumber: Int): GameLevel {
        val biome = biomeForLevel(levelNumber)
        val worldIdx = ((levelNumber - 1) / 10) + 1
        // The first boss gets a wider, more forgiving arena; later worlds
        // keep the tighter arena and scale the challenge naturally.
        val firstWorldBoss = worldIdx == 1
        val arenaWidth = if (firstWorldBoss) 30f else 26f
        val platforms = mutableListOf<Platform>()
        val spikes = mutableListOf<SpikeHazard>()
        val springs = mutableListOf<SpringPad>()
        val checkpoints = mutableListOf<CheckpointFlag>()
        val coins = mutableListOf<CoinPickup>()
        val stars = mutableListOf<StarPickup>()
        val powerUps = mutableListOf<PowerUpPickup>()
        val enemies = mutableListOf<Enemy>()
        var nextId = 1

        // Solid arena floor
        platforms += Platform(nextId++, 0f, GROUND_Y, arenaWidth, 4.0f, PlatformStyle.SOLID_GROUND)
        // Outer walls so neither player nor boss can escape arena
        platforms += Platform(nextId++, -1.5f, 0f, 1.5f, WORLD_HEIGHT, PlatformStyle.SOLID_GROUND)
        platforms += Platform(nextId++, arenaWidth, 0f, 1.5f, WORLD_HEIGHT, PlatformStyle.SOLID_GROUND)

        // Broad side ledges and a central high route create readable escape options.
        platforms += Platform(nextId++, 3.5f, GROUND_Y - 2.5f, 4.2f, 0.7f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(nextId++, arenaWidth - 7.7f, GROUND_Y - 2.5f, 4.2f, 0.7f, PlatformStyle.FLOATING_STONE)
        platforms += Platform(nextId++, 11.0f, GROUND_Y - 4.5f, 6.0f, 0.7f, PlatformStyle.FLOATING_STONE)
        if (firstWorldBoss) {
            // A low center step gives new players a safer way to reach the upper ledge.
            platforms += Platform(nextId++, 13.0f, GROUND_Y - 2.0f, 4.0f, 0.65f, PlatformStyle.FLOATING_STONE)
            checkpoints += CheckpointFlag(x = 3.0f, y = GROUND_Y)
        }

        // Reward question blocks in arena upper corners
        platforms += Platform(
            id = nextId++,
            x = 5.4f,
            y = GROUND_Y - 5.4f,
            w = 1.0f,
            h = 1.0f,
            style = PlatformStyle.QUESTION_BLOCK,
            reward = BlockReward.POWER_UP
        )
        platforms += Platform(
            id = nextId++,
            x = arenaWidth - 6.4f,
            y = GROUND_Y - 5.4f,
            w = 1.0f,
            h = 1.0f,
            style = PlatformStyle.QUESTION_BLOCK,
            reward = BlockReward.STAR_SHIELD
        )

        // Corner spring pads for fast vertical repositioning
        springs += SpringPad(x = 1.4f, y = GROUND_Y - 0.45f)
        springs += SpringPad(x = arenaWidth - 2.55f, y = GROUND_Y - 0.45f)

        // Coin arcs across the upper arena
        for (i in 0..4) {
            coins += CoinPickup(4.5f + i * 0.75f, GROUND_Y - 3.6f, phase = i * 0.4f)
            coins += CoinPickup(arenaWidth - 7.5f + i * 0.75f, GROUND_Y - 3.6f, phase = i * 0.4f + 1.2f)
        }
        // Center star + flank stars (auto-awarded / collectible during fight)
        stars += StarPickup(0, 6.0f, GROUND_Y - 6.9f, phase = 0f)
        stars += StarPickup(1, arenaWidth * 0.5f, GROUND_Y - 6.0f, phase = 1.1f)
        stars += StarPickup(2, arenaWidth - 6.0f, GROUND_Y - 6.9f, phase = 2.2f)

        // Starter Fire Flower right near spawn so player immediately feels heroic
        powerUps += PowerUpPickup(
            x = 5.2f,
            y = GROUND_Y - 1.1f,
            vx = 0f,
            vy = 0f,
            kind = PowerUpKind.FIRE_FLOWER
        )

        // The Spore King is the first major fight: a little less health and
        // slower movement leave room to learn its attack rhythm.
        val bossHp = 6 + worldIdx - 1 // Keep the first boss at 6 HP; scale by world
        val boss = Boss(
            kind = bossKindForWorld(worldIdx),
            nameFa = biome.bossNameFa,
            x = arenaWidth - 7.2f,
            y = GROUND_Y - 2.35f,
            w = 2.4f,
            h = 2.3f,
            vx = -(if (firstWorldBoss) 1.9f else 2.4f + worldIdx * 0.22f),
            hp = bossHp,
            maxHp = bossHp,
            arenaMinX = 1.2f,
            arenaMaxX = arenaWidth - 3.6f,
            groundY = GROUND_Y,
            attackTimer = if (firstWorldBoss) 2.1f else 1.6f,
            jumpCooldown = if (firstWorldBoss) 3.2f else 2.6f,
            dropCooldown = if (firstWorldBoss) 8.0f else 7.0f
        )

        val goal = GoalPortal(x = arenaWidth - 3.6f, y = GROUND_Y - 2.4f, unlocked = false)

        return GameLevel(
            levelNumber = levelNumber,
            worldIndex = worldIdx,
            biome = biome,
            isBossLevel = true,
            width = arenaWidth,
            height = WORLD_HEIGHT,
            groundY = GROUND_Y,
            spawnX = 2.4f,
            spawnY = GROUND_Y - 1.2f,
            platforms = platforms,
            spikes = spikes,
            springs = springs,
            checkpoints = checkpoints,
            coins = coins,
            stars = stars,
            powerUps = powerUps,
            enemies = enemies,
            boss = boss,
            goal = goal
        )
    }

    private fun generateStandardLevel(levelNumber: Int): GameLevel {
        val biome = biomeForLevel(levelNumber)
        val worldIdx = ((levelNumber - 1) / 10) + 1
        val stageInWorld = ((levelNumber - 1) % 10) + 1 // 1..9
        val rng = Random(levelNumber * 7919 + worldIdx * 101)

        val platforms = mutableListOf<Platform>()
        val spikes = mutableListOf<SpikeHazard>()
        val springs = mutableListOf<SpringPad>()
        val checkpoints = mutableListOf<CheckpointFlag>()
        val coins = mutableListOf<CoinPickup>()
        val stars = mutableListOf<StarPickup>()
        val powerUps = mutableListOf<PowerUpPickup>()
        val enemies = mutableListOf<Enemy>()
        var nextId = 1
        var nextEnemyId = 1

        // Invisible left boundary wall
        platforms += Platform(nextId++, -1.5f, 0f, 1.5f, WORLD_HEIGHT, PlatformStyle.SOLID_GROUND)

        // Safe generous start runway
        var cursorX = 0f
        val startRunWidth = 11f
        platforms += Platform(nextId++, cursorX, GROUND_Y, startRunWidth, 4.0f, PlatformStyle.SOLID_GROUND)

        // Welcome coin arc & starter ? block
        for (i in 0..3) {
            coins += CoinPickup(4.2f + i * 0.9f, GROUND_Y - 1.4f - sin(i / 3f * PI.toFloat()) * 0.8f, phase = i * 0.35f)
        }
        platforms += Platform(
            id = nextId++,
            x = 7.4f,
            y = GROUND_Y - 2.9f,
            w = 1.0f,
            h = 1.0f,
            style = PlatformStyle.QUESTION_BLOCK,
            reward = if (levelNumber == 1) BlockReward.POWER_UP else if (rng.nextFloat() < 0.65f) BlockReward.POWER_UP else BlockReward.MULTI_COIN
        )
        cursorX += startRunWidth

        val segmentCount = (5 + (worldIdx / 2) + (stageInWorld / 3)).coerceIn(5, 9)
        val checkpointSegment = segmentCount / 2
        val starSegments = setOf(1, checkpointSegment, segmentCount - 1).take(3).toMutableList()
        var starsPlaced = 0

        for (seg in 0 until segmentCount) {
            // Checkpoint midway with a calming rest island and power-up
            if (seg == checkpointSegment) {
                val restW = 8.5f
                platforms += Platform(nextId++, cursorX, GROUND_Y, restW, 4.0f, PlatformStyle.SOLID_GROUND)
                checkpoints += CheckpointFlag(x = cursorX + 3.2f, y = GROUND_Y)
                platforms += Platform(
                    id = nextId++,
                    x = cursorX + 5.2f,
                    y = GROUND_Y - 2.9f,
                    w = 1.0f,
                    h = 1.0f,
                    style = PlatformStyle.QUESTION_BLOCK,
                    reward = if (rng.nextFloat() < 0.45f) BlockReward.STAR_SHIELD else BlockReward.POWER_UP
                )
                if (starsPlaced < 3) {
                    stars += StarPickup(starsPlaced++, cursorX + 5.7f, GROUND_Y - 4.7f, phase = 0.8f)
                }
                cursorX += restW
            }

            val pattern = (levelNumber * 3 + seg * 7 + rng.nextInt(10)) % 10
            val gap = (1.8f + rng.nextFloat() * (1.0f + worldIdx * 0.08f)).coerceAtMost(3.4f)

            when (pattern) {
                0 -> {
                    // Classic brick & question stretch with patrolling enemy
                    cursorX += gap
                    val segW = 9.5f + rng.nextInt(3)
                    platforms += Platform(nextId++, cursorX, GROUND_Y, segW, 4.0f, PlatformStyle.SOLID_GROUND)

                    // Overhead brick strip
                    val bx = cursorX + 2.5f
                    for (k in 0..3) {
                        platforms += Platform(
                            id = nextId++,
                            x = bx + k * 1.02f,
                            y = GROUND_Y - 3.0f,
                            w = 1.0f,
                            h = 1.0f,
                            style = if (k == 1 || k == 3) PlatformStyle.QUESTION_BLOCK else PlatformStyle.BRICK_BLOCK,
                            reward = if (k == 3) BlockReward.MULTI_COIN else BlockReward.COIN
                        )
                    }
                    // Arc of coins above bricks
                    for (k in 0..3) {
                        coins += CoinPickup(bx + 0.5f + k * 1.02f, GROUND_Y - 4.5f, phase = k * 0.4f)
                    }

                    // Ground enemy
                    val kind = pickEnemyKind(worldIdx, rng, allowFlying = false)
                    enemies += spawnEnemy(nextEnemyId++, kind, cursorX + segW * 0.58f, GROUND_Y, cursorX + 0.6f, cursorX + segW - 1.4f, worldIdx)

                    if (worldIdx >= 3 && rng.nextFloat() < 0.55f) {
                        enemies += spawnEnemy(nextEnemyId++, EnemyKind.SKY_WING, cursorX + segW * 0.3f, GROUND_Y - 2.6f, cursorX, cursorX + segW - 1f, worldIdx)
                    }
                    cursorX += segW
                }

                1 -> {
                    // Stepped floating islands with coins and star above
                    cursorX += gap * 0.85f
                    val stepW = 3.2f
                    val steps = 3
                    for (s in 0 until steps) {
                        val sy = GROUND_Y - 1.1f * (s + 1)
                        platforms += Platform(nextId++, cursorX, sy, stepW, 0.72f, PlatformStyle.FLOATING_STONE)
                        coins += CoinPickup(cursorX + stepW * 0.5f, sy - 1.15f, phase = s * 0.5f)
                        if (s == 1 && starsPlaced < 3 && (seg in starSegments || rng.nextFloat() < 0.4f)) {
                            stars += StarPickup(starsPlaced++, cursorX + stepW * 0.5f, sy - 2.5f, phase = 1.4f)
                        }
                        if (s == 2 && rng.nextFloat() < 0.55f) {
                            enemies += spawnEnemy(nextEnemyId++, EnemyKind.SPORE_WALKER, cursorX + 1.0f, sy, cursorX + 0.1f, cursorX + stepW - 0.9f, worldIdx)
                        }
                        cursorX += stepW + 1.75f
                    }
                }

                2 -> {
                    // Moving platform bridge over canyon
                    val baseStart = cursorX
                    platforms += Platform(nextId++, baseStart, GROUND_Y, 3.0f, 4.0f, PlatformStyle.SOLID_GROUND)
                    cursorX += 3.0f

                    val moveRange = 2.6f
                    val mvX = cursorX + 0.8f
                    val isVertical = worldIdx >= 4 && rng.nextFloat() < 0.4f
                    platforms += Platform(
                        id = nextId++,
                        x = mvX,
                        y = if (isVertical) GROUND_Y - 1.6f else GROUND_Y - 0.8f,
                        w = 3.0f,
                        h = 0.68f,
                        style = if (isVertical) PlatformStyle.MOVING_VERTICAL else PlatformStyle.MOVING_HORIZONTAL,
                        moveRange = if (isVertical) 1.8f else moveRange,
                        moveSpeed = 1.3f + worldIdx * 0.08f,
                        movePhase = rng.nextFloat() * PI.toFloat() * 2f
                    )
                    for (k in 0..3) {
                        coins += CoinPickup(mvX + 0.5f + k * 1.1f, GROUND_Y - 2.8f, phase = k * 0.35f)
                    }
                    cursorX += if (isVertical) 4.6f else moveRange + 4.4f
                    platforms += Platform(nextId++, cursorX, GROUND_Y, 3.6f, 4.0f, PlatformStyle.SOLID_GROUND)
                    cursorX += 3.6f
                }

                3 -> {
                    // Springboard sky vault with rich golden arc & star
                    val padLandW = 4.6f
                    platforms += Platform(nextId++, cursorX + 0.5f, GROUND_Y, padLandW, 4.0f, PlatformStyle.SOLID_GROUND)
                    springs += SpringPad(x = cursorX + 2.4f, y = GROUND_Y - 0.45f)

                    // High coin rainbow
                    for (k in 0..5) {
                        val t = k / 5f
                        coins += CoinPickup(
                            cursorX + 3.0f + k * 1.0f,
                            GROUND_Y - 2.4f - sin(t * PI.toFloat()) * 3.1f,
                            phase = k * 0.25f
                        )
                    }
                    // High bonus ledge with star
                    val ledgeX = cursorX + 4.8f
                    platforms += Platform(nextId++, ledgeX, GROUND_Y - 4.4f, 3.4f, 0.72f, PlatformStyle.FLOATING_STONE)
                    if (starsPlaced < 3) {
                        stars += StarPickup(starsPlaced++, ledgeX + 1.7f, GROUND_Y - 5.6f, phase = 0.5f)
                    }
                    // Lower safe landing with patrolling enemy
                    cursorX += padLandW + 1.4f
                    platforms += Platform(nextId++, cursorX, GROUND_Y, 6.2f, 4.0f, PlatformStyle.SOLID_GROUND)
                    enemies += spawnEnemy(nextEnemyId++, pickEnemyKind(worldIdx, rng, allowFlying = false), cursorX + 2.4f, GROUND_Y, cursorX + 0.4f, cursorX + 5.2f, worldIdx)
                    cursorX += 6.2f
                }

                4 -> {
                    // Pipe obstacles & spike hazard challenge
                    cursorX += gap * 0.8f
                    val segW = 11.5f
                    platforms += Platform(nextId++, cursorX, GROUND_Y, segW, 4.0f, PlatformStyle.SOLID_GROUND)
                    // Pipe 1
                    platforms += Platform(nextId++, cursorX + 2.2f, GROUND_Y - 1.9f, 1.55f, 1.9f, PlatformStyle.PIPE)
                    // Safe spike patch between pipes
                    spikes += SpikeHazard(x = cursorX + 4.4f, y = GROUND_Y - 0.52f, w = 1.6f)
                    coins += CoinPickup(cursorX + 5.2f, GROUND_Y - 2.5f, phase = 0.2f)
                    coins += CoinPickup(cursorX + 5.2f, GROUND_Y - 3.6f, phase = 0.6f)
                    // Pipe 2 (slightly taller)
                    platforms += Platform(nextId++, cursorX + 6.7f, GROUND_Y - 2.5f, 1.55f, 2.5f, PlatformStyle.PIPE)
                    // Enemy past pipe 2
                    enemies += spawnEnemy(nextEnemyId++, pickEnemyKind(worldIdx, rng, allowFlying = true), cursorX + 9.4f, GROUND_Y, cursorX + 8.3f, cursorX + segW - 1.1f, worldIdx)
                    cursorX += segW
                }

                5 -> {
                    // Crumbling stone sprint with floating reward block
                    cursorX += gap * 0.7f
                    val startX = cursorX
                    platforms += Platform(nextId++, startX, GROUND_Y, 3.0f, 4.0f, PlatformStyle.SOLID_GROUND)
                    cursorX += 3.8f
                    for (c in 0..2) {
                        platforms += Platform(nextId++, cursorX, GROUND_Y - (c % 2) * 0.9f, 2.2f, 0.72f, PlatformStyle.CRUMBLING)
                        coins += CoinPickup(cursorX + 1.1f, GROUND_Y - (c % 2) * 0.9f - 1.3f, phase = c * 0.4f)
                        cursorX += 3.3f
                    }
                    platforms += Platform(
                        id = nextId++,
                        x = startX + 7.2f,
                        y = GROUND_Y - 3.8f,
                        w = 1.0f,
                        h = 1.0f,
                        style = PlatformStyle.QUESTION_BLOCK,
                        reward = BlockReward.POWER_UP
                    )
                    platforms += Platform(nextId++, cursorX, GROUND_Y, 4.0f, 4.0f, PlatformStyle.SOLID_GROUND)
                    cursorX += 4.0f
                }
                6 -> {
                    // Zig-zag staircase across a deep canyon
                    cursorX += gap
                    val heights = listOf(1.0f, 2.4f, 1.3f, 3.0f, 1.7f)
                    for (k in heights.indices) {
                        val y = GROUND_Y - heights[k] - 0.65f
                        val w = if (k == 2) 3.6f else 2.8f
                        platforms += Platform(nextId++, cursorX, y, w, 0.72f, PlatformStyle.FLOATING_STONE)
                        coins += CoinPickup(cursorX + w * 0.5f, y - 1.0f, phase = k * 0.42f)
                        if (k == 2 && starsPlaced < 3) {
                            stars += StarPickup(starsPlaced++, cursorX + w * 0.5f, y - 1.9f, phase = 0.7f)
                        }
                        if (k == 3 && rng.nextFloat() < 0.5f) {
                            enemies += spawnEnemy(nextEnemyId++, EnemyKind.SKY_WING, cursorX + 0.8f, GROUND_Y - 1.0f, cursorX, cursorX + w, worldIdx)
                        }
                        cursorX += w + 1.15f
                    }
                    platforms += Platform(nextId++, cursorX, GROUND_Y, 4.2f, 4.0f, PlatformStyle.SOLID_GROUND)
                    cursorX += 4.2f
                }

                7 -> {
                    // Three-part moving bridge with alternating directions and heights
                    val landW = 2.8f
                    platforms += Platform(nextId++, cursorX, GROUND_Y, landW, 4.0f, PlatformStyle.SOLID_GROUND)
                    cursorX += landW
                    for (k in 0..2) {
                        val vertical = (k + stageInWorld + worldIdx) % 2 == 0
                        val px = cursorX + 0.65f
                        val py = if (vertical) GROUND_Y - 2.0f else GROUND_Y - 1.0f
                        platforms += Platform(
                            id = nextId++, x = px, y = py, w = 2.7f, h = 0.68f,
                            style = if (vertical) PlatformStyle.MOVING_VERTICAL else PlatformStyle.MOVING_HORIZONTAL,
                            moveRange = if (vertical) 1.35f else 2.0f,
                            moveSpeed = 1.0f + worldIdx * 0.07f,
                            movePhase = rng.nextFloat() * PI.toFloat() * 2f
                        )
                        coins += CoinPickup(px + 1.35f, py - 1.1f, phase = k * 0.5f)
                        cursorX += 4.3f
                    }
                    platforms += Platform(nextId++, cursorX, GROUND_Y, 4.0f, 4.0f, PlatformStyle.SOLID_GROUND)
                    if (starsPlaced < 3) stars += StarPickup(starsPlaced++, cursorX + 2.0f, GROUND_Y - 2.8f, phase = 1.1f)
                    cursorX += 4.0f
                }

                8 -> {
                    // Low-ceiling brick tunnel with a risky upper reward route
                    cursorX += gap * 0.6f
                    val segW = 12.0f
                    platforms += Platform(nextId++, cursorX, GROUND_Y, segW, 4.0f, PlatformStyle.SOLID_GROUND)
                    for (k in 0..5) {
                        val bx = cursorX + 1.2f + k * 1.75f
                        platforms += Platform(
                            id = nextId++, x = bx, y = GROUND_Y - 2.55f,
                            w = 1.55f, h = 0.8f,
                            style = if (k == 2 || k == 5) PlatformStyle.QUESTION_BLOCK else PlatformStyle.BRICK_BLOCK,
                            reward = if (k == 5) BlockReward.MULTI_COIN else BlockReward.COIN
                        )
                        if (k % 2 == 0) coins += CoinPickup(bx + 0.75f, GROUND_Y - 4.0f, phase = k * 0.3f)
                    }
                    enemies += spawnEnemy(nextEnemyId++, pickEnemyKind(worldIdx, rng, allowFlying = true), cursorX + 8.8f, GROUND_Y, cursorX + 7.2f, cursorX + segW - 0.8f, worldIdx)
                    cursorX += segW
                }

                9 -> {
                    // Spring launch into a high-risk aerial route, then a narrow landing
                    val takeoffW = 3.8f
                    platforms += Platform(nextId++, cursorX, GROUND_Y, takeoffW, 4.0f, PlatformStyle.SOLID_GROUND)
                    springs += SpringPad(x = cursorX + 2.0f, y = GROUND_Y - 0.45f)
                    cursorX += takeoffW + 1.0f
                    for (k in 0..3) {
                        val px = cursorX + k * 2.5f
                        val py = GROUND_Y - 4.2f - (k % 2) * 1.15f
                        platforms += Platform(nextId++, px, py, 2.2f, 0.68f, if (k == 2) PlatformStyle.CRUMBLING else PlatformStyle.FLOATING_STONE)
                        coins += CoinPickup(px + 1.1f, py - 1.0f, phase = k * 0.35f)
                    }
                    if (starsPlaced < 3) stars += StarPickup(starsPlaced++, cursorX + 5.0f, GROUND_Y - 6.7f, phase = 1.8f)
                    cursorX += 10.8f
                    platforms += Platform(nextId++, cursorX, GROUND_Y, 4.5f, 4.0f, PlatformStyle.SOLID_GROUND)
                    enemies += spawnEnemy(nextEnemyId++, pickEnemyKind(worldIdx, rng, allowFlying = true), cursorX + 2.2f, GROUND_Y, cursorX + 0.4f, cursorX + 4.0f, worldIdx)
                    cursorX += 4.5f
                }

            }
        }

        // Ensure exactly 3 collectible stars exist in every level
        while (starsPlaced < 3) {
            val sx = 12f + (starsPlaced + 1) * ((cursorX - 18f) / 4f)
            val sy = GROUND_Y - 4.4f - (starsPlaced % 2) * 0.9f
            stars += StarPickup(starsPlaced++, sx, sy, phase = starsPlaced * 0.7f)
        }

        // Grand victory runway with staircase & Portal Castle
        cursorX += 1.6f
        val endW = 12.0f
        platforms += Platform(nextId++, cursorX, GROUND_Y, endW, 4.0f, PlatformStyle.SOLID_GROUND)
        // 3-step celebratory staircase
        for (s in 0..2) {
            platforms += Platform(
                id = nextId++,
                x = cursorX + 1.2f + s * 1.1f,
                y = GROUND_Y - (s + 1) * 0.85f,
                w = 1.1f,
                h = (s + 1) * 0.85f,
                style = PlatformStyle.FLOATING_STONE
            )
            coins += CoinPickup(cursorX + 1.75f + s * 1.1f, GROUND_Y - (s + 1) * 0.85f - 1.05f, phase = s * 0.3f)
        }

        val goal = GoalPortal(x = cursorX + 7.8f, y = GROUND_Y - 2.4f, unlocked = true)
        val totalWidth = cursorX + endW

        return GameLevel(
            levelNumber = levelNumber,
            worldIndex = worldIdx,
            biome = biome,
            isBossLevel = false,
            width = totalWidth,
            height = WORLD_HEIGHT,
            groundY = GROUND_Y,
            spawnX = 2.0f,
            spawnY = GROUND_Y - 1.2f,
            platforms = platforms,
            spikes = spikes,
            springs = springs,
            checkpoints = checkpoints,
            coins = coins,
            stars = stars,
            powerUps = powerUps,
            enemies = enemies,
            boss = null,
            goal = goal
        )
    }

    private fun pickEnemyKind(worldIdx: Int, rng: Random, allowFlying: Boolean): EnemyKind {
        val roll = rng.nextFloat()
        if (allowFlying && roll < 0.32f) return EnemyKind.SKY_WING
        return when {
            worldIdx <= 1 -> if (roll < 0.72f) EnemyKind.SPORE_WALKER else EnemyKind.SHELL_BEETLE
            worldIdx <= 3 -> when {
                roll < 0.45f -> EnemyKind.SPORE_WALKER
                roll < 0.78f -> EnemyKind.SHELL_BEETLE
                else -> EnemyKind.SPRING_SLIME
            }
            worldIdx <= 6 -> when {
                roll < 0.30f -> EnemyKind.SPORE_WALKER
                roll < 0.58f -> EnemyKind.SHELL_BEETLE
                roll < 0.82f -> EnemyKind.SPRING_SLIME
                else -> EnemyKind.FLAME_ORB
            }
            else -> when {
                roll < 0.22f -> EnemyKind.SPORE_WALKER
                roll < 0.48f -> EnemyKind.SHELL_BEETLE
                roll < 0.72f -> EnemyKind.SPRING_SLIME
                else -> EnemyKind.FLAME_ORB
            }
        }
    }

    private fun spawnEnemy(
        id: Int,
        kind: EnemyKind,
        x: Float,
        groundY: Float,
        minX: Float,
        maxX: Float,
        worldIdx: Int
    ): Enemy {
        val speedBoost = 1f + (worldIdx - 1) * 0.08f
        return when (kind) {
            EnemyKind.SPORE_WALKER -> Enemy(
                id = id, kind = kind, x = x, y = groundY - 0.78f,
                w = 0.86f, h = 0.78f, vx = -1.6f * speedBoost,
                patrolMinX = minX, patrolMaxX = maxX, baseY = groundY - 0.78f, hp = 1
            )
            EnemyKind.SHELL_BEETLE -> Enemy(
                id = id, kind = kind, x = x, y = groundY - 0.76f,
                w = 0.90f, h = 0.76f, vx = -1.9f * speedBoost,
                patrolMinX = minX, patrolMaxX = maxX, baseY = groundY - 0.76f, hp = 2
            )
            EnemyKind.SKY_WING -> Enemy(
                id = id, kind = kind, x = x, y = groundY - 2.9f,
                w = 0.92f, h = 0.72f, vx = -2.2f * speedBoost,
                patrolMinX = minX, patrolMaxX = maxX, baseY = groundY - 2.9f, hp = 1
            )
            EnemyKind.SPRING_SLIME -> Enemy(
                id = id, kind = kind, x = x, y = groundY - 0.84f,
                w = 0.88f, h = 0.84f, vx = -1.35f * speedBoost,
                patrolMinX = minX, patrolMaxX = maxX, baseY = groundY - 0.84f, hp = 1
            )
            EnemyKind.FLAME_ORB -> Enemy(
                id = id, kind = kind, x = x, y = groundY - 1.7f,
                w = 0.78f, h = 0.78f, vx = -2.4f * speedBoost,
                patrolMinX = minX, patrolMaxX = maxX, baseY = groundY - 1.7f, hp = 1
            )
        }
    }
}
