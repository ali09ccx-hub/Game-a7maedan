package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlayerProfile
import com.example.game.BiomeId
import com.example.ui.theme.KushAmber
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
fun HomeScreen(
    profile: PlayerProfile,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onContinueStage: (Int) -> Unit,
    onOpenStageSelect: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenStory: () -> Unit
) {
    val nextStage = profile.highestUnlockedStage.toInt().coerceIn(1, 120)
    val currentBiome = BiomeId.forStage(nextStage)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.horizontalGradient(listOf(KushObsidian, KushDeepPlum, KushObsidian)))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Pane: Full-height Pixel Art Cover & Current Realm Badge
            Box(
                modifier = Modifier
                    .weight(1.15f)
                    .fillMaxHeight()
                    .clip(PixelShapes.medium)
                    .border(2.dp, KushGold.copy(alpha = 0.65f), shape = PixelShapes.medium)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_kush_cover_v2_1796897922833),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    KushObsidian.copy(alpha = 0.25f),
                                    Color.Transparent,
                                    KushObsidian.copy(alpha = 0.92f)
                                )
                            )
                        )
                )

                // Top Sound Mute Button overlaid cleanly
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .background(KushObsidian.copy(alpha = 0.7f), shape = PixelShapes.small)
                        .testTag("mute_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "كتم أو تشغيل الصوت",
                        tint = KushGold
                    )
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displayLarge,
                        color = KushGold
                    )
                    Text(
                        text = "الفصل ${currentBiome.chapterNum}: ${currentBiome.titleAr} • مرحلة $nextStage / 120",
                        style = MaterialTheme.typography.titleMedium,
                        color = KushNileCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Right Pane: Stats, Play Button, Stages, Bazaar Shop, Story
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Currencies Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatChipCard(
                        icon = Icons.Filled.MonetizationOn,
                        label = "ذهب مروي",
                        value = "${profile.coins}",
                        tint = KushGold,
                        modifier = Modifier.weight(1f)
                    )
                    StatChipCard(
                        icon = Icons.Filled.Diamond,
                        label = "الجواهر",
                        value = "${profile.gems}",
                        tint = KushNileCyan,
                        modifier = Modifier.weight(1f)
                    )
                    StatChipCard(
                        icon = Icons.Filled.Shield,
                        label = "الزعماء",
                        value = "${profile.bossesDefeatedCount}/6",
                        tint = KushCrimson,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Giant Play Action
                Button(
                    onClick = { onContinueStage(nextStage) },
                    shape = PixelShapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KushGold,
                        contentColor = KushObsidian
                    ),
                    border = BorderStroke(2.dp, KushAmber),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("play_continue_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${stringResource(R.string.play_continue)} ($nextStage)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Stages + Shop Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenStageSelect,
                        shape = PixelShapes.small,
                        border = BorderStroke(2.dp, KushNileCyan),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("stage_select_button")
                    ) {
                        Icon(Icons.Filled.GridView, contentDescription = null, tint = KushNileCyan)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "120 مرحلة",
                            style = MaterialTheme.typography.titleMedium,
                            color = KushNileCyan,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenShop,
                        shape = PixelShapes.small,
                        border = BorderStroke(2.dp, KushGold),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("open_shop_button")
                    ) {
                        Icon(Icons.Filled.Storefront, contentDescription = null, tint = KushGold)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "الدكان",
                            style = MaterialTheme.typography.titleMedium,
                            color = KushGold,
                            maxLines = 1
                        )
                    }
                }

                // Story Button
                OutlinedButton(
                    onClick = onOpenStory,
                    shape = PixelShapes.small,
                    border = BorderStroke(1.5.dp, KushCardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_story_button")
                ) {
                    Icon(Icons.Filled.AutoStories, contentDescription = null, tint = KushLightText)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${stringResource(R.string.story_title)} وسجل الزعماء",
                        style = MaterialTheme.typography.titleMedium,
                        color = KushLightText
                    )
                }

                // Local Records Strip
                Card(
                    colors = CardDefaults.cardColors(containerColor = KushCardSurface),
                    border = BorderStroke(1.dp, KushCardBorder),
                    shape = PixelShapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "الوفيات: ${profile.totalDeaths}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KushCrimson
                        )
                        Text(
                            text = "الأعداء: ${profile.totalKills}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KushGold
                        )
                        Text(
                            text = "القلوب: ${profile.maxHearts()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KushNileCyan
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatChipCard(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = KushCardSurface),
        border = BorderStroke(1.5.dp, KushCardBorder),
        shape = PixelShapes.small,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = KushLightText
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = KushMutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
