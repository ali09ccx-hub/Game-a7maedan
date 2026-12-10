package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameRepository
import com.example.data.PlayerProfile
import com.example.data.ShopUpgradeType
import com.example.data.StageRecord
import com.example.data.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GameViewModel(
    private val repository: GameRepository
) : ViewModel() {

    val profileState: StateFlow<UiState<PlayerProfile>> = repository.observeProfile()
        .map { profile ->
            if (profile != null) UiState.Success(profile) else UiState.Loading
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val stageRecordsState: StateFlow<Map<Int, StageRecord>> = repository.observeStageRecords()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyMap()
        )

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureProfileExists()
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun onStageCleared(
        stageNumber: Int,
        coinsEarned: Long,
        gemsEarned: Long,
        killsEarned: Long,
        deathsInRun: Long,
        clearTimeMs: Long,
        stars: Int
    ) {
        viewModelScope.launch {
            repository.recordStageClear(
                stageNumber = stageNumber,
                coinsEarned = coinsEarned,
                gemsEarned = gemsEarned,
                killsEarned = killsEarned,
                deathsInRun = deathsInRun,
                clearTimeMs = clearTimeMs,
                stars = stars
            )
        }
    }

    fun onPlayerDied(stageNumber: Int) {
        viewModelScope.launch {
            repository.recordDeath(stageNumber)
        }
    }

    fun buyUpgrade(upgradeType: ShopUpgradeType) {
        viewModelScope.launch {
            val res = repository.purchaseUpgrade(upgradeType)
            res.onSuccess {
                _statusBanner.value = "تم تطوير ${upgradeType.titleAr} بنجاح!"
            }.onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "الرصيد غير كافٍ"
            }
        }
    }
}
