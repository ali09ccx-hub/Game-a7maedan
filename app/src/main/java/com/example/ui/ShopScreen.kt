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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlayerProfile
import com.example.data.ShopUpgradeType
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
fun ShopScreen(
    profile: PlayerProfile,
    statusBanner: String?,
    onBuyUpgrade: (ShopUpgradeType) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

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
                    modifier = Modifier.testTag("shop_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "رجوع",
                        tint = KushGold
                    )
                }
                Text(
                    text = stringResource(R.string.shop_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = KushGold,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = KushGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${profile.coins}", style = MaterialTheme.typography.labelLarge, color = KushGold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Diamond, contentDescription = null, tint = KushNileCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${profile.gems}", style = MaterialTheme.typography.labelLarge, color = KushNileCyan)
                    }
                }
            }

            if (statusBanner != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = KushNileCyan.copy(alpha = 0.18f)),
                    border = BorderStroke(1.dp, KushNileCyan),
                    shape = PixelShapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = statusBanner,
                        style = MaterialTheme.typography.bodyMedium,
                        color = KushLightText,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Image(
                        painter = painterResource(id = R.drawable.img_sudan_bazaar_1796897325322),
                        contentDescription = "دكان العجائب السوداني",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(PixelShapes.medium)
                    )
                }

                // 2-column grid of upgrades in landscape!
                items(ShopUpgradeType.entries.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { upgrade ->
                            ShopUpgradeCard(
                                upgrade = upgrade,
                                profile = profile,
                                onBuyUpgrade = onBuyUpgrade,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopUpgradeCard(
    upgrade: ShopUpgradeType,
    profile: PlayerProfile,
    onBuyUpgrade: (ShopUpgradeType) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentLvl = profile.getUpgradeLevel(upgrade)
    val isMax = currentLvl >= upgrade.maxLevel
    val coinCost = upgrade.nextCoinCost(currentLvl)
    val gemCost = upgrade.nextGemCost(currentLvl)
    val canAfford = !isMax && profile.coins >= coinCost && profile.gems >= gemCost

    val icon = when (upgrade) {
        ShopUpgradeType.KARKADE_HEARTS -> Icons.Filled.Favorite
        ShopUpgradeType.MEROE_SPEAR -> Icons.Filled.Bolt
        ShopUpgradeType.GAZELLE_DASH -> Icons.Filled.Bolt
        ShopUpgradeType.JABANA_SPEED -> Icons.Filled.LocalCafe
        ShopUpgradeType.SAVANNA_SHIELD -> Icons.Filled.Shield
        ShopUpgradeType.NILE_AMULET -> Icons.Filled.Star
    }
    val iconTint = when (upgrade) {
        ShopUpgradeType.KARKADE_HEARTS -> KushCrimson
        ShopUpgradeType.MEROE_SPEAR -> KushGold
        ShopUpgradeType.GAZELLE_DASH -> KushNileCyan
        ShopUpgradeType.JABANA_SPEED -> KushAmber
        ShopUpgradeType.SAVANNA_SHIELD -> KushNileCyan
        ShopUpgradeType.NILE_AMULET -> KushGold
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = KushCardSurface),
        border = BorderStroke(1.5.dp, KushCardBorder),
        shape = PixelShapes.medium,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(26.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = upgrade.titleAr,
                        style = MaterialTheme.typography.titleMedium,
                        color = KushLightText
                    )
                    Text(
                        text = upgrade.subtitleAr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = KushMutedText
                    )
                }
                Text(
                    text = "LV $currentLvl/${upgrade.maxLevel}",
                    style = MaterialTheme.typography.labelLarge,
                    color = KushGold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (lvl in 1..upgrade.maxLevel) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(7.dp)
                            .background(
                                if (lvl <= currentLvl) KushGold else KushObsidian,
                                shape = PixelShapes.extraSmall
                            )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isMax) {
                    Text(
                        text = "مكتمل!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KushNileCyan,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "ذهب: $coinCost",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (profile.coins >= coinCost) KushGold else KushCrimson
                        )
                        if (gemCost > 0) {
                            Text(
                                text = "جواهر: $gemCost",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (profile.gems >= gemCost) KushNileCyan else KushCrimson
                            )
                        }
                    }
                }

                Button(
                    onClick = { onBuyUpgrade(upgrade) },
                    enabled = canAfford,
                    shape = PixelShapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KushGold,
                        contentColor = KushObsidian
                    ),
                    modifier = Modifier.testTag("buy_upgrade_${upgrade.name}")
                ) {
                    Text(
                        text = if (isMax) "الأقصى" else "تطوير",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
