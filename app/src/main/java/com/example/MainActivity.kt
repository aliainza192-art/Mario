package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppScreen
import com.example.ui.GameScreen
import com.example.ui.GameViewModel
import com.example.ui.LevelSelectScreen
import com.example.ui.MenuScreen
import com.example.ui.SettingsScreen
import com.example.ui.theme.GharchKhorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GharchKhorTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val vm: GameViewModel = viewModel()
                    val screen by vm.screen.collectAsStateWithLifecycle()
                    val profile by vm.profile.collectAsStateWithLifecycle()
                    val progressMap by vm.progressMap.collectAsStateWithLifecycle()
                    val selectedWorld by vm.selectedWorldTab.collectAsStateWithLifecycle()

                    val totalStars = progressMap.values.sumOf { it.bestStars }
                    val clearedCount = progressMap.values.count { it.completed }

                    when (screen) {
                        AppScreen.Menu -> MenuScreen(
                            profile = profile,
                            totalStars = totalStars,
                            clearedCount = clearedCount,
                            onContinue = { vm.startLevel(profile.lastPlayedLevel) },
                            onOpenLevels = { vm.openLevelSelect() },
                            onOpenSettings = { vm.openSettings() }
                        )

                        AppScreen.LevelSelect -> LevelSelectScreen(
                            selectedWorld = selectedWorld,
                            highestLevelReached = profile.highestLevelReached,
                            progressMap = progressMap,
                            onSelectWorld = { vm.selectWorldTab(it) },
                            onPlayLevel = { vm.startLevel(it) },
                            onBack = { vm.openMenu() }
                        )

                        AppScreen.Settings -> SettingsScreen(
                            profile = profile,
                            onToggleSound = { vm.toggleSound(it) },
                            onToggleMusic = { vm.toggleMusic(it) },
                            onToggleHaptics = { vm.toggleHaptics(it) },
                            onChooseSkin = { vm.chooseSkin(it) },
                            onResetProgress = { vm.resetProgress() },
                            onBack = { vm.openMenu() }
                        )

                        is AppScreen.Playing -> GameScreen(
                            viewModel = vm,
                            onExitToMenu = { vm.openMenu() },
                            onOpenLevels = { vm.openLevelSelect() }
                        )
                    }
                }
            }
        }
    }
}
