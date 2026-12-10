package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppDatabase
import com.example.data.GameRepository
import com.example.data.UiState
import com.example.game.PixelSoundEngine
import com.example.game.StudioSpriteBakery
import com.example.ui.GamePlayScreen
import com.example.ui.GameViewModel
import com.example.ui.HomeScreen
import com.example.ui.ShopScreen
import com.example.ui.StageSelectScreen
import com.example.ui.StoryScreen
import com.example.ui.theme.KushCrimson
import com.example.ui.theme.KushGold
import com.example.ui.theme.KushLegendTheme
import com.example.ui.theme.KushObsidian
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface KushDestination {
    data object Home : KushDestination
    data object StageSelect : KushDestination
    data object Shop : KushDestination
    data object Story : KushDestination
    data class Play(val stageNumber: Int) : KushDestination
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KushLegendTheme {
                KushLegendAppHost()
            }
        }
        window.decorView.post {
            hideSystemBars()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBars()
        }
    }

    private fun hideSystemBars() {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
fun KushLegendAppHost() {
    val soundEngine = remember { PixelSoundEngine() }
    var isMuted by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.Default) {
            StudioSpriteBakery.getAtlas()
        }
    }

    val viewModel: GameViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dao = AppDatabase.getInstance(app).gameDao()
                GameViewModel(repository = GameRepository(dao))
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val stageRecords by viewModel.stageRecordsState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    var destination by remember { mutableStateOf<KushDestination>(KushDestination.Home) }

    when (val state = profileState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(KushObsidian),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(color = KushGold)
                    Text(
                        text = "جاري تجهيز أسطورة كوش...",
                        style = MaterialTheme.typography.titleMedium,
                        color = KushGold
                    )
                }
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(KushObsidian),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = KushCrimson
                )
            }
        }

        is UiState.Success -> {
            val profile = state.data
            when (val dest = destination) {
                KushDestination.Home -> {
                    HomeScreen(
                        profile = profile,
                        isMuted = isMuted,
                        onToggleMute = {
                            isMuted = !isMuted
                            soundEngine.isMuted = isMuted
                        },
                        onContinueStage = { stage -> destination = KushDestination.Play(stage) },
                        onOpenStageSelect = { destination = KushDestination.StageSelect },
                        onOpenShop = {
                            viewModel.clearBanner()
                            destination = KushDestination.Shop
                        },
                        onOpenStory = { destination = KushDestination.Story }
                    )
                }

                KushDestination.StageSelect -> {
                    StageSelectScreen(
                        profile = profile,
                        stageRecords = stageRecords,
                        onSelectStage = { stage -> destination = KushDestination.Play(stage) },
                        onBack = { destination = KushDestination.Home }
                    )
                }

                KushDestination.Shop -> {
                    ShopScreen(
                        profile = profile,
                        statusBanner = statusBanner,
                        onBuyUpgrade = { upgrade -> viewModel.buyUpgrade(upgrade) },
                        onBack = { destination = KushDestination.Home }
                    )
                }

                KushDestination.Story -> {
                    StoryScreen(
                        profile = profile,
                        stageRecords = stageRecords,
                        onBack = { destination = KushDestination.Home }
                    )
                }

                is KushDestination.Play -> {
                    GamePlayScreen(
                        stageNumber = dest.stageNumber,
                        profile = profile,
                        sound = soundEngine,
                        isMuted = isMuted,
                        onToggleMute = {
                            isMuted = !isMuted
                            soundEngine.isMuted = isMuted
                        },
                        onDeathRecorded = { stage -> viewModel.onPlayerDied(stage) },
                        onStageCleared = { summary ->
                            viewModel.onStageCleared(
                                stageNumber = dest.stageNumber,
                                coinsEarned = summary.coinsEarned,
                                gemsEarned = summary.gemsEarned,
                                killsEarned = summary.killsEarned,
                                deathsInRun = summary.deathsInRun,
                                clearTimeMs = summary.elapsedMs,
                                stars = summary.stars
                            )
                        },
                        onNextStage = { next -> destination = KushDestination.Play(next) },
                        onOpenShop = {
                            viewModel.clearBanner()
                            destination = KushDestination.Shop
                        },
                        onExitToMenu = { destination = KushDestination.Home }
                    )
                }
            }
        }
    }
}
