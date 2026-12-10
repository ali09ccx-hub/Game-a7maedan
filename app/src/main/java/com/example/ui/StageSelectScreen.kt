package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlayerProfile
import com.example.data.StageRecord
import com.example.game.BiomeId
import com.example.game.BossType
import com.example.ui.theme.KushCardBorder
import com.example.ui.theme.KushCardSurface
import com.example.ui.theme.KushCrimson
import com.example.ui.theme.KushDeepPlum
import com.example.ui.theme.KushGold
import com.example.ui.theme.KushLightText
import com.example.ui.theme.KushMutedText
import com.example.ui.theme.KushNileCyan
import com.example.ui.theme.KushObsidian
import com.example.ui.theme.PixelShapes

@Composable
fun StageSelectScreen(
    profile: PlayerProfile,
    stageRecords: Map<Int, StageRecord>,
    onSelectStage: (Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val highestUnlocked = profile.highestUnlockedStage.toInt().coerceIn(1, 120)
    val chapters = BiomeId.entries

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(KushObsidian, KushDeepPlum, KushObsidian)))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("stage_select_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "رجوع",
                        tint = KushGold
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.stage_select),
                    style = MaterialTheme.typography.titleLarge,
                    color = KushGold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "المفتوح: $highestUnlocked / 120",
                    style = MaterialTheme.typography.labelLarge,
                    color = KushNileCyan
                )
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(chapters) { biome ->
                    val startStage = (biome.chapterNum - 1) * 20 + 1
                    val endStage = biome.chapterNum * 20
                    val boss = BossType.forStage(endStage)

                    Card(
                        colors = CardDefaults.cardColors(containerColor = KushCardSurface),
                        border = BorderStroke(2.dp, biome.accentColor.copy(alpha = 0.55f)),
                        shape = PixelShapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "الفصل ${biome.chapterNum}: ${biome.titleAr}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = biome.accentColor
                                )
                                if (boss != null) {
                                    Text(
                                        text = "الزعيم ($endStage): ${boss.nameAr}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = KushCrimson,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // 2 rows of 10 stages in landscape = super crisp!
                            val stages = (startStage..endStage).toList()
                            stages.chunked(10).forEach { rowStages ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowStages.forEach { stageNum ->
                                        val isUnlocked = stageNum <= highestUnlocked
                                        val isBoss = stageNum % 20 == 0
                                        val rec = stageRecords[stageNum]
                                        val stars = rec?.stars?.toInt() ?: 0
                                        val cleared = rec?.cleared == true

                                        StageTile(
                                            stageNum = stageNum,
                                            isUnlocked = isUnlocked,
                                            isBoss = isBoss,
                                            cleared = cleared,
                                            stars = stars,
                                            onClick = { if (isUnlocked) onSelectStage(stageNum) },
                                            modifier = Modifier.weight(1f)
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
}

@Composable
private fun StageTile(
    stageNum: Int,
    isUnlocked: Boolean,
    isBoss: Boolean,
    cleared: Boolean,
    stars: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        !isUnlocked -> KushObsidian.copy(alpha = 0.7f)
        isBoss -> KushCrimson.copy(alpha = 0.25f)
        cleared -> KushNileCyan.copy(alpha = 0.16f)
        else -> KushGold.copy(alpha = 0.16f)
    }
    val borderColor = when {
        !isUnlocked -> KushCardBorder
        isBoss -> KushCrimson
        cleared -> KushNileCyan
        else -> KushGold
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(1.5.dp, borderColor),
        shape = PixelShapes.small,
        modifier = modifier
            .height(54.dp)
            .clickable(enabled = isUnlocked, onClick = onClick)
            .testTag("stage_tile_$stageNum")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            if (!isUnlocked) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "مرحلة مغلقة",
                        tint = KushMutedText,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "$stageNum",
                        style = MaterialTheme.typography.labelMedium,
                        color = KushMutedText
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isBoss) {
                            Icon(
                                imageVector = Icons.Filled.Whatshot,
                                contentDescription = "زعيم",
                                tint = KushCrimson,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = "$stageNum",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isBoss) KushCrimson else KushLightText,
                            textAlign = TextAlign.Center
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        for (s in 1..3) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = if (s <= stars) KushGold else KushCardBorder,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
