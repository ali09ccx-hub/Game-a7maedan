package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.PlayerProfile
import com.example.game.BossType
import com.example.game.DialogueLine
import com.example.game.GameEngine
import com.example.game.GameStoryAndLore
import com.example.game.LevelGenerator
import com.example.game.PixelSoundEngine
import com.example.game.PixelWorldCanvas
import com.example.game.TouchInputState
import com.example.ui.theme.KushAmber
import com.example.ui.theme.KushCardBorder
import com.example.ui.theme.KushCardSurface
import com.example.ui.theme.KushCrimson
import com.example.ui.theme.KushGold
import com.example.ui.theme.KushLightText
import com.example.ui.theme.KushMutedText
import com.example.ui.theme.KushNileCyan
import com.example.ui.theme.KushObsidian
import com.example.ui.theme.PixelShapes

data class StageClearSummary(
    val coinsEarned: Long,
    val gemsEarned: Long,
    val killsEarned: Long,
    val deathsInRun: Long,
    val elapsedMs: Long,
    val stars: Int
)

@Composable
fun GamePlayScreen(
    stageNumber: Int,
    profile: PlayerProfile,
    sound: PixelSoundEngine,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onDeathRecorded: (Int) -> Unit,
    onStageCleared: (StageClearSummary) -> Unit,
    onNextStage: (Int) -> Unit,
    onOpenShop: () -> Unit,
    onExitToMenu: () -> Unit
) {
    var paused by remember(stageNumber) { mutableStateOf(false) }
    var clearSummary by remember(stageNumber) { mutableStateOf<StageClearSummary?>(null) }
    var runKey by remember(stageNumber) { mutableStateOf(0) }

    var activeCutscene by remember(stageNumber) {
        mutableStateOf(GameStoryAndLore.introCutsceneForStage(stageNumber))
    }
    var cutsceneIndex by remember(stageNumber) { mutableStateOf(0) }
    var bossDefeatQuoteShown by remember(stageNumber) { mutableStateOf(false) }

    BackHandler {
        if (activeCutscene != null) {
            activeCutscene = null
        } else if (clearSummary != null) {
            onExitToMenu()
        } else {
            paused = !paused
        }
    }

    val engine = remember(stageNumber, runKey) {
        val level = LevelGenerator.generateStage(stageNumber)
        GameEngine(
            level = level,
            profile = profile,
            sound = sound,
            onDeathTriggered = { onDeathRecorded(stageNumber) },
            onStageCleared = { coins, gems, kills, deaths, ms, stars ->
                val summary = StageClearSummary(coins, gems, kills, deaths, ms, stars)
                clearSummary = summary
                onStageCleared(summary)
            }
        )
    }

    var leftHeld by remember { mutableStateOf(false) }
    var rightHeld by remember { mutableStateOf(false) }
    var jumpHeld by remember { mutableStateOf(false) }
    var jumpEdge by remember { mutableStateOf(false) }
    var dashEdge by remember { mutableStateOf(false) }
    var attackEdge by remember { mutableStateOf(false) }

    var snapshot by remember(engine) { mutableStateOf(engine.snapshot()) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var aspectRatio by remember { mutableFloatStateOf(2.0f) }

    LaunchedEffect(snapshot.boss?.alive) {
        val b = snapshot.boss
        if (b != null && !b.alive && !bossDefeatQuoteShown) {
            bossDefeatQuoteShown = true
            cutsceneIndex = 0
            activeCutscene = listOf(
                DialogueLine(
                    speaker = b.type.portraitId,
                    speakerNameAr = b.type.nameAr,
                    speakerTitleAr = b.type.titleAr,
                    textAr = b.type.defeatQuoteAr
                )
            )
        }
    }

    LaunchedEffect(stageNumber, isMuted, paused, clearSummary) {
        if (!isMuted && !paused && clearSummary == null) {
            sound.startMusic(isBossStage = BossType.forStage(stageNumber) != null)
        } else {
            sound.stopMusic()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            sound.stopMusic()
        }
    }

    LaunchedEffect(engine, paused, clearSummary, activeCutscene) {
        var lastNanos = 0L
        while (!paused && clearSummary == null && activeCutscene == null) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = (nanos - lastNanos) / 1_000_000_000f
                    val input = TouchInputState(
                        left = leftHeld,
                        right = rightHeld,
                        jumpJustPressed = jumpEdge,
                        jumpHeld = jumpHeld,
                        dashJustPressed = dashEdge,
                        attackJustPressed = attackEdge
                    )
                    jumpEdge = false
                    dashEdge = false
                    attackEdge = false
                    engine.step(dt, input, aspectRatio)
                    snapshot = engine.snapshot()
                    frameTick++
                }
                lastNanos = nanos
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(KushObsidian)
            .onSizeChanged { sz ->
                if (sz.height > 0) {
                    aspectRatio = sz.width.toFloat() / sz.height.toFloat()
                }
            }
    ) {
        // 1. Edge-to-Edge Fullscreen 2D Pixel Art World Canvas
        PixelWorldCanvas(
            snapshot = snapshot,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Compact Top Landscape HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Hearts + Shield pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .background(KushObsidian.copy(alpha = 0.65f), shape = PixelShapes.small)
                        .border(1.dp, KushCardBorder, shape = PixelShapes.small)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    for (i in 1..snapshot.maxHearts) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = "قلب",
                            tint = if (i <= snapshot.hearts) KushCrimson else KushCardBorder,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (snapshot.shieldHits > 0) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "درع",
                            tint = KushNileCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${snapshot.shieldHits}",
                            style = MaterialTheme.typography.labelMedium,
                            color = KushNileCyan
                        )
                    }
                }

                // Stage & Coins center badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .background(KushObsidian.copy(alpha = 0.68f), shape = PixelShapes.small)
                        .border(1.dp, KushGold.copy(alpha = 0.55f), shape = PixelShapes.small)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "STAGE $stageNumber/120",
                        style = MaterialTheme.typography.labelLarge,
                        color = KushGold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.MonetizationOn,
                            contentDescription = null,
                            tint = KushGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "+${snapshot.coinsInRun}  •  وفاة: ${snapshot.deathsInRun}",
                            style = MaterialTheme.typography.labelMedium,
                            color = KushLightText
                        )
                    }
                }

                // Sound & Pause
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier
                            .size(38.dp)
                            .background(KushObsidian.copy(alpha = 0.65f), shape = PixelShapes.small)
                            .border(1.dp, KushCardBorder, shape = PixelShapes.small)
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "كتم",
                            tint = KushGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { paused = true },
                        modifier = Modifier
                            .size(38.dp)
                            .background(KushObsidian.copy(alpha = 0.65f), shape = PixelShapes.small)
                            .border(1.dp, KushCardBorder, shape = PixelShapes.small)
                            .testTag("pause_game_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = "إيقاف مؤقت",
                            tint = KushLightText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Boss Health Bar if boss active
            snapshot.boss?.let { b ->
                if (b.alive) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth(0.65f)
                            .align(Alignment.CenterHorizontally)
                            .background(KushObsidian.copy(alpha = 0.8f), shape = PixelShapes.small)
                            .border(1.5.dp, KushCrimson, shape = PixelShapes.small)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = b.type.nameAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = KushCrimson,
                            fontWeight = FontWeight.Bold
                        )
                        LinearProgressIndicator(
                            progress = { (b.hp.toFloat() / b.maxHp).coerceIn(0f, 1f) },
                            color = KushCrimson,
                            trackColor = KushCardSurface,
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                        )
                        Text(
                            text = "${b.hp}/${b.maxHp}",
                            style = MaterialTheme.typography.labelMedium,
                            color = KushGold
                        )
                    }
                }
            }

            // Boss Intro Banner
            snapshot.bossBannerText?.let { text ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = KushObsidian.copy(alpha = 0.86f)),
                    border = BorderStroke(1.5.dp, KushGold),
                    shape = PixelShapes.small,
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = KushGold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            // Nearby Friendly Commander Talk Prompt
            if (activeCutscene == null) {
                snapshot.nearbyNpc?.let { npc ->
                    Button(
                        onClick = {
                            cutsceneIndex = 0
                            activeCutscene = listOf(
                                DialogueLine(
                                    speaker = npc.portraitId,
                                    speakerNameAr = npc.nameAr,
                                    speakerTitleAr = npc.titleAr,
                                    textAr = npc.quoteAr
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = KushGold, contentColor = KushObsidian),
                        shape = PixelShapes.small,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("npc_talk_button")
                    ) {
                        Text(
                            text = "تحدث مع ${npc.nameAr}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 3. Quick Death Rage Quip Overlay
        if (snapshot.isDeadOverlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(KushCrimson.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = KushObsidian.copy(alpha = 0.92f)),
                    border = BorderStroke(2.dp, KushCrimson),
                    shape = PixelShapes.medium
                ) {
                    Text(
                        text = snapshot.deathQuip,
                        style = MaterialTheme.typography.titleMedium,
                        color = KushGold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)
                    )
                }
            }
        }

        // 4. Pro Multi-Touch Landscape Controls (Forced physical LTR: D-Pad Left + Action Buttons Right)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                SlideHorizontalDpad(
                    leftActive = leftHeld,
                    rightActive = rightHeld,
                    onDirectionChanged = { l, r ->
                        leftHeld = l
                        rightHeld = r
                    }
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    InstantArcadeButton(
                        label = "رمح",
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = "هجوم بالرمح",
                                tint = KushObsidian,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        baseColor = KushGold.copy(alpha = 0.88f),
                        borderColor = KushAmber,
                        sizeDp = 62,
                        onStateChange = { down -> if (down) attackEdge = true },
                        modifier = Modifier.testTag("control_attack")
                    )

                    InstantArcadeButton(
                        label = "اندفاع",
                        icon = {
                            Text(
                                text = if (snapshot.dashCooldownRatio >= 0.99f) "⚡" else "${(snapshot.dashCooldownRatio * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = KushObsidian,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        baseColor = KushNileCyan.copy(alpha = if (snapshot.dashCooldownRatio >= 0.99f) 0.88f else 0.45f),
                        borderColor = Color.White,
                        sizeDp = 62,
                        onStateChange = { down -> if (down) dashEdge = true },
                        modifier = Modifier.testTag("control_dash")
                    )

                    InstantArcadeButton(
                        label = "قفز",
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowUp,
                                contentDescription = "قفز",
                                tint = KushLightText,
                                modifier = Modifier.size(34.dp)
                            )
                        },
                        baseColor = KushCrimson.copy(alpha = 0.90f),
                        borderColor = KushGold,
                        sizeDp = 74,
                        onStateChange = { down ->
                            if (down && !jumpHeld) jumpEdge = true
                            jumpHeld = down
                        },
                        modifier = Modifier.testTag("control_jump")
                    )
                }
            }
        }

        // 5. Pause Overlay
        if (paused && clearSummary == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(KushObsidian.copy(alpha = 0.82f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = KushCardSurface),
                    border = BorderStroke(2.dp, KushGold),
                    shape = PixelShapes.medium,
                    modifier = Modifier.width(380.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "توقف مؤقت — مرحلة $stageNumber",
                            style = MaterialTheme.typography.titleLarge,
                            color = KushGold
                        )
                        Text(
                            text = snapshot.level.titleAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = KushNileCyan
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { paused = false },
                                colors = ButtonDefaults.buttonColors(containerColor = KushGold, contentColor = KushObsidian),
                                shape = PixelShapes.small,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("استمرار", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    paused = false
                                    runKey++
                                },
                                border = BorderStroke(1.5.dp, KushNileCyan),
                                shape = PixelShapes.small,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("إعادة", style = MaterialTheme.typography.titleMedium, color = KushNileCyan)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenShop,
                                border = BorderStroke(1.5.dp, KushAmber),
                                shape = PixelShapes.small,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("الدكان", style = MaterialTheme.typography.titleMedium, color = KushAmber)
                            }
                            OutlinedButton(
                                onClick = onExitToMenu,
                                border = BorderStroke(1.5.dp, KushCrimson),
                                shape = PixelShapes.small,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("القائمة", style = MaterialTheme.typography.titleMedium, color = KushCrimson)
                            }
                        }
                    }
                }
            }
        }

        // 6. Stage Clear Celebration Overlay
        clearSummary?.let { summary ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(KushObsidian.copy(alpha = 0.84f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = KushCardSurface),
                    border = BorderStroke(2.dp, KushGold),
                    shape = PixelShapes.medium,
                    modifier = Modifier.width(420.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (stageNumber == 120) "انتصرت على الأسطورة الكاملة!" else "تم اجتياز المرحلة $stageNumber!",
                            style = MaterialTheme.typography.titleLarge,
                            color = KushGold,
                            textAlign = TextAlign.Center
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (s in 1..3) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = if (s <= summary.stars) KushGold else KushCardBorder,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        Text(
                            text = "ذهب مروي: +${summary.coinsEarned}   •   جواهر: +${summary.gemsEarned}   •   الزمن: ${summary.elapsedMs / 1000.0}ث",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KushNileCyan
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (stageNumber < 120) {
                                Button(
                                    onClick = { onNextStage(stageNumber + 1) },
                                    colors = ButtonDefaults.buttonColors(containerColor = KushGold, contentColor = KushObsidian),
                                    shape = PixelShapes.small,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("next_stage_button")
                                ) {
                                    Text(
                                        text = "التالي (${stageNumber + 1})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenShop,
                                border = BorderStroke(1.5.dp, KushNileCyan),
                                shape = PixelShapes.small,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("الدكان", style = MaterialTheme.typography.titleMedium, color = KushNileCyan)
                            }
                            OutlinedButton(
                                onClick = onExitToMenu,
                                border = BorderStroke(1.5.dp, KushCardBorder),
                                shape = PixelShapes.small,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("القائمة", style = MaterialTheme.typography.titleMedium, color = KushLightText)
                            }
                        }
                    }
                }
            }
        }

        // 7. Cinematic Commander / Boss Dialogue Cutscene Overlay
        activeCutscene?.let { lines ->
            CutsceneOverlay(
                lines = lines,
                currentIndex = cutsceneIndex,
                sound = sound,
                onAdvance = {
                    if (cutsceneIndex + 1 < lines.size) {
                        cutsceneIndex++
                    } else {
                        activeCutscene = null
                        cutsceneIndex = 0
                    }
                },
                onSkip = {
                    activeCutscene = null
                    cutsceneIndex = 0
                }
            )
        }
    }
}

@Composable
private fun SlideHorizontalDpad(
    leftActive: Boolean,
    rightActive: Boolean,
    onDirectionChanged: (Boolean, Boolean) -> Unit
) {
    val currentOnDirectionChanged by rememberUpdatedState(onDirectionChanged)
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .testTag("control_dpad")
            .pointerInput(Unit) {
                awaitEachGesture {
                    while (true) {
                        val event = awaitPointerEvent()
                        val pressedPointer = event.changes.firstOrNull { it.pressed }
                        if (pressedPointer == null) {
                            currentOnDirectionChanged(false, false)
                            break
                        } else {
                            val x = pressedPointer.position.x
                            val half = size.width / 2f
                            if (x < half) {
                                currentOnDirectionChanged(true, false)
                            } else {
                                currentOnDirectionChanged(false, true)
                            }
                        }
                    }
                }
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(68.dp)
                .background(
                    if (leftActive) KushGold.copy(alpha = 0.85f) else KushCardSurface.copy(alpha = 0.78f),
                    shape = PixelShapes.small
                )
                .border(2.dp, KushGold, shape = PixelShapes.small)
                .testTag("control_left")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "يسار",
                tint = if (leftActive) KushObsidian else KushLightText,
                modifier = Modifier.size(38.dp)
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(68.dp)
                .background(
                    if (rightActive) KushGold.copy(alpha = 0.85f) else KushCardSurface.copy(alpha = 0.78f),
                    shape = PixelShapes.small
                )
                .border(2.dp, KushGold, shape = PixelShapes.small)
                .testTag("control_right")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "يمين",
                tint = if (rightActive) KushObsidian else KushLightText,
                modifier = Modifier.size(38.dp)
            )
        }
    }
}

@Composable
private fun InstantArcadeButton(
    label: String,
    icon: @Composable () -> Unit,
    baseColor: Color,
    borderColor: Color,
    sizeDp: Int,
    onStateChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(sizeDp.dp)
            .background(
                if (pressed) Color.White.copy(alpha = 0.92f) else baseColor,
                shape = PixelShapes.small
            )
            .border(2.dp, borderColor, shape = PixelShapes.small)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onStateChange(true)
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.none { it.pressed }) break
                    }
                    pressed = false
                    onStateChange(false)
                }
            }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            icon()
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (!pressed && baseColor == KushCrimson.copy(alpha = 0.90f)) KushLightText else KushObsidian,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
