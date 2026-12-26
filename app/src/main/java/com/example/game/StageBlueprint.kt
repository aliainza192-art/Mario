package com.example.game

import kotlin.random.Random

/**
 * Deterministic design sheet for one stage.
 *
 * Every world has its own authored route through the ten gameplay patterns.
 * The same stage number therefore does not simply reshuffle one generic layout.
 */
data class StageBlueprint(
    val levelNumber: Int,
    val worldIndex: Int,
    val stageInWorld: Int,
    val seed: Int,
    val segmentCount: Int,
    val patternRoute: List<Int>,
    val hazardDensity: Float,
    val movingPlatformBias: Float,
    val enemySpeedScale: Float
) {
    fun patternAt(segment: Int, random: Random): Int {
        val authored = patternRoute[segment % patternRoute.size]
        // Small deterministic variations preserve the world's identity without
        // making a stage unpredictable or impossible to learn.
        val roll = random.nextFloat()
        return when {
            roll < 0.10f -> (authored + 1 + worldIndex % 3) % 10
            roll < 0.18f -> (authored + 5) % 10
            else -> authored
        }
    }

    companion object {
        private val WORLD_ROUTES = listOf(
            listOf(0, 1, 3, 4, 2, 6, 5, 8, 7, 9), // Meadow: teach, explore, then combine
            listOf(1, 6, 7, 3, 2, 8, 5, 9, 4, 0), // Luminous forest: vertical routes
            listOf(4, 5, 0, 6, 9, 2, 7, 3, 8, 1), // Desert: hazards and long jumps
            listOf(5, 2, 7, 8, 6, 9, 1, 4, 3, 0), // Crystal cave: fragile / moving ground
            listOf(3, 7, 1, 9, 2, 6, 8, 5, 4, 0), // Cloud fortress: aerial routes
            listOf(4, 6, 5, 2, 8, 1, 7, 9, 3, 0), // Swamp: narrow safe paths
            listOf(2, 7, 9, 6, 3, 5, 8, 1, 4, 0), // Frozen peak: moving surfaces
            listOf(8, 4, 6, 0, 5, 9, 2, 7, 3, 1), // Sunset temple: puzzle-like blocks
            listOf(7, 2, 8, 5, 9, 4, 6, 3, 1, 0), // Steam factory: machinery
            listOf(9, 5, 4, 8, 7, 2, 6, 3, 1, 0)  // Infernal fortress: final exam
        )

        fun forLevel(levelNumber: Int, random: Random): StageBlueprint {
            val safeLevel = levelNumber.coerceIn(1, 100)
            val world = ((safeLevel - 1) / 10) + 1
            val stage = ((safeLevel - 1) % 10) + 1
            val route = WORLD_ROUTES[world - 1]
            return StageBlueprint(
                levelNumber = safeLevel,
                worldIndex = world,
                stageInWorld = stage,
                seed = safeLevel * 7919 + world * 101,
                segmentCount = (5 + world / 2 + stage / 3).coerceIn(5, 9),
                patternRoute = route,
                hazardDensity = (0.10f + world * 0.045f + stage * 0.012f).coerceAtMost(0.42f),
                movingPlatformBias = (0.08f + (world - 1) * 0.055f).coerceAtMost(0.55f),
                enemySpeedScale = 1f + (world - 1) * 0.08f + (stage - 1) * 0.012f
            )
        }
    }
}
