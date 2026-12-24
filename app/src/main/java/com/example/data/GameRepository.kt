package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GameRepository(private val dao: GameDao) {
    val allProgress: Flow<Map<Int, LevelProgressEntity>> = dao.observeAllProgress().map { list ->
        list.associateBy { it.levelNumber }
    }

    val profile: Flow<PlayerProfileEntity> = dao.observeProfile().map { it ?: PlayerProfileEntity() }

    suspend fun getOrCreateProfile(): PlayerProfileEntity {
        val current = dao.getProfile()
        if (current != null) return current
        val created = PlayerProfileEntity()
        dao.upsertProfile(created)
        return created
    }

    suspend fun recordLevelComplete(
        levelNumber: Int,
        starsEarned: Int,
        coinsCollected: Int,
        timeSeconds: Int,
        scoreEarned: Int,
        wasBoss: Boolean
    ) {
        val existing = dao.getLevelProgress(levelNumber)
        val updatedProgress = LevelProgressEntity(
            levelNumber = levelNumber,
            completed = true,
            bestStars = maxOf(existing?.bestStars ?: 0, starsEarned.coerceIn(1, 3)),
            bestCoins = maxOf(existing?.bestCoins ?: 0, coinsCollected),
            bestTimeSeconds = if (existing == null || existing.bestTimeSeconds == 0) {
                timeSeconds
            } else {
                minOf(existing.bestTimeSeconds, timeSeconds)
            },
            bestScore = maxOf(existing?.bestScore ?: 0, scoreEarned)
        )
        dao.upsertProgress(updatedProgress)

        val currentProfile = getOrCreateProfile()
        val firstBossClear = wasBoss && (existing?.completed != true)
        dao.upsertProfile(
            currentProfile.copy(
                totalCoins = currentProfile.totalCoins + coinsCollected,
                highestLevelReached = maxOf(currentProfile.highestLevelReached, (levelNumber + 1).coerceAtMost(100)),
                lastPlayedLevel = (levelNumber + 1).coerceAtMost(100),
                totalBossesDefeated = currentProfile.totalBossesDefeated + if (firstBossClear) 1 else 0
            )
        )
    }

    suspend fun recordRespawn() {
        val current = getOrCreateProfile()
        dao.upsertProfile(current.copy(totalRespawns = current.totalRespawns + 1))
    }

    suspend fun setLastPlayedLevel(levelNumber: Int) {
        val current = getOrCreateProfile()
        dao.upsertProfile(current.copy(lastPlayedLevel = levelNumber.coerceIn(1, 100)))
    }

    suspend fun updateSettings(
        soundEnabled: Boolean? = null,
        musicEnabled: Boolean? = null,
        hapticsEnabled: Boolean? = null
    ) {
        val current = getOrCreateProfile()
        dao.upsertProfile(
            current.copy(
                soundEnabled = soundEnabled ?: current.soundEnabled,
                musicEnabled = musicEnabled ?: current.musicEnabled,
                hapticsEnabled = hapticsEnabled ?: current.hapticsEnabled
            )
        )
    }

    suspend fun selectOrPurchaseSkin(skin: HeroSkin): Boolean {
        val current = getOrCreateProfile()
        val unlocked = current.unlockedSkinsCsv.split(",").filter { it.isNotBlank() }.toMutableSet()
        if (skin.id in unlocked) {
            dao.upsertProfile(current.copy(selectedSkinId = skin.id))
            return true
        }
        if (current.totalCoins >= skin.costCoins) {
            unlocked.add(skin.id)
            dao.upsertProfile(
                current.copy(
                    totalCoins = current.totalCoins - skin.costCoins,
                    selectedSkinId = skin.id,
                    unlockedSkinsCsv = unlocked.joinToString(",")
                )
            )
            return true
        }
        return false
    }

    suspend fun resetAll() {
        dao.clearAllProgress()
        dao.clearProfile()
        dao.upsertProfile(PlayerProfileEntity())
    }
}
