package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DreamXIDao {
    @Query("SELECT * FROM club WHERE id = 1")
    fun observeClub(): Flow<ClubEntity?>

    @Query("SELECT * FROM club WHERE id = 1")
    suspend fun getClubOnce(): ClubEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClub(club: ClubEntity)

    @Update
    suspend fun updateClub(club: ClubEntity)

    @Query("SELECT * FROM players WHERE isOwned = 1 ORDER BY isStarter DESC, slotIndex ASC, ovr DESC")
    fun observeOwnedPlayers(): Flow<List<PlayerEntity>>

    @Query("SELECT * FROM players WHERE isOwned = 1 ORDER BY isStarter DESC, slotIndex ASC, ovr DESC")
    suspend fun getOwnedPlayersOnce(): List<PlayerEntity>

    @Query("SELECT * FROM players WHERE isOwned = 0 ORDER BY ovr DESC, price ASC")
    fun observeMarketPlayers(): Flow<List<PlayerEntity>>

    @Query("SELECT * FROM players WHERE isOwned = 0 ORDER BY ovr DESC, price ASC")
    suspend fun getMarketPlayersOnce(): List<PlayerEntity>

    @Query("SELECT * FROM players WHERE id = :playerId")
    suspend fun getPlayerById(playerId: Int): PlayerEntity?

    @Query("SELECT COALESCE(MAX(id), 100) FROM players")
    suspend fun maxPlayerId(): Int

    @Query("SELECT COUNT(*) FROM players")
    suspend fun countPlayers(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayers(players: List<PlayerEntity>)

    @Update
    suspend fun updatePlayer(player: PlayerEntity)

    @Update
    suspend fun updatePlayers(players: List<PlayerEntity>)

    @Query(
        "SELECT * FROM league_teams WHERE division = :division " +
            "ORDER BY points DESC, (goalsFor - goalsAgainst) DESC, goalsFor DESC, name ASC"
    )
    fun observeDivisionStandings(division: Int): Flow<List<LeagueTeamEntity>>

    @Query("SELECT * FROM league_teams WHERE division = :division ORDER BY id ASC")
    suspend fun getDivisionTeamsOnce(division: Int): List<LeagueTeamEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLeagueTeams(teams: List<LeagueTeamEntity>)

    @Update
    suspend fun updateLeagueTeams(teams: List<LeagueTeamEntity>)

    @Query("UPDATE league_teams SET played = 0, won = 0, drawn = 0, lost = 0, goalsFor = 0, goalsAgainst = 0, points = 0 WHERE division = :division")
    suspend fun resetDivisionTable(division: Int)

    @Query("UPDATE league_teams SET name = :name, shortCode = :shortCode WHERE isUserTeam = 1")
    suspend fun syncUserClubIdentityInLeague(name: String, shortCode: String)

    @Query("SELECT * FROM match_history ORDER BY playedAtMillis DESC LIMIT 30")
    fun observeRecentMatches(): Flow<List<MatchHistoryEntity>>

    @Insert
    suspend fun insertMatchHistory(record: MatchHistoryEntity)

    // Missions
    @Query("SELECT * FROM missions ORDER BY isClaimed ASC, category ASC")
    fun observeMissions(): Flow<List<MissionEntity>>

    @Query("SELECT * FROM missions")
    suspend fun getMissionsOnce(): List<MissionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMissions(missions: List<MissionEntity>)

    @Update
    suspend fun updateMission(mission: MissionEntity)

    // News
    @Query("SELECT * FROM news_items ORDER BY createdAtMillis DESC LIMIT 25")
    fun observeNews(): Flow<List<NewsItemEntity>>

    @Query("SELECT COUNT(*) FROM news_items")
    suspend fun countNews(): Int

    @Insert
    suspend fun insertNews(item: NewsItemEntity)

    @Insert
    suspend fun insertNewsList(items: List<NewsItemEntity>)

    // Tournaments
    @Query("SELECT * FROM tournament_state ORDER BY roundIndex ASC")
    fun observeTournament(): Flow<List<TournamentMatchEntity>>

    @Query("SELECT * FROM tournament_state ORDER BY roundIndex ASC")
    suspend fun getTournamentOnce(): List<TournamentMatchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTournamentMatches(matches: List<TournamentMatchEntity>)

    @Query("DELETE FROM tournament_state")
    suspend fun clearTournament()
}
