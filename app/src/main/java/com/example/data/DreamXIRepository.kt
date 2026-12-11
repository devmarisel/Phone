package com.example.data

import com.example.engine.FormationLayout
import kotlin.random.Random
import kotlinx.coroutines.flow.Flow

data class MatchCompletionSummary(
    val coinsEarned: Int,
    val creditsEarned: Int = 15,
    val promoted: Boolean = false,
    val wonTitle: Boolean = false,
    val seasonEnded: Boolean = false,
    val newDivision: Int = 1,
    val headline: String = "Match Complete",
)

class DreamXIRepository(private val dao: DreamXIDao) {
    val clubFlow: Flow<ClubEntity?> = dao.observeClub()
    val ownedPlayersFlow: Flow<List<PlayerEntity>> = dao.observeOwnedPlayers()
    val marketPlayersFlow: Flow<List<PlayerEntity>> = dao.observeMarketPlayers()
    val recentMatchesFlow: Flow<List<MatchHistoryEntity>> = dao.observeRecentMatches()
    val missionsFlow: Flow<List<MissionEntity>> = dao.observeMissions()
    val newsFlow: Flow<List<NewsItemEntity>> = dao.observeNews()
    val tournamentFlow: Flow<List<TournamentMatchEntity>> = dao.observeTournament()

    fun observeDivisionStandings(division: Int): Flow<List<LeagueTeamEntity>> =
        dao.observeDivisionStandings(division)

    suspend fun ensureSeeded() {
        val existingClub = dao.getClubOnce()
        val playerCount = dao.countPlayers()
        if (existingClub == null) {
            val club = SeedData.initialClub()
            dao.upsertClub(club)
            if (playerCount == 0) {
                dao.insertPlayers(SeedData.initialPlayers())
            }
            dao.insertLeagueTeams(SeedData.initialLeagueTeams(club.clubName, club.clubCode))
        } else if (playerCount == 0) {
            dao.insertPlayers(SeedData.initialPlayers())
        }
        if (dao.getMissionsOnce().isEmpty()) {
            dao.insertMissions(SeedData.initialMissions())
        }
        if (dao.countNews() == 0) {
            dao.insertNewsList(SeedData.initialNews())
        }
    }

    suspend fun updateClubIdentity(name: String, code: String, managerName: String? = null, stadiumName: String? = null): Result<Unit> {
        val cleanName = name.trim().take(22)
        val cleanCode = code.trim().uppercase().filter { it.isLetterOrDigit() }.take(3)
        if (cleanName.length < 2 || cleanCode.length < 2) {
            return Result.failure(IllegalArgumentException("Club name and 2-3 letter code are required."))
        }
        val club = dao.getClubOnce() ?: return Result.failure(IllegalStateException("Club missing"))
        dao.updateClub(
            club.copy(
                clubName = cleanName,
                clubCode = cleanCode,
                managerName = managerName?.trim()?.take(24)?.ifEmpty { club.managerName } ?: club.managerName,
                stadiumName = stadiumName?.trim()?.take(26)?.ifEmpty { club.stadiumName } ?: club.stadiumName,
            )
        )
        dao.syncUserClubIdentityInLeague(cleanName, cleanCode)
        return Result.success(Unit)
    }

    suspend fun updateClubKits(
        homePrimary: Long,
        awayPrimary: Long,
        thirdPrimary: Long,
        selectedKit: String,
        crestStyle: Int,
    ) {
        val club = dao.getClubOnce() ?: return
        dao.updateClub(
            club.copy(
                homeKitPrimaryHex = homePrimary,
                awayKitPrimaryHex = awayPrimary,
                thirdKitPrimaryHex = thirdPrimary,
                selectedKit = selectedKit,
                crestStyle = crestStyle,
            )
        )
    }

    suspend fun updateMatchSettings(difficulty: String, halfSeconds: Int) {
        val club = dao.getClubOnce() ?: return
        dao.updateClub(club.copy(difficulty = difficulty, halfSeconds = halfSeconds))
    }

    suspend fun updateAudioGraphicsSettings(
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
        val club = dao.getClubOnce() ?: return
        dao.updateClub(
            club.copy(
                graphicsPreset = graphicsPreset,
                targetFps = targetFps,
                cameraMode = cameraMode,
                shadowsEnabled = shadowsEnabled,
                crowdQuality = crowdQuality,
                musicVolume = musicVolume,
                sfxVolume = sfxVolume,
                commentaryEnabled = commentaryEnabled,
                controlLayout = controlLayout,
                joystickSensitivity = joystickSensitivity,
            )
        )
    }

    suspend fun setFormation(formation: String) {
        if (formation !in FormationLayout.supportedFormations) return
        val club = dao.getClubOnce() ?: return
        dao.updateClub(club.copy(formation = formation))
    }

    suspend fun setTacticalMentality(mentality: String) {
        val club = dao.getClubOnce() ?: return
        dao.updateClub(club.copy(tacticalMentality = mentality))
    }

    suspend fun assignRole(role: String, playerId: Int) {
        val club = dao.getClubOnce() ?: return
        val updated = when (role) {
            "CAPTAIN" -> club.copy(captainPlayerId = playerId)
            "PK" -> club.copy(penaltyPlayerId = playerId)
            "FK" -> club.copy(freeKickPlayerId = playerId)
            "CORNER" -> club.copy(cornerPlayerId = playerId)
            else -> club
        }
        dao.updateClub(updated)
    }

    suspend fun swapPlayers(firstPlayerId: Int, secondPlayerId: Int) {
        if (firstPlayerId == secondPlayerId) return
        val p1 = dao.getPlayerById(firstPlayerId) ?: return
        val p2 = dao.getPlayerById(secondPlayerId) ?: return
        if (!p1.isOwned || !p2.isOwned) return

        val updated1 = p1.copy(isStarter = p2.isStarter, slotIndex = p2.slotIndex)
        val updated2 = p2.copy(isStarter = p1.isStarter, slotIndex = p1.slotIndex)
        dao.updatePlayers(listOf(updated1, updated2))
    }

    suspend fun trainPlayer(playerId: Int): Result<PlayerEntity> {
        val club = dao.getClubOnce() ?: return Result.failure(IllegalStateException("Club missing"))
        val player = dao.getPlayerById(playerId) ?: return Result.failure(IllegalStateException("Player missing"))
        if (!player.isOwned) return Result.failure(IllegalStateException("Player not in squad"))
        if (player.ovr >= 97) return Result.failure(IllegalStateException("${player.name} is already at max OVR (97)"))
        val facilityDiscount = (1f - (club.trainingLevel - 1) * 0.06f).coerceAtLeast(0.70f)
        val cost = (player.trainingCost * facilityDiscount).toInt()
        if (club.coins < cost) return Result.failure(IllegalStateException("Need $cost coins to train ${player.name}"))

        val upgraded = player.copy(
            ovr = (player.ovr + 1).coerceAtMost(97),
            pace = (player.pace + 1).coerceAtMost(99),
            shooting = (player.shooting + if (player.position == "FWD" || player.position == "MID") 2 else 1).coerceAtMost(99),
            finishing = (player.finishing + 1).coerceAtMost(99),
            passing = (player.passing + 1).coerceAtMost(99),
            defending = (player.defending + if (player.position == "DEF" || player.position == "GK") 2 else 1).coerceAtMost(99),
            stamina = (player.stamina + 1).coerceAtMost(99),
            fitness = 100,
            morale = (player.morale + 3).coerceAtMost(100),
            price = player.price + 110,
        )
        dao.updateClub(club.copy(coins = club.coins - cost, managerXp = club.managerXp + 30))
        dao.updatePlayer(upgraded)
        incrementMission("daily_train_1", 1)
        return Result.success(upgraded)
    }

    suspend fun completeTrainingDrill(drillName: String, scoreAchieved: Int): Result<String> {
        val club = dao.getClubOnce() ?: return Result.failure(IllegalStateException("Club missing"))
        val owned = dao.getOwnedPlayersOnce()
        val target = owned.filter { it.isStarter }.randomOrNull() ?: owned.firstOrNull()
            ?: return Result.failure(IllegalStateException("No players"))
        val bonusCoins = 120 + scoreAchieved * 25 + club.trainingLevel * 20
        val bonusCredits = 10
        val boosted = target.copy(
            fitness = (target.fitness + 5).coerceAtMost(100),
            morale = (target.morale + 5).coerceAtMost(100),
            shooting = if (drillName.contains("Shoot", true) || drillName.contains("Penalty", true)) (target.shooting + 1).coerceAtMost(99) else target.shooting,
            passing = if (drillName.contains("Pass", true)) (target.passing + 1).coerceAtMost(99) else target.passing,
            defending = if (drillName.contains("Defend", true)) (target.defending + 1).coerceAtMost(99) else target.defending,
        )
        dao.updatePlayer(boosted)
        dao.updateClub(club.copy(coins = club.coins + bonusCoins, credits = club.credits + bonusCredits, managerXp = club.managerXp + 40))
        incrementMission("daily_train_1", 1)
        return Result.success("$drillName complete! +$bonusCoins Coins, +$bonusCredits Credits & ${boosted.name} boosted!")
    }

    suspend fun renewContract(playerId: Int): Result<PlayerEntity> {
        val club = dao.getClubOnce() ?: return Result.failure(IllegalStateException("Club missing"))
        val player = dao.getPlayerById(playerId) ?: return Result.failure(IllegalStateException("Player missing"))
        val cost = (player.salary * 0.8f).toInt().coerceAtLeast(90)
        if (club.coins < cost) return Result.failure(IllegalStateException("Need $cost coins to renew contract"))
        val renewed = player.copy(contractMatches = player.contractMatches + 15, morale = (player.morale + 6).coerceAtMost(100))
        dao.updateClub(club.copy(coins = club.coins - cost))
        dao.updatePlayer(renewed)
        return Result.success(renewed)
    }

    suspend fun recoverSquadFitness(): Result<String> {
        val club = dao.getClubOnce() ?: return Result.failure(IllegalStateException("Club missing"))
        val cost = (180 - (club.medicalLevel - 1) * 25).coerceAtLeast(60)
        if (club.coins < cost) return Result.failure(IllegalStateException("Need $cost coins for Medical Recovery"))
        val owned = dao.getOwnedPlayersOnce().map { it.copy(fitness = 100, form = (it.form + 1).coerceAtMost(5)) }
        dao.updateClub(club.copy(coins = club.coins - cost))
        dao.updatePlayers(owned)
        return Result.success("Medical team restored all players to 100% fitness!")
    }

    suspend fun signPlayer(playerId: Int): Result<PlayerEntity> {
        val club = dao.getClubOnce() ?: return Result.failure(IllegalStateException("Club missing"))
        val player = dao.getPlayerById(playerId) ?: return Result.failure(IllegalStateException("Player missing"))
        if (player.isOwned) return Result.failure(IllegalStateException("${player.name} is already in your club"))
        val scoutDiscount = (1f - (club.scoutingLevel - 1) * 0.05f).coerceAtLeast(0.75f)
        val finalFee = (player.price * scoutDiscount).toInt()
        if (club.coins < finalFee) {
            return Result.failure(IllegalStateException("Need $finalFee coins to sign ${player.name}"))
        }
        val owned = dao.getOwnedPlayersOnce()
        if (owned.size >= 26) {
            return Result.failure(IllegalStateException("Squad full (max 26). Release a reserve first."))
        }
        val signed = player.copy(isOwned = true, isStarter = false, slotIndex = -1, contractMatches = 20)
        dao.updateClub(club.copy(coins = club.coins - finalFee, reputation = (club.reputation + 2).coerceAtMost(99)))
        dao.updatePlayer(signed)
        dao.insertNews(
            NewsItemEntity(
                headline = "OFFICIAL: ${club.clubName} sign ${signed.name}!",
                summary = "${signed.ovr} OVR ${signed.position} joins for $finalFee Marisel Coins.",
                category = "TRANSFER",
            )
        )
        return Result.success(signed)
    }

    suspend fun sellPlayer(playerId: Int): Result<Int> {
        val club = dao.getClubOnce() ?: return Result.failure(IllegalStateException("Club missing"))
        val player = dao.getPlayerById(playerId) ?: return Result.failure(IllegalStateException("Player missing"))
        if (!player.isOwned) return Result.failure(IllegalStateException("Not owned"))
        if (player.isStarter) return Result.failure(IllegalStateException("Move player to bench before releasing"))
        val owned = dao.getOwnedPlayersOnce()
        if (owned.size <= 12) return Result.failure(IllegalStateException("Keep at least 12 players in your squad"))

        val refund = player.sellValue
        dao.updateClub(club.copy(coins = club.coins + refund))
        dao.updatePlayer(player.copy(isOwned = false, isStarter = false, slotIndex = -1))
        return Result.success(refund)
    }

    suspend fun openPlayerPack(tier: String): Result<PlayerEntity> {
        val club = dao.getClubOnce() ?: return Result.failure(IllegalStateException("Club missing"))
        val owned = dao.getOwnedPlayersOnce()
        if (owned.size >= 26) return Result.failure(IllegalStateException("Squad full (max 26). Release a reserve first."))
        val market = dao.getMarketPlayersOnce()
        if (market.isEmpty()) return Result.failure(IllegalStateException("All market superstars are already signed!"))

        val (coinCost, creditCost, minOvr) = when (tier) {
            "LEGEND" -> Triple(0, 120, 86)
            "ELITE" -> Triple(1400, 0, 80)
            else -> Triple(750, 0, 74)
        }
        if (club.coins < coinCost) return Result.failure(IllegalStateException("Need $coinCost Marisel Coins"))
        if (club.credits < creditCost) return Result.failure(IllegalStateException("Need $creditCost Football Credits"))

        val pool = market.filter { it.ovr >= minOvr }.ifEmpty { market }
        val pull = pool.random()
        val signed = pull.copy(isOwned = true, isStarter = false, slotIndex = -1, contractMatches = 25)
        dao.updateClub(club.copy(coins = club.coins - coinCost, credits = club.credits - creditCost))
        dao.updatePlayer(signed)
        dao.insertNews(
            NewsItemEntity(
                headline = "PACK PULL: ${signed.name} (${signed.ovr} OVR) joins ${club.clubCode}!",
                summary = "Unlocked from a $tier Agent Pack.",
                category = "TRANSFER",
            )
        )
        return Result.success(signed)
    }

    suspend fun upgradeFacility(type: String): Result<String> {
        val club = dao.getClubOnce() ?: return Result.failure(IllegalStateException("Club missing"))
        return when (type) {
            "STADIUM" -> {
                if (club.stadiumLevel >= 5) return Result.failure(IllegalStateException("Stadium is already at max Level 5"))
                val cost = club.stadiumUpgradeCost
                if (club.coins < cost) return Result.failure(IllegalStateException("Need $cost coins to expand Stadium"))
                val nextLvl = club.stadiumLevel + 1
                val nextCap = club.stadiumCapacity + 14000
                dao.updateClub(club.copy(coins = club.coins - cost, stadiumLevel = nextLvl, stadiumCapacity = nextCap, reputation = (club.reputation + 4).coerceAtMost(99)))
                dao.insertNews(NewsItemEntity(headline = "${club.stadiumName} Expanded to Level $nextLvl!", summary = "Capacity increased to %,d seats with upgraded floodlights.".format(nextCap), category = "CLUB"))
                Result.success("${club.stadiumName} upgraded to Level $nextLvl (%,d seats)!".format(nextCap))
            }
            "TRAINING" -> {
                if (club.trainingLevel >= 5) return Result.failure(IllegalStateException("Training Center already Level 5"))
                val cost = club.trainingUpgradeCost
                if (club.coins < cost) return Result.failure(IllegalStateException("Need $cost coins"))
                val next = club.trainingLevel + 1
                dao.updateClub(club.copy(coins = club.coins - cost, trainingLevel = next))
                Result.success("Training Complex upgraded to Level $next (cheaper player upgrades)!")
            }
            "ACADEMY" -> {
                if (club.academyLevel >= 5) return Result.failure(IllegalStateException("Youth Academy already Level 5"))
                val cost = club.academyUpgradeCost
                if (club.coins < cost) return Result.failure(IllegalStateException("Need $cost coins"))
                val next = club.academyLevel + 1
                dao.updateClub(club.copy(coins = club.coins - cost, academyLevel = next))
                Result.success("Youth Academy upgraded to Level $next!")
            }
            "MEDICAL" -> {
                if (club.medicalLevel >= 5) return Result.failure(IllegalStateException("Medical Center already Level 5"))
                val cost = club.medicalUpgradeCost
                if (club.coins < cost) return Result.failure(IllegalStateException("Need $cost coins"))
                val next = club.medicalLevel + 1
                dao.updateClub(club.copy(coins = club.coins - cost, medicalLevel = next))
                Result.success("Medical Center upgraded to Level $next!")
            }
            "SCOUTING" -> {
                if (club.scoutingLevel >= 5) return Result.failure(IllegalStateException("Scouting Network already Level 5"))
                val cost = club.scoutingUpgradeCost
                if (club.coins < cost) return Result.failure(IllegalStateException("Need $cost coins"))
                val next = club.scoutingLevel + 1
                dao.updateClub(club.copy(coins = club.coins - cost, scoutingLevel = next))
                Result.success("Global Scouting upgraded to Level $next (5% transfer discount per level)!")
            }
            else -> Result.failure(IllegalArgumentException("Unknown facility"))
        }
    }

    suspend fun recruitYouthProspect(): Result<PlayerEntity> {
        val club = dao.getClubOnce() ?: return Result.failure(IllegalStateException("Club missing"))
        val owned = dao.getOwnedPlayersOnce()
        if (owned.size >= 26) return Result.failure(IllegalStateException("Squad full (max 26)."))
        val cost = 250
        if (club.coins < cost) return Result.failure(IllegalStateException("Need $cost coins to promote an Academy graduate"))
        val nextId = dao.maxPlayerId() + 1
        val prospect = SeedData.generateYouthProspect(nextId, club.academyLevel)
        dao.updateClub(club.copy(coins = club.coins - cost))
        dao.insertPlayers(listOf(prospect))
        dao.insertNews(
            NewsItemEntity(
                headline = "ACADEMY GRADUATE: ${prospect.name} (${prospect.age}yo) Promoted!",
                summary = "${prospect.ovr} OVR (${prospect.potential} POT) ${prospect.position} enters the first team.",
                category = "CLUB",
            )
        )
        return Result.success(prospect)
    }

    suspend fun claimDailyReward(): Result<String> {
        val club = dao.getClubOnce() ?: return Result.failure(IllegalStateException("Club missing"))
        val today = System.currentTimeMillis() / (1000L * 60L * 60L * 24L)
        if (club.lastDailyClaimDay >= today) {
            return Result.failure(IllegalStateException("Today's daily login reward has already been claimed!"))
        }
        val nextStreak = if (club.lastDailyClaimDay == today - 1) (club.dailyStreak % 7) + 1 else 1
        val bonusCoins = 250 + nextStreak * 75
        val bonusCredits = 20 + nextStreak * 5
        dao.updateClub(
            club.copy(
                coins = club.coins + bonusCoins,
                credits = club.credits + bonusCredits,
                dailyStreak = nextStreak,
                lastDailyClaimDay = today,
            )
        )
        return Result.success("Day $nextStreak Login Bonus: +$bonusCoins Coins & +$bonusCredits Credits!")
    }

    suspend fun claimMission(missionId: String): Result<String> {
        val club = dao.getClubOnce() ?: return Result.failure(IllegalStateException("Club missing"))
        val mission = dao.getMissionsOnce().firstOrNull { it.id == missionId }
            ?: return Result.failure(IllegalStateException("Mission not found"))
        if (!mission.isComplete || mission.isClaimed) {
            return Result.failure(IllegalStateException("Mission not ready to claim"))
        }
        dao.updateMission(mission.copy(isClaimed = true))
        dao.updateClub(
            club.copy(
                coins = club.coins + mission.rewardCoins,
                credits = club.credits + mission.rewardCredits,
                managerXp = club.managerXp + 50,
            )
        )
        return Result.success("Mission Claimed: +${mission.rewardCoins} Coins & +${mission.rewardCredits} Credits!")
    }

    private suspend fun incrementMission(id: String, delta: Int) {
        val m = dao.getMissionsOnce().firstOrNull { it.id == id } ?: return
        if (!m.isClaimed && m.progress < m.target) {
            dao.updateMission(m.copy(progress = (m.progress + delta).coerceAtMost(m.target)))
        }
    }

    suspend fun startCupTournament(cupName: String) {
        val pool = SeedData.quickMatchClubsAndNations().shuffled().take(3)
        val matches = listOf(
            TournamentMatchEntity(1, cupName, 1, pool[0].name, pool[0].shortCode, pool[0].primaryColorHex, (pool[0].attackRating + pool[0].defenseRating) / 2),
            TournamentMatchEntity(2, cupName, 2, pool[1].name, pool[1].shortCode, pool[1].primaryColorHex, (pool[1].attackRating + pool[1].defenseRating) / 2),
            TournamentMatchEntity(3, cupName, 3, pool[2].name, pool[2].shortCode, pool[2].primaryColorHex, (pool[2].attackRating + pool[2].defenseRating) / 2),
        )
        dao.clearTournament()
        dao.insertTournamentMatches(matches)
    }

    suspend fun recordFriendlyOrCupResult(
        opponent: LeagueTeamEntity,
        userGoals: Int,
        opponentGoals: Int,
        goalScorerPlayerIds: List<Int>,
        competitionName: String,
        tournamentMatchId: Int? = null,
    ): MatchCompletionSummary {
        val club = dao.getClubOnce() ?: return MatchCompletionSummary(0)
        val owned = dao.getOwnedPlayersOnce()
        val won = userGoals > opponentGoals
        val draw = userGoals == opponentGoals
        val matchCoins = (if (won) 260 else if (draw) 140 else 80) + userGoals * 30 + club.stadiumLevel * 25
        val credits = if (won) 25 else 10

        var wonCup = false
        if (tournamentMatchId != null) {
            val bracket = dao.getTournamentOnce()
            val updated = bracket.map {
                if (it.id == tournamentMatchId) it.copy(userScore = userGoals, oppScore = opponentGoals, isCompleted = true) else it
            }
            dao.insertTournamentMatches(updated)
            if (tournamentMatchId == 3 && won) {
                wonCup = true
            }
        }

        val cupBonusCoins = if (wonCup) 1000 else 0
        val cupBonusCredits = if (wonCup) 80 else 0

        dao.insertMatchHistory(
            MatchHistoryEntity(
                division = club.division,
                seasonNumber = club.seasonNumber,
                matchday = club.matchday,
                opponentName = opponent.name,
                opponentCode = opponent.shortCode,
                userGoals = userGoals,
                opponentGoals = opponentGoals,
                coinsEarned = matchCoins + cupBonusCoins,
                scorersSummary = if (goalScorerPlayerIds.isEmpty()) "$competitionName Match" else "${userGoals}G scored",
                competitionName = competitionName,
            )
        )

        val updatedPlayers = owned.map { p ->
            val g = goalScorerPlayerIds.count { it == p.id }
            p.copy(
                goalsScored = p.goalsScored + g,
                fitness = (p.fitness - if (p.isStarter) 6 else 0).coerceAtLeast(50),
                contractMatches = (p.contractMatches - if (p.isStarter) 1 else 0).coerceAtLeast(1),
            )
        }
        dao.updatePlayers(updatedPlayers)

        val newTrophies = club.trophies + if (wonCup) 1 else 0
        dao.updateClub(
            club.copy(
                coins = club.coins + matchCoins + cupBonusCoins,
                credits = club.credits + credits + cupBonusCredits,
                trophies = newTrophies,
                careerGoals = club.careerGoals + userGoals,
                matchesPlayed = club.matchesPlayed + 1,
                matchesWon = club.matchesWon + if (won) 1 else 0,
                matchesDrawn = club.matchesDrawn + if (draw) 1 else 0,
                matchesLost = club.matchesLost + if (!won && !draw) 1 else 0,
                managerXp = club.managerXp + if (won) 60 else 25,
                managerLevel = 1 + (club.managerXp + 60) / 250,
            )
        )

        incrementMission("daily_play_1", 1)
        if (userGoals > 0) incrementMission("daily_score_3", userGoals)
        if (won) incrementMission("career_win_5", 1)
        if (opponentGoals == 0) incrementMission("event_clean_sheet", 1)

        return MatchCompletionSummary(
            coinsEarned = matchCoins + cupBonusCoins,
            creditsEarned = credits + cupBonusCredits,
            wonTitle = wonCup,
            headline = if (wonCup) "$competitionName CHAMPIONS!" else "$competitionName Complete",
        )
    }

    suspend fun getNextOpponent(division: Int, matchday: Int): LeagueTeamEntity? {
        val teams = dao.getDivisionTeamsOnce(division)
        val opponents = teams.filter { !it.isUserTeam }
        if (opponents.isEmpty()) return null
        val index = (matchday - 1).coerceIn(0, opponents.lastIndex)
        return opponents[index]
    }

    suspend fun recordMatchResult(
        opponent: LeagueTeamEntity,
        userGoals: Int,
        opponentGoals: Int,
        goalScorerPlayerIds: List<Int>,
        forfeited: Boolean = false,
    ): MatchCompletionSummary {
        val club = dao.getClubOnce() ?: return MatchCompletionSummary(0, 0, false, false, false, 1)
        val ownedPlayers = dao.getOwnedPlayersOnce()

        val goalCounts = goalScorerPlayerIds.groupingBy { it }.eachCount()
        val updatedPlayers = ownedPlayers.map { player ->
            val count = goalCounts[player.id] ?: 0
            player.copy(
                goalsScored = player.goalsScored + count,
                fitness = (player.fitness - if (player.isStarter) 6 else 0).coerceAtLeast(50),
                contractMatches = (player.contractMatches - if (player.isStarter) 1 else 0).coerceAtLeast(1),
            )
        }
        dao.updatePlayers(updatedPlayers)

        val scorersSummary = if (goalScorerPlayerIds.isEmpty()) {
            if (userGoals == 0) "No goals scored" else "${club.clubCode} ($userGoals)"
        } else {
            val namesById = ownedPlayers.associateBy({ it.id }, { it.name })
            goalCounts.entries.joinToString(", ") { (id, cnt) ->
                val n = namesById[id] ?: "Player"
                if (cnt > 1) "$n x$cnt" else n
            }
        }

        val stadiumGateBonus = (club.stadiumLevel - 1) * 35
        val matchCoins = if (forfeited) {
            25
        } else {
            val resultBonus = when {
                userGoals > opponentGoals -> 220 + (club.division * 40)
                userGoals == opponentGoals -> 120 + (club.division * 20)
                else -> 70 + (club.division * 10)
            }
            val goalBonus = userGoals * 35
            val cleanSheetBonus = if (opponentGoals == 0) 65 else 0
            resultBonus + goalBonus + cleanSheetBonus + stadiumGateBonus
        }
        val matchCredits = if (!forfeited && userGoals > opponentGoals) 20 else 8

        val divTeams = dao.getDivisionTeamsOnce(club.division).toMutableList()
        val updatedTeams = mutableListOf<LeagueTeamEntity>()

        val userTeam = divTeams.firstOrNull { it.isUserTeam }
        val oppTeam = divTeams.firstOrNull { it.id == opponent.id }
        if (userTeam != null && oppTeam != null) {
            updatedTeams += applyResult(userTeam, userGoals, opponentGoals)
            updatedTeams += applyResult(oppTeam, opponentGoals, userGoals)
        }

        val remainingAi = divTeams.filter { !it.isUserTeam && it.id != opponent.id }
        val rng = Random(System.currentTimeMillis())
        for (i in 0 until remainingAi.size step 2) {
            if (i + 1 < remainingAi.size) {
                val home = remainingAi[i]
                val away = remainingAi[i + 1]
                val homeExpected = ((home.attackRating - away.defenseRating) / 14.0 + 1.15).coerceIn(0.4, 2.8)
                val awayExpected = ((away.attackRating - home.defenseRating) / 14.0 + 1.0).coerceIn(0.3, 2.6)
                val hg = sampleGoals(homeExpected, rng)
                val ag = sampleGoals(awayExpected, rng)
                updatedTeams += applyResult(home, hg, ag)
                updatedTeams += applyResult(away, hg = ag, ag = hg)
            }
        }
        dao.updateLeagueTeams(updatedTeams)

        dao.insertMatchHistory(
            MatchHistoryEntity(
                division = club.division,
                seasonNumber = club.seasonNumber,
                matchday = club.matchday,
                opponentName = opponent.name,
                opponentCode = opponent.shortCode,
                userGoals = userGoals,
                opponentGoals = opponentGoals,
                coinsEarned = matchCoins,
                scorersSummary = scorersSummary,
                competitionName = FormationLayout.divisionLabel(club.division),
            )
        )

        val seasonEnded = club.matchday >= 7
        var promoted = false
        var wonTitle = false
        var nextDivision = club.division
        var nextMatchday = club.matchday + 1
        var nextSeason = club.seasonNumber
        var bonusSeasonCoins = 0
        var bonusSeasonCredits = 0
        var newTrophies = club.trophies

        if (seasonEnded) {
            val standings = dao.getDivisionTeamsOnce(club.division)
                .sortedWith(
                    compareByDescending<LeagueTeamEntity> { it.points }
                        .thenByDescending { it.goalDifference }
                        .thenByDescending { it.goalsFor }
                )
            val rank = standings.indexOfFirst { it.isUserTeam } + 1
            wonTitle = rank == 1
            promoted = rank <= 2 && club.division < 4
            if (wonTitle) {
                newTrophies += 1
                bonusSeasonCoins = 450 + club.division * 150
                bonusSeasonCredits = 60
                dao.insertNews(NewsItemEntity(headline = "CHAMPIONS! ${club.clubName} lift the ${FormationLayout.divisionLabel(club.division)} Trophy!", summary = "Season ${club.seasonNumber} title secured.", category = "MATCH"))
            } else if (promoted) {
                bonusSeasonCoins = 250 + club.division * 100
                bonusSeasonCredits = 35
            } else {
                bonusSeasonCoins = 120
                bonusSeasonCredits = 15
            }
            if (promoted) {
                nextDivision = (club.division + 1).coerceAtMost(4)
            }
            dao.resetDivisionTable(club.division)
            nextMatchday = 1
            nextSeason += 1
        }

        val won = !forfeited && userGoals > opponentGoals
        val draw = !forfeited && userGoals == opponentGoals
        val totalEarned = matchCoins + bonusSeasonCoins
        val totalCredits = matchCredits + bonusSeasonCredits
        val newXp = club.managerXp + if (won) 55 else if (draw) 30 else 15
        dao.updateClub(
            club.copy(
                coins = club.coins + totalEarned,
                credits = club.credits + totalCredits,
                division = nextDivision,
                seasonNumber = nextSeason,
                matchday = nextMatchday,
                trophies = newTrophies,
                careerGoals = club.careerGoals + userGoals,
                matchesPlayed = club.matchesPlayed + 1,
                matchesWon = club.matchesWon + if (won) 1 else 0,
                matchesDrawn = club.matchesDrawn + if (draw) 1 else 0,
                matchesLost = club.matchesLost + if (!won && !draw) 1 else 0,
                managerXp = newXp,
                managerLevel = 1 + newXp / 250,
                boardConfidence = (club.boardConfidence + if (won) 3 else if (draw) 0 else -3).coerceIn(25, 100),
            )
        )

        if (!forfeited) {
            incrementMission("daily_play_1", 1)
            if (userGoals > 0) incrementMission("daily_score_3", userGoals)
            if (won) incrementMission("career_win_5", 1)
            if (opponentGoals == 0) incrementMission("event_clean_sheet", 1)
        }

        return MatchCompletionSummary(
            coinsEarned = totalEarned,
            creditsEarned = totalCredits,
            promoted = promoted,
            wonTitle = wonTitle,
            seasonEnded = seasonEnded,
            newDivision = nextDivision,
        )
    }

    private fun applyResult(team: LeagueTeamEntity, hg: Int, ag: Int): LeagueTeamEntity {
        val w = if (hg > ag) 1 else 0
        val d = if (hg == ag) 1 else 0
        val l = if (hg < ag) 1 else 0
        val pts = w * 3 + d
        return team.copy(
            played = team.played + 1,
            won = team.won + w,
            drawn = team.drawn + d,
            lost = team.lost + l,
            goalsFor = team.goalsFor + hg,
            goalsAgainst = team.goalsAgainst + ag,
            points = team.points + pts,
        )
    }

    private fun sampleGoals(expected: Double, rng: Random): Int {
        var goals = 0
        val p = (expected / 4.0).coerceIn(0.08, 0.65)
        repeat(4) {
            if (rng.nextDouble() < p) goals++
        }
        return goals.coerceAtMost(5)
    }
}
