package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.DialogueLine
import com.example.game.PixelSoundEngine
import com.example.game.SpeakerPortraitId
import com.example.game.StudioSpriteBakery
import com.example.ui.theme.KushCardBorder
import com.example.ui.theme.KushCardSurface
import com.example.ui.theme.KushCrimson
import com.example.ui.theme.KushGold
import com.example.ui.theme.KushLightText
import com.example.ui.theme.KushNileCyan
import com.example.ui.theme.KushObsidian
import com.example.ui.theme.PixelShapes
import kotlinx.coroutines.delay

@Composable
fun CutsceneOverlay(
    lines: List<DialogueLine>,
    currentIndex: Int,
    sound: PixelSoundEngine? = null,
    onAdvance: () -> Unit,
    onSkip: () -> Unit
) {
    val line = lines.getOrNull(currentIndex) ?: return
    val isBoss = line.speaker.name.startsWith("BOSS_")

    var revealedChars by remember(currentIndex, line.textAr) { mutableIntStateOf(0) }
    val fullyRevealed = revealedChars >= line.textAr.length

    LaunchedEffect(currentIndex, line.textAr) {
        revealedChars = 0
        val total = line.textAr.length
        while (revealedChars < total) {
            delay(20L)
            revealedChars = (revealedChars + 1).coerceAtMost(total)
            if (revealedChars % 4 == 1) {
                sound?.playVoiceBlip(isBoss = isBoss)
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "speaker_pulse")
    val talkBounce by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 260, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "talk_bounce"
    )

    val handleAdvanceTap = {
        if (!fullyRevealed) {
            revealedChars = line.textAr.length
        } else {
            onAdvance()
        }
    }

    val accentColor = if (isBoss) KushCrimson else KushGold

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable { handleAdvanceTap() }
    ) {
        // Top Cinematic Letterbox Bar
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(26.dp)
                .background(Color.Black.copy(alpha = 0.90f))
        )

        // Bottom Cinematic Dialogue Card
        Card(
            colors = CardDefaults.cardColors(containerColor = KushCardSurface.copy(alpha = 0.96f)),
            border = BorderStroke(2.dp, accentColor),
            shape = PixelShapes.medium,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(0.92f)
                .padding(bottom = 14.dp)
                .testTag("cutscene_dialog_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Animated High-Detail Studio Character Portrait
                SpeakerPortraitBox(
                    portraitId = line.speaker,
                    isSpeaking = !fullyRevealed,
                    talkPhase = talkBounce,
                    accentColor = accentColor,
                    modifier = Modifier
                        .size(96.dp)
                        .graphicsLayer {
                            val activeWave = if (!fullyRevealed) talkBounce else 0.2f
                            translationY = -activeWave * 3.5f
                            val sc = 1f + activeWave * 0.03f
                            scaleX = sc
                            scaleY = sc
                        }
                        .border(2.5.dp, accentColor, shape = PixelShapes.small)
                        .clip(PixelShapes.small)
                )

                // Speaker Name, Animated Voice Equalizer & Dramatic Typewriter Dialogue
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = line.speakerNameAr,
                            style = MaterialTheme.typography.titleMedium,
                            color = accentColor,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "• ${line.speakerTitleAr}",
                            style = MaterialTheme.typography.labelMedium,
                            color = KushNileCyan
                        )
                        if (!fullyRevealed) {
                            VoiceEqualizerBars(phase = talkBounce, barColor = accentColor)
                        }
                    }

                    Text(
                        text = line.textAr.take(revealedChars),
                        style = MaterialTheme.typography.bodyLarge,
                        color = KushLightText,
                        minLines = 2
                    )
                }

                // Controls (Next / Skip)
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Button(
                        onClick = { handleAdvanceTap() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = if (isBoss) KushLightText else KushObsidian
                        ),
                        shape = PixelShapes.small,
                        modifier = Modifier
                            .width(114.dp)
                            .testTag("cutscene_next_button")
                    ) {
                        Text(
                            text = when {
                                !fullyRevealed -> "إظهار"
                                currentIndex + 1 < lines.size -> "التالي"
                                else -> "ابدأ القتال"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = onSkip,
                        border = BorderStroke(1.dp, KushCardBorder),
                        shape = PixelShapes.small,
                        modifier = Modifier.width(114.dp)
                    ) {
                        Text(
                            text = "تخطي",
                            style = MaterialTheme.typography.labelMedium,
                            color = KushLightText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceEqualizerBars(phase: Float, barColor: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(14.dp)
    ) {
        val heights = listOf(
            6f + phase * 8f,
            12f - phase * 6f,
            8f + phase * 6f
        )
        for (h in heights) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(h.dp)
                    .background(barColor, shape = PixelShapes.small)
            )
        }
    }
}

@Composable
private fun SpeakerPortraitBox(
    portraitId: SpeakerPortraitId,
    isSpeaking: Boolean,
    talkPhase: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val heroPortrait = ImageBitmap.imageResource(R.drawable.img_portrait_hero_1796902436261)
    val sultanPortrait = ImageBitmap.imageResource(R.drawable.img_portrait_boss_1796902436072)
    val sculptedAtlas = StudioSpriteBakery.getAtlas()

    val bitmap = when (portraitId) {
        SpeakerPortraitId.HERO_TAHARQA -> heroPortrait
        SpeakerPortraitId.BOSS_SULTAN -> sultanPortrait
        else -> sculptedAtlas.portraits[portraitId] ?: heroPortrait
    }

    Box(modifier = modifier) {
        Image(
            bitmap = bitmap,
            contentDescription = portraitId.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Subtle speaking rim glow around portrait frame
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            accentColor.copy(alpha = if (isSpeaking) 0.12f + talkPhase * 0.14f else 0.08f)
                        )
                    )
                )
        )
    }
}
