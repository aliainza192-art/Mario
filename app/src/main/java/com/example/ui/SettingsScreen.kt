package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.HeroSkin
import com.example.data.HeroSkins
import com.example.data.PlayerProfileEntity
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DangerRose
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.TwilightIndigo
import com.example.ui.theme.TwilightSurface

@Composable
fun SettingsScreen(
    profile: PlayerProfileEntity,
    onToggleSound: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onChooseSkin: (HeroSkin) -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var showResetDialog by remember { mutableStateOf(false) }
    val unlockedSkins = remember(profile.unlockedSkinsCsv) {
        profile.unlockedSkinsCsv.split(",").filter { it.isNotBlank() }.toSet()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1E293B), TwilightIndigo, Color(0xFF090D16))))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(id = R.string.cd_back), tint = Color.White)
                }
                Text(
                    text = stringResource(id = R.string.action_settings),
                    fontFamily = DisplayFontFamily,
                    fontSize = 32.sp,
                    color = Color.White
                )
            }

            // Audio & Haptics section
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = TwilightSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ToggleRow(
                        icon = Icons.Rounded.VolumeUp,
                        title = stringResource(id = R.string.label_sound),
                        checked = profile.soundEnabled,
                        onCheckedChange = onToggleSound,
                        testTag = "switch_sound"
                    )
                    ToggleRow(
                        icon = Icons.Rounded.MusicNote,
                        title = stringResource(id = R.string.label_music),
                        checked = profile.musicEnabled,
                        onCheckedChange = onToggleMusic,
                        testTag = "switch_music"
                    )
                    ToggleRow(
                        icon = Icons.Rounded.Vibration,
                        title = stringResource(id = R.string.label_haptics),
                        checked = profile.hapticsEnabled,
                        onCheckedChange = onToggleHaptics,
                        testTag = "switch_haptics"
                    )
                }
            }

            // Hero Skins shop/picker
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = TwilightSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(id = R.string.label_skin_select),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = CoinGold, modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(id = R.string.label_total_coins, profile.totalCoins),
                                style = MaterialTheme.typography.labelLarge,
                                color = CoinGold
                            )
                        }
                    }

                    HeroSkins.forEach { skin ->
                        val isUnlocked = skin.id in unlockedSkins
                        val isSelected = skin.id == profile.selectedSkinId
                        val canAfford = profile.totalCoins >= skin.costCoins

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) skin.auraColor.copy(alpha = 0.18f) else Color(0xFF0F172A).copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) skin.auraColor else Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { onChooseSkin(skin) }
                                .testTag("skin_card_${skin.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(skin.capPrimary)
                                            .border(2.dp, skin.capSpot, CircleShape)
                                    )
                                    Column {
                                        Text(skin.nameFa, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                        Text(
                                            text = when {
                                                isSelected -> "انتخاب‌شده"
                                                isUnlocked -> "آزاد شده"
                                                else -> "${skin.costCoins} سکه"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when {
                                                isSelected -> EmeraldGlow
                                                isUnlocked -> Color(0xFFCBD5E1)
                                                canAfford -> CoinGold
                                                else -> Color(0xFF94A3B8)
                                            }
                                        )
                                    }
                                }

                                Icon(
                                    imageVector = when {
                                        isSelected -> Icons.Rounded.CheckCircle
                                        isUnlocked -> Icons.Rounded.CheckCircle
                                        else -> Icons.Rounded.Lock
                                    },
                                    contentDescription = null,
                                    tint = when {
                                        isSelected -> EmeraldGlow
                                        isUnlocked -> Color.White.copy(alpha = 0.4f)
                                        canAfford -> CoinGold
                                        else -> Color(0xFF64748B)
                                    },
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Reset progress button
            OutlinedButton(
                onClick = { showResetDialog = true },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRose),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("reset_progress_button")
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(id = R.string.label_reset_progress), style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(id = R.string.dialog_reset_title)) },
            text = { Text(stringResource(id = R.string.dialog_reset_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetProgress()
                    }
                ) {
                    Text(stringResource(id = R.string.action_confirm_reset), color = DangerRose)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(id = R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, contentDescription = null, tint = CoinGold, modifier = Modifier.size(22.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
