package com.example.engine

import com.example.data.PlayerEntity

enum class MatchPhase {
    LINEUP_INTRO,
    KICKOFF_COUNTDOWN,
    FIRST_HALF,
    HALFTIME,
    SECOND_HALF,
    EXTRA_TIME_FIRST,
    EXTRA_TIME_SECOND,
    PENALTY_SHOOTOUT,
    GOAL_CELEBRATION,
    VAR_REVIEW,
    PAUSED,
    FULL_TIME,
}

enum class SetPieceType(val label: String) {
    CORNER_KICK("CORNER KICK"),
    GOAL_KICK("GOAL KICK"),
    THROW_IN("THROW-IN"),
    FREE_KICK("FREE KICK"),
}

enum class TrainingDrillType(
    val title: String,
    val description: String,
    val boostLabel: String,
) {
    SHOOTING_FINISHING("Shooting & Finishing", "Beat the keeper in live 1v1 attacking drills", "BOOST SHO +1"),
    FREE_KICK_CURL("Free-Kick Curl Drill", "Bend set pieces around the 4-man wall", "BOOST SHO +1"),
    PENALTY_LAB("Penalty Shootout Lab", "Aim & power 5 spot kicks past a diving GK", "BOOST SHO +1"),
    PASSING_TIKI_TAKA("Passing & Tiki-Taka", "Thread passes past defenders and finish", "BOOST PAS +1"),
    DEFENSIVE_TACKLING("Defensive Tackling", "Time clean tackles to stop 5 counter-attacks", "BOOST DEF +1"),
    GOALKEEPING_FITNESS("High-Press Conditioning", "Win the ball high and counter at full pace", "BOOST FIT +5%"),
}

enum class TacticalMentality(val label: String, val pushDelta: Float, val pressScale: Float) {
    DEFENSIVE("Park the Bus", 0.08f, 0.75f),
    BALANCED("Balanced", 0.0f, 1.0f),
    ATTACKING("All-Out Attack", -0.10f, 1.15f),
    HIGH_PRESS("Gegenpress", -0.06f, 1.30f),
}

enum class MatchWeather(val label: String) {
    NIGHT_FLOODLIGHT("Floodlit Night"),
    DAYLIGHT("Crisp Daylight"),
    RAIN("Matchday Rain"),
}

enum class MatchCameraMode(val label: String) {
    BROADCAST_3D("Wide Broadcast"),
    TACTICAL_TOP("Tactical Full"),
}

enum class MatchModeType(val label: String) {
    CAREER("Dream Career"),
    QUICK_MATCH("Quick Match"),
    TOURNAMENT("Cup Knockout"),
    TRAINING_DRILL("Training Pitch"),
    EVENT_CHALLENGE("Live Event"),
}

data class ReplayPlayerSnapshot(
    val id: Int,
    val x: Float,
    val y: Float,
    val isUserTeam: Boolean,
    val isGk: Boolean,
    val jerseyNumber: Int,
    val dirX: Float = 0f,
    val dirY: Float = -1f,
    val stridePhase: Float = 0f,
    val diveTimer: Float = 0f,
    val diveDirX: Float = 0f,
)

data class ReplayFrame(
    val minute: Int,
    val ballX: Float,
    val ballY: Float,
    val ballZ: Float,
    val players: List<ReplayPlayerSnapshot>,
    val eventTag: String = "",
)

data class PitchPlayer(
    val id: Int,
    val name: String,
    val position: String, // GK, DEF, MID, FWD
    val jerseyNumber: Int,
    val ovr: Int,
    val pace: Int,
    val shooting: Int,
    val passing: Int,
    val defending: Int,
    val staminaMax: Int,
    val currentStamina: Float, // 0f..100f
    val isUserTeam: Boolean,
    val slotIndex: Int,
    val homeX: Float,
    val homeY: Float,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val dirX: Float = 0f,
    val dirY: Float = if (isUserTeam) -1f else 1f,
    val tackleCooldown: Float = 0f,
    val stunTimer: Float = 0f,
    val skillTimer: Float = 0f,
    val kickTimer: Float = 0f,
    val slideTimer: Float = 0f,
    val diveTimer: Float = 0f,
    val diveDirX: Float = 0f,
    val stridePhase: Float = 0f,
    val skinToneIndex: Int = (id and 3),
    val hairToneIndex: Int = ((id shr 2) and 3),
    val yellowCards: Int = 0,
    val isSentOff: Boolean = false,
)

data class BallState(
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val z: Float = 0f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val vz: Float = 0f,
    val spinX: Float = 0f,
    val rollPhase: Float = 0f,
    val carrierId: Int? = null,
    val lastTouchUserTeam: Boolean = true,
    val lastTouchPlayerId: Int? = null,
    val pickupLockTimer: Float = 0f,
    val trail: List<Pair<Float, Float>> = emptyList(),
)

data class MatchStats(
    val userShots: Int = 0,
    val aiShots: Int = 0,
    val userShotsOnTarget: Int = 0,
    val aiShotsOnTarget: Int = 0,
    val userPasses: Int = 0,
    val userTackles: Int = 0,
    val userFouls: Int = 0,
    val aiFouls: Int = 0,
    val userYellowCards: Int = 0,
    val aiYellowCards: Int = 0,
    val userCorners: Int = 0,
    val aiCorners: Int = 0,
    val userOffsides: Int = 0,
    val userPossessionTicks: Int = 1,
    val aiPossessionTicks: Int = 1,
) {
    val userPossessionPercent: Int
        get() {
            val total = (userPossessionTicks + aiPossessionTicks).coerceAtLeast(1)
            return ((userPossessionTicks * 100f) / total).toInt().coerceIn(5, 95)
        }
}

data class MatchState(
    val phase: MatchPhase = MatchPhase.LINEUP_INTRO,
    val previousActivePhase: MatchPhase = MatchPhase.FIRST_HALF,
    val modeType: MatchModeType = MatchModeType.CAREER,
    val knockoutEnabled: Boolean = false,
    val weather: MatchWeather = MatchWeather.NIGHT_FLOODLIGHT,
    val tactics: TacticalMentality = TacticalMentality.BALANCED,
    val userClubName: String = "Marisel FC",
    val userClubCode: String = "MFC",
    val userKitPrimaryHex: Long = 0xFF00E676,
    val userKitSecondaryHex: Long = 0xFF0A1628,
    val opponentName: String = "Opponent",
    val opponentCode: String = "OPP",
    val opponentColorHex: Long = 0xFFEF4444,
    val opponentRating: Int = 70,
    val difficulty: String = "PRO",
    val halfDurationSec: Int = 45,
    val halfElapsedSec: Float = 0f,
    val addedTimeMinutes: Int = 2,
    val isSecondHalf: Boolean = false,
    val phaseTimerSec: Float = 1.6f,
    val userScore: Int = 0,
    val aiScore: Int = 0,
    val userPenalties: Int = 0,
    val aiPenalties: Int = 0,
    val penaltyRound: Int = 0,
    val penaltyKickingForUser: Boolean = true,
    val penaltyBallInFlight: Boolean = false,
    val penaltyAwaitTimer: Float = 0f,
    val penaltyAimX: Float = 0f, // -1f..1f inside goal frame
    val penaltyAimY: Float = 0.45f, // 0f low .. 1f top corner
    val activeSetPiece: SetPieceType? = null,
    val setPieceForUser: Boolean = true,
    val setPieceTimerSec: Float = 0f,
    val trainingDrill: TrainingDrillType? = null,
    val drillAttempt: Int = 1,
    val drillTotalAttempts: Int = 5,
    val drillScore: Int = 0,
    val cameraX: Float = 0.50f,
    val cameraY: Float = 0.50f,
    val players: List<PitchPlayer> = emptyList(),
    val benchPlayers: List<PlayerEntity> = emptyList(),
    val subsUsed: Int = 0,
    val controlledPlayerId: Int = -1,
    val ball: BallState = BallState(),
    val shotCharge: Float = 0f,
    val isChargingShot: Boolean = false,
    val commentary: String = "Welcome to tonight's clash under the floodlights!",
    val lastGoalBanner: String? = null,
    val varBanner: String? = null,
    val goalScorerIds: List<Int> = emptyList(),
    val netRippleTimer: Float = 0f,
    val netRippleTopGoal: Boolean = true,
    val stadiumLevel: Int = 1,
    val stats: MatchStats = MatchStats(),
    val replayFrames: List<ReplayFrame> = emptyList(),
    val goalHighlights: List<List<ReplayFrame>> = emptyList(),
    val highlightLabels: List<String> = emptyList(),
    val lastSfxTag: String? = null,
    val sfxNonce: Long = 0L,
) {
    val displayMinute: Int
        get() {
            val halfFrac = (halfElapsedSec / halfDurationSec.coerceAtLeast(15)).coerceIn(0f, 1f)
            return when (phase) {
                MatchPhase.EXTRA_TIME_FIRST -> 90 + (halfFrac * 15f).toInt().coerceIn(0, 15)
                MatchPhase.EXTRA_TIME_SECOND -> 105 + (halfFrac * 15f).toInt().coerceIn(0, 15)
                else -> if (!isSecondHalf) {
                    (halfFrac * 45f).toInt().coerceIn(0, 45)
                } else {
                    45 + (halfFrac * 45f).toInt().coerceIn(0, 45)
                }
            }
        }

    val userHasPossession: Boolean
        get() {
            val cid = ball.carrierId ?: return false
            return players.firstOrNull { it.id == cid }?.isUserTeam == true
        }
}
