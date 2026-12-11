package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ClubEntity
import com.example.data.ClubRanking
import com.example.data.FirebaseGameRepository
import com.example.data.LeagueTeamEntity
import com.example.data.MatchRoom
import com.example.data.PlayerEntity
import com.example.data.UiState
import com.example.engine.MatchEngine
import com.example.engine.MatchInput
import com.example.engine.MatchPhase
import com.example.engine.MatchState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MultiplayerViewModel(
    private val firebaseRepo: FirebaseGameRepository,
    private val currentUserId: String,
    private val isGuestMode: Boolean = false,
) : ViewModel() {

    private val engine = MatchEngine()

    val openRooms: StateFlow<UiState<List<MatchRoom>>> = if (isGuestMode) {
        MutableStateFlow(UiState.Success(emptyList()))
    } else {
        firebaseRepo.observeOpenMatchRooms()
            .map<List<MatchRoom>, UiState<List<MatchRoom>>> { rooms ->
                UiState.Success(rooms.filter { it.hostUid != currentUserId })
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing open rooms", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load open lobbies"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    }

    val myMatches: StateFlow<UiState<List<MatchRoom>>> = if (isGuestMode) {
        MutableStateFlow(UiState.Success(emptyList()))
    } else {
        firebaseRepo.observeMyMatchRooms()
            .map<List<MatchRoom>, UiState<List<MatchRoom>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing my matches", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load match history"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    }

    val rankings: StateFlow<UiState<List<ClubRanking>>> = if (isGuestMode) {
        MutableStateFlow(UiState.Success(emptyList()))
    } else {
        firebaseRepo.observeClubRankings()
            .map<List<ClubRanking>, UiState<List<ClubRanking>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing club rankings", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load leaderboard"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    }

    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId: StateFlow<String?> = _activeRoomId.asStateFlow()

    val activeRoom: StateFlow<MatchRoom?> = _activeRoomId
        .flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(null) else firebaseRepo.observeMatchRoom(id)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing active room", firestoreError ?: error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val _hostSimState = MutableStateFlow<MatchState?>(null)
    val hostSimState: StateFlow<MatchState?> = _hostSimState.asStateFlow()

    private val _onlineMessage = MutableStateFlow<String?>(null)
    val onlineMessage: StateFlow<String?> = _onlineMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private var localInput = MatchInput()
    private var guestActionCounter = 0L
    private var lastProcessedGuestTick = 0L
    private var simJob: Job? = null
    private var guestSyncJob: Job? = null

    fun clearMessage() {
        _onlineMessage.value = null
    }

    fun hostNewMatch(club: ClubEntity, teamOvr: Int) {
        if (isGuestMode) {
            _onlineMessage.value = "Sign in with Google to host live online matches."
            return
        }
        if (_isBusy.value) return
        _isBusy.value = true
        viewModelScope.launch {
            val result = firebaseRepo.createMatchRoom(club, teamOvr)
            _isBusy.value = false
            result.fold(
                onSuccess = { roomId ->
                    _activeRoomId.value = roomId
                    _onlineMessage.value = "Match lobby created! Share the code or wait for a challenger."
                },
                onFailure = { e ->
                    _onlineMessage.value = e.localizedMessage ?: "Failed to create lobby"
                },
            )
        }
    }

    fun joinRoom(room: MatchRoom, club: ClubEntity, teamOvr: Int) {
        if (isGuestMode) {
            _onlineMessage.value = "Sign in with Google to join online lobbies."
            return
        }
        if (_isBusy.value) return
        _isBusy.value = true
        viewModelScope.launch {
            val result = firebaseRepo.joinMatchRoom(room, club, teamOvr)
            _isBusy.value = false
            result.fold(
                onSuccess = { roomId ->
                    _activeRoomId.value = roomId
                },
                onFailure = { e ->
                    _onlineMessage.value = e.localizedMessage ?: "Could not join match"
                },
            )
        }
    }

    fun joinByCode(code: String, club: ClubEntity, teamOvr: Int) {
        if (isGuestMode) {
            _onlineMessage.value = "Sign in with Google to join online lobbies."
            return
        }
        if (_isBusy.value) return
        _isBusy.value = true
        viewModelScope.launch {
            val result = firebaseRepo.joinMatchRoomByCode(code, club, teamOvr)
            _isBusy.value = false
            result.fold(
                onSuccess = { roomId ->
                    _activeRoomId.value = roomId
                },
                onFailure = { e ->
                    _onlineMessage.value = e.localizedMessage ?: "Room code not found"
                },
            )
        }
    }

    fun startOnlineEngineIfNeeded(
        room: MatchRoom,
        club: ClubEntity,
        starters: List<PlayerEntity>,
        bench: List<PlayerEntity>,
        onOnlineMatchFinished: (userWon: Boolean) -> Unit,
    ) {
        if (room.status != "PLAYING") return
        val isHost = room.hostUid == currentUserId
        if (isHost && simJob == null) {
            startHostSimulation(room, club, starters, bench, onOnlineMatchFinished)
        } else if (!isHost && guestSyncJob == null) {
            startGuestSyncLoop(room.id)
        }
    }

    private fun startHostSimulation(
        initialRoom: MatchRoom,
        club: ClubEntity,
        starters: List<PlayerEntity>,
        bench: List<PlayerEntity>,
        onOnlineMatchFinished: (Boolean) -> Unit,
    ) {
        val oppTeam = LeagueTeamEntity(
            id = 999,
            division = club.division,
            name = initialRoom.guestClubName ?: "Challenger",
            shortCode = initialRoom.guestClubCode ?: "OPP",
            primaryColorHex = 0xFF38BDF8,
            attackRating = (initialRoom.guestTeamOvr ?: 72L).toInt(),
            defenseRating = (initialRoom.guestTeamOvr ?: 72L).toInt(),
            isUserTeam = false,
        )
        var sim = engine.createInitialMatch(
            club = club.copy(halfSeconds = 40),
            starters = starters,
            bench = bench,
            opponent = oppTeam,
        )
        _hostSimState.value = sim
        lastProcessedGuestTick = 0L

        simJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            var syncAccumulator = 0f
            var finishedSynced = false

            while (isActive) {
                delay(16L)
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.005f, 0.05f)
                lastNs = nowNs

                val latestRoom = activeRoom.value ?: initialRoom
                if (latestRoom.status == "FINISHED") {
                    break
                }

                // Auto-advance halftime in online mode after 2s so live match flows seamlessly
                if (sim.phase == MatchPhase.HALFTIME) {
                    sim = engine.startSecondHalf(sim)
                }

                // Apply remote Guest steering to Guest's lead attacker/presser
                sim = applyRemoteGuestSteering(sim, latestRoom, dt)

                sim = engine.step(sim, localInput, dt)
                _hostSimState.value = sim

                syncAccumulator += dt
                val isTerminal = sim.phase == MatchPhase.FULL_TIME
                if (syncAccumulator >= 0.16f || (isTerminal && !finishedSynced)) {
                    syncAccumulator = 0f
                    val hostPlayer = sim.players.firstOrNull { it.id == sim.controlledPlayerId }
                        ?: sim.players.firstOrNull { it.isUserTeam }
                    val guestPlayer = sim.players.firstOrNull { !it.isUserTeam && it.position == "FWD" }
                        ?: sim.players.firstOrNull { !it.isUserTeam }

                    val nextStatus = if (isTerminal) "FINISHED" else "PLAYING"
                    val winnerUid = if (isTerminal) {
                        when {
                            sim.userScore > sim.aiScore -> latestRoom.hostUid
                            sim.aiScore > sim.userScore -> latestRoom.guestUid
                            else -> null
                        }
                    } else null

                    firebaseRepo.syncHostMatchFrame(
                        roomId = latestRoom.id,
                        hostScore = sim.userScore,
                        guestScore = sim.aiScore,
                        ballX = sim.ball.x,
                        ballY = sim.ball.y,
                        hostPlayerX = hostPlayer?.x ?: 0.5f,
                        hostPlayerY = hostPlayer?.y ?: 0.7f,
                        guestPlayerX = guestPlayer?.x ?: 0.5f,
                        guestPlayerY = guestPlayer?.y ?: 0.3f,
                        matchMinute = sim.displayMinute,
                        lastEvent = sim.commentary,
                        status = nextStatus,
                        winnerUid = winnerUid,
                    )

                    if (isTerminal) {
                        finishedSynced = true
                        onOnlineMatchFinished(sim.userScore > sim.aiScore)
                        break
                    }
                }
            }
        }
    }

    private fun applyRemoteGuestSteering(sim: MatchState, room: MatchRoom, dt: Float): MatchState {
        val jx = room.guestJoyX.toFloat()
        val jy = room.guestJoyY.toFloat()
        val guestCarrier = sim.players.firstOrNull { !it.isUserTeam && it.id == sim.ball.carrierId }
        val guestLead = guestCarrier ?: sim.players.firstOrNull { !it.isUserTeam && it.position == "FWD" }
            ?: return sim

        var updatedBall = sim.ball
        val updatedPlayers = sim.players.map { p ->
            if (p.id == guestLead.id && (kotlin.math.abs(jx) > 0.1f || kotlin.math.abs(jy) > 0.1f)) {
                val speed = 0.23f
                p.copy(
                    x = (p.x + jx * speed * dt).coerceIn(MatchEngine.PITCH_LEFT, MatchEngine.PITCH_RIGHT),
                    y = (p.y + jy * speed * dt).coerceIn(MatchEngine.PITCH_TOP, MatchEngine.PITCH_BOTTOM),
                    dirX = jx,
                    dirY = jy,
                )
            } else p
        }

        if (room.guestActionTick > lastProcessedGuestTick) {
            lastProcessedGuestTick = room.guestActionTick
            if (room.guestActionType == "SHOOT" && guestCarrier != null) {
                val dx = 0.5f - guestCarrier.x
                val dy = MatchEngine.PITCH_BOTTOM - guestCarrier.y
                val d = kotlin.math.hypot(dx, dy).coerceAtLeast(0.01f)
                updatedBall = updatedBall.copy(
                    vx = (dx / d) * 0.75f,
                    vy = (dy / d) * 0.75f,
                    vz = 0.16f,
                    carrierId = null,
                    lastTouchUserTeam = false,
                    pickupLockTimer = 0.2f,
                )
            } else if (room.guestActionType == "PASS" && guestCarrier != null) {
                val mate = updatedPlayers.firstOrNull { !it.isUserTeam && it.id != guestCarrier.id && it.position != "GK" }
                if (mate != null) {
                    val dx = mate.x - guestCarrier.x
                    val dy = mate.y - guestCarrier.y
                    val d = kotlin.math.hypot(dx, dy).coerceAtLeast(0.01f)
                    updatedBall = updatedBall.copy(
                        vx = (dx / d) * 0.52f,
                        vy = (dy / d) * 0.52f,
                        carrierId = null,
                        lastTouchUserTeam = false,
                        pickupLockTimer = 0.18f,
                    )
                }
            } else if (room.guestActionType == "TACKLE" && guestCarrier == null) {
                val distToBall = kotlin.math.hypot(updatedBall.x - guestLead.x, updatedBall.y - guestLead.y)
                if (distToBall < 0.08f) {
                    updatedBall = updatedBall.copy(
                        carrierId = guestLead.id,
                        vx = 0f,
                        vy = 0f,
                        lastTouchUserTeam = false,
                        pickupLockTimer = 0.2f,
                    )
                }
            }
        }
        return sim.copy(players = updatedPlayers, ball = updatedBall)
    }

    private fun startGuestSyncLoop(roomId: String) {
        guestSyncJob = viewModelScope.launch {
            while (isActive) {
                delay(160L)
                val room = activeRoom.value
                if (room == null || room.status == "FINISHED") break
                val gx = (room.guestPlayerX.toFloat() + localInput.joyX * 0.03f).coerceIn(0.06f, 0.94f)
                val gy = (room.guestPlayerY.toFloat() + localInput.joyY * 0.03f).coerceIn(0.08f, 0.92f)
                firebaseRepo.sendGuestInput(
                    roomId = roomId,
                    guestPlayerX = gx,
                    guestPlayerY = gy,
                    joyX = localInput.joyX,
                    joyY = localInput.joyY,
                    actionTick = guestActionCounter,
                    actionType = "NONE",
                )
            }
        }
    }

    fun setJoystick(jx: Float, jy: Float) {
        localInput = localInput.copy(joyX = jx, joyY = jy)
    }

    fun onPassOrSwitch() {
        val room = activeRoom.value ?: return
        if (room.hostUid == currentUserId) {
            val s = _hostSimState.value ?: return
            _hostSimState.value = if (s.userHasPossession) {
                engine.triggerPass(s, localInput, isThroughBall = false)
            } else {
                engine.switchControlledPlayer(s)
            }
        } else {
            guestActionCounter++
            viewModelScope.launch {
                firebaseRepo.sendGuestInput(
                    roomId = room.id,
                    guestPlayerX = room.guestPlayerX.toFloat(),
                    guestPlayerY = room.guestPlayerY.toFloat(),
                    joyX = localInput.joyX,
                    joyY = localInput.joyY,
                    actionTick = guestActionCounter,
                    actionType = "PASS",
                )
            }
        }
    }

    fun onThroughOrTackle() {
        val room = activeRoom.value ?: return
        if (room.hostUid == currentUserId) {
            val s = _hostSimState.value ?: return
            _hostSimState.value = if (s.userHasPossession) {
                engine.triggerPass(s, localInput, isThroughBall = true)
            } else {
                engine.triggerTackle(s)
            }
        } else {
            guestActionCounter++
            viewModelScope.launch {
                firebaseRepo.sendGuestInput(
                    roomId = room.id,
                    guestPlayerX = room.guestPlayerX.toFloat(),
                    guestPlayerY = room.guestPlayerY.toFloat(),
                    joyX = localInput.joyX,
                    joyY = localInput.joyY,
                    actionTick = guestActionCounter,
                    actionType = "TACKLE",
                )
            }
        }
    }

    fun onShootDown() {
        val room = activeRoom.value ?: return
        if (room.hostUid == currentUserId) {
            val s = _hostSimState.value ?: return
            if (s.userHasPossession) {
                _hostSimState.value = engine.beginShotCharge(s)
            } else {
                localInput = localInput.copy(sprintPressed = true)
            }
        } else {
            guestActionCounter++
            viewModelScope.launch {
                firebaseRepo.sendGuestInput(
                    roomId = room.id,
                    guestPlayerX = room.guestPlayerX.toFloat(),
                    guestPlayerY = room.guestPlayerY.toFloat(),
                    joyX = localInput.joyX,
                    joyY = localInput.joyY,
                    actionTick = guestActionCounter,
                    actionType = "SHOOT",
                )
            }
        }
    }

    fun onShootUp() {
        localInput = localInput.copy(sprintPressed = false)
        val room = activeRoom.value ?: return
        if (room.hostUid == currentUserId) {
            val s = _hostSimState.value ?: return
            if (s.isChargingShot) {
                _hostSimState.value = engine.releaseShot(s, localInput)
            }
        }
    }

    fun cancelOrForfeitRoom() {
        val room = activeRoom.value
        simJob?.cancel()
        simJob = null
        guestSyncJob?.cancel()
        guestSyncJob = null
        _hostSimState.value = null
        _activeRoomId.value = null
        if (room != null && room.status != "FINISHED") {
            val winnerUid = if (room.status == "PLAYING") {
                if (room.hostUid == currentUserId) room.guestUid else room.hostUid
            } else null
            val msg = if (room.status == "WAITING") "Lobby closed by host" else "Match forfeited"
            viewModelScope.launch {
                firebaseRepo.finishOrCancelRoom(room.id, winnerUid, msg)
            }
        }
    }

    fun leaveFinishedRoom() {
        simJob?.cancel()
        simJob = null
        guestSyncJob?.cancel()
        guestSyncJob = null
        _hostSimState.value = null
        _activeRoomId.value = null
    }

    override fun onCleared() {
        super.onCleared()
        simJob?.cancel()
        guestSyncJob?.cancel()
    }

    private companion object {
        const val TAG = "MultiplayerVM"
    }
}
