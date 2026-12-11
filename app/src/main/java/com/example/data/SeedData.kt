package com.example.data

import kotlin.random.Random

object SeedData {
    fun initialClub(): ClubEntity = ClubEntity(
        id = 1,
        clubName = "Marisel FC",
        clubCode = "MFC",
        coins = 2000,
        credits = 150,
        division = 1,
        seasonNumber = 1,
        matchday = 1,
        trophies = 0,
        careerGoals = 0,
        formation = "4-3-3",
        difficulty = "PRO",
        halfSeconds = 45,
    )

    fun initialPlayers(): List<PlayerEntity> = listOf(
        // === STARTER XI (Slots 0..10 in 4-3-3) ===
        PlayerEntity(1, "L. Morales", "ESP", "GK", 1, 69, 54, 42, 66, 70, 76, 480, isOwned = true, isStarter = true, slotIndex = 0, age = 27, heightCm = 189, preferredFoot = "Right", playStyle = "Sweeper Keeper", trait = "Long Thrower", rarity = "STANDARD"),
        PlayerEntity(2, "T. Vance", "ENG", "DEF", 3, 67, 74, 52, 65, 68, 75, 420, isOwned = true, isStarter = true, slotIndex = 1, age = 22, heightCm = 178, preferredFoot = "Left", playStyle = "Attacking Fullback", trait = "Early Crosser", rarity = "STANDARD"),
        PlayerEntity(3, "R. Diallo", "FRA", "DEF", 4, 70, 66, 48, 62, 72, 74, 510, isOwned = true, isStarter = true, slotIndex = 2, age = 25, heightCm = 188, preferredFoot = "Right", playStyle = "Stopper", trait = "Aerial Fortress", rarity = "STANDARD"),
        PlayerEntity(4, "M. Lindholm", "DEN", "DEF", 5, 69, 64, 46, 64, 71, 76, 490, isOwned = true, isStarter = true, slotIndex = 3, age = 26, heightCm = 186, preferredFoot = "Left", playStyle = "Ball-Playing CB", trait = "Interceptor", rarity = "STANDARD"),
        PlayerEntity(5, "K. Tanaka", "JPN", "DEF", 2, 68, 76, 54, 67, 66, 78, 460, isOwned = true, isStarter = true, slotIndex = 4, age = 23, heightCm = 176, preferredFoot = "Right", playStyle = "Wingback", trait = "Relentless", rarity = "STANDARD"),
        PlayerEntity(6, "J. Reyes", "COL", "MID", 8, 71, 72, 65, 74, 61, 77, 560, isOwned = true, isStarter = true, slotIndex = 5, age = 24, heightCm = 179, preferredFoot = "Right", playStyle = "Deep-Lying Playmaker", trait = "Through Ball+", rarity = "RARE"),
        PlayerEntity(7, "D. Okafor", "NGA", "MID", 6, 70, 70, 62, 71, 70, 81, 530, isOwned = true, isStarter = true, slotIndex = 6, age = 23, heightCm = 183, preferredFoot = "Right", playStyle = "Box-to-Box", trait = "Engine", rarity = "STANDARD"),
        PlayerEntity(8, "A. Novak", "CRO", "MID", 10, 73, 71, 70, 76, 58, 76, 650, isOwned = true, isStarter = true, slotIndex = 7, age = 28, heightCm = 177, preferredFoot = "Left", playStyle = "Creative Playmaker", trait = "Dead Ball Specialist", rarity = "RARE"),
        PlayerEntity(9, "G. Costa", "BRA", "FWD", 11, 72, 81, 71, 68, 42, 75, 620, isOwned = true, isStarter = true, slotIndex = 8, age = 21, heightCm = 175, preferredFoot = "Left", playStyle = "Inverted Winger", trait = "Flair Dribbler", rarity = "RARE", skillMoves = 4),
        PlayerEntity(10, "M. Sterling", "ENG", "FWD", 9, 75, 78, 77, 66, 39, 74, 760, isOwned = true, isStarter = true, slotIndex = 9, age = 24, heightCm = 182, preferredFoot = "Right", playStyle = "Clinical Poacher", trait = "Finesse Shot", rarity = "RARE", weakFoot = 4),
        PlayerEntity(11, "H. Park", "KOR", "FWD", 7, 72, 82, 70, 69, 44, 79, 630, isOwned = true, isStarter = true, slotIndex = 10, age = 22, heightCm = 179, preferredFoot = "Right", playStyle = "Inside Forward", trait = "Speedster", rarity = "RARE"),

        // === BENCH (4 Subs) ===
        PlayerEntity(12, "B. Carter", "USA", "GK", 13, 65, 50, 38, 60, 66, 72, 340, isOwned = true, isStarter = false, slotIndex = -1, age = 25, heightCm = 191),
        PlayerEntity(13, "S. Pellegrini", "ITA", "DEF", 15, 67, 68, 50, 65, 68, 74, 410, isOwned = true, isStarter = false, slotIndex = -1, age = 21, heightCm = 184),
        PlayerEntity(14, "N. Moreau", "BEL", "MID", 14, 68, 73, 66, 70, 56, 75, 460, isOwned = true, isStarter = false, slotIndex = -1, age = 20, heightCm = 176),
        PlayerEntity(15, "C. Mendez", "MEX", "FWD", 19, 69, 77, 70, 62, 36, 73, 490, isOwned = true, isStarter = false, slotIndex = -1, age = 22, heightCm = 174),

        // === TRANSFER MARKET & COLLECTIBLE CARDS ===
        PlayerEntity(16, "E. Donnar", "ITA", "GK", 99, 86, 62, 46, 76, 87, 82, 1950, isOwned = false, isStarter = false, slotIndex = -1, age = 26, heightCm = 196, playStyle = "Shot Stopper", trait = "Penalty Saver", rarity = "ELITE"),
        PlayerEntity(17, "J. Oblakova", "SVN", "GK", 12, 83, 58, 44, 73, 84, 80, 1480, isOwned = false, isStarter = false, slotIndex = -1, age = 29, heightCm = 188, playStyle = "Defensive GK", trait = "1v1 Specialist", rarity = "SPECIAL"),
        PlayerEntity(18, "A. Alisson", "BRA", "GK", 22, 80, 60, 48, 78, 81, 79, 1180, isOwned = false, isStarter = false, slotIndex = -1, age = 28, heightCm = 191, playStyle = "Sweeper Keeper", trait = "Long Kicker", rarity = "SPECIAL"),
        PlayerEntity(19, "Y. Sommer", "SUI", "GK", 31, 77, 56, 42, 72, 78, 77, 880, isOwned = false, isStarter = false, slotIndex = -1, age = 30, heightCm = 183, rarity = "RARE"),

        PlayerEntity(20, "V. Van Dijk", "NED", "DEF", 4, 89, 79, 62, 78, 91, 85, 2350, isOwned = false, isStarter = false, slotIndex = -1, age = 29, heightCm = 193, playStyle = "Commanding CB", trait = "Aerial Fortress", rarity = "ELITE"),
        PlayerEntity(21, "A. Hakimi", "MAR", "DEF", 2, 86, 92, 73, 81, 80, 88, 2050, isOwned = false, isStarter = false, slotIndex = -1, age = 25, heightCm = 181, playStyle = "Attacking Wingback", trait = "Rapid Overlap", rarity = "ELITE"),
        PlayerEntity(22, "R. Dias", "POR", "DEF", 3, 85, 72, 54, 75, 88, 84, 1850, isOwned = false, isStarter = false, slotIndex = -1, age = 27, heightCm = 187, playStyle = "Leader CB", trait = "Slide Tackle+", rarity = "ELITE"),
        PlayerEntity(23, "T. Hernandez", "FRA", "DEF", 19, 84, 91, 72, 78, 79, 86, 1690, isOwned = false, isStarter = false, slotIndex = -1, age = 26, heightCm = 184, playStyle = "Wingback", trait = "Power Runner", rarity = "SPECIAL"),
        PlayerEntity(24, "A. Bastoni", "ITA", "DEF", 95, 81, 74, 56, 77, 83, 82, 1290, isOwned = false, isStarter = false, slotIndex = -1, age = 25, heightCm = 190, preferredFoot = "Left", rarity = "SPECIAL"),
        PlayerEntity(25, "J. Timber", "NED", "DEF", 12, 78, 80, 61, 74, 79, 83, 960, isOwned = false, isStarter = false, slotIndex = -1, age = 23, heightCm = 179, rarity = "SPECIAL"),

        PlayerEntity(26, "J. Belling", "ENG", "MID", 5, 90, 84, 86, 88, 79, 90, 2650, isOwned = false, isStarter = false, slotIndex = -1, age = 21, heightCm = 186, playStyle = "Box-to-Box", trait = "Clutch Finisher", rarity = "LEGEND", skillMoves = 4, weakFoot = 4),
        PlayerEntity(27, "K. De Bruyn", "BEL", "MID", 17, 89, 77, 87, 94, 65, 82, 2490, isOwned = false, isStarter = false, slotIndex = -1, age = 31, heightCm = 181, playStyle = "Orchestrator", trait = "Incisive Pass+", rarity = "ELITE", weakFoot = 5),
        PlayerEntity(28, "R. Rodri", "ESP", "MID", 16, 88, 72, 79, 89, 87, 88, 2380, isOwned = false, isStarter = false, slotIndex = -1, age = 27, heightCm = 191, playStyle = "Anchor Man", trait = "Long Shot Taker", rarity = "ELITE"),
        PlayerEntity(29, "P. Pedri", "ESP", "MID", 8, 85, 81, 74, 89, 71, 85, 1890, isOwned = false, isStarter = false, slotIndex = -1, age = 21, heightCm = 174, playStyle = "Creative Playmaker", trait = "Tiki-Taka", rarity = "ELITE", skillMoves = 4),
        PlayerEntity(30, "F. Valver", "URU", "MID", 15, 84, 87, 82, 83, 78, 91, 1740, isOwned = false, isStarter = false, slotIndex = -1, age = 25, heightCm = 182, playStyle = "Box-to-Box", trait = "Power Shot+", rarity = "SPECIAL"),
        PlayerEntity(31, "N. Barella", "ITA", "MID", 23, 82, 81, 76, 84, 77, 88, 1420, isOwned = false, isStarter = false, slotIndex = -1, age = 27, heightCm = 175, rarity = "SPECIAL"),
        PlayerEntity(32, "E. Camavinga", "FRA", "MID", 6, 79, 82, 69, 80, 78, 84, 1080, isOwned = false, isStarter = false, slotIndex = -1, age = 21, heightCm = 182, preferredFoot = "Left", rarity = "SPECIAL"),

        PlayerEntity(33, "K. Mbapp", "FRA", "FWD", 9, 92, 97, 91, 82, 38, 87, 3200, isOwned = false, isStarter = false, slotIndex = -1, age = 25, heightCm = 178, playStyle = "Goal Poacher", trait = "Quick Step+", rarity = "LEGEND", skillMoves = 5, weakFoot = 4),
        PlayerEntity(34, "E. Haal", "NOR", "FWD", 9, 91, 89, 94, 70, 45, 86, 3050, isOwned = false, isStarter = false, slotIndex = -1, age = 24, heightCm = 195, preferredFoot = "Left", playStyle = "Target Striker", trait = "Acrobatic Finisher", rarity = "LEGEND"),
        PlayerEntity(35, "V. Junior", "BRA", "FWD", 7, 90, 95, 84, 83, 35, 86, 2850, isOwned = false, isStarter = false, slotIndex = -1, age = 24, heightCm = 176, playStyle = "Prolific Winger", trait = "Trickster+", rarity = "LEGEND", skillMoves = 5),
        PlayerEntity(36, "L. Yamal", "ESP", "FWD", 19, 87, 90, 81, 86, 36, 82, 2290, isOwned = false, isStarter = false, slotIndex = -1, age = 18, heightCm = 180, preferredFoot = "Left", playStyle = "Wing Wizard", trait = "Technical Dribbler", rarity = "ELITE", potential = 96, skillMoves = 5),
        PlayerEntity(37, "B. Saka", "ENG", "FWD", 7, 86, 87, 83, 85, 58, 86, 2120, isOwned = false, isStarter = false, slotIndex = -1, age = 23, heightCm = 178, preferredFoot = "Left", playStyle = "Inverted Winger", trait = "Whipped Cross", rarity = "ELITE"),
        PlayerEntity(38, "L. Martinez", "ARG", "FWD", 10, 85, 84, 88, 76, 48, 84, 1950, isOwned = false, isStarter = false, slotIndex = -1, age = 26, heightCm = 174, playStyle = "Deep-Lying FWD", trait = "Clinical Finisher", rarity = "ELITE"),
        PlayerEntity(39, "V. Osim", "NGA", "FWD", 9, 83, 89, 84, 68, 42, 83, 1620, isOwned = false, isStarter = false, slotIndex = -1, age = 25, heightCm = 186, playStyle = "Goal Poacher", trait = "Power Header", rarity = "SPECIAL"),
        PlayerEntity(40, "R. Leao", "POR", "FWD", 10, 81, 91, 79, 77, 34, 80, 1340, isOwned = false, isStarter = false, slotIndex = -1, age = 25, heightCm = 188, rarity = "SPECIAL", skillMoves = 5),
        PlayerEntity(41, "J. Alvarez", "ARG", "FWD", 19, 80, 83, 81, 78, 52, 85, 1190, isOwned = false, isStarter = false, slotIndex = -1, age = 24, heightCm = 170, rarity = "SPECIAL"),
        PlayerEntity(42, "K. Mitoma", "JPN", "FWD", 22, 78, 88, 74, 77, 46, 82, 920, isOwned = false, isStarter = false, slotIndex = -1, age = 27, heightCm = 178, rarity = "SPECIAL", skillMoves = 4),

        // === MARISEL ICON LEGENDS & NATIONAL STARS ===
        PlayerEntity(43, "Z. Zidanov", "FRA", "MID", 10, 94, 83, 89, 95, 72, 86, 3600, isOwned = false, isStarter = false, slotIndex = -1, age = 29, heightCm = 185, playStyle = "Classic No. 10", trait = "First Touch+", rarity = "LEGEND", skillMoves = 5, weakFoot = 5),
        PlayerEntity(44, "R. Nazario", "BRA", "FWD", 9, 94, 96, 95, 81, 39, 84, 3800, isOwned = false, isStarter = false, slotIndex = -1, age = 24, heightCm = 183, playStyle = "Complete Striker", trait = "Speed Dribbler+", rarity = "LEGEND", skillMoves = 5, weakFoot = 5),
        PlayerEntity(45, "P. Maldino", "ITA", "DEF", 3, 93, 86, 56, 82, 96, 88, 3450, isOwned = false, isStarter = false, slotIndex = -1, age = 28, heightCm = 186, preferredFoot = "Left", playStyle = "Defensive Icon", trait = "Anticipate+", rarity = "LEGEND"),
        PlayerEntity(46, "M. Palmer", "ENG", "MID", 20, 84, 82, 85, 86, 52, 81, 1780, isOwned = false, isStarter = false, slotIndex = -1, age = 22, heightCm = 185, preferredFoot = "Left", playStyle = "Shadow Striker", trait = "Ice Cold PK", rarity = "SPECIAL"),
        PlayerEntity(47, "W. Salibo", "FRA", "DEF", 2, 86, 82, 50, 77, 88, 85, 2100, isOwned = false, isStarter = false, slotIndex = -1, age = 23, heightCm = 192, playStyle = "Sweeper CB", trait = "Intercept+", rarity = "ELITE"),
        PlayerEntity(48, "F. Wirtz", "GER", "MID", 10, 86, 84, 81, 88, 54, 83, 2150, isOwned = false, isStarter = false, slotIndex = -1, age = 21, heightCm = 177, playStyle = "Playmaker", trait = "Technical+", rarity = "ELITE", potential = 93),
    )

    fun initialLeagueTeams(userClubName: String, userClubCode: String): List<LeagueTeamEntity> {
        val divisions = listOf(
            Triple(1, "Academy & Div 3", listOf(
                TeamSeed("Oakfield FC", "OAK", 0xFF3B82F6, 64, 64),
                TeamSeed("Harbor City", "HAR", 0xFF06B6D4, 66, 65),
                TeamSeed("Redstone Rovers", "RED", 0xFFEF4444, 67, 66),
                TeamSeed("Cedar Athletic", "CED", 0xFF8B5CF6, 65, 67),
                TeamSeed("Northbridge Town", "NBT", 0xFFF97316, 68, 66),
                TeamSeed("Vanguard Stars", "VAN", 0xFF14B8A6, 69, 68),
                TeamSeed("Metro Albion", "MET", 0xFFEC4899, 70, 69),
            )),
            Triple(2, "Division 2", listOf(
                TeamSeed("Real Solis", "SOL", 0xFFF59E0B, 72, 71),
                TeamSeed("FC Nord", "NRD", 0xFF38BDF8, 73, 72),
                TeamSeed("Porto Verde", "PRV", 0xFF10B981, 74, 73),
                TeamSeed("Dynamo Crest", "DYN", 0xFFE11D48, 75, 73),
                TeamSeed("Olympia Nova", "OLY", 0xFF6366F1, 74, 75),
                TeamSeed("Bavaria Union", "BAV", 0xFFDC2626, 76, 75),
                TeamSeed("Valkyrie AC", "VLK", 0xFFA855F7, 77, 76),
            )),
            Triple(3, "Division 1", listOf(
                TeamSeed("Milano Nero", "MIL", 0xFF3B82F6, 78, 78),
                TeamSeed("Atletico Fuego", "ATF", 0xFFEF4444, 79, 80),
                TeamSeed("London Royal", "LON", 0xFF2563EB, 80, 79),
                TeamSeed("Paris Lumiere", "PAR", 0xFFEC4899, 82, 79),
                TeamSeed("Borusia Gold", "BOR", 0xFFEAB308, 81, 80),
                TeamSeed("Lisbon Eagles", "LIS", 0xFFF97316, 80, 81),
                TeamSeed("Catalan Blau", "CAT", 0xFF6366F1, 83, 82),
            )),
            Triple(4, "Elite Cup", listOf(
                TeamSeed("Madrid Blanca", "MAD", 0xFFE2E8F0, 87, 86),
                TeamSeed("Manchester Sky", "MNC", 0xFF38BDF8, 88, 86),
                TeamSeed("Munchen Kaiser", "MUN", 0xFFDC2626, 87, 85),
                TeamSeed("Liverpool Tide", "LIV", 0xFFE11D48, 86, 86),
                TeamSeed("Milano Rossoneri", "MLR", 0xFFB91C1C, 85, 85),
                TeamSeed("Paris Etoile", "PET", 0xFF8B5CF6, 88, 84),
                TeamSeed("Torino Zebra", "TOR", 0xFF94A3B8, 84, 87),
            )),
        )

        val result = mutableListOf<LeagueTeamEntity>()
        var nextId = 1
        for ((div, _, opponents) in divisions) {
            result += LeagueTeamEntity(
                id = nextId++,
                division = div,
                name = userClubName,
                shortCode = userClubCode,
                primaryColorHex = 0xFF00E676,
                attackRating = 72,
                defenseRating = 70,
                isUserTeam = true,
            )
            for (opp in opponents) {
                result += LeagueTeamEntity(
                    id = nextId++,
                    division = div,
                    name = opp.name,
                    shortCode = opp.code,
                    primaryColorHex = opp.colorHex,
                    attackRating = opp.atk,
                    defenseRating = opp.def,
                    isUserTeam = false,
                )
            }
        }
        return result
    }

    fun quickMatchClubsAndNations(): List<LeagueTeamEntity> = listOf(
        LeagueTeamEntity(901, 4, "Brazil National XI", "BRA", 0xFFFACC15, 88, 84, isUserTeam = false),
        LeagueTeamEntity(902, 4, "France National XI", "FRA", 0xFF2563EB, 89, 86, isUserTeam = false),
        LeagueTeamEntity(903, 4, "Argentina Albiceleste", "ARG", 0xFF38BDF8, 88, 85, isUserTeam = false),
        LeagueTeamEntity(904, 4, "Spain La Roja", "ESP", 0xFFEF4444, 87, 85, isUserTeam = false),
        LeagueTeamEntity(905, 4, "England Three Lions", "ENG", 0xFFE2E8F0, 86, 85, isUserTeam = false),
        LeagueTeamEntity(906, 4, "Nigeria Super Eagles", "NGA", 0xFF10B981, 83, 80, isUserTeam = false),
        LeagueTeamEntity(907, 4, "Japan Samurai Blue", "JPN", 0xFF3B82F6, 82, 81, isUserTeam = false),
        LeagueTeamEntity(908, 4, "Marisel All-Stars", "MAS", 0xFFA855F7, 90, 88, isUserTeam = false),
    )

    fun initialMissions(): List<MissionEntity> = listOf(
        MissionEntity("daily_play_1", "Matchday Starter", "Complete 1 match in any mode", "DAILY", 0, 1, 350, 20),
        MissionEntity("daily_score_3", "Goal Machine", "Score 3 goals in matches", "DAILY", 0, 3, 450, 30),
        MissionEntity("daily_train_1", "Training Ground", "Train a squad player +1 OVR", "DAILY", 0, 1, 300, 25),
        MissionEntity("career_win_5", "Rising Manager", "Win 5 matches in your career", "CAREER", 0, 5, 1200, 80),
        MissionEntity("event_clean_sheet", "Iron Defense", "Keep a clean sheet in a match", "EVENT", 0, 1, 600, 40),
    )

    fun initialNews(): List<NewsItemEntity> = listOf(
        NewsItemEntity(
            headline = "Marisel Football Season 1 Kicks Off!",
            summary = "The board expects a top-2 finish in Division 3. Upgrade your stadium and scout stars to dominate.",
            category = "CLUB",
        ),
        NewsItemEntity(
            headline = "Live Event: Elite Cup Blitz Open",
            summary = "Enter Tournaments and Events from the Match tab for bonus Football Credits and Legend packs.",
            category = "EVENT",
        ),
        NewsItemEntity(
            headline = "Youth Academy Scouting Report",
            summary = "Upgrade your Youth Academy in the Club tab to graduate high-potential 17-year-old prodigies.",
            category = "TRANSFER",
        ),
    )

    fun generateYouthProspect(nextId: Int, academyLevel: Int): PlayerEntity {
        val firstNames = listOf("L.", "K.", "M.", "T.", "S.", "D.", "J.", "R.", "E.", "A.")
        val lastNames = listOf("Silva", "Kouyate", "Diop", "Vargas", "Sato", "Moretti", "Keller", "Ndiaye", "Borges", "Adeyemi")
        val nations = listOf("BRA", "FRA", "NGA", "ESP", "ARG", "ENG", "JPN", "POR", "ITA", "GER")
        val positions = listOf("GK", "DEF", "MID", "FWD")
        val pos = positions[Random.nextInt(positions.size)]
        val baseOvr = (64 + academyLevel * 3 + Random.nextInt(0, 5)).coerceIn(64, 83)
        val pot = (baseOvr + 10 + Random.nextInt(2, 8)).coerceAtMost(95)
        return PlayerEntity(
            id = nextId,
            name = "${firstNames.random()} ${lastNames.random()}",
            nationality = nations.random(),
            position = pos,
            jerseyNumber = Random.nextInt(20, 49),
            ovr = baseOvr,
            pace = (baseOvr + Random.nextInt(0, 10)).coerceIn(55, 94),
            shooting = if (pos == "FWD") baseOvr + 4 else baseOvr - 4,
            passing = if (pos == "MID") baseOvr + 5 else baseOvr,
            defending = if (pos == "DEF" || pos == "GK") baseOvr + 4 else 45,
            stamina = 80,
            price = baseOvr * 14,
            isOwned = true,
            isStarter = false,
            slotIndex = -1,
            age = Random.nextInt(17, 20),
            potential = pot,
            playStyle = "Academy Wonderkid",
            trait = "High Potential",
            rarity = if (pot >= 88) "SPECIAL" else "RARE",
        )
    }

    private data class TeamSeed(
        val name: String,
        val code: String,
        val colorHex: Long,
        val atk: Int,
        val def: Int,
    )
}
