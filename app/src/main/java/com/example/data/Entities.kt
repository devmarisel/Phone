package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "club")
data class ClubEntity(
    @PrimaryKey val id: Int = 1,
    val clubName: String = "Marisel FC",
    val clubCode: String = "MFC",
    val coins: Int = 2000,
    val credits: Int = 150,
    val division: Int = 1, // 1=Div 3, 2=Div 2, 3=Div 1, 4=Elite Cup
    val seasonNumber: Int = 1,
    val matchday: Int = 1, // 1..7
    val trophies: Int = 0,
    val careerGoals: Int = 0,
    val formation: String = "4-3-3",
    val difficulty: String = "PRO",
    val halfSeconds: Int = 45,
    // Manager & Club Identity
    val managerName: String = "Coach Marisel",
    val managerLevel: Int = 1,
    val managerXp: Int = 120,
    val reputation: Int = 62,
    val boardConfidence: Int = 78,
    val crestStyle: Int = 0, // 0..3
    val homeKitPrimaryHex: Long = 0xFF00E676,
    val homeKitSecondaryHex: Long = 0xFF0A1628,
    val awayKitPrimaryHex: Long = 0xFF38BDF8,
    val thirdKitPrimaryHex: Long = 0xFFF59E0B,
    val selectedKit: String = "HOME",
    // Stadium & Facilities
    val stadiumName: String = "Marisel Arena",
    val stadiumLevel: Int = 1,
    val stadiumCapacity: Int = 18000,
    val trainingLevel: Int = 1,
    val academyLevel: Int = 1,
    val medicalLevel: Int = 1,
    val scoutingLevel: Int = 1,
    // Squad Roles & Tactics
    val captainPlayerId: Int = 8,
    val penaltyPlayerId: Int = 10,
    val freeKickPlayerId: Int = 8,
    val cornerPlayerId: Int = 6,
    val tacticalMentality: String = "BALANCED",
    // Progression & Stats
    val dailyStreak: Int = 1,
    val lastDailyClaimDay: Long = 0L,
    val matchesPlayed: Int = 0,
    val matchesWon: Int = 0,
    val matchesDrawn: Int = 0,
    val matchesLost: Int = 0,
    // Graphics, Audio & Controls Settings
    val graphicsPreset: String = "BALANCED", // LOW, BALANCED, HIGH
    val targetFps: Int = 60,
    val cameraMode: String = "BROADCAST_3D", // BROADCAST_3D, TACTICAL_TOP
    val shadowsEnabled: Boolean = true,
    val crowdQuality: String = "MEDIUM", // LOW, MEDIUM, HIGH
    val musicVolume: Float = 0.45f,
    val sfxVolume: Float = 0.85f,
    val commentaryEnabled: Boolean = true,
    val controlLayout: String = "STANDARD", // STANDARD, LEFTY, COMPACT
    val joystickSensitivity: Float = 1.0f,
    val languageCode: String = "EN",
) {
    val stadiumUpgradeCost: Int get() = stadiumLevel * 1200
    val trainingUpgradeCost: Int get() = trainingLevel * 850
    val academyUpgradeCost: Int get() = academyLevel * 900
    val medicalUpgradeCost: Int get() = medicalLevel * 750
    val scoutingUpgradeCost: Int get() = scoutingLevel * 800
}

@Entity(tableName = "players")
data class PlayerEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val nationality: String,
    val position: String, // GK, DEF, MID, FWD
    val jerseyNumber: Int,
    val ovr: Int,
    val pace: Int,
    val shooting: Int,
    val passing: Int,
    val defending: Int,
    val stamina: Int,
    val price: Int,
    val isOwned: Boolean,
    val isStarter: Boolean,
    val slotIndex: Int, // 0..10 if starter, -1 otherwise
    val goalsScored: Int = 0,
    val assists: Int = 0,
    // Deep AAA Player Attributes
    val age: Int = 24,
    val heightCm: Int = 181,
    val weightKg: Int = 76,
    val preferredFoot: String = "Right",
    val potential: Int = (ovr + 6).coerceAtMost(96),
    val finishing: Int = shooting,
    val shotPower: Int = (shooting + 2).coerceAtMost(99),
    val vision: Int = passing,
    val dribbling: Int = ((pace + passing) / 2).coerceIn(45, 99),
    val agility: Int = ((pace + 3).coerceAtMost(99)),
    val strength: Int = ((defending + 40) / 2).coerceIn(50, 96),
    val gkReflexes: Int = if (position == "GK") ovr + 2 else 28,
    val weakFoot: Int = 3,
    val skillMoves: Int = if (position == "GK") 1 else 3,
    val workRate: String = "H/M",
    val playStyle: String = when (position) {
        "GK" -> "Sweeper Keeper"
        "DEF" -> "Ball-Playing CB"
        "MID" -> "Box-to-Box"
        else -> "Clinical Poacher"
    },
    val trait: String = if (ovr >= 85) "Big Game Player" else "Team Engine",
    val rarity: String = when {
        ovr >= 90 -> "LEGEND"
        ovr >= 85 -> "ELITE"
        ovr >= 78 -> "SPECIAL"
        ovr >= 72 -> "RARE"
        else -> "STANDARD"
    },
    val form: Int = 4, // 1..5 arrows
    val fitness: Int = 96, // 0..100
    val morale: Int = 84, // 0..100
    val contractMatches: Int = 20,
    val salary: Int = (ovr * 3),
) {
    val trainingCost: Int
        get() = ((ovr * 7) - 220).coerceAtLeast(180)

    val sellValue: Int
        get() = (price * 0.6f).toInt().coerceAtLeast(180)
}

@Entity(tableName = "league_teams")
data class LeagueTeamEntity(
    @PrimaryKey val id: Int,
    val division: Int,
    val name: String,
    val shortCode: String,
    val primaryColorHex: Long,
    val attackRating: Int,
    val defenseRating: Int,
    val played: Int = 0,
    val won: Int = 0,
    val drawn: Int = 0,
    val lost: Int = 0,
    val goalsFor: Int = 0,
    val goalsAgainst: Int = 0,
    val points: Int = 0,
    val isUserTeam: Boolean = false,
) {
    val goalDifference: Int get() = goalsFor - goalsAgainst
}

@Entity(tableName = "match_history")
data class MatchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val division: Int,
    val seasonNumber: Int,
    val matchday: Int,
    val opponentName: String,
    val opponentCode: String,
    val userGoals: Int,
    val opponentGoals: Int,
    val coinsEarned: Int,
    val scorersSummary: String,
    val competitionName: String = "League",
    val playedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "missions")
data class MissionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val category: String, // DAILY, CAREER, EVENT
    val progress: Int,
    val target: Int,
    val rewardCoins: Int,
    val rewardCredits: Int,
    val isClaimed: Boolean = false,
) {
    val isComplete: Boolean get() = progress >= target
}

@Entity(tableName = "news_items")
data class NewsItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val headline: String,
    val summary: String,
    val category: String, // TRANSFER, MATCH, CLUB, EVENT
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "tournament_state")
data class TournamentMatchEntity(
    @PrimaryKey val id: Int,
    val cupName: String,
    val roundIndex: Int, // 1=QF, 2=SF, 3=FINAL
    val opponentName: String,
    val opponentCode: String,
    val opponentColorHex: Long,
    val opponentOvr: Int,
    val userScore: Int = -1,
    val oppScore: Int = -1,
    val isCompleted: Boolean = false,
)
