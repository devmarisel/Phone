package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.MatchAudioEngine
import com.example.audio.SoundEffect
import com.example.data.ClubEntity
import com.example.data.DreamXIRepository
import com.example.data.LeagueTeamEntity
import com.example.data.MatchCompletionSummary
import com.example.data.PlayerEntity
import com.example.data.SeedData
import com.example.engine.MatchEngine
import com.example.engine.MatchInput
import com.example.engine.MatchModeType
import com.example.engine.MatchPhase
import com.example.engine.MatchState
import com.example.engine.MatchWeather
import com.example.engine.SetPieceType
import com.example.engine.TacticalMentality
import com.example.engine.TrainingDrillType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MatchViewModel(
    private val repository: DreamXIRepository,
    private val audioEngine: MatchAudioEngine = MatchAudioEngine(),
) : ViewModel() {
    private val engine = MatchEngine()

    private val _matchState = MutableStateFlow<MatchState?>(null)
    val matchState: StateFlow<MatchState?> = _matchState.asStateFlow()

    private val _completionSummary = MutableStateFlow<MatchCompletionSummary?>(null)
    val completionSummary: StateFlow<MatchCompletionSummary?> = _completionSummary.asStateFlow()

    private var activeOpponent: LeagueTeamEntity? = null
    private var activeMode: MatchModeType = MatchModeType.CAREER
    private var activeCompetitionName: String = "League"
    private var activeTournamentMatchId: Int? = null
    private var currentInput = MatchInput()
    private var loopJob: Job? = null
    private var hasRecordedResult = false
    private var lastPlayedNonce = 0L

    fun startMatch(
        club: ClubEntity,
        starters: List<PlayerEntity>,
        bench: List<PlayerEntity>,
        opponent: LeagueTeamEntity,
        modeType: MatchModeType = MatchModeType.CAREER,
        weather: MatchWeather = MatchWeather.NIGHT_FLOODLIGHT,
        knockoutEnabled: Boolean = false,
        competitionName: String = "League",
        tournamentMatchId: Int? = null,
    ) {
        launchMatchLoop(
            club = club,
            starters = starters,
            bench = bench,
            opponent = opponent,
            modeType = modeType,
            weather = weather,
            knockoutEnabled = knockoutEnabled,
            competitionName = competitionName,
            tournamentMatchId = tournamentMatchId,
            trainingDrill = null,
        )
    }

    fun startTrainingDrill(
        club: ClubEntity,
        starters: List<PlayerEntity>,
        bench: List<PlayerEntity>,
        drillType: TrainingDrillType,
    ) {
        val sparringOpp = SeedData.quickMatchClubsAndNations().firstOrNull()
            ?: LeagueTeamEntity(990, 1, "Marisel Academy XI", "ACA", 0xFF38BDF8, 72, 72)
        launchMatchLoop(
            club = club,
            starters = starters,
            bench = bench,
            opponent = sparringOpp,
            modeType = MatchModeType.TRAINING_DRILL,
            weather = MatchWeather.DAYLIGHT,
            knockoutEnabled = false,
            competitionName = drillType.title,
            tournamentMatchId = null,
            trainingDrill = drillType,
        )
    }

    private fun launchMatchLoop(
        club: ClubEntity,
        starters: List<PlayerEntity>,
        bench: List<PlayerEntity>,
        opponent: LeagueTeamEntity,
        modeType: MatchModeType,
        weather: MatchWeather,
        knockoutEnabled: Boolean,
        competitionName: String,
        tournamentMatchId: Int?,
        trainingDrill: TrainingDrillType?,
    ) {
        loopJob?.cancel()
        hasRecordedResult = false
        _completionSummary.value = null
        activeOpponent = opponent
        activeMode = modeType
        activeCompetitionName = competitionName
        activeTournamentMatchId = tournamentMatchId
        currentInput = MatchInput()

        audioEngine.sfxVolume = club.sfxVolume
        audioEngine.musicVolume = club.musicVolume
        audioEngine.startStadiumAmbience()

        val kitHex = when (club.selectedKit) {
            "AWAY" -> club.awayKitPrimaryHex
            "THIRD" -> club.thirdKitPrimaryHex
            else -> club.homeKitPrimaryHex
        }

        val initial = engine.createInitialMatch(
            club = club,
            starters = starters,
            bench = bench,
            opponent = opponent,
            modeType = modeType,
            weather = weather,
            knockoutEnabled = knockoutEnabled,
            showLineupIntro = trainingDrill == null,
            userKitPrimaryHex = kitHex,
            userKitSecondaryHex = club.homeKitSecondaryHex,
            stadiumLevel = club.stadiumLevel,
            trainingDrill = trainingDrill,
        )
        val initialMentality = TacticalMentality.entries.firstOrNull { it.name == club.tacticalMentality }
            ?: TacticalMentality.BALANCED
        _matchState.value = initial.copy(tactics = initialMentality)

        val frameDelayMs = if (club.targetFps <= 30) 32L else 16L

        loopJob = viewModelScope.launch {
            var lastTimeNs = System.nanoTime()
            while (isActive) {
                delay(frameDelayMs)
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastTimeNs) / 1_000_000_000f).coerceIn(0.005f, 0.05f)
                lastTimeNs = nowNs

                val current = _matchState.value ?: break
                val next = engine.step(current, currentInput, dt)
                _matchState.value = next

                if (next.sfxNonce > lastPlayedNonce) {
                    lastPlayedNonce = next.sfxNonce
                    triggerAudioTag(next.lastSfxTag)
                }

                if (next.phase == MatchPhase.FULL_TIME && !hasRecordedResult) {
                    hasRecordedResult = true
                    audioEngine.stopStadiumAmbience()
                    recordOutcome(next, forfeited = false)
                }
            }
        }
    }

    private fun triggerAudioTag(tag: String?) {
        val effect = when (tag) {
            "WHISTLE_SHORT" -> SoundEffect.WHISTLE_SHORT
            "WHISTLE_FULL" -> SoundEffect.WHISTLE_FULL
            "KICK_PASS" -> SoundEffect.KICK_PASS
            "KICK_SHOT" -> SoundEffect.KICK_SHOT
            "GOAL_ROAR" -> SoundEffect.GOAL_ROAR
            "TACKLE" -> SoundEffect.TACKLE
            "CARD_ALERT" -> SoundEffect.CARD_ALERT
            else -> null
        }
        if (effect != null) audioEngine.play(effect)
    }

    fun skipIntro() {
        val state = _matchState.value ?: return
        _matchState.value = engine.skipIntro(state)
    }

    fun setJoystick(jx: Float, jy: Float, sensitivity: Float = 1f) {
        currentInput = currentInput.copy(
            joyX = (jx * sensitivity).coerceIn(-1f, 1f),
            joyY = (jy * sensitivity).coerceIn(-1f, 1f),
        )
    }

    fun setSprintPressed(pressed: Boolean) {
        currentInput = currentInput.copy(sprintPressed = pressed)
    }

    fun onSkillMove() {
        val state = _matchState.value ?: return
        val next = engine.triggerSkillMove(state, currentInput)
        _matchState.value = next
        if (next.sfxNonce > lastPlayedNonce) {
            lastPlayedNonce = next.sfxNonce
            triggerAudioTag(next.lastSfxTag)
        }
    }

    fun setTactics(mentality: TacticalMentality) {
        val state = _matchState.value ?: return
        _matchState.value = engine.setTacticalMentality(state, mentality)
    }

    fun takePenaltyKick(aimDir: Int) {
        val state = _matchState.value ?: return
        val next = engine.takePenaltyKick(state, aimDir)
        _matchState.value = next
        if (next.sfxNonce > lastPlayedNonce) {
            lastPlayedNonce = next.sfxNonce
            triggerAudioTag(next.lastSfxTag)
        }
        if (next.phase == MatchPhase.FULL_TIME && !hasRecordedResult) {
            hasRecordedResult = true
            audioEngine.stopStadiumAmbience()
            recordOutcome(next, forfeited = false)
        }
    }

    fun onPassOrSwitch() {
        val state = _matchState.value ?: return
        val canPass = state.userHasPossession || (state.activeSetPiece != null && state.setPieceForUser)
        val next = if (canPass) {
            engine.triggerPass(state, currentInput, isThroughBall = false)
        } else {
            engine.switchControlledPlayer(state)
        }
        _matchState.value = next
        if (next.sfxNonce > lastPlayedNonce) {
            lastPlayedNonce = next.sfxNonce
            triggerAudioTag(next.lastSfxTag)
        }
    }

    fun onThroughOrTackle() {
        val state = _matchState.value ?: return
        val canPass = state.userHasPossession || (state.activeSetPiece != null && state.setPieceForUser)
        val next = if (canPass) {
            engine.triggerPass(state, currentInput, isThroughBall = true)
        } else {
            engine.triggerTackle(state)
        }
        _matchState.value = next
        if (next.sfxNonce > lastPlayedNonce) {
            lastPlayedNonce = next.sfxNonce
            triggerAudioTag(next.lastSfxTag)
        }
    }

    fun onShootOrSprintDown() {
        val state = _matchState.value ?: return
        val canShoot = state.userHasPossession ||
            state.phase == MatchPhase.PENALTY_SHOOTOUT ||
            (state.activeSetPiece == SetPieceType.FREE_KICK && state.setPieceForUser)
        if (canShoot) {
            _matchState.value = engine.beginShotCharge(state)
        } else {
            currentInput = currentInput.copy(sprintPressed = true)
        }
    }

    fun onShootOrSprintUp() {
        currentInput = currentInput.copy(sprintPressed = false)
        val state = _matchState.value ?: return
        if (state.isChargingShot) {
            val next = engine.releaseShot(state, currentInput)
            _matchState.value = next
            if (next.sfxNonce > lastPlayedNonce) {
                lastPlayedNonce = next.sfxNonce
                triggerAudioTag(next.lastSfxTag)
            }
        }
    }

    fun togglePause() {
        val state = _matchState.value ?: return
        _matchState.value = when (state.phase) {
            MatchPhase.PAUSED -> state.copy(phase = state.previousActivePhase)
            MatchPhase.FIRST_HALF, MatchPhase.SECOND_HALF, MatchPhase.KICKOFF_COUNTDOWN,
            MatchPhase.EXTRA_TIME_FIRST, MatchPhase.EXTRA_TIME_SECOND ->
                state.copy(phase = MatchPhase.PAUSED, previousActivePhase = state.phase, isChargingShot = false, shotCharge = 0f)
            else -> state
        }
    }

    fun makeHalftimeSub(starterId: Int, benchPlayer: PlayerEntity) {
        val state = _matchState.value ?: return
        _matchState.value = engine.makeHalftimeSub(state, starterId, benchPlayer)
    }

    fun startSecondHalf() {
        val state = _matchState.value ?: return
        _matchState.value = engine.startSecondHalf(state)
    }

    fun forfeitAndExit(onDone: () -> Unit) {
        val state = _matchState.value
        val opp = activeOpponent
        loopJob?.cancel()
        audioEngine.stopStadiumAmbience()
        if (state != null && opp != null && !hasRecordedResult && activeMode == MatchModeType.CAREER) {
            hasRecordedResult = true
            viewModelScope.launch {
                repository.recordMatchResult(
                    opponent = opp,
                    userGoals = 0,
                    opponentGoals = 3,
                    goalScorerPlayerIds = emptyList(),
                    forfeited = true,
                )
                _matchState.value = null
                _completionSummary.value = null
                onDone()
            }
        } else {
            _matchState.value = null
            _completionSummary.value = null
            onDone()
        }
    }

    fun exitAfterFullTime() {
        loopJob?.cancel()
        audioEngine.stopStadiumAmbience()
        _matchState.value = null
        _completionSummary.value = null
        activeOpponent = null
    }

    private fun recordOutcome(state: MatchState, forfeited: Boolean) {
        val drill = state.trainingDrill
        if (drill != null) {
            viewModelScope.launch {
                val msg = repository.completeTrainingDrill(drill.title, state.drillScore)
                    .getOrElse { "Training Complete! ${drill.boostLabel}" }
                _completionSummary.value = MatchCompletionSummary(
                    coinsEarned = 150 + state.drillScore * 45,
                    creditsEarned = if (state.drillScore >= 3) 4 else 1,
                    promoted = false,
                    newDivision = 4,
                    wonTitle = false,
                    headline = msg,
                )
                audioEngine.play(SoundEffect.REWARD_CHIME)
            }
            return
        }

        val opp = activeOpponent ?: return
        viewModelScope.launch {
            val summary = if (activeMode == MatchModeType.CAREER) {
                repository.recordMatchResult(
                    opponent = opp,
                    userGoals = state.userScore,
                    opponentGoals = state.aiScore,
                    goalScorerPlayerIds = state.goalScorerIds,
                    forfeited = forfeited,
                )
            } else {
                repository.recordFriendlyOrCupResult(
                    opponent = opp,
                    userGoals = state.userScore,
                    opponentGoals = state.aiScore,
                    goalScorerPlayerIds = state.goalScorerIds,
                    competitionName = activeCompetitionName,
                    tournamentMatchId = activeTournamentMatchId,
                )
            }
            _completionSummary.value = summary
            audioEngine.play(SoundEffect.REWARD_CHIME)
        }
    }

    override fun onCleared() {
        super.onCleared()
        loopJob?.cancel()
        audioEngine.release()
    }
}
