package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LevelProgressEntity
import com.example.data.WorldBiomes
import com.example.game.LevelGenerator
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.TwilightIndigo
import com.example.ui.theme.TwilightSurface
import kotlin.math.min

@Composable
fun LevelSelectScreen(
    selectedWorld: Int,
    highestLevelReached: Int,
    progressMap: Map<Int, LevelProgressEntity>,
    onSelectWorld: (Int) -> Unit,
    onPlayLevel: (Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val biome = WorldBiomes[(selectedWorld - 1).coerceIn(0, 9)]
    val firstLevel = (selectedWorld - 1) * 10 + 1
    val levels = (firstLevel until firstLevel + 10).toList()
    val completedCount = levels.count { progressMap[it]?.completed == true }

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(biome.skyTop.copy(alpha = .92f), biome.skyMid.copy(alpha = .34f), TwilightIndigo, Color(0xFF090D16)))
        )
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().widthIn(max = 760.dp).align(Alignment.TopCenter)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("level_select_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back), tint = Color.White)
                    }
                    Column {
                        Text("نقشه ماجراجویی", fontFamily = DisplayFontFamily, fontSize = 27.sp, color = Color.White)
                        Text("جهان $selectedWorld  •  $completedCount از ۱۰ مرحله", style = MaterialTheme.typography.labelMedium, color = Color(0xFFDCE7F5))
                    }
                }
                Surface(shape = RoundedCornerShape(50), color = EmeraldGlow.copy(alpha = .18f), modifier = Modifier.border(1.dp, EmeraldGlow.copy(alpha = .5f), RoundedCornerShape(50))) {
                    Text("$highestLevelReached/100 باز", style = MaterialTheme.typography.labelMedium, color = Color(0xFFECFDF5), modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp))
                }
            }

            LazyRow(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WorldBiomes) { world ->
                    val selected = world.worldIndex == selectedWorld
                    val start = (world.worldIndex - 1) * 10 + 1
                    val unlocked = start <= highestLevelReached
                    val cleared = (start..start + 9).count { progressMap[it]?.completed == true }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) world.accent.copy(alpha = .27f) else TwilightSurface.copy(alpha = .78f),
                        modifier = Modifier.clip(RoundedCornerShape(16.dp))
                            .border(if (selected) 2.dp else 1.dp, if (selected) world.accent else Color.White.copy(alpha = .13f), RoundedCornerShape(16.dp))
                            .clickable(enabled = unlocked) { onSelectWorld(world.worldIndex) }
                            .testTag("world_chip_${world.worldIndex}")
                    ) {
                        Column(Modifier.padding(horizontal = 13.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (unlocked) "جهان ${world.worldIndex}" else "🔒 ${world.worldIndex}", style = MaterialTheme.typography.labelLarge, color = if (selected) Color.White else Color(0xFFCBD5E1))
                            Text("$cleared/10", style = MaterialTheme.typography.labelSmall, color = world.accent)
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp), color = Color(0xFF0F172A).copy(alpha = .72f),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp).border(1.dp, biome.accent.copy(alpha = .5f), RoundedCornerShape(20.dp))
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("جهان ${biome.worldIndex}: ${biome.titleFa}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("قلعه پایانی: ${biome.bossNameFa}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFFDA4AF))
                    }
                    Icon(Icons.Rounded.WorkspacePremium, null, tint = biome.accent, modifier = Modifier.size(30.dp))
                }
            }

            Box(Modifier.fillMaxWidth().weight(1f)) {
                Canvas(Modifier.fillMaxSize()) {
                    val rowHeight = 88.dp.toPx()
                    val center = size.width / 2f
                    val swing = minOf(size.width * .22f, 94.dp.toPx())
                    val path = Path()
                    var y = rowHeight * .5f
                    path.moveTo(center - swing, y)
                    for (i in 1..10) {
                        val nextX = if (i % 2 == 0) center - swing else center + swing
                        val nextY = y + rowHeight
                        path.cubicTo(center - swing * .35f, y + rowHeight * .48f, center + swing * .35f, y + rowHeight * .52f, nextX, nextY)
                        y = nextY
                    }
                    drawPath(path, Color(0xFFFFD166).copy(alpha = .55f), style = Stroke(7.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(path, Color(0xFF7C4A1D).copy(alpha = .85f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                }
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 6.dp, bottom = 26.dp)) {
                    items(levels) { level ->
                        val progress = progressMap[level]
                        val completed = progress?.completed == true
                        val unlocked = level <= highestLevelReached
                        val boss = LevelGenerator.isBossLevel(level)
                        val stars = progress?.bestStars ?: 0
                        val nodeColor = when {
                            !unlocked -> Color(0xFF475569)
                            boss -> Color(0xFFBE343F)
                            completed -> Color(0xFF16865A)
                            else -> biome.accent
                        }
                        Box(Modifier.fillMaxWidth().height(88.dp), contentAlignment = Alignment.Center) {
                            Surface(
                                shape = CircleShape, color = nodeColor,
                                modifier = Modifier.size(if (boss) 70.dp else 62.dp)
                                    .offset(x = if (level % 2 == 0) 54.dp else (-54).dp)
                                    .border(3.dp, Color.White.copy(alpha = if (unlocked) .9f else .22f), CircleShape)
                                    .clip(CircleShape).clickable(enabled = unlocked) { onPlayLevel(level) }
                                    .testTag("level_card_$level")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    when {
                                        !unlocked -> Icon(Icons.Rounded.Lock, "قفل", tint = Color.White.copy(alpha = .7f), modifier = Modifier.size(22.dp))
                                        completed -> Icon(Icons.Rounded.Check, "تکمیل‌شده", tint = Color.White, modifier = Modifier.size(26.dp))
                                        boss -> Icon(Icons.Rounded.MilitaryTech, "مرحله غول آخر", tint = Color.White, modifier = Modifier.size(27.dp))
                                        else -> Text("$level", fontFamily = DisplayFontFamily, fontSize = 24.sp, color = Color(0xFF172033))
                                    }
                                }
                            }
                            Column(
                                Modifier.align(if (level % 2 == 0) Alignment.CenterStart else Alignment.CenterEnd).padding(horizontal = 18.dp),
                                horizontalAlignment = if (level % 2 == 0) Alignment.Start else Alignment.End
                            ) {
                                Text(
                                    when { !unlocked -> "مرحله قفل است"; boss -> "غول آخر  •  $level"; else -> "مرحله $level" },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (unlocked) Color.White else Color(0xFF94A3B8)
                                )
                                if (completed) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                                        for (star in 1..3) Icon(if (star <= stars) Icons.Rounded.Star else Icons.Rounded.StarBorder, null, tint = if (star <= stars) CoinGold else Color.White.copy(alpha = .28f), modifier = Modifier.size(15.dp))
                                    }
                                } else if (unlocked) {
                                    Text(if (level == highestLevelReached) "مرحله بعدی تو" else "باز شده", style = MaterialTheme.typography.labelSmall, color = biome.accent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
