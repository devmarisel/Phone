package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ClubEntity
import com.example.data.DreamXIRepository
import com.example.data.FirebaseGameRepository
import com.example.data.LeagueTeamEntity
import com.example.data.MatchHistoryEntity
import com.example.data.MissionEntity
import com.example.data.NewsItemEntity
import com.example.data.PlayerEntity
import com.example.data.TournamentMatchEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ClubUiState {
    data object Loading : ClubUiState
    data class Ready(
        val club: ClubEntity,
        val ownedPlayers: List<PlayerEntity>,
        val marketPlayers: List<PlayerEntity>,
        val standings: List<LeagueTeamEntity>,
        val nextOpponent: LeagueTeamEntity?,
        val recentMatches: List<MatchHistoryEntity>,
        val missions: List<MissionEntity>,
        val news: List<NewsItemEntity>,
        val tournamentMatches: List<TournamentMatchEntity>,
    ) : ClubUiState {
        val starters: List<PlayerEntity>
            get() = ownedPlayers.filter { it.isStarter }.sortedBy { it.slotIndex }

        val bench: List<PlayerEntity>
            get() = ownedPlayers.filter { !it.isStarter }.sortedByDescending { it.ovr }

        val teamRating: Int
            get() = if (starters.isEmpty()) 68 else starters.map { it.ovr }.average().toInt()

        val teamChemistry: Int
            get() {
                if (starters.isEmpty()) return 70
                val moraleAvg = starters.map { it.morale }.average()
                val fitAvg = starters.map { it.fitness }.average()
                return ((moraleAvg * 0.55 + fitAvg * 0.45)).toInt().coerceIn(50, 100)
            }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ClubViewModel(
    private val repository: DreamXIRepository,
    private val firebaseRepo: FirebaseGameRepository,
    private val isGuestMode: Boolean = false,
) : ViewModel() {

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _lastPackPull = MutableStateFlow<PlayerEntity?>(null)
    val lastPackPull: StateFlow<PlayerEntity?> = _lastPackPull.asStateFlow()

    private val clubStream = repository.clubFlow.filterNotNull()

    private val standingsStream = clubStream.flatMapLatest { club ->
        repository.observeDivisionStandings(club.division)
    }

    private val coreBundle = combine(
        clubStream,
        repository.ownedPlayersFlow,
        repository.marketPlayersFlow,
        standingsStream,
        repository.recentMatchesFlow,
    ) { club, owned, market, standings, history ->
        CoreBundle(club, owned, market, standings, history)
    }

    val uiState: StateFlow<ClubUiState> = combine(
        coreBundle,
        repository.missionsFlow,
        repository.newsFlow,
        repository.tournamentFlow,
    ) { core, missions, news, tournament ->
        val opponents = core.standings.filter { !it.isUserTeam }.sortedBy { it.id }
        val nextOpp = if (opponents.isEmpty()) null else opponents[(core.club.matchday - 1).coerceIn(0, opponents.lastIndex)]
        ClubUiState.Ready(
            club = core.club,
            ownedPlayers = core.owned,
            marketPlayers = core.market,
            standings = core.standings,
            nextOpponent = nextOpp,
            recentMatches = core.history,
            missions = missions,
            news = news,
            tournamentMatches = tournament,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ClubUiState.Loading,
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            syncCurrentClubToCloud()
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun clearPackPull() {
        _lastPackPull.value = null
    }

    fun syncCurrentClubToCloud(addMpWin: Int = 0) {
        if (isGuestMode) return
        viewModelScope.launch {
            val state = uiState.first { it is ClubUiState.Ready } as ClubUiState.Ready
            firebaseRepo.syncClubAndRanking(state.club, state.teamRating, addMpWin = addMpWin)
        }
    }

    fun updateClubIdentity(name: String, code: String, managerName: String? = null, stadiumName: String? = null) {
        viewModelScope.launch {
            val result = repository.updateClubIdentity(name, code, managerName, stadiumName)
            _feedbackMessage.value = result.fold(
                onSuccess = {
                    syncCurrentClubToCloud()
                    "Club identity updated to $name ($code)"
                },
                onFailure = { it.message ?: "Invalid club details" },
            )
        }
    }

    fun updateClubKits(home: Long, away: Long, third: Long, selected: String, crestStyle: Int) {
        viewModelScope.launch {
            repository.updateClubKits(home, away, third, selected, crestStyle)
            _feedbackMessage.value = "Club kits & crest updated!"
        }
    }

    fun updateMatchSettings(difficulty: String, halfSeconds: Int) {
        viewModelScope.launch {
            repository.updateMatchSettings(difficulty, halfSeconds)
        }
    }

    fun updateAudioGraphicsSettings(
        graphicsPreset: String,
        targetFps: Int,
        cameraMode: String,
        shadowsEnabled: Boolean,
        crowdQuality: String,
        musicVolume: Float,
        sfxVolume: Float,
        commentaryEnabled: Boolean,
        controlLayout: String,
        joystickSensitivity: Float,
    ) {
        viewModelScope.launch {
            repository.updateAudioGraphicsSettings(
                graphicsPreset,
                targetFps,
                cameraMode,
                shadowsEnabled,
                crowdQuality,
                musicVolume,
                sfxVolume,
                commentaryEnabled,
                controlLayout,
                joystickSensitivity,
            )
            _feedbackMessage.value = "Settings saved ($graphicsPreset preset)"
        }
    }

    fun setFormation(formation: String) {
        viewModelScope.launch {
            repository.setFormation(formation)
            syncCurrentClubToCloud()
            _feedbackMessage.value = "Formation switched to $formation"
        }
    }

    fun setTacticalMentality(mentality: String) {
        viewModelScope.launch {
            repository.setTacticalMentality(mentality)
            _feedbackMessage.value = "Tactical preset: $mentality"
        }
    }

    fun assignRole(role: String, playerId: Int) {
        viewModelScope.launch {
            repository.assignRole(role, playerId)
            _feedbackMessage.value = "$role updated!"
        }
    }

    fun swapPlayers(firstId: Int, secondId: Int) {
        viewModelScope.launch {
            repository.swapPlayers(firstId, secondId)
        }
    }

    fun trainPlayer(playerId: Int) {
        viewModelScope.launch {
            val result = repository.trainPlayer(playerId)
            _feedbackMessage.value = result.fold(
                onSuccess = { upgraded ->
                    if (!isGuestMode) firebaseRepo.syncPlayerToCloud(upgraded)
                    syncCurrentClubToCloud()
                    "${upgraded.name} trained to ${upgraded.ovr} OVR!"
                },
                onFailure = { it.message ?: "Training failed" },
            )
        }
    }

    fun completeTrainingDrill(drillName: String, scoreAchieved: Int) {
        viewModelScope.launch {
            val result = repository.completeTrainingDrill(drillName, scoreAchieved)
            _feedbackMessage.value = result.fold(
                onSuccess = {
                    syncCurrentClubToCloud()
                    it
                },
                onFailure = { it.message ?: "Drill error" },
            )
        }
    }

    fun renewContract(playerId: Int) {
        viewModelScope.launch {
            val result = repository.renewContract(playerId)
            _feedbackMessage.value = result.fold(
                onSuccess = { "${it.name} contract extended (+15 matches)" },
                onFailure = { it.message ?: "Contract renewal failed" },
            )
        }
    }

    fun recoverSquadFitness() {
        viewModelScope.launch {
            val result = repository.recoverSquadFitness()
            _feedbackMessage.value = result.fold(
                onSuccess = { it },
                onFailure = { it.message ?: "Recovery failed" },
            )
        }
    }

    fun signPlayer(playerId: Int) {
        viewModelScope.launch {
            val result = repository.signPlayer(playerId)
            _feedbackMessage.value = result.fold(
                onSuccess = { signed ->
                    if (!isGuestMode) firebaseRepo.syncPlayerToCloud(signed)
                    syncCurrentClubToCloud()
                    "Welcome ${signed.name} (${signed.ovr} OVR) to Marisel Football!"
                },
                onFailure = { it.message ?: "Transfer failed" },
            )
        }
    }

    fun sellPlayer(playerId: Int) {
        viewModelScope.launch {
            val result = repository.sellPlayer(playerId)
            _feedbackMessage.value = result.fold(
                onSuccess = { refund ->
                    syncCurrentClubToCloud()
                    "Player released for +$refund coins"
                },
                onFailure = { it.message ?: "Could not release player" },
            )
        }
    }

    fun openPlayerPack(tier: String) {
        viewModelScope.launch {
            val result = repository.openPlayerPack(tier)
            result.fold(
                onSuccess = { signed ->
                    if (!isGuestMode) firebaseRepo.syncPlayerToCloud(signed)
                    syncCurrentClubToCloud()
                    _lastPackPull.value = signed
                    _feedbackMessage.value = "PACK UNLOCKED: ${signed.name} (${signed.ovr} OVR)!"
                },
                onFailure = { _feedbackMessage.value = it.message ?: "Pack failed" },
            )
        }
    }

    fun upgradeFacility(type: String) {
        viewModelScope.launch {
            val result = repository.upgradeFacility(type)
            _feedbackMessage.value = result.fold(
                onSuccess = {
                    syncCurrentClubToCloud()
                    it
                },
                onFailure = { it.message ?: "Upgrade failed" },
            )
        }
    }

    fun recruitYouthProspect() {
        viewModelScope.launch {
            val result = repository.recruitYouthProspect()
            _feedbackMessage.value = result.fold(
                onSuccess = {
                    if (!isGuestMode) firebaseRepo.syncPlayerToCloud(it)
                    syncCurrentClubToCloud()
                    "Academy Star ${it.name} (${it.ovr}/${it.potential} POT) promoted!"
                },
                onFailure = { it.message ?: "Academy recruitment failed" },
            )
        }
    }

    fun claimDailyReward() {
        viewModelScope.launch {
            val result = repository.claimDailyReward()
            _feedbackMessage.value = result.fold(
                onSuccess = {
                    syncCurrentClubToCloud()
                    it
                },
                onFailure = { it.message ?: "Already claimed today" },
            )
        }
    }

    fun claimMission(missionId: String) {
        viewModelScope.launch {
            val result = repository.claimMission(missionId)
            _feedbackMessage.value = result.fold(
                onSuccess = {
                    syncCurrentClubToCloud()
                    it
                },
                onFailure = { it.message ?: "Cannot claim mission" },
            )
        }
    }

    fun startCupTournament(cupName: String) {
        viewModelScope.launch {
            repository.startCupTournament(cupName)
            _feedbackMessage.value = "$cupName bracket generated!"
        }
    }

    private data class CoreBundle(
        val club: ClubEntity,
        val owned: List<PlayerEntity>,
        val market: List<PlayerEntity>,
        val standings: List<LeagueTeamEntity>,
        val history: List<MatchHistoryEntity>,
    )
}
