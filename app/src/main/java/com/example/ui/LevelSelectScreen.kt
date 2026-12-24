package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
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

@Composable
fun LevelSelectScreen(
    selectedWorld: Int,
    progressMap: Map<Int, LevelProgressEntity>,
    onSelectWorld: (Int) -> Unit,
    onPlayLevel: (Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val biome = WorldBiomes[(selectedWorld - 1).coerceIn(0, 9)]
    val startLevel = (selectedWorld - 1) * 10 + 1
    val levelsInWorld = (startLevel until startLevel + 10).toList()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(biome.skyTop.copy(alpha = 0.85f), TwilightIndigo, Color(0xFF090D16))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("level_select_back")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(id = R.string.cd_back),
                            tint = Color.White
                        )
                    }
                    Text(
                        text = stringResource(id = R.string.action_levels),
                        fontFamily = DisplayFontFamily,
                        fontSize = 32.sp,
                        color = Color.White
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = EmeraldGlow.copy(alpha = 0.22f),
                    modifier = Modifier.border(1.dp, EmeraldGlow.copy(alpha = 0.55f), RoundedCornerShape(50))
                ) {
                    Text(
                        text = stringResource(id = R.string.label_unlocked_all),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFECFDF5),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // World biome selector chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(WorldBiomes) { w ->
                    val isSelected = w.worldIndex == selectedWorld
                    val wCleared = ((w.worldIndex - 1) * 10 + 1..w.worldIndex * 10).count {
                        progressMap[it]?.completed == true
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) w.accent.copy(alpha = 0.26f) else TwilightSurface.copy(alpha = 0.72f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) w.accent else Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onSelectWorld(w.worldIndex) }
                            .testTag("world_chip_${w.worldIndex}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "جهان ${w.worldIndex}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) Color.White else Color(0xFFCBD5E1)
                            )
                            Text(
                                text = "$wCleared/10",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) w.accent else Color(0xFF94A3B8)
                            )
                        }
                    }
                }
            }

            // Active Biome Banner
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF0F172A).copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .border(1.dp, biome.accent.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(id = R.string.label_world, biome.worldIndex, biome.titleFa),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "غول‌آخر مرحله ${biome.worldIndex * 10}: ${biome.bossNameFa}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFFDA4AF)
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = biome.accent,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            // 10 Levels Grid for selected world
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 104.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(levelsInWorld) { lvl ->
                    val progress = progressMap[lvl]
                    val isBoss = LevelGenerator.isBossLevel(lvl)
                    val completed = progress?.completed == true
                    val stars = progress?.bestStars ?: 0

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = when {
                            isBoss -> Color(0xFF450A0A).copy(alpha = 0.88f)
                            completed -> biome.nearHill.copy(alpha = 0.42f)
                            else -> TwilightSurface.copy(alpha = 0.88f)
                        },
                        modifier = Modifier
                            .aspectRatio(0.95f)
                            .clip(RoundedCornerShape(20.dp))
                            .border(
                                width = if (isBoss) 2.dp else 1.2.dp,
                                color = when {
                                    isBoss -> Color(0xFFFB7185)
                                    completed -> EmeraldGlow.copy(alpha = 0.75f)
                                    else -> Color.White.copy(alpha = 0.16f)
                                },
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clickable { onPlayLevel(lvl) }
                            .testTag("level_card_$lvl")
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                            if (completed) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldGlow,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .align(Alignment.TopEnd)
                                )
                            } else if (isBoss) {
                                Icon(
                                    imageVector = Icons.Rounded.MilitaryTech,
                                    contentDescription = null,
                                    tint = CoinGold,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .align(Alignment.TopEnd)
                                )
                            }

                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "$lvl",
                                    fontFamily = DisplayFontFamily,
                                    fontSize = 34.sp,
                                    color = if (isBoss) Color(0xFFFDE68A) else Color.White
                                )
                                if (isBoss) {
                                    Text(
                                        text = stringResource(id = R.string.label_boss_stage),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFFFDA4AF)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.align(Alignment.BottomCenter),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                for (s in 1..3) {
                                    Icon(
                                        imageVector = if (s <= stars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = null,
                                        tint = if (s <= stars) CoinGold else Color.White.copy(alpha = 0.35f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
