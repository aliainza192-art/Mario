package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.HapticHelper
import com.example.audio.SoundEngine
import com.example.data.GameDatabase
import com.example.data.GameRepository
import com.example.data.HeroSkin
import com.example.data.LevelProgressEntity
import com.example.data.PlayerProfileEntity
import com.example.data.biomeForLevel
import com.example.data.skinById
import com.example.game.ControlInput
import com.example.game.GameEngine
import com.example.game.GameEventListener
import com.example.game.HudSnapshot
import com.example.game.LevelGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AppScreen {
    data object Menu : AppScreen
    data object LevelSelect : AppScreen
    data object Settings : AppScreen
    data class Playing(val levelNumber: Int) : AppScreen
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GameRepository(GameDatabase.getInstance(application).gameDao())
    val soundEngine = SoundEngine()
    private val haptics = HapticHelper(application)

    private val _screen = MutableStateFlow<AppScreen>(AppScreen.Menu)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    val profile: StateFlow<PlayerProfileEntity> = repository.profile.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PlayerProfileEntity()
    )

    val progressMap: StateFlow<Map<Int, LevelProgressEntity>> = repository.allProgress.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )

    private val _hud = MutableStateFlow(HudSnapshot())
    val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

    private val _selectedWorldTab = MutableStateFlow(1)
    val selectedWorldTab: StateFlow<Int> = _selectedWorldTab.asStateFlow()

    private val _frameTick = MutableStateFlow(0L)
    val frameTick: StateFlow<Long> = _frameTick.asStateFlow()

    val engine = GameEngine(object : GameEventListener {
        override fun onJump(isDouble: Boolean) {
            soundEngine.playJump(isDouble)
            haptics.tick()
        }

        override fun onDash() {
            soundEngine.playDash()
            haptics.tick()
        }

        override fun onCoin(combo: Int) {
            soundEngine.playCoin(combo)
            haptics.tick()
        }

        override fun onStar() {
            soundEngine.playStar()
            haptics.stomp()
        }

        override fun onStomp() {
            soundEngine.playStomp()
            haptics.stomp()
        }

        override fun onPowerUp() {
            soundEngine.playPowerUp()
            haptics.stomp()
        }

        override fun onFireball() {
            soundEngine.playFireball()
        }

        override fun onSpring() {
            soundEngine.playSpring()
            haptics.tick()
        }

        override fun onCheckpoint() {
            soundEngine.playCheckpoint()
            haptics.stomp()
        }

        override fun onRespawn() {
            soundEngine.playRespawn()
            haptics.hit()
            viewModelScope.launch { repository.recordRespawn() }
        }

        override fun onBossHit() {
            soundEngine.playBossHit()
            haptics.hit()
        }

        override fun onBossRoar() {
            soundEngine.playBossRoar()
            haptics.hit()
        }

        override fun onBlockBump() {
            soundEngine.playBlockBump()
            haptics.tick()
        }

        override fun onVictory(
            isBoss: Boolean,
            levelNumber: Int,
            stars: Int,
            coins: Int,
            timeSeconds: Int,
            score: Int
        ) {
            soundEngine.stopMusic()
            soundEngine.playVictory(isBoss)
            haptics.victory()
            viewModelScope.launch {
                repository.recordLevelComplete(
                    levelNumber = levelNumber,
                    starsEarned = stars,
                    coinsCollected = coins,
                    timeSeconds = timeSeconds,
                    scoreEarned = score,
                    wasBoss = isBoss
                )
            }
        }
    })

    private var hudAccum = 0f

    init {
        engine.loadLevel(1)
        _hud.value = engine.getHudSnapshot()
        viewModelScope.launch {
            val loaded = repository.getOrCreateProfile()
            applyAudioPreferences(loaded)
        }
        viewModelScope.launch {
            profile.collect { applyAudioPreferences(it) }
        }
    }

    private fun applyAudioPreferences(p: PlayerProfileEntity) {
        soundEngine.soundEnabled = p.soundEnabled
        soundEngine.musicEnabled = p.musicEnabled
        haptics.enabled = p.hapticsEnabled
    }

    fun startLevel(levelNumber: Int) {
        val target = levelNumber.coerceIn(1, LevelGenerator.TOTAL_LEVELS)
        engine.loadLevel(target)
        _hud.value = engine.getHudSnapshot()
        _screen.value = AppScreen.Playing(target)
        _selectedWorldTab.value = biomeForLevel(target).worldIndex
        viewModelScope.launch { repository.setLastPlayedLevel(target) }
        if (profile.value.musicEnabled) {
            soundEngine.startMusic(engine.level.worldIndex, engine.level.isBossLevel, engine.level.levelNumber)
        }
    }

    fun restartCurrentLevel() {
        val cur = (screen.value as? AppScreen.Playing)?.levelNumber ?: engine.level.levelNumber
        startLevel(cur)
    }

    fun nextLevel() {
        val cur = (screen.value as? AppScreen.Playing)?.levelNumber ?: engine.level.levelNumber
        if (cur < LevelGenerator.TOTAL_LEVELS) {
            startLevel(cur + 1)
        } else {
            openLevelSelect()
        }
    }

    fun openLevelSelect() {
        soundEngine.stopMusic()
        _screen.value = AppScreen.LevelSelect
    }

    fun openSettings() {
        soundEngine.stopMusic()
        _screen.value = AppScreen.Settings
    }

    fun openMenu() {
        soundEngine.stopMusic()
        _screen.value = AppScreen.Menu
    }

    fun selectWorldTab(worldIndex: Int) {
        _selectedWorldTab.value = worldIndex.coerceIn(1, 10)
    }

    fun pauseGame() {
        engine.setPaused(true)
        soundEngine.stopMusic()
        _hud.value = engine.getHudSnapshot()
    }

    fun resumeGame() {
        engine.setPaused(false)
        if (profile.value.musicEnabled && screen.value is AppScreen.Playing) {
            soundEngine.startMusic(engine.level.worldIndex, engine.level.isBossLevel, engine.level.levelNumber)
        }
        _hud.value = engine.getHudSnapshot()
    }

    fun onFrame(dt: Float, input: ControlInput, viewWWorld: Float, viewHWorld: Float) {
        engine.step(dt, input, viewWWorld, viewHWorld)
        _frameTick.value = _frameTick.value + 1L
        hudAccum += dt
        if (hudAccum >= 0.05f || engine.mode != _hud.value.mode) {
            hudAccum = 0f
            _hud.value = engine.getHudSnapshot()
        }
    }

    fun toggleSound(enabled: Boolean) {
        viewModelScope.launch { repository.updateSettings(soundEnabled = enabled) }
    }

    fun toggleMusic(enabled: Boolean) {
        viewModelScope.launch { repository.updateSettings(musicEnabled = enabled) }
    }

    fun toggleHaptics(enabled: Boolean) {
        viewModelScope.launch { repository.updateSettings(hapticsEnabled = enabled) }
    }

    fun chooseSkin(skin: HeroSkin) {
        viewModelScope.launch {
            if (repository.selectOrPurchaseSkin(skin)) {
                soundEngine.playPowerUp()
                haptics.tick()
            }
        }
    }

    fun currentSkin(): HeroSkin = skinById(profile.value.selectedSkinId)

    fun resetProgress() {
        viewModelScope.launch {
            repository.resetAll()
            _selectedWorldTab.value = 1
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
    }
}
