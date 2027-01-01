package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PlayerProfileEntity
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CoinGoldBright
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MushroomCrimson
import com.example.ui.theme.TwilightIndigo
import kotlin.math.roundToInt

@Composable
fun MenuScreen(
    profile: PlayerProfileEntity,
    totalStars: Int,
    clearedCount: Int,
    onContinue: () -> Unit,
    onOpenLevels: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "menu_float")
    val floatY by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "floatY"
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_menu_hero_1798092417746),
                contentDescription = stringResource(id = R.string.cd_menu_hero),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0.0f to TwilightIndigo.copy(alpha = 0.45f),
                        0.45f to TwilightIndigo.copy(alpha = 0.28f),
                        0.72f to TwilightIndigo.copy(alpha = 0.78f),
                        1.0f to TwilightIndigo.copy(alpha = 0.94f)
                    )
                )
            )

            if (landscape) {
                Row(
                    modifier = Modifier.fillMaxSize()
                        .statusBarsPadding().navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(0.9f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        HeroContent(floatY = floatY, compact = true)
                    }
                    Column(
                        modifier = Modifier.weight(1.1f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        TopStats(profile = profile, totalStars = totalStars)
                        Spacer(Modifier.height(12.dp))
                        ActionDeck(
                            profile = profile,
                            clearedCount = clearedCount,
                            onContinue = onContinue,
                            onOpenLevels = onOpenLevels,
                            onOpenSettings = onOpenSettings,
                            compact = true
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize()
                        .statusBarsPadding().navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TopStats(profile = profile, totalStars = totalStars)
                    Spacer(modifier = Modifier.weight(0.65f))
                    HeroContent(floatY = floatY, compact = false)
                    Spacer(modifier = Modifier.weight(1f))
                    ActionDeck(
                        profile = profile,
                        clearedCount = clearedCount,
                        onContinue = onContinue,
                        onOpenLevels = onOpenLevels,
                        onOpenSettings = onOpenSettings,
                        compact = false
                    )
                }
            }
        }
    }
}

@Composable
private fun TopStats(profile: PlayerProfileEntity, totalStars: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = TwilightIndigo.copy(alpha = 0.68f),
            modifier = Modifier.border(1.dp, CoinGold.copy(alpha = 0.45f), RoundedCornerShape(50))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = CoinGold, modifier = Modifier.size(20.dp))
                Text(profile.totalCoins.toString(), style = MaterialTheme.typography.labelLarge, color = CoinGoldBright)
            }
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = TwilightIndigo.copy(alpha = 0.68f),
            modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Star, contentDescription = null, tint = CoinGold, modifier = Modifier.size(20.dp))
                Text("$totalStars / 300", style = MaterialTheme.typography.labelLarge, color = Color.White)
            }
        }
    }
}

@Composable
private fun HeroContent(floatY: Float, compact: Boolean) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.offset { IntOffset(0, floatY.roundToInt()) }
    ) {
        Surface(
            shape = CircleShape,
            color = Color(0xFF1A237E),
            modifier = Modifier
                .size(if (compact) 76.dp else 110.dp)
                .shadow(18.dp, CircleShape, ambientColor = CoinGold, spotColor = MushroomCrimson)
                .border(3.dp, CoinGold, CircleShape)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_mushroom_hero_1798092416392),
                contentDescription = stringResource(id = R.string.app_name),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
        }
        Spacer(modifier = Modifier.height(if (compact) 5.dp else 14.dp))
        Text(
            text = stringResource(id = R.string.app_name),
            fontFamily = DisplayFontFamily,
            fontSize = if (compact) 42.sp else 60.sp,
            color = Color(0xFFFFF8E1),
            modifier = Modifier.shadow(12.dp, spotColor = Color.Black)
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = EmeraldGlow.copy(alpha = 0.22f),
            modifier = Modifier.border(1.dp, EmeraldGlow.copy(alpha = 0.7f), RoundedCornerShape(50))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.AllInclusive, contentDescription = null, tint = Color(0xFF6EE7B7), modifier = Modifier.size(18.dp))
                Text(stringResource(id = R.string.subtitle_infinite), style = MaterialTheme.typography.labelLarge, color = Color(0xFFECFDF5))
            }
        }
    }
}

@Composable
private fun ActionDeck(
    profile: PlayerProfileEntity,
    clearedCount: Int,
    onContinue: () -> Unit,
    onOpenLevels: () -> Unit,
    onOpenSettings: () -> Unit,
    compact: Boolean
) {
    Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = if (compact) 520.dp else 420.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
    ) {
        Button(
            onClick = onContinue,
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MushroomCrimson, contentColor = Color(0xFFFFF8E1)),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
            modifier = Modifier.fillMaxWidth().height(if (compact) 52.dp else 60.dp).testTag("play_button")
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(if (compact) 25.dp else 30.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (clearedCount > 0) stringResource(id = R.string.action_continue, profile.lastPlayedLevel)
                else stringResource(id = R.string.action_play),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilledTonalButton(
                onClick = onOpenLevels,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF1E293B).copy(alpha = 0.90f), contentColor = Color.White),
                modifier = Modifier.weight(1f).height(if (compact) 46.dp else 54.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp)).testTag("levels_button")
            ) {
                Icon(Icons.Rounded.GridView, contentDescription = null, tint = CoinGold, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(id = R.string.action_levels), style = MaterialTheme.typography.labelLarge)
            }
            FilledTonalButton(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF1E293B).copy(alpha = 0.90f), contentColor = Color.White),
                modifier = Modifier.weight(0.75f).height(if (compact) 46.dp else 54.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp)).testTag("settings_button")
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = null, tint = Color(0xFF7DD3FC), modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(id = R.string.action_settings), style = MaterialTheme.typography.labelLarge)
            }
        }
        Surface(shape = RoundedCornerShape(14.dp), color = TwilightIndigo.copy(alpha = 0.64f), modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = if (compact) 7.dp else 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CoinGold, modifier = Modifier.size(16.dp))
                    Text(stringResource(id = R.string.label_cleared_progress, clearedCount), style = MaterialTheme.typography.labelMedium, color = Color(0xFFE2E8F0))
                }
                Text(stringResource(id = R.string.label_bosses_progress, profile.totalBossesDefeated), style = MaterialTheme.typography.labelMedium, color = Color(0xFFFDA4AF))
            }
        }
    }
}
