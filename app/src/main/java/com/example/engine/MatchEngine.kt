package com.example.engine

import com.example.data.ClubEntity
import com.example.data.LeagueTeamEntity
import com.example.data.PlayerEntity
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sign
import kotlin.random.Random

data class MatchInput(
    val joyX: Float = 0f,
    val joyY: Float = 0f,
    val sprintPressed: Boolean = false,
)

class MatchEngine {
    companion object {
        const val PITCH_LEFT = 0.05f
        const val PITCH_RIGHT = 0.95f
        const val PITCH_TOP = 0.07f
        const val PITCH_BOTTOM = 0.93f
        const val GOAL_LEFT = 0.40f
        const val GOAL_RIGHT = 0.60f
        private const val MAX_REPLAY_FRAMES = 150
    }

    private val rng = Random(System.currentTimeMillis())

    fun createInitialMatch(
        club: ClubEntity,
        starters: List<PlayerEntity>,
        bench: List<PlayerEntity>,
        opponent: LeagueTeamEntity,
        modeType: MatchModeType = MatchModeType.CAREER,
        weather: MatchWeather = MatchWeather.NIGHT_FLOODLIGHT,
        knockoutEnabled: Boolean = false,
        showLineupIntro: Boolean = false,
        userKitPrimaryHex: Long = 0xFF00E676,
        userKitSecondaryHex: Long = 0xFF0A1628,
        stadiumLevel: Int = 1,
        trainingDrill: TrainingDrillType? = null,
    ): MatchState {
        val slots = FormationLayout.slotsFor(club.formation)
        val sortedStarters = starters.sortedBy { it.slotIndex }

        val userPitchPlayers = slots.mapIndexed { idx, slot ->
            val entity = sortedStarters.getOrNull(idx)
            PitchPlayer(
                id = entity?.id ?: (1000 + idx),
                name = entity?.name ?: "Player ${idx + 1}",
                position = slot.positionGroup,
                jerseyNumber = entity?.jerseyNumber ?: (idx + 1),
                ovr = entity?.ovr ?: 68,
                pace = entity?.pace ?: 68,
                shooting = entity?.shooting ?: 65,
                passing = entity?.passing ?: 66,
                defending = entity?.defending ?: 65,
                staminaMax = entity?.stamina ?: 75,
                currentStamina = 100f,
                isUserTeam = true,
                slotIndex = idx,
                homeX = slot.pitchX,
                homeY = slot.pitchY,
                x = slot.pitchX,
                y = 0.52f + (slot.pitchY - 0.5f) * 0.72f,
                dirX = 0f,
                dirY = -1f,
            )
        }

        val oppSlots = FormationLayout.slotsFor(if (opponent.id % 2 == 0) "4-4-2" else "4-3-3")
        val oppBaseOvr = ((opponent.attackRating + opponent.defenseRating) / 2)
        val diffMod = when (club.difficulty) {
            "AMATEUR" -> -6
            "WORLD_CLASS" -> +5
            else -> 0
        }
        val effectiveOvr = (oppBaseOvr + diffMod).coerceIn(58, 92)

        val aiPitchPlayers = oppSlots.mapIndexed { idx, slot ->
            val mx = 1f - slot.pitchX
            val my = 1f - slot.pitchY
            PitchPlayer(
                id = 5000 + idx,
                name = "${opponent.shortCode} #${idx + 1}",
                position = slot.positionGroup,
                jerseyNumber = idx + 1,
                ovr = effectiveOvr,
                pace = (effectiveOvr - 2 + rng.nextInt(-3, 5)).coerceIn(55, 95),
                shooting = (opponent.attackRating + diffMod + rng.nextInt(-3, 4)).coerceIn(55, 95),
                passing = (effectiveOvr + rng.nextInt(-3, 4)).coerceIn(55, 94),
                defending = (opponent.defenseRating + diffMod + rng.nextInt(-3, 4)).coerceIn(55, 95),
                staminaMax = 80,
                currentStamina = 100f,
                isUserTeam = false,
                slotIndex = idx,
                homeX = mx,
                homeY = my,
                x = mx,
                y = 0.48f - (slot.pitchY - 0.5f) * 0.72f,
                dirX = 0f,
                dirY = 1f,
            )
        }

        val striker = userPitchPlayers.lastOrNull { it.position == "FWD" } ?: userPitchPlayers.last()
        val positionedUser = userPitchPlayers.map {
            if (it.id == striker.id) it.copy(x = 0.50f, y = 0.525f) else it
        }

        val baseState = MatchState(
            phase = if (showLineupIntro && trainingDrill == null) MatchPhase.LINEUP_INTRO else MatchPhase.KICKOFF_COUNTDOWN,
            previousActivePhase = MatchPhase.FIRST_HALF,
            modeType = if (trainingDrill != null) MatchModeType.TRAINING_DRILL else modeType,
            knockoutEnabled = knockoutEnabled,
            weather = weather,
            userClubName = club.clubName,
            userClubCode = club.clubCode,
            userKitPrimaryHex = userKitPrimaryHex,
            userKitSecondaryHex = userKitSecondaryHex,
            opponentName = opponent.name,
            opponentCode = opponent.shortCode,
            opponentColorHex = opponent.primaryColorHex,
            opponentRating = effectiveOvr,
            difficulty = club.difficulty,
            halfDurationSec = club.halfSeconds,
            addedTimeMinutes = rng.nextInt(1, 4),
            phaseTimerSec = if (trainingDrill != null) 0.5f else if (showLineupIntro) 2.2f else 1.0f,
            trainingDrill = trainingDrill,
            players = positionedUser + aiPitchPlayers,
            benchPlayers = bench,
            controlledPlayerId = striker.id,
            ball = BallState(x = 0.50f, y = 0.50f),
            cameraX = 0.50f,
            cameraY = if (trainingDrill != null) 0.25f else 0.50f,
            stadiumLevel = stadiumLevel,
            commentary = if (trainingDrill != null) {
                "${trainingDrill.title}: Attempt 1/5 — ${trainingDrill.description}"
            } else {
                "Live from Marisel Arena: ${club.clubName} vs ${opponent.name}!"
            },
            lastSfxTag = "WHISTLE_SHORT",
            sfxNonce = 1L,
        )

        return if (trainingDrill != null) {
            setupTrainingAttempt(baseState, attempt = 1)
        } else {
            baseState
        }
    }

    private fun setupTrainingAttempt(state: MatchState, attempt: Int): MatchState {
        val drill = state.trainingDrill ?: return state
        val userFwd = state.players.lastOrNull { it.isUserTeam && it.position == "FWD" }
            ?: state.players.last { it.isUserTeam }
        val userMid = state.players.firstOrNull { it.isUserTeam && it.position == "MID" }
        val userDef = state.players.lastOrNull { it.isUserTeam && it.position == "DEF" }
            ?: userFwd
        val userGk = state.players.firstOrNull { it.isUserTeam && it.position == "GK" }
        val aiGk = state.players.firstOrNull { !it.isUserTeam && it.position == "GK" }
        val aiDefs = state.players.filter { !it.isUserTeam && it.position == "DEF" }
        val aiFwd = state.players.lastOrNull { !it.isUserTeam && it.position == "FWD" }
            ?: state.players.last { !it.isUserTeam }

        if (drill == TrainingDrillType.PENALTY_LAB) {
            val penaltyReady = setupPenaltyPosition(
                state.copy(
                    phase = MatchPhase.PENALTY_SHOOTOUT,
                    drillAttempt = attempt,
                    penaltyKickingForUser = true,
                    penaltyBallInFlight = false,
                    penaltyAwaitTimer = 0f,
                    penaltyAimX = 0f,
                    penaltyAimY = 0.5f,
                    isChargingShot = false,
                    shotCharge = 0f,
                    commentary = "Penalty Lab ($attempt/5): Aim with stick & hold SHOOT!",
                ),
                userTakesKick = true,
            )
            return penaltyReady.copy(cameraX = 0.50f, cameraY = 0.19f)
        }

        val xOffset = ((attempt - 3) * 0.055f)
        val nextPlayers = state.players.map { p ->
            when (drill) {
                TrainingDrillType.FREE_KICK_CURL -> {
                    when {
                        p.id == userFwd.id -> p.copy(x = 0.50f + xOffset, y = 0.285f, vx = 0f, vy = 0f, dirX = -xOffset * 0.6f, dirY = -1f, diveTimer = 0f, kickTimer = 0f, slideTimer = 0f)
                        p.id == aiGk?.id -> p.copy(x = 0.50f - xOffset * 0.35f, y = PITCH_TOP + 0.018f, vx = 0f, vy = 0f, dirX = 0f, dirY = 1f, diveTimer = 0f)
                        aiDefs.any { it.id == p.id } -> {
                            val idx = aiDefs.indexOfFirst { it.id == p.id }
                            // 4-man free-kick wall at ~10 yards!
                            p.copy(x = 0.44f + idx * 0.036f + xOffset * 0.55f, y = 0.19f, vx = 0f, vy = 0f, dirX = 0f, dirY = 1f, diveTimer = 0f)
                        }
                        else -> p.copy(x = p.homeX, y = if (p.isUserTeam) 0.55f else 0.13f, vx = 0f, vy = 0f, diveTimer = 0f)
                    }
                }
                TrainingDrillType.SHOOTING_FINISHING, TrainingDrillType.PASSING_TIKI_TAKA -> {
                    when {
                        p.id == userFwd.id -> p.copy(x = 0.48f + xOffset, y = 0.36f, vx = 0f, vy = 0f, dirX = 0f, dirY = -1f, diveTimer = 0f)
                        p.id == userMid?.id -> p.copy(x = 0.36f, y = 0.41f, vx = 0f, vy = 0f, dirX = 0f, dirY = -1f, diveTimer = 0f)
                        p.id == aiGk?.id -> p.copy(x = 0.50f, y = PITCH_TOP + 0.02f, vx = 0f, vy = 0f, dirX = 0f, dirY = 1f, diveTimer = 0f)
                        aiDefs.firstOrNull()?.id == p.id -> p.copy(x = 0.45f, y = 0.24f, vx = 0f, vy = 0f, dirX = 0f, dirY = 1f, diveTimer = 0f)
                        aiDefs.getOrNull(1)?.id == p.id -> p.copy(x = 0.58f, y = 0.26f, vx = 0f, vy = 0f, dirX = 0f, dirY = 1f, diveTimer = 0f)
                        else -> p.copy(x = p.homeX, y = if (p.isUserTeam) 0.62f else 0.30f, vx = 0f, vy = 0f, diveTimer = 0f)
                    }
                }
                TrainingDrillType.DEFENSIVE_TACKLING -> {
                    when {
                        p.id == userDef.id -> p.copy(x = 0.50f, y = 0.74f, vx = 0f, vy = 0f, dirX = 0f, dirY = -1f, tackleCooldown = 0f, diveTimer = 0f)
                        p.id == userGk?.id -> p.copy(x = 0.50f, y = PITCH_BOTTOM - 0.02f, vx = 0f, vy = 0f, dirX = 0f, dirY = -1f, diveTimer = 0f)
                        p.id == aiFwd.id -> p.copy(x = 0.50f + xOffset, y = 0.54f, vx = 0f, vy = 0f, dirX = 0f, dirY = 1f, stunTimer = 0f, diveTimer = 0f)
                        else -> p.copy(x = p.homeX, y = if (p.isUserTeam) 0.80f else 0.42f, vx = 0f, vy = 0f, diveTimer = 0f)
                    }
                }
                else -> {
                    // GOALKEEPING_FITNESS / high press
                    when {
                        p.id == userFwd.id -> p.copy(x = 0.50f, y = 0.45f, vx = 0f, vy = 0f, dirX = 0f, dirY = -1f, diveTimer = 0f)
                        p.id == aiFwd.id -> p.copy(x = 0.50f + xOffset, y = 0.30f, vx = 0f, vy = 0f, dirX = 0f, dirY = 1f, diveTimer = 0f)
                        p.id == aiGk?.id -> p.copy(x = 0.50f, y = PITCH_TOP + 0.02f, vx = 0f, vy = 0f, dirX = 0f, dirY = 1f, diveTimer = 0f)
                        else -> p.copy(x = p.homeX, y = p.homeY, vx = 0f, vy = 0f, diveTimer = 0f)
                    }
                }
            }
        }

        val isDefenseDrill = drill == TrainingDrillType.DEFENSIVE_TACKLING
        val isFreeKick = drill == TrainingDrillType.FREE_KICK_CURL
        val ballOwner = if (isDefenseDrill) aiFwd else userFwd
        val ownerUpdated = nextPlayers.first { it.id == ballOwner.id }
        val controlled = if (isDefenseDrill) userDef.id else userFwd.id

        return state.copy(
            phase = MatchPhase.FIRST_HALF,
            previousActivePhase = MatchPhase.FIRST_HALF,
            halfElapsedSec = 0f,
            drillAttempt = attempt,
            activeSetPiece = if (isFreeKick) SetPieceType.FREE_KICK else null,
            setPieceForUser = true,
            setPieceTimerSec = if (isFreeKick) 12f else 0f,
            players = nextPlayers,
            controlledPlayerId = controlled,
            ball = BallState(
                x = ownerUpdated.x,
                y = ownerUpdated.y + if (isDefenseDrill) 0.015f else -0.015f,
                carrierId = if (isFreeKick) null else ownerUpdated.id,
                lastTouchUserTeam = !isDefenseDrill,
                lastTouchPlayerId = ownerUpdated.id,
                pickupLockTimer = 0.2f,
            ),
            cameraX = ownerUpdated.x.coerceIn(0.35f, 0.65f),
            cameraY = ownerUpdated.y.coerceIn(0.22f, 0.78f),
            isChargingShot = false,
            shotCharge = 0f,
            commentary = when (drill) {
                TrainingDrillType.FREE_KICK_CURL -> "Free Kick ($attempt/5): Aim around the wall with stick & hold SHOOT!"
                TrainingDrillType.DEFENSIVE_TACKLING -> "Tackle Drill ($attempt/5): Close down & press TACKLE to win the ball!"
                TrainingDrillType.PASSING_TIKI_TAKA -> "Tiki-Taka ($attempt/5): Link passes past defenders & score!"
                TrainingDrillType.SHOOTING_FINISHING -> "Finishing ($attempt/5): Dribble & bend it past the keeper!"
                else -> "High Press ($attempt/5): Win possession and score!"
            },
        )
    }

    fun step(state: MatchState, input: MatchInput, dtRaw: Float): MatchState {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)

        if (state.phase == MatchPhase.PAUSED ||
            state.phase == MatchPhase.HALFTIME ||
            state.phase == MatchPhase.FULL_TIME
        ) {
            return state
        }

        val updatedNetRipple = (state.netRippleTimer - dt).coerceAtLeast(0f)

        if (state.phase == MatchPhase.PENALTY_SHOOTOUT) {
            return stepPenaltyShootout(state.copy(netRippleTimer = updatedNetRipple), input, dt)
        }

        if (state.phase == MatchPhase.LINEUP_INTRO) {
            val remaining = state.phaseTimerSec - dt
            return if (remaining <= 0f) {
                state.copy(
                    phase = MatchPhase.KICKOFF_COUNTDOWN,
                    phaseTimerSec = 1.0f,
                    netRippleTimer = updatedNetRipple,
                    commentary = "Players take their positions — kickoff imminent!",
                )
            } else {
                state.copy(phaseTimerSec = remaining, netRippleTimer = updatedNetRipple)
            }
        }

        if (state.phase == MatchPhase.KICKOFF_COUNTDOWN) {
            val remaining = state.phaseTimerSec - dt
            return if (remaining <= 0f) {
                state.copy(
                    phase = state.previousActivePhase,
                    phaseTimerSec = 0f,
                    netRippleTimer = updatedNetRipple,
                    commentary = when (state.previousActivePhase) {
                        MatchPhase.SECOND_HALF -> "Second half underway!"
                        MatchPhase.EXTRA_TIME_FIRST -> "Extra time begins!"
                        MatchPhase.EXTRA_TIME_SECOND -> "Final 15 minutes of extra time!"
                        else -> "The referee blows the whistle — play on!"
                    },
                    lastSfxTag = "WHISTLE_SHORT",
                    sfxNonce = state.sfxNonce + 1L,
                )
            } else {
                state.copy(phaseTimerSec = remaining, netRippleTimer = updatedNetRipple)
            }
        }

        if (state.phase == MatchPhase.VAR_REVIEW) {
            val remaining = state.phaseTimerSec - dt
            return if (remaining <= 0f) {
                state.copy(
                    phase = MatchPhase.GOAL_CELEBRATION,
                    phaseTimerSec = 1.8f,
                    varBanner = null,
                    netRippleTimer = 1.8f,
                    commentary = "VAR CONFIRMED: Goal stands!",
                    lastSfxTag = "GOAL_ROAR",
                    sfxNonce = state.sfxNonce + 1L,
                )
            } else {
                state.copy(phaseTimerSec = remaining, netRippleTimer = updatedNetRipple)
            }
        }

        if (state.phase == MatchPhase.GOAL_CELEBRATION) {
            val remaining = state.phaseTimerSec - dt
            return if (remaining <= 0f) {
                if (state.trainingDrill != null) {
                    advanceTrainingAttempt(state.copy(netRippleTimer = 0f, varBanner = null), scored = true)
                } else {
                    resetForKickoff(
                        state = state.copy(netRippleTimer = 0f, varBanner = null),
                        userKicksOff = !state.netRippleTopGoal,
                        nextPhase = state.previousActivePhase,
                    )
                }
            } else {
                state.copy(phaseTimerSec = remaining, netRippleTimer = updatedNetRipple)
            }
        }

        // Training Drill Active Loop
        if (state.trainingDrill != null) {
            return stepTrainingDrill(state.copy(netRippleTimer = updatedNetRipple), input, dt)
        }

        // Active Match Clock
        val isExtraTime = state.phase == MatchPhase.EXTRA_TIME_FIRST || state.phase == MatchPhase.EXTRA_TIME_SECOND
        val targetHalfSec = if (isExtraTime) (state.halfDurationSec * 0.45f).coerceAtLeast(12f) else state.halfDurationSec.toFloat()
        val newElapsed = state.halfElapsedSec + dt

        if (newElapsed >= targetHalfSec) {
            return when (state.phase) {
                MatchPhase.FIRST_HALF -> state.copy(
                    phase = MatchPhase.HALFTIME,
                    halfElapsedSec = targetHalfSec,
                    isChargingShot = false,
                    shotCharge = 0f,
                    activeSetPiece = null,
                    commentary = "Half-time! Review stats, adjust mentality, or make substitutions.",
                    lastSfxTag = "WHISTLE_FULL",
                    sfxNonce = state.sfxNonce + 1L,
                )
                MatchPhase.SECOND_HALF -> {
                    if (state.knockoutEnabled && state.userScore == state.aiScore) {
                        resetForKickoff(
                            state = state.copy(
                                halfElapsedSec = 0f,
                                isChargingShot = false,
                                shotCharge = 0f,
                                activeSetPiece = null,
                                commentary = "Level after 90'! Extra time kicks off!",
                                lastSfxTag = "WHISTLE_FULL",
                                sfxNonce = state.sfxNonce + 1L,
                            ),
                            userKicksOff = true,
                            nextPhase = MatchPhase.EXTRA_TIME_FIRST,
                        )
                    } else {
                        state.copy(
                            phase = MatchPhase.FULL_TIME,
                            halfElapsedSec = targetHalfSec,
                            isChargingShot = false,
                            shotCharge = 0f,
                            activeSetPiece = null,
                            commentary = "Full-time! The referee blows the final whistle.",
                            lastSfxTag = "WHISTLE_FULL",
                            sfxNonce = state.sfxNonce + 1L,
                        )
                    }
                }
                MatchPhase.EXTRA_TIME_FIRST -> resetForKickoff(
                    state = state.copy(halfElapsedSec = 0f, isChargingShot = false, shotCharge = 0f, activeSetPiece = null),
                    userKicksOff = false,
                    nextPhase = MatchPhase.EXTRA_TIME_SECOND,
                )
                MatchPhase.EXTRA_TIME_SECOND -> {
                    if (state.userScore == state.aiScore) {
                        setupPenaltyPosition(
                            state.copy(
                                phase = MatchPhase.PENALTY_SHOOTOUT,
                                halfElapsedSec = targetHalfSec,
                                isChargingShot = false,
                                shotCharge = 0f,
                                activeSetPiece = null,
                                penaltyKickingForUser = true,
                                penaltyBallInFlight = false,
                                penaltyAwaitTimer = 0f,
                                commentary = "Still tied! Aim with stick & hold SHOOT for the Penalty Shootout!",
                                lastSfxTag = "WHISTLE_FULL",
                                sfxNonce = state.sfxNonce + 1L,
                            ),
                            userTakesKick = true,
                        )
                    } else {
                        state.copy(
                            phase = MatchPhase.FULL_TIME,
                            halfElapsedSec = targetHalfSec,
                            isChargingShot = false,
                            shotCharge = 0f,
                            activeSetPiece = null,
                            commentary = "Full-time after Extra Time!",
                            lastSfxTag = "WHISTLE_FULL",
                            sfxNonce = state.sfxNonce + 1L,
                        )
                    }
                }
                else -> state
            }
        }

        var working = state.copy(
            halfElapsedSec = newElapsed,
            netRippleTimer = updatedNetRipple,
        )

        // Handle Set-Piece Alignment / Execution
        if (working.activeSetPiece != null) {
            working = stepSetPiece(working, input, dt)
            working = updateBroadcastCamera(working, dt)
            return recordReplayFrame(working)
        }

        if (working.isChargingShot && working.userHasPossession) {
            working = working.copy(shotCharge = (working.shotCharge + dt * 1.55f).coerceAtMost(1f))
        } else if (working.isChargingShot && !working.userHasPossession) {
            working = working.copy(isChargingShot = false, shotCharge = 0f)
        }

        val carrier = working.players.firstOrNull { it.id == working.ball.carrierId }
        val newStats = when {
            carrier?.isUserTeam == true -> working.stats.copy(userPossessionTicks = working.stats.userPossessionTicks + 1)
            carrier?.isUserTeam == false -> working.stats.copy(aiPossessionTicks = working.stats.aiPossessionTicks + 1)
            else -> working.stats
        }
        working = working.copy(stats = newStats)

        working = updatePlayersAndAi(working, input, dt)
        working = updateBallAndEvents(working, dt)
        working = updateBroadcastCamera(working, dt)
        working = recordReplayFrame(working)

        return working
    }

    private fun updateBroadcastCamera(state: MatchState, dt: Float): MatchState {
        val targetCamX = (0.50f + (state.ball.x - 0.50f) * 0.44f).coerceIn(0.32f, 0.68f)
        val targetCamY = state.ball.y.coerceIn(0.22f, 0.78f)
        val alpha = (dt * 4.5f).coerceIn(0f, 1f)
        return state.copy(
            cameraX = state.cameraX + (targetCamX - state.cameraX) * alpha,
            cameraY = state.cameraY + (targetCamY - state.cameraY) * alpha,
        )
    }

    private fun stepSetPiece(state: MatchState, input: MatchInput, dt: Float): MatchState {
        val sp = state.activeSetPiece ?: return state
        val remaining = state.setPieceTimerSec - dt
        val carrier = state.players.firstOrNull { it.id == state.ball.carrierId }
        // Rotate taker aim smoothly with joystick
        val updatedPlayers = if (state.setPieceForUser && carrier != null && hypot(input.joyX, input.joyY) > 0.15f) {
            val mag = hypot(input.joyX, input.joyY)
            state.players.map {
                if (it.id == carrier.id) it.copy(dirX = input.joyX / mag, dirY = input.joyY / mag) else it
            }
        } else state.players

        var updated = state.copy(players = updatedPlayers, setPieceTimerSec = remaining)
        if (updated.isChargingShot && updated.setPieceForUser) {
            updated = updated.copy(shotCharge = (updated.shotCharge + dt * 1.55f).coerceAtMost(1f))
        }

        if (remaining <= 0f) {
            // Auto-take set piece cleanly (AI takes after brief pause, or user auto-plays if idle)
            return if (state.setPieceForUser) {
                if (sp == SetPieceType.FREE_KICK && state.ball.y < 0.34f) {
                    releaseShot(updated.copy(isChargingShot = true, shotCharge = 0.68f), input)
                        .copy(activeSetPiece = null, setPieceTimerSec = 0f)
                } else {
                    triggerPass(updated, input, isThroughBall = sp == SetPieceType.CORNER_KICK || sp == SetPieceType.GOAL_KICK)
                        .copy(activeSetPiece = null, setPieceTimerSec = 0f)
                }
            } else {
                // AI executes set piece toward a teammate
                val taker = updated.players.firstOrNull { it.id == updated.ball.carrierId }
                val mate = updated.players
                    .filter { !it.isUserTeam && !it.isSentOff && it.id != taker?.id }
                    .minByOrNull { abs(it.y - 0.5f) + rng.nextFloat() * 0.2f }
                if (taker != null && mate != null) {
                    val dx = mate.x - updated.ball.x
                    val dy = mate.y - updated.ball.y
                    val d = hypot(dx, dy).coerceAtLeast(0.01f)
                    val spd = if (sp == SetPieceType.CORNER_KICK || sp == SetPieceType.GOAL_KICK) 0.54f else 0.44f
                    updated.copy(
                        activeSetPiece = null,
                        setPieceTimerSec = 0f,
                        players = updated.players.map { if (it.id == taker.id) it.copy(kickTimer = 0.28f) else it },
                        ball = updated.ball.copy(
                            vx = (dx / d) * spd,
                            vy = (dy / d) * spd,
                            vz = if (sp == SetPieceType.CORNER_KICK || sp == SetPieceType.GOAL_KICK) 0.22f else 0f,
                            carrierId = null,
                            lastTouchUserTeam = false,
                            lastTouchPlayerId = taker.id,
                            pickupLockTimer = 0.22f,
                        ),
                        commentary = "${state.opponentCode} takes the ${sp.label.lowercase()}!",
                        lastSfxTag = "KICK_PASS",
                        sfxNonce = updated.sfxNonce + 1L,
                    )
                } else {
                    updated.copy(activeSetPiece = null, setPieceTimerSec = 0f)
                }
            }
        }
        return updated
    }

    private fun stepTrainingDrill(state: MatchState, input: MatchInput, dt: Float): MatchState {
        val drill = state.trainingDrill ?: return state
        val elapsed = state.halfElapsedSec + dt
        var working = state.copy(halfElapsedSec = elapsed)

        if (working.activeSetPiece == SetPieceType.FREE_KICK && drill == TrainingDrillType.FREE_KICK_CURL) {
            // In free-kick drill wait for user shoot/pass or auto-charge if shot pressed
            if (working.isChargingShot) {
                working = working.copy(shotCharge = (working.shotCharge + dt * 1.55f).coerceAtMost(1f))
            }
            val taker = working.players.firstOrNull { it.id == working.controlledPlayerId }
            if (taker != null && hypot(input.joyX, input.joyY) > 0.1f) {
                val mag = hypot(input.joyX, input.joyY)
                working = working.copy(
                    players = working.players.map {
                        if (it.id == taker.id) it.copy(dirX = input.joyX / mag, dirY = -abs(input.joyY / mag).coerceAtLeast(0.4f)) else it
                    },
                )
            }
            if (elapsed > 14f) {
                return advanceTrainingAttempt(working, scored = false, reason = "Time up on attempt!")
            }
            return updateBroadcastCamera(working, dt)
        }

        if (working.isChargingShot && working.userHasPossession) {
            working = working.copy(shotCharge = (working.shotCharge + dt * 1.55f).coerceAtMost(1f))
        }

        working = updatePlayersAndAi(working, input, dt)
        working = updateBallAndEvents(working, dt)
        working = updateBroadcastCamera(working, dt)

        // Check drill win/loss conditions
        if (working.phase == MatchPhase.GOAL_CELEBRATION || working.phase == MatchPhase.VAR_REVIEW) {
            return working
        }

        if (drill == TrainingDrillType.DEFENSIVE_TACKLING) {
            if (working.userHasPossession) {
                return advanceTrainingAttempt(working, scored = true, reason = "Clean ball recovery!")
            }
            if (working.aiScore > state.aiScore) {
                return advanceTrainingAttempt(working, scored = false, reason = "Attacker slipped past!")
            }
        } else {
            // Attacking drill ends if AI clears far or ball goes out (set piece triggered) or 15s elapsed
            if (working.activeSetPiece != null) {
                return advanceTrainingAttempt(working.copy(activeSetPiece = null), scored = false, reason = "Shot missed / cleared!")
            }
            if (elapsed > 15f) {
                return advanceTrainingAttempt(working, scored = false, reason = "Drill attempt expired!")
            }
        }
        return working
    }

    private fun advanceTrainingAttempt(state: MatchState, scored: Boolean, reason: String? = null): MatchState {
        val nextScore = state.drillScore + if (scored) 1 else 0
        val nextAttempt = state.drillAttempt + 1
        return if (nextAttempt > state.drillTotalAttempts) {
            state.copy(
                phase = MatchPhase.FULL_TIME,
                drillScore = nextScore,
                userScore = nextScore,
                aiScore = state.drillTotalAttempts - nextScore,
                activeSetPiece = null,
                isChargingShot = false,
                shotCharge = 0f,
                commentary = "Training Complete! Score: $nextScore/${state.drillTotalAttempts}!",
                lastSfxTag = "WHISTLE_FULL",
                sfxNonce = state.sfxNonce + 1L,
            )
        } else {
            val base = setupTrainingAttempt(state.copy(drillScore = nextScore), nextAttempt)
            val prefix = reason ?: if (scored) "NICE FINISH!" else "SAVED!"
            base.copy(commentary = "$prefix • ${base.commentary}")
        }
    }

    private fun setupPenaltyPosition(state: MatchState, userTakesKick: Boolean): MatchState {
        val taker = state.players.firstOrNull { it.isUserTeam == userTakesKick && it.position != "GK" && !it.isSentOff }
            ?: state.players.first { it.isUserTeam == userTakesKick }
        val gk = state.players.firstOrNull { it.isUserTeam != userTakesKick && it.position == "GK" }
        val spotY = if (userTakesKick) PITCH_TOP + 0.115f else PITCH_BOTTOM - 0.115f
        val gkY = if (userTakesKick) PITCH_TOP + 0.015f else PITCH_BOTTOM - 0.015f

        val positioned = state.players.map { p ->
            when (p.id) {
                taker.id -> p.copy(
                    x = 0.50f,
                    y = spotY + if (userTakesKick) 0.025f else -0.025f,
                    vx = 0f,
                    vy = 0f,
                    dirX = 0f,
                    dirY = if (userTakesKick) -1f else 1f,
                    diveTimer = 0f,
                    kickTimer = 0f,
                )
                gk?.id -> p.copy(
                    x = 0.50f,
                    y = gkY,
                    vx = 0f,
                    vy = 0f,
                    dirX = 0f,
                    dirY = if (userTakesKick) 1f else -1f,
                    diveTimer = 0f,
                )
                else -> p.copy(
                    x = (0.28f + (p.slotIndex % 7) * 0.07f),
                    y = if (userTakesKick) 0.30f else 0.70f,
                    vx = 0f,
                    vy = 0f,
                    diveTimer = 0f,
                )
            }
        }

        return state.copy(
            players = positioned,
            controlledPlayerId = if (userTakesKick) taker.id else (gk?.id ?: state.controlledPlayerId),
            penaltyKickingForUser = userTakesKick,
            penaltyBallInFlight = false,
            penaltyAwaitTimer = 0f,
            penaltyAimX = 0f,
            penaltyAimY = 0.45f,
            ball = BallState(x = 0.50f, y = spotY, z = 0f),
            cameraX = 0.50f,
            cameraY = if (userTakesKick) 0.18f else 0.82f,
            isChargingShot = false,
            shotCharge = 0f,
        )
    }

    private fun stepPenaltyShootout(state: MatchState, input: MatchInput, dt: Float): MatchState {
        // Decay player animations (dive/kick)
        val animatedPlayers = state.players.map { p ->
            p.copy(
                kickTimer = (p.kickTimer - dt).coerceAtLeast(0f),
                diveTimer = (p.diveTimer - dt).coerceAtLeast(0f),
                x = if (p.diveTimer > 0f) (p.x + p.diveDirX * 0.24f * dt).coerceIn(GOAL_LEFT - 0.01f, GOAL_RIGHT + 0.01f) else p.x,
            )
        }
        var working = state.copy(players = animatedPlayers)

        // Post-kick celebration / reaction wait before switching kicker
        if (working.penaltyAwaitTimer > 0f) {
            val rem = working.penaltyAwaitTimer - dt
            return if (rem <= 0f) {
                if (working.trainingDrill == TrainingDrillType.PENALTY_LAB) {
                    val lastScored = working.netRippleTimer > 0f
                    advanceTrainingAttempt(working.copy(netRippleTimer = 0f), scored = lastScored)
                } else {
                    val userJustKicked = working.penaltyKickingForUser
                    if (userJustKicked) {
                        // AI turn to shoot!
                        setupPenaltyPosition(working, userTakesKick = false).copy(
                            commentary = "${working.opponentCode} steps up! Steer stick LEFT/RIGHT to dive!",
                        )
                    } else {
                        val nextRound = working.penaltyRound + 1
                        val uPen = working.userPenalties
                        val aPen = working.aiPenalties
                        val finished = (nextRound >= 5 && uPen != aPen) ||
                            (nextRound < 5 && (uPen - aPen > (5 - nextRound) || aPen - uPen > (5 - nextRound)))
                        if (finished) {
                            working.copy(
                                penaltyRound = nextRound,
                                userScore = working.userScore + if (uPen > aPen) 1 else 0,
                                aiScore = working.aiScore + if (aPen > uPen) 1 else 0,
                                phase = MatchPhase.FULL_TIME,
                                commentary = "Penalties decided: $uPen - $aPen!",
                                lastSfxTag = if (uPen > aPen) "GOAL_ROAR" else "WHISTLE_FULL",
                                sfxNonce = working.sfxNonce + 1L,
                            )
                        } else {
                            setupPenaltyPosition(working.copy(penaltyRound = nextRound), userTakesKick = true).copy(
                                commentary = "Round ${nextRound + 1}: Aim with stick & hold SHOOT!",
                            )
                        }
                    }
                }
            } else {
                working.copy(penaltyAwaitTimer = rem)
            }
        }

        // Aiming phase before kick
        if (!working.penaltyBallInFlight) {
            if (working.penaltyKickingForUser) {
                val aimX = (working.penaltyAimX + input.joyX * dt * 1.45f).coerceIn(-0.92f, 0.92f)
                val aimY = (working.penaltyAimY - input.joyY * dt * 1.15f).coerceIn(0.10f, 0.95f)
                val nextCharge = if (working.isChargingShot) (working.shotCharge + dt * 1.35f).coerceAtMost(1f) else working.shotCharge
                return working.copy(
                    penaltyAimX = aimX,
                    penaltyAimY = aimY,
                    shotCharge = nextCharge,
                )
            } else {
                // AI penalty kick runs up after 1.0s while user positions keeper with stick
                val gk = working.players.firstOrNull { it.isUserTeam && it.position == "GK" }
                val movedPlayers = if (gk != null && abs(input.joyX) > 0.12f) {
                    working.players.map {
                        if (it.id == gk.id) it.copy(x = (it.x + input.joyX * 0.14f * dt).coerceIn(GOAL_LEFT + 0.01f, GOAL_RIGHT - 0.01f)) else it
                    }
                } else working.players
                val wait = working.phaseTimerSec + dt
                if (wait >= 1.1f) {
                    // AI shoots!
                    val aiCorner = listOf(-0.82f, -0.35f, 0.35f, 0.82f)[rng.nextInt(4)]
                    val tx = 0.50f + aiCorner * 0.088f
                    val ty = PITCH_BOTTOM + 0.02f
                    val dx = tx - working.ball.x
                    val dy = ty - working.ball.y
                    val d = hypot(dx, dy).coerceAtLeast(0.01f)
                    val spd = 0.72f + rng.nextFloat() * 0.14f
                    val userDive = if (abs(input.joyX) > 0.2f) sign(input.joyX) else listOf(-1f, 0f, 1f)[rng.nextInt(3)]
                    val gkDived = movedPlayers.map { p ->
                        if (p.id == gk?.id) p.copy(diveTimer = 0.55f, diveDirX = userDive) else p
                    }
                    return working.copy(
                        players = gkDived,
                        penaltyBallInFlight = true,
                        phaseTimerSec = 0f,
                        ball = working.ball.copy(
                            vx = (dx / d) * spd,
                            vy = (dy / d) * spd,
                            vz = 0.14f,
                            spinX = -aiCorner * 0.08f,
                        ),
                        lastSfxTag = "KICK_SHOT",
                        sfxNonce = working.sfxNonce + 1L,
                    )
                }
                return working.copy(players = movedPlayers, phaseTimerSec = wait)
            }
        }

        // Ball is in flight during penalty!
        val b = working.ball
        val nx = b.x + (b.vx + b.spinX) * dt
        val ny = b.y + b.vy * dt
        val nz = (b.z + b.vz * dt).coerceAtLeast(0f)
        val nvz = b.vz - dt * 0.75f
        val movedBall = b.copy(
            x = nx,
            y = ny,
            z = nz,
            vz = nvz,
            trail = (b.trail + (nx to ny)).takeLast(7),
        )

        // Check GK save
        val defendingGk = working.players.firstOrNull {
            it.isUserTeam != working.penaltyKickingForUser && it.position == "GK"
        }
        if (defendingGk != null && hypot(defendingGk.x - nx, defendingGk.y - ny) < 0.036f && nz < 0.24f) {
            return working.copy(
                ball = movedBall.copy(vx = -movedBall.vx * 0.35f, vy = -movedBall.vy * 0.35f, trail = emptyList()),
                penaltyBallInFlight = false,
                penaltyAwaitTimer = 1.2f,
                commentary = "INCREDIBLE PENALTY SAVE by ${defendingGk.name}!",
                lastSfxTag = "WHISTLE_SHORT",
                sfxNonce = working.sfxNonce + 1L,
            )
        }

        val crossedTopGoal = working.penaltyKickingForUser && ny <= PITCH_TOP
        val crossedBotGoal = !working.penaltyKickingForUser && ny >= PITCH_BOTTOM
        if (crossedTopGoal || crossedBotGoal) {
            val scored = nx in GOAL_LEFT..GOAL_RIGHT && nz <= 0.28f
            return if (scored) {
                working.copy(
                    ball = movedBall.copy(vx = 0f, vy = 0f, trail = emptyList()),
                    penaltyBallInFlight = false,
                    penaltyAwaitTimer = 1.25f,
                    netRippleTimer = 1.25f,
                    netRippleTopGoal = working.penaltyKickingForUser,
                    userPenalties = working.userPenalties + if (working.penaltyKickingForUser && working.trainingDrill == null) 1 else 0,
                    aiPenalties = working.aiPenalties + if (!working.penaltyKickingForUser) 1 else 0,
                    commentary = if (working.penaltyKickingForUser) "GOAL! Unstoppable penalty!" else "${working.opponentCode} scores from the spot.",
                    lastSfxTag = "GOAL_ROAR",
                    sfxNonce = working.sfxNonce + 1L,
                )
            } else {
                working.copy(
                    ball = movedBall.copy(vx = 0f, vy = 0f, trail = emptyList()),
                    penaltyBallInFlight = false,
                    penaltyAwaitTimer = 1.2f,
                    commentary = if (nz > 0.28f) "SKIED OVER THE BAR!" else "OFF THE POST / WIDE!",
                    lastSfxTag = "WHISTLE_SHORT",
                    sfxNonce = working.sfxNonce + 1L,
                )
            }
        }

        return working.copy(ball = movedBall)
    }

    fun skipIntro(state: MatchState): MatchState {
        if (state.phase != MatchPhase.LINEUP_INTRO) return state
        return state.copy(phase = MatchPhase.KICKOFF_COUNTDOWN, phaseTimerSec = 0.6f)
    }

    fun setTacticalMentality(state: MatchState, mentality: TacticalMentality): MatchState =
        state.copy(
            tactics = mentality,
            commentary = "Touchline instruction: ${mentality.label}!",
        )

    fun takePenaltyKick(state: MatchState, aimLeftCenterRight: Int): MatchState {
        if (state.phase != MatchPhase.PENALTY_SHOOTOUT || state.penaltyBallInFlight || !state.penaltyKickingForUser) {
            return state
        }
        return launchUserPenalty(
            state.copy(
                penaltyAimX = (aimLeftCenterRight * 0.78f).coerceIn(-0.9f, 0.9f),
                penaltyAimY = 0.55f,
                isChargingShot = true,
                shotCharge = 0.72f,
            ),
        )
    }

    private fun launchUserPenalty(state: MatchState): MatchState {
        val power = state.shotCharge.coerceIn(0.30f, 1.0f)
        val overBarJitter = if (power > 0.93f) (power - 0.93f) * 1.4f else 0f
        val tx = 0.50f + state.penaltyAimX * 0.092f
        val ty = PITCH_TOP - 0.02f
        val dx = tx - state.ball.x
        val dy = ty - state.ball.y
        val d = hypot(dx, dy).coerceAtLeast(0.01f)
        val spd = 0.58f + power * 0.34f
        val aiDive = listOf(-1f, 0f, 1f)[rng.nextInt(3)]
        val taker = state.players.firstOrNull { it.id == state.controlledPlayerId }
        val aiGk = state.players.firstOrNull { !it.isUserTeam && it.position == "GK" }
        val updatedPlayers = state.players.map { p ->
            when (p.id) {
                taker?.id -> p.copy(kickTimer = 0.32f, dirX = dx / d, dirY = dy / d)
                aiGk?.id -> p.copy(diveTimer = 0.55f, diveDirX = aiDive)
                else -> p
            }
        }
        return state.copy(
            players = updatedPlayers,
            penaltyBallInFlight = true,
            isChargingShot = false,
            shotCharge = 0f,
            ball = state.ball.copy(
                vx = (dx / d) * spd,
                vy = (dy / d) * spd,
                vz = 0.08f + state.penaltyAimY * 0.14f + overBarJitter,
                spinX = state.penaltyAimX * 0.06f,
                carrierId = null,
            ),
            commentary = "Struck cleanly toward the corner!",
            lastSfxTag = "KICK_SHOT",
            sfxNonce = state.sfxNonce + 1L,
        )
    }

    fun startSecondHalf(state: MatchState): MatchState {
        return resetForKickoff(
            state = state.copy(
                isSecondHalf = true,
                halfElapsedSec = 0f,
                players = state.players.map { it.copy(currentStamina = (it.currentStamina + 18f).coerceAtMost(100f)) },
            ),
            userKicksOff = false,
            nextPhase = MatchPhase.SECOND_HALF,
        )
    }

    fun makeHalftimeSub(state: MatchState, starterId: Int, benchPlayer: PlayerEntity): MatchState {
        if (state.subsUsed >= 3) return state
        val starter = state.players.firstOrNull { it.id == starterId && it.isUserTeam } ?: return state
        val incomingPitchPlayer = PitchPlayer(
            id = benchPlayer.id,
            name = benchPlayer.name,
            position = starter.position,
            jerseyNumber = benchPlayer.jerseyNumber,
            ovr = benchPlayer.ovr,
            pace = benchPlayer.pace,
            shooting = benchPlayer.shooting,
            passing = benchPlayer.passing,
            defending = benchPlayer.defending,
            staminaMax = benchPlayer.stamina,
            currentStamina = 100f,
            isUserTeam = true,
            slotIndex = starter.slotIndex,
            homeX = starter.homeX,
            homeY = starter.homeY,
            x = starter.x,
            y = starter.y,
        )
        val updatedPlayers = state.players.map { if (it.id == starterId) incomingPitchPlayer else it }
        val updatedBench = state.benchPlayers.filterNot { it.id == benchPlayer.id }
        val newControlled = if (state.controlledPlayerId == starterId) incomingPitchPlayer.id else state.controlledPlayerId
        return state.copy(
            players = updatedPlayers,
            benchPlayers = updatedBench,
            subsUsed = state.subsUsed + 1,
            controlledPlayerId = newControlled,
            commentary = "SUB: ${benchPlayer.name} replaces ${starter.name}!",
        )
    }

    fun switchControlledPlayer(state: MatchState): MatchState {
        if (state.userHasPossession) return state
        val ball = state.ball
        val candidates = state.players.filter { it.isUserTeam && !it.isSentOff && it.position != "GK" }
        val best = candidates
            .filter { it.id != state.controlledPlayerId }
            .minByOrNull { hypot(it.x - ball.x, it.y - ball.y) }
            ?: candidates.minByOrNull { hypot(it.x - ball.x, it.y - ball.y) }
            ?: return state
        return state.copy(controlledPlayerId = best.id)
    }

    fun triggerSkillMove(state: MatchState, input: MatchInput): MatchState {
        val active = state.players.firstOrNull { it.id == state.controlledPlayerId && it.isUserTeam && !it.isSentOff }
            ?: return state
        if (active.skillTimer > 0f || active.currentStamina < 10f) return state
        val mag = hypot(input.joyX, input.joyY)
        val nx = if (mag > 0.15f) input.joyX / mag else active.dirX
        val ny = if (mag > 0.15f) input.joyY / mag else active.dirY

        val updatedPlayers = state.players.map { p ->
            if (p.id == active.id) {
                p.copy(
                    x = (p.x + nx * 0.036f).coerceIn(PITCH_LEFT + 0.01f, PITCH_RIGHT - 0.01f),
                    y = (p.y + ny * 0.036f).coerceIn(PITCH_TOP + 0.01f, PITCH_BOTTOM - 0.01f),
                    dirX = nx,
                    dirY = ny,
                    skillTimer = 0.65f,
                    currentStamina = (p.currentStamina - 7f).coerceAtLeast(0f),
                )
            } else p
        }
        return state.copy(
            players = updatedPlayers,
            commentary = "Silky skill move by ${active.name}!",
            lastSfxTag = "KICK_PASS",
            sfxNonce = state.sfxNonce + 1L,
        )
    }

    fun triggerPass(state: MatchState, input: MatchInput, isThroughBall: Boolean): MatchState {
        if (state.phase == MatchPhase.PENALTY_SHOOTOUT) return state
        val carrier = state.players.firstOrNull {
            (it.id == state.ball.carrierId || (state.activeSetPiece != null && it.id == state.controlledPlayerId)) && it.isUserTeam
        } ?: return state
        val teammates = state.players.filter { it.isUserTeam && !it.isSentOff && it.id != carrier.id }
        if (teammates.isEmpty()) return state

        val hasAim = hypot(input.joyX, input.joyY) > 0.2f
        val aimX = if (hasAim) input.joyX else carrier.dirX
        val aimY = if (hasAim) input.joyY else -1f
        val aimLen = hypot(aimX, aimY).coerceAtLeast(0.001f)
        val nx = aimX / aimLen
        val ny = aimY / aimLen

        val target = teammates.maxByOrNull { mate ->
            val dx = mate.x - carrier.x
            val dy = mate.y - carrier.y
            val dist = hypot(dx, dy).coerceAtLeast(0.01f)
            val dot = (dx / dist) * nx + (dy / dist) * ny
            val distScore = 1f - abs(dist - if (isThroughBall) 0.28f else 0.18f) * 1.3f
            val fwdBonus = if (isThroughBall && mate.y < carrier.y) 0.35f else 0f
            dot * 2.1f + distScore + fwdBonus
        } ?: return state

        // Check offside on open-play through-ball past last AI defender
        if (state.activeSetPiece == null) {
            val lastAiDefY = state.players
                .filter { !it.isUserTeam && it.position != "GK" && !it.isSentOff }
                .minOfOrNull { it.y } ?: 0.2f
            if (isThroughBall && target.y < lastAiDefY - 0.045f && target.y < 0.45f && rng.nextFloat() < 0.20f) {
                val aiDef = state.players.firstOrNull { !it.isUserTeam && it.position == "DEF" }
                    ?: state.players.firstOrNull { !it.isUserTeam }
                return state.copy(
                    activeSetPiece = SetPieceType.FREE_KICK,
                    setPieceForUser = false,
                    setPieceTimerSec = 0.9f,
                    ball = BallState(
                        x = target.x,
                        y = target.y.coerceAtLeast(PITCH_TOP + 0.10f),
                        carrierId = aiDef?.id,
                        lastTouchUserTeam = false,
                        pickupLockTimer = 0.3f,
                    ),
                    stats = state.stats.copy(userOffsides = state.stats.userOffsides + 1),
                    commentary = "OFFSIDE! ${target.name} timed the run early — AI Free Kick.",
                    lastSfxTag = "WHISTLE_SHORT",
                    sfxNonce = state.sfxNonce + 1L,
                )
            }
        }

        val leadY = if (isThroughBall) -0.07f else target.vy * 0.22f
        val leadX = target.vx * 0.22f
        val tx = (target.x + leadX).coerceIn(PITCH_LEFT + 0.03f, PITCH_RIGHT - 0.03f)
        val ty = (target.y + leadY).coerceIn(PITCH_TOP + 0.04f, PITCH_BOTTOM - 0.04f)
        val dx = tx - state.ball.x
        val dy = ty - state.ball.y
        val dist = hypot(dx, dy).coerceAtLeast(0.01f)

        val passSpeed = if (isThroughBall) {
            0.54f + (carrier.passing / 100f) * 0.14f
        } else {
            0.48f + (carrier.passing / 100f) * 0.12f
        }

        val updatedPlayers = state.players.map { p ->
            if (p.id == carrier.id) p.copy(kickTimer = 0.26f, dirX = dx / dist, dirY = dy / dist) else p
        }

        val newBall = state.ball.copy(
            vx = (dx / dist) * passSpeed,
            vy = (dy / dist) * passSpeed,
            vz = if (isThroughBall) 0.24f else 0f,
            spinX = if (isThroughBall) input.joyX * 0.08f else 0f,
            carrierId = null,
            lastTouchUserTeam = true,
            lastTouchPlayerId = carrier.id,
            pickupLockTimer = 0.16f,
        )

        return state.copy(
            players = updatedPlayers,
            ball = newBall,
            activeSetPiece = null,
            setPieceTimerSec = 0f,
            controlledPlayerId = if (target.position != "GK") target.id else state.controlledPlayerId,
            isChargingShot = false,
            shotCharge = 0f,
            stats = state.stats.copy(userPasses = state.stats.userPasses + 1),
            commentary = if (isThroughBall) "${carrier.name} threads a through ball to ${target.name}!" else "${carrier.name} passes to ${target.name}",
            lastSfxTag = "KICK_PASS",
            sfxNonce = state.sfxNonce + 1L,
        )
    }

    fun beginShotCharge(state: MatchState): MatchState {
        if (state.phase == MatchPhase.PENALTY_SHOOTOUT) {
            if (!state.penaltyKickingForUser || state.penaltyBallInFlight || state.penaltyAwaitTimer > 0f) return state
            return state.copy(isChargingShot = true, shotCharge = 0.22f)
        }
        val canShoot = state.userHasPossession ||
            (state.activeSetPiece == SetPieceType.FREE_KICK && state.setPieceForUser)
        if (!canShoot) return state
        return state.copy(isChargingShot = true, shotCharge = 0.22f)
    }

    fun releaseShot(state: MatchState, input: MatchInput): MatchState {
        if (state.phase == MatchPhase.PENALTY_SHOOTOUT) {
            return if (state.isChargingShot && state.penaltyKickingForUser && !state.penaltyBallInFlight) {
                launchUserPenalty(state)
            } else {
                state.copy(isChargingShot = false, shotCharge = 0f)
            }
        }
        val canShoot = state.userHasPossession ||
            (state.activeSetPiece == SetPieceType.FREE_KICK && state.setPieceForUser)
        if (!state.isChargingShot || !canShoot) {
            return state.copy(isChargingShot = false, shotCharge = 0f)
        }
        val carrier = state.players.firstOrNull {
            (it.id == state.ball.carrierId || it.id == state.controlledPlayerId) && it.isUserTeam
        } ?: return state.copy(isChargingShot = false, shotCharge = 0f)

        val power = state.shotCharge.coerceIn(0.22f, 1.0f)
        val aimCornerX = (0.50f + input.joyX * 0.098f).coerceIn(GOAL_LEFT + 0.01f, GOAL_RIGHT - 0.01f)
        val accuracyJitter = ((100 - carrier.shooting) / 100f) * 0.042f * (rng.nextFloat() * 2f - 1f)
        val targetX = (aimCornerX + accuracyJitter).coerceIn(GOAL_LEFT - 0.04f, GOAL_RIGHT + 0.04f)
        val targetY = PITCH_TOP - 0.02f

        val dx = targetX - state.ball.x
        val dy = targetY - state.ball.y
        val dist = hypot(dx, dy).coerceAtLeast(0.01f)
        val shotSpeed = 0.58f + power * 0.36f + (carrier.shooting / 100f) * 0.10f

        val updatedPlayers = state.players.map { p ->
            if (p.id == carrier.id) p.copy(kickTimer = 0.30f, dirX = dx / dist, dirY = dy / dist) else p
        }

        val onTarget = targetX in GOAL_LEFT..GOAL_RIGHT
        return state.copy(
            players = updatedPlayers,
            activeSetPiece = null,
            setPieceTimerSec = 0f,
            ball = state.ball.copy(
                vx = (dx / dist) * shotSpeed,
                vy = (dy / dist) * shotSpeed,
                vz = 0.11f + power * 0.18f,
                spinX = input.joyX * 0.16f,
                carrierId = null,
                lastTouchUserTeam = true,
                lastTouchPlayerId = carrier.id,
                pickupLockTimer = 0.20f,
            ),
            isChargingShot = false,
            shotCharge = 0f,
            stats = state.stats.copy(
                userShots = state.stats.userShots + 1,
                userShotsOnTarget = state.stats.userShotsOnTarget + if (onTarget) 1 else 0,
            ),
            commentary = if (power > 0.78f) "${carrier.name} unleashes a rocket!" else "${carrier.name} bends a strike at goal!",
            lastSfxTag = "KICK_SHOT",
            sfxNonce = state.sfxNonce + 1L,
        )
    }

    fun triggerTackle(state: MatchState): MatchState {
        if (state.userHasPossession || state.phase == MatchPhase.PENALTY_SHOOTOUT) return state
        val active = state.players.firstOrNull { it.id == state.controlledPlayerId && it.isUserTeam && !it.isSentOff }
            ?: return state
        if (active.tackleCooldown > 0f) return state

        val dx = state.ball.x - active.x
        val dy = state.ball.y - active.y
        val dist = hypot(dx, dy).coerceAtLeast(0.001f)
        val nx = dx / dist
        val ny = dy / dist

        var newBall = state.ball
        var updatedPlayers = state.players
        var commentary = state.commentary
        var newStats = state.stats.copy(userTackles = state.stats.userTackles + 1)
        var sfx = "TACKLE"
        var nextSetPiece: SetPieceType? = null
        var setPieceForUser = true
        var setPieceTimer = 0f

        if (dist < 0.068f && state.ball.z < 0.09f) {
            val prevCarrierId = state.ball.carrierId
            val foulRisk = if (state.trainingDrill == TrainingDrillType.DEFENSIVE_TACKLING) {
                0f
            } else {
                ((95 - active.defending) / 100f) * 0.09f
            }
            if (prevCarrierId != null && rng.nextFloat() < foulRisk) {
                val newYellows = active.yellowCards + 1
                val sentOff = newYellows >= 2
                val aiTaker = state.players.firstOrNull { !it.isUserTeam && it.position != "GK" && !it.isSentOff }
                updatedPlayers = state.players.map { p ->
                    when (p.id) {
                        active.id -> p.copy(yellowCards = newYellows, isSentOff = sentOff, tackleCooldown = 1.2f, slideTimer = 0.35f)
                        aiTaker?.id -> p.copy(x = state.ball.x, y = (state.ball.y - 0.015f).coerceIn(PITCH_TOP + 0.05f, PITCH_BOTTOM - 0.05f), vx = 0f, vy = 0f)
                        else -> p
                    }
                }
                newBall = state.ball.copy(
                    carrierId = aiTaker?.id,
                    vx = 0f,
                    vy = 0f,
                    vz = 0f,
                    lastTouchUserTeam = false,
                    pickupLockTimer = 0.25f,
                )
                nextSetPiece = SetPieceType.FREE_KICK
                setPieceForUser = false
                setPieceTimer = 1.0f
                newStats = newStats.copy(
                    userFouls = newStats.userFouls + 1,
                    userYellowCards = newStats.userYellowCards + 1,
                )
                commentary = if (sentOff) {
                    "RED CARD! ${active.name} sent off! Free kick awarded."
                } else {
                    "FOUL & YELLOW CARD! ${active.name} mistimes the slide."
                }
                sfx = "CARD_ALERT"
            } else {
                newBall = state.ball.copy(
                    carrierId = active.id,
                    vx = 0f,
                    vy = 0f,
                    vz = 0f,
                    spinX = 0f,
                    lastTouchUserTeam = true,
                    lastTouchPlayerId = active.id,
                    pickupLockTimer = 0.18f,
                )
                updatedPlayers = state.players.map { p ->
                    when (p.id) {
                        active.id -> p.copy(
                            x = (p.x + nx * 0.020f).coerceIn(PITCH_LEFT, PITCH_RIGHT),
                            y = (p.y + ny * 0.020f).coerceIn(PITCH_TOP, PITCH_BOTTOM),
                            dirX = nx,
                            dirY = ny,
                            tackleCooldown = 0.72f,
                            slideTimer = 0.34f,
                        )
                        prevCarrierId -> p.copy(stunTimer = 0.55f)
                        else -> p
                    }
                }
                commentary = "Crunch! ${active.name} wins possession cleanly!"
            }
        } else {
            updatedPlayers = state.players.map { p ->
                if (p.id == active.id) {
                    p.copy(
                        x = (p.x + nx * 0.030f).coerceIn(PITCH_LEFT, PITCH_RIGHT),
                        y = (p.y + ny * 0.030f).coerceIn(PITCH_TOP, PITCH_BOTTOM),
                        dirX = nx,
                        dirY = ny,
                        tackleCooldown = 0.72f,
                        slideTimer = 0.34f,
                    )
                } else p
            }
        }

        return state.copy(
            players = updatedPlayers,
            ball = newBall,
            stats = newStats,
            activeSetPiece = nextSetPiece,
            setPieceForUser = setPieceForUser,
            setPieceTimerSec = setPieceTimer,
            commentary = commentary,
            lastSfxTag = sfx,
            sfxNonce = state.sfxNonce + 1L,
        )
    }

    private fun updatePlayersAndAi(state: MatchState, input: MatchInput, dt: Float): MatchState {
        val ball = state.ball
        val userHasBall = state.userHasPossession
        val aiHasBall = ball.carrierId != null && !userHasBall

        val closestAiId = state.players
            .filter { !it.isUserTeam && !it.isSentOff && it.position != "GK" }
            .minByOrNull { hypot(it.x - ball.x, it.y - ball.y) }?.id

        val secondAiId = if (ball.y < 0.55f) {
            state.players
                .filter { !it.isUserTeam && !it.isSentOff && it.position != "GK" && it.id != closestAiId }
                .minByOrNull { hypot(it.x - ball.x, it.y - ball.y) }?.id
        } else null

        var updatedBall = ball
        var newStats = state.stats
        var commentary = state.commentary
        val rainGrip = if (state.weather == MatchWeather.RAIN) 0.94f else 1f

        val nextPlayers = state.players.map { p ->
            if (p.isSentOff) return@map p.copy(vx = 0f, vy = 0f, x = -0.2f, y = -0.2f)

            val cooldown = (p.tackleCooldown - dt).coerceAtLeast(0f)
            val stun = (p.stunTimer - dt).coerceAtLeast(0f)
            val skill = (p.skillTimer - dt).coerceAtLeast(0f)
            val kickT = (p.kickTimer - dt).coerceAtLeast(0f)
            val slideT = (p.slideTimer - dt).coerceAtLeast(0f)
            val diveT = (p.diveTimer - dt).coerceAtLeast(0f)

            if (stun > 0f) {
                return@map p.copy(
                    vx = 0f,
                    vy = 0f,
                    tackleCooldown = cooldown,
                    stunTimer = stun,
                    skillTimer = skill,
                    kickTimer = kickT,
                    slideTimer = slideT,
                    diveTimer = diveT,
                )
            }

            val baseSpeed = (0.145f + (p.pace / 100f) * 0.088f) * rainGrip
            val staminaFactor = if (p.currentStamina > 12f) 1f else 0.78f

            if (p.id == state.controlledPlayerId && p.isUserTeam) {
                val mag = hypot(input.joyX, input.joyY)
                val sprint = (input.sprintPressed || mag > 0.80f || skill > 0f) && p.currentStamina > 6f
                val speed = baseSpeed * staminaFactor * (if (skill > 0f) 1.44f else if (sprint) 1.32f else 1.0f)

                var vx = 0f
                var vy = 0f
                var dirX = p.dirX
                var dirY = p.dirY

                if (mag > 0.08f) {
                    val nx = input.joyX / max(1f, mag)
                    val ny = input.joyY / max(1f, mag)
                    vx = nx * speed * mag.coerceAtMost(1f)
                    vy = ny * speed * mag.coerceAtMost(1f)
                    dirX = nx
                    dirY = ny
                } else if (input.sprintPressed && !userHasBall) {
                    val dx = ball.x - p.x
                    val dy = ball.y - p.y
                    val d = hypot(dx, dy).coerceAtLeast(0.001f)
                    vx = (dx / d) * speed * 0.94f
                    vy = (dy / d) * speed * 0.94f
                    dirX = dx / d
                    dirY = dy / d
                }

                val nextStam = if (sprint && mag > 0.15f) {
                    (p.currentStamina - dt * 5.0f).coerceAtLeast(0f)
                } else {
                    (p.currentStamina + dt * 3.0f).coerceAtMost(100f)
                }
                val stepStride = p.stridePhase + hypot(vx, vy) * dt * 42f

                p.copy(
                    x = (p.x + vx * dt).coerceIn(PITCH_LEFT - 0.01f, PITCH_RIGHT + 0.01f),
                    y = (p.y + vy * dt).coerceIn(PITCH_TOP - 0.01f, PITCH_BOTTOM + 0.01f),
                    vx = vx,
                    vy = vy,
                    dirX = dirX,
                    dirY = dirY,
                    currentStamina = nextStam,
                    tackleCooldown = cooldown,
                    skillTimer = skill,
                    kickTimer = kickT,
                    slideTimer = slideT,
                    diveTimer = diveT,
                    stridePhase = stepStride,
                )
            } else if (p.position == "GK") {
                val goalY = if (p.isUserTeam) PITCH_BOTTOM - 0.022f else PITCH_TOP + 0.022f
                val ballShotThreat = ball.carrierId == null && (
                    (p.isUserTeam && ball.vy > 0.25f && ball.y > 0.68f) ||
                        (!p.isUserTeam && ball.vy < -0.25f && ball.y < 0.32f)
                    )
                val targetX = if (ballShotThreat && abs(ball.vy) > 0.05f) {
                    val timeToLine = ((goalY - ball.y) / ball.vy).coerceIn(0f, 1.2f)
                    (ball.x + (ball.vx + ball.spinX) * timeToLine).coerceIn(GOAL_LEFT + 0.01f, GOAL_RIGHT - 0.01f)
                } else {
                    ball.x.coerceIn(GOAL_LEFT + 0.015f, GOAL_RIGHT - 0.015f)
                }
                val ballNearBox = if (p.isUserTeam) ball.y > 0.80f && ball.carrierId == null else ball.y < 0.20f && ball.carrierId == null
                val targetY = if (ballNearBox && abs(ball.x - 0.5f) < 0.14f && !ballShotThreat) {
                    ball.y.coerceIn(PITCH_TOP + 0.015f, PITCH_BOTTOM - 0.015f)
                } else goalY

                val dx = targetX - p.x
                val dy = targetY - p.y
                val dist = hypot(dx, dy)
                val gkSpeed = if (ballShotThreat) (0.24f + (p.ovr / 100f) * 0.09f) else (0.165f + (p.ovr / 100f) * 0.075f)
                val vx = if (dist > 0.004f) (dx / dist) * gkSpeed else 0f
                val vy = if (dist > 0.004f) (dy / dist) * gkSpeed else 0f

                val shouldTriggerDive = ballShotThreat && abs(dx) > 0.025f && diveT <= 0f && (
                    (p.isUserTeam && ball.y > 0.84f) || (!p.isUserTeam && ball.y < 0.16f)
                    )
                val newDiveT = if (shouldTriggerDive) 0.45f else diveT
                val newDiveDir = if (shouldTriggerDive) sign(dx) else p.diveDirX

                var newKickT = kickT
                if (updatedBall.carrierId == p.id) {
                    val mate = state.players
                        .filter { it.isUserTeam == p.isUserTeam && !it.isSentOff && it.id != p.id }
                        .minByOrNull { abs(it.y - 0.5f) + rng.nextFloat() * 0.15f }
                    if (mate != null) {
                        val pdx = mate.x - p.x
                        val pdy = mate.y - p.y
                        val pdist = hypot(pdx, pdy).coerceAtLeast(0.01f)
                        updatedBall = updatedBall.copy(
                            vx = (pdx / pdist) * 0.52f,
                            vy = (pdy / pdist) * 0.52f,
                            vz = 0.15f,
                            carrierId = null,
                            pickupLockTimer = 0.22f,
                        )
                        newKickT = 0.26f
                    }
                }

                p.copy(
                    x = (p.x + vx * dt).coerceIn(GOAL_LEFT - 0.03f, GOAL_RIGHT + 0.03f),
                    y = (p.y + vy * dt).coerceIn(PITCH_TOP + 0.01f, PITCH_BOTTOM - 0.01f),
                    vx = vx,
                    vy = vy,
                    dirX = if (abs(vx) > 0.01f) sign(vx) else p.dirX,
                    dirY = if (p.isUserTeam) -1f else 1f,
                    tackleCooldown = cooldown,
                    skillTimer = skill,
                    kickTimer = newKickT,
                    slideTimer = slideT,
                    diveTimer = newDiveT,
                    diveDirX = newDiveDir,
                    stridePhase = p.stridePhase + hypot(vx, vy) * dt * 36f,
                )
            } else if (p.isUserTeam) {
                val mentalityPush = state.tactics.pushDelta
                val shiftY = when {
                    userHasBall -> when (p.position) {
                        "FWD" -> -0.15f + mentalityPush
                        "MID" -> -0.11f + mentalityPush
                        else -> -0.06f + mentalityPush * 0.5f
                    }
                    aiHasBall -> +0.08f + mentalityPush * 0.6f
                    else -> (ball.y - 0.5f) * 0.22f + mentalityPush * 0.5f
                }
                // Attackers spread laterally to create passing lanes
                val laneSpread = if (userHasBall && p.position == "FWD") {
                    if (ball.x > 0.5f && p.homeX < 0.5f) -0.05f else if (ball.x <= 0.5f && p.homeX >= 0.5f) 0.05f else 0f
                } else 0f
                val shiftX = (ball.x - 0.5f) * 0.24f + laneSpread
                val tx = (p.homeX + shiftX).coerceIn(PITCH_LEFT + 0.04f, PITCH_RIGHT - 0.04f)
                val ty = (p.homeY + shiftY).coerceIn(PITCH_TOP + 0.08f, PITCH_BOTTOM - 0.08f)

                moveToward(p, tx, ty, baseSpeed * 0.90f * staminaFactor, dt, cooldown, skill, kickT, slideT, diveT)
            } else {
                if (updatedBall.carrierId == p.id) {
                    val nearestUserDef = state.players
                        .filter { it.isUserTeam && !it.isSentOff && it.position != "GK" }
                        .minByOrNull { hypot(it.x - p.x, it.y - p.y) }
                    val pressureDist = nearestUserDef?.let { hypot(it.x - p.x, it.y - p.y) } ?: 1f

                    val shootProb = when (state.difficulty) {
                        "AMATEUR" -> 0.025f
                        "WORLD_CLASS" -> 0.085f
                        else -> 0.055f
                    }
                    if (p.y > 0.68f && abs(p.x - 0.5f) < 0.24f && rng.nextFloat() < shootProb) {
                        val cornerX = if (rng.nextBoolean()) GOAL_LEFT + 0.02f else GOAL_RIGHT - 0.02f
                        val sdx = cornerX - p.x
                        val sdy = (PITCH_BOTTOM + 0.02f) - p.y
                        val sdist = hypot(sdx, sdy).coerceAtLeast(0.01f)
                        val spd = 0.58f + (p.shooting / 100f) * 0.24f
                        updatedBall = updatedBall.copy(
                            vx = (sdx / sdist) * spd,
                            vy = (sdy / sdist) * spd,
                            vz = 0.12f,
                            carrierId = null,
                            lastTouchUserTeam = false,
                            lastTouchPlayerId = p.id,
                            pickupLockTimer = 0.24f,
                        )
                        newStats = newStats.copy(
                            aiShots = newStats.aiShots + 1,
                            aiShotsOnTarget = newStats.aiShotsOnTarget + 1,
                        )
                        commentary = "${state.opponentCode} fires a shot!"
                        return@map moveToward(p, p.x, p.y + 0.05f, baseSpeed * 0.9f, dt, cooldown, skill, 0.28f, slideT, diveT)
                    }

                    if (pressureDist < 0.072f && rng.nextFloat() < 0.085f) {
                        val mate = state.players
                            .filter { !it.isUserTeam && !it.isSentOff && it.id != p.id && it.position != "GK" && it.y > p.y - 0.05f }
                            .maxByOrNull { it.y - hypot(it.x - p.x, it.y - p.y) * 0.5f }
                        if (mate != null) {
                            val pdx = mate.x - p.x
                            val pdy = mate.y - p.y
                            val pdist = hypot(pdx, pdy).coerceAtLeast(0.01f)
                            updatedBall = updatedBall.copy(
                                vx = (pdx / pdist) * 0.48f,
                                vy = (pdy / pdist) * 0.48f,
                                vz = 0f,
                                carrierId = null,
                                lastTouchUserTeam = false,
                                lastTouchPlayerId = p.id,
                                pickupLockTimer = 0.20f,
                            )
                            return@map p.copy(tackleCooldown = cooldown, skillTimer = skill, kickTimer = 0.24f, slideTimer = slideT, diveTimer = diveT)
                        }
                    }

                    val dodgeX = if (nearestUserDef != null && pressureDist < 0.12f) {
                        if (nearestUserDef.x > p.x) -0.14f else 0.14f
                    } else 0f
                    val targetX = (0.50f + dodgeX).coerceIn(PITCH_LEFT + 0.08f, PITCH_RIGHT - 0.08f)
                    val targetY = PITCH_BOTTOM - 0.11f
                    val aiMoveScale = when (state.difficulty) {
                        "AMATEUR" -> 0.80f
                        "WORLD_CLASS" -> 1.02f
                        else -> 0.90f
                    }
                    moveToward(p, targetX, targetY, baseSpeed * aiMoveScale, dt, cooldown, skill, kickT, slideT, diveT)
                } else if (p.id == closestAiId || p.id == secondAiId) {
                    val pressScale = when (state.difficulty) {
                        "AMATEUR" -> 0.72f
                        "WORLD_CLASS" -> 0.98f
                        else -> 0.86f
                    }
                    val moved = moveToward(p, ball.x, ball.y, baseSpeed * pressScale, dt, cooldown, skill, kickT, slideT, diveT)
                    if (userHasBall && cooldown <= 0f && hypot(moved.x - ball.x, moved.y - ball.y) < 0.036f) {
                        val stealChance = when (state.difficulty) {
                            "AMATEUR" -> 0.022f
                            "WORLD_CLASS" -> 0.090f
                            else -> 0.052f
                        }
                        if (rng.nextFloat() < stealChance) {
                            updatedBall = updatedBall.copy(
                                carrierId = moved.id,
                                vx = 0f,
                                vy = 0f,
                                lastTouchUserTeam = false,
                                lastTouchPlayerId = moved.id,
                                pickupLockTimer = 0.22f,
                            )
                            commentary = "${state.opponentCode} intercepts possession!"
                            return@map moved.copy(tackleCooldown = 1.1f, slideTimer = 0.30f)
                        }
                    }
                    moved
                } else {
                    val shiftY = if (aiHasBall) +0.11f else -0.07f
                    val shiftX = (ball.x - 0.5f) * 0.25f
                    val tx = (p.homeX + shiftX).coerceIn(PITCH_LEFT + 0.04f, PITCH_RIGHT - 0.04f)
                    val ty = (p.homeY + shiftY).coerceIn(PITCH_TOP + 0.08f, PITCH_BOTTOM - 0.08f)
                    moveToward(p, tx, ty, baseSpeed * 0.82f, dt, cooldown, skill, kickT, slideT, diveT)
                }
            }
        }

        return state.copy(
            players = nextPlayers,
            ball = updatedBall,
            stats = newStats,
            commentary = commentary,
        )
    }

    private fun moveToward(
        p: PitchPlayer,
        tx: Float,
        ty: Float,
        speed: Float,
        dt: Float,
        cooldown: Float,
        skill: Float,
        kickT: Float,
        slideT: Float,
        diveT: Float,
    ): PitchPlayer {
        val dx = tx - p.x
        val dy = ty - p.y
        val dist = hypot(dx, dy)
        if (dist < 0.008f) {
            return p.copy(
                vx = 0f,
                vy = 0f,
                tackleCooldown = cooldown,
                skillTimer = skill,
                kickTimer = kickT,
                slideTimer = slideT,
                diveTimer = diveT,
            )
        }
        val nx = dx / dist
        val ny = dy / dist
        val vx = nx * speed
        val vy = ny * speed
        val stepStride = p.stridePhase + speed * dt * 42f
        return p.copy(
            x = (p.x + vx * dt).coerceIn(PITCH_LEFT, PITCH_RIGHT),
            y = (p.y + vy * dt).coerceIn(PITCH_TOP, PITCH_BOTTOM),
            vx = vx,
            vy = vy,
            dirX = nx,
            dirY = ny,
            tackleCooldown = cooldown,
            skillTimer = skill,
            kickTimer = kickT,
            slideTimer = slideT,
            diveTimer = diveT,
            stridePhase = stepStride,
        )
    }

    private fun updateBallAndEvents(state: MatchState, dt: Float): MatchState {
        val ball = state.ball
        val lockTimer = (ball.pickupLockTimer - dt).coerceAtLeast(0f)

        val carrier = ball.carrierId?.let { cid -> state.players.firstOrNull { it.id == cid && !it.isSentOff } }
        if (carrier != null) {
            val bx = (carrier.x + carrier.dirX * 0.020f).coerceIn(PITCH_LEFT, PITCH_RIGHT)
            val by = (carrier.y + carrier.dirY * 0.020f).coerceIn(PITCH_TOP, PITCH_BOTTOM)
            val dribbleSpeed = hypot(carrier.vx, carrier.vy)
            return state.copy(
                ball = ball.copy(
                    x = bx,
                    y = by,
                    z = 0f,
                    vx = carrier.vx,
                    vy = carrier.vy,
                    spinX = 0f,
                    rollPhase = ball.rollPhase + dribbleSpeed * dt * 40f,
                    pickupLockTimer = lockTimer,
                    trail = emptyList(),
                ),
            )
        }

        // Free-moving ball physics with Magnus spin swerve & rain turf speed
        val turfDrag = if (state.weather == MatchWeather.RAIN) 1.10f else 1.45f
        var nx = ball.x + (ball.vx + ball.spinX) * dt
        var ny = ball.y + ball.vy * dt
        var nz = ball.z + ball.vz * dt
        var nvx = ball.vx * (1f - dt * turfDrag)
        var nvy = ball.vy * (1f - dt * turfDrag)
        var nvz = ball.vz - dt * 0.95f

        if (nz <= 0f) {
            nz = 0f
            nvz = if (nvz < -0.08f) -nvz * 0.45f else 0f
        }

        val speed = hypot(nvx, nvy)
        val newTrail = if (speed > 0.26f) (ball.trail + (nx to ny)).takeLast(7) else emptyList()

        // Goalposts & crossbar woodwork bounce
        val posts = listOf(
            GOAL_LEFT to PITCH_TOP,
            GOAL_RIGHT to PITCH_TOP,
            GOAL_LEFT to PITCH_BOTTOM,
            GOAL_RIGHT to PITCH_BOTTOM,
        )
        for ((px, py) in posts) {
            if (hypot(nx - px, ny - py) < 0.014f && nz < 0.24f) {
                nvx = -nvx * 0.68f
                nvy = -nvy * 0.68f
                nx += nvx * dt * 2.2f
                ny += nvy * dt * 2.2f
            }
        }

        // Goal Scored (Top Opponent Goal)
        if (ny < PITCH_TOP && nx in GOAL_LEFT..GOAL_RIGHT && nz <= 0.26f) {
            val scorerId = ball.lastTouchPlayerId
            val scorerName = state.players.firstOrNull { it.id == scorerId && it.isUserTeam }?.name ?: state.userClubCode
            val updatedScorers = if (scorerId != null && state.players.any { it.id == scorerId && it.isUserTeam }) {
                state.goalScorerIds + scorerId
            } else state.goalScorerIds
            val tightFinish = state.trainingDrill == null && (abs(nx - GOAL_LEFT) < 0.02f || abs(nx - GOAL_RIGHT) < 0.02f)
            val clip = state.replayFrames.takeLast(90)
            val banner = if (state.trainingDrill != null) "TOP BINS!" else "GOAL! $scorerName (${state.displayMinute}')"
            return state.copy(
                phase = if (tightFinish) MatchPhase.VAR_REVIEW else MatchPhase.GOAL_CELEBRATION,
                phaseTimerSec = if (tightFinish) 1.3f else if (state.trainingDrill != null) 1.1f else 2.0f,
                userScore = state.userScore + 1,
                goalScorerIds = updatedScorers,
                netRippleTimer = 2.0f,
                netRippleTopGoal = true,
                lastGoalBanner = banner,
                varBanner = if (tightFinish) "VAR CHECK: GOAL REVIEW..." else null,
                commentary = if (state.trainingDrill != null) "Clinical finish! Goal scored!" else "GOAL FOR ${state.userClubName.uppercase()}! $scorerName buries it!",
                ball = ball.copy(x = nx.coerceIn(GOAL_LEFT + 0.02f, GOAL_RIGHT - 0.02f), y = PITCH_TOP - 0.02f, vx = 0f, vy = 0f, spinX = 0f, trail = emptyList()),
                goalHighlights = if (clip.isNotEmpty()) state.goalHighlights + listOf(clip) else state.goalHighlights,
                highlightLabels = state.highlightLabels + banner,
                lastSfxTag = if (tightFinish) "WHISTLE_SHORT" else "GOAL_ROAR",
                sfxNonce = state.sfxNonce + 1L,
            )
        }
        if (ny > PITCH_BOTTOM && nx in GOAL_LEFT..GOAL_RIGHT && nz <= 0.26f) {
            val clip = state.replayFrames.takeLast(90)
            val banner = "${state.opponentCode} GOAL (${state.displayMinute}')"
            return state.copy(
                phase = MatchPhase.GOAL_CELEBRATION,
                phaseTimerSec = 2.0f,
                aiScore = state.aiScore + 1,
                netRippleTimer = 2.0f,
                netRippleTopGoal = false,
                lastGoalBanner = banner,
                commentary = "${state.opponentName} finds the net!",
                ball = ball.copy(x = nx.coerceIn(GOAL_LEFT + 0.02f, GOAL_RIGHT - 0.02f), y = PITCH_BOTTOM + 0.02f, vx = 0f, vy = 0f, spinX = 0f, trail = emptyList()),
                goalHighlights = if (clip.isNotEmpty()) state.goalHighlights + listOf(clip) else state.goalHighlights,
                highlightLabels = state.highlightLabels + banner,
                lastSfxTag = "GOAL_ROAR",
                sfxNonce = state.sfxNonce + 1L,
            )
        }

        // Touchline / Corner / Goal kick -> enters Set Piece Restart!
        if (nx < PITCH_LEFT || nx > PITCH_RIGHT || ny < PITCH_TOP || ny > PITCH_BOTTOM) {
            val isCorner = (ny < PITCH_TOP && ball.lastTouchUserTeam) || (ny > PITCH_BOTTOM && !ball.lastTouchUserTeam)
            val isGoalKick = (ny < PITCH_TOP || ny > PITCH_BOTTOM) && !isCorner
            val restartForUser = !ball.lastTouchUserTeam
            val setPieceType = when {
                isCorner -> SetPieceType.CORNER_KICK
                isGoalKick -> SetPieceType.GOAL_KICK
                else -> SetPieceType.THROW_IN
            }
            val clampedX = when {
                isCorner -> if (nx < 0.5f) PITCH_LEFT + 0.015f else PITCH_RIGHT - 0.015f
                isGoalKick -> 0.50f
                else -> if (nx < PITCH_LEFT) PITCH_LEFT + 0.01f else PITCH_RIGHT - 0.01f
            }
            val clampedY = when {
                isCorner -> if (ny < PITCH_TOP) PITCH_TOP + 0.015f else PITCH_BOTTOM - 0.015f
                isGoalKick -> if (ny < PITCH_TOP) PITCH_TOP + 0.045f else PITCH_BOTTOM - 0.045f
                else -> ny.coerceIn(PITCH_TOP + 0.05f, PITCH_BOTTOM - 0.05f)
            }
            val receiver = if (isGoalKick) {
                state.players.firstOrNull { it.isUserTeam == restartForUser && it.position == "GK" }
            } else {
                state.players
                    .filter { it.isUserTeam == restartForUser && !it.isSentOff && it.position != "GK" }
                    .minByOrNull { hypot(it.x - clampedX, it.y - clampedY) }
            }
            val updatedPlayers = if (receiver != null) {
                state.players.map {
                    if (it.id == receiver.id) {
                        it.copy(x = clampedX, y = clampedY, vx = 0f, vy = 0f, dirX = if (clampedX < 0.5f) 1f else -1f, dirY = if (restartForUser) -1f else 1f)
                    } else it
                }
            } else state.players

            val nextStats = if (isCorner) {
                if (restartForUser) state.stats.copy(userCorners = state.stats.userCorners + 1)
                else state.stats.copy(aiCorners = state.stats.aiCorners + 1)
            } else state.stats

            val msg = when (setPieceType) {
                SetPieceType.CORNER_KICK -> "Corner kick! Aim with stick & press PASS / LOB."
                SetPieceType.GOAL_KICK -> "Goal kick!"
                SetPieceType.THROW_IN -> "Throw-in!"
                else -> "Free kick!"
            }

            return state.copy(
                players = updatedPlayers,
                controlledPlayerId = if (restartForUser && receiver != null && receiver.position != "GK") receiver.id else state.controlledPlayerId,
                stats = nextStats,
                activeSetPiece = if (state.trainingDrill != null) setPieceType else setPieceType,
                setPieceForUser = restartForUser,
                setPieceTimerSec = if (restartForUser) 2.6f else 0.85f,
                ball = BallState(
                    x = clampedX,
                    y = clampedY,
                    carrierId = receiver?.id,
                    lastTouchUserTeam = restartForUser,
                    lastTouchPlayerId = receiver?.id,
                    pickupLockTimer = 0.25f,
                ),
                commentary = msg,
                lastSfxTag = "WHISTLE_SHORT",
                sfxNonce = state.sfxNonce + 1L,
            )
        }

        // Player pickup / GK diving save or parry!
        if (lockTimer <= 0f && nz < 0.17f) {
            val catcher = state.players
                .filter { !it.isSentOff && it.stunTimer <= 0f }
                .firstOrNull { p ->
                    val reach = if (p.position == "GK") {
                        if (p.diveTimer > 0f) 0.052f else 0.042f
                    } else 0.028f
                    hypot(p.x - nx, p.y - ny) < reach
                }
            if (catcher != null) {
                val isHardShotParry = catcher.position == "GK" && speed > 0.62f && nz > 0.11f && rng.nextFloat() < 0.42f
                if (isHardShotParry) {
                    val parryDirX = if (nx < 0.5f) -0.35f else 0.35f
                    val parryDirY = if (catcher.isUserTeam) -0.25f else 0.25f
                    return state.copy(
                        ball = ball.copy(
                            x = nx,
                            y = ny,
                            z = 0.05f,
                            vx = parryDirX,
                            vy = parryDirY,
                            vz = 0.12f,
                            spinX = 0f,
                            carrierId = null,
                            lastTouchUserTeam = catcher.isUserTeam,
                            lastTouchPlayerId = catcher.id,
                            pickupLockTimer = 0.20f,
                            trail = emptyList(),
                        ),
                        commentary = "WHAT A PARRY by ${catcher.name}!",
                        lastSfxTag = "KICK_SHOT",
                        sfxNonce = state.sfxNonce + 1L,
                    )
                }

                val saveMsg = if (catcher.position == "GK" && speed > 0.35f) {
                    "Sensational diving save by ${catcher.name}!"
                } else state.commentary

                return state.copy(
                    controlledPlayerId = if (catcher.isUserTeam && catcher.position != "GK") catcher.id else state.controlledPlayerId,
                    ball = ball.copy(
                        x = catcher.x,
                        y = catcher.y,
                        z = 0f,
                        vx = 0f,
                        vy = 0f,
                        vz = 0f,
                        spinX = 0f,
                        carrierId = catcher.id,
                        lastTouchUserTeam = catcher.isUserTeam,
                        lastTouchPlayerId = catcher.id,
                        pickupLockTimer = 0.12f,
                        trail = emptyList(),
                    ),
                    commentary = saveMsg,
                )
            }
        }

        return state.copy(
            ball = ball.copy(
                x = nx,
                y = ny,
                z = nz,
                vx = nvx,
                vy = nvy,
                vz = nvz,
                spinX = ball.spinX * (1f - dt * 1.2f),
                rollPhase = ball.rollPhase + speed * dt * 45f,
                pickupLockTimer = lockTimer,
                trail = newTrail,
            ),
        )
    }

    private fun recordReplayFrame(state: MatchState): MatchState {
        val frame = ReplayFrame(
            minute = state.displayMinute,
            ballX = state.ball.x,
            ballY = state.ball.y,
            ballZ = state.ball.z,
            players = state.players.filter { !it.isSentOff }.map {
                ReplayPlayerSnapshot(
                    id = it.id,
                    x = it.x,
                    y = it.y,
                    isUserTeam = it.isUserTeam,
                    isGk = it.position == "GK",
                    jerseyNumber = it.jerseyNumber,
                    dirX = it.dirX,
                    dirY = it.dirY,
                    stridePhase = it.stridePhase,
                    diveTimer = it.diveTimer,
                    diveDirX = it.diveDirX,
                )
            },
            eventTag = state.lastGoalBanner ?: "",
        )
        return state.copy(replayFrames = (state.replayFrames + frame).takeLast(MAX_REPLAY_FRAMES))
    }

    private fun resetForKickoff(
        state: MatchState,
        userKicksOff: Boolean,
        nextPhase: MatchPhase,
    ): MatchState {
        val resetPlayers = state.players.map { p ->
            if (p.isSentOff) return@map p
            val yPos = if (p.isUserTeam) {
                0.53f + (p.homeY - 0.5f) * 0.72f
            } else {
                0.47f - ((1f - p.homeY) - 0.5f) * 0.72f
            }
            p.copy(
                x = p.homeX,
                y = yPos.coerceIn(PITCH_TOP + 0.03f, PITCH_BOTTOM - 0.03f),
                vx = 0f,
                vy = 0f,
                dirX = 0f,
                dirY = if (p.isUserTeam) -1f else 1f,
                stunTimer = 0f,
                tackleCooldown = 0f,
                skillTimer = 0f,
                kickTimer = 0f,
                slideTimer = 0f,
                diveTimer = 0f,
            )
        }

        val kicker = resetPlayers
            .filter { !it.isSentOff && it.isUserTeam == userKicksOff && it.position != "GK" }
            .maxByOrNull { if (userKicksOff) -it.y else it.y }

        val finalPlayers = if (kicker != null) {
            resetPlayers.map {
                if (it.id == kicker.id) it.copy(x = 0.50f, y = if (userKicksOff) 0.525f else 0.475f) else it
            }
        } else resetPlayers

        val userActive = finalPlayers.lastOrNull { !it.isSentOff && it.isUserTeam && it.position == "FWD" }
            ?: finalPlayers.lastOrNull { !it.isSentOff && it.isUserTeam }

        return state.copy(
            phase = MatchPhase.KICKOFF_COUNTDOWN,
            previousActivePhase = nextPhase,
            phaseTimerSec = 1.0f,
            activeSetPiece = null,
            setPieceTimerSec = 0f,
            lastGoalBanner = null,
            varBanner = null,
            players = finalPlayers,
            controlledPlayerId = if (userKicksOff && kicker != null) kicker.id else (userActive?.id ?: state.controlledPlayerId),
            cameraX = 0.50f,
            cameraY = 0.50f,
            ball = BallState(
                x = 0.50f,
                y = 0.50f,
                carrierId = if (!userKicksOff) kicker?.id else null,
                lastTouchUserTeam = userKicksOff,
                pickupLockTimer = 0.25f,
            ),
            isChargingShot = false,
            shotCharge = 0f,
        )
    }
}
