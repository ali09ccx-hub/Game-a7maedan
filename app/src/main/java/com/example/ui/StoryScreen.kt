package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlayerProfile
import com.example.data.StageRecord
import com.example.game.BossType
import com.example.game.GameStoryAndLore
import com.example.ui.theme.KushCardBorder
import com.example.ui.theme.KushCardSurface
import com.example.ui.theme.KushCrimson
import com.example.ui.theme.KushDeepPlum
import com.example.ui.theme.KushEmerald
import com.example.ui.theme.KushGold
import com.example.ui.theme.KushLightText
import com.example.ui.theme.KushMutedText
import com.example.ui.theme.KushNileCyan
import com.example.ui.theme.KushObsidian
import com.example.ui.theme.PixelShapes

@Composable
fun StoryScreen(
    profile: PlayerProfile,
    stageRecords: Map<Int, StageRecord>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val unlocked = profile.highestUnlockedStage.toInt()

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
                    modifier = Modifier.testTag("story_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "رجوع",
                        tint = KushGold
                    )
                }
                Text(
                    text = stringResource(R.string.story_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = KushGold
                )
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Image(
                        painter = painterResource(id = R.drawable.img_shadow_citadel_1796897325127),
                        contentDescription = "قلعة الظلام الأبدي",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                            .clip(PixelShapes.medium)
                    )
                }

                items(GameStoryAndLore.storyChapters.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { chapter ->
                            val isUnlocked = unlocked >= chapter.unlockStage
                            Card(
                                colors = CardDefaults.cardColors(containerColor = KushCardSurface),
                                border = BorderStroke(1.5.dp, if (isUnlocked) KushGold else KushCardBorder),
                                shape = PixelShapes.medium,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = chapter.titleAr,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (isUnlocked) KushGold else KushMutedText
                                        )
                                        if (!isUnlocked) {
                                            Icon(Icons.Filled.Lock, contentDescription = "مقفل", tint = KushMutedText)
                                        }
                                    }
                                    Text(
                                        text = if (isUnlocked) {
                                            chapter.loreParagraphAr
                                        } else {
                                            "تُفتح عند الوصول إلى المرحلة ${chapter.unlockStage}."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isUnlocked) KushLightText else KushMutedText
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }

                item {
                    Text(
                        text = "سجل الزعماء الستة (كل 20 مرحلة)",
                        style = MaterialTheme.typography.titleLarge,
                        color = KushCrimson,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(BossType.entries.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { boss ->
                            val defeated = stageRecords[boss.stageNumber]?.cleared == true
                            Card(
                                colors = CardDefaults.cardColors(containerColor = KushCardSurface),
                                border = BorderStroke(1.5.dp, if (defeated) KushEmerald else KushCrimson.copy(alpha = 0.6f)),
                                shape = PixelShapes.small,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (defeated) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = if (defeated) KushEmerald else KushCrimson
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "مرحلة ${boss.stageNumber}: ${boss.nameAr} (${boss.titleAr})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = KushLightText
                                        )
                                        Text(
                                            text = if (defeated) "تمت الهزيمة! «${boss.defeatQuoteAr}»" else "«${boss.introQuoteAr}»",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (defeated) KushNileCyan else KushMutedText
                                        )
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
