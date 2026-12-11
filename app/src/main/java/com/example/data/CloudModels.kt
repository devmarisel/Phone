package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class CloudClubProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clubName: String = "Marisel FC",
    val clubCode: String = "MFC",
    val coins: Long = 1500L,
    val division: Long = 1L,
    val seasonNumber: Long = 1L,
    val matchday: Long = 1L,
    val trophies: Long = 0L,
    val careerGoals: Long = 0L,
    val mpWins: Long = 0L,
    val formation: String = "4-3-3",
    val teamOvr: Long = 70L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudPlayer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playerId: Long = 0L,
    val name: String = "",
    val position: String = "MID",
    val ovr: Long = 68L,
    @get:PropertyName("isStarter") @PropertyName("isStarter")
    val isStarter: Boolean = false,
    val slotIndex: Long = -1L,
    val goalsScored: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ClubRanking(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clubName: String = "Marisel FC",
    val clubCode: String = "MFC",
    val division: Long = 1L,
    val teamOvr: Long = 70L,
    val trophies: Long = 0L,
    val mpWins: Long = 0L,
    val careerGoals: Long = 0L,
    @get:PropertyName("isPublic") @PropertyName("isPublic")
    val isPublic: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MatchRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostUid: String = "",
    val hostClubName: String = "",
    val hostClubCode: String = "",
    val hostTeamOvr: Long = 70L,
    val hostScore: Long = 0L,
    val guestUid: String? = null,
    val guestClubName: String? = null,
    val guestClubCode: String? = null,
    val guestTeamOvr: Long? = null,
    val guestScore: Long = 0L,
    val status: String = "WAITING",
    val participantUids: List<String> = emptyList(),
    val ballX: Double = 0.5,
    val ballY: Double = 0.5,
    val hostPlayerX: Double = 0.5,
    val hostPlayerY: Double = 0.7,
    val guestPlayerX: Double = 0.5,
    val guestPlayerY: Double = 0.3,
    val guestJoyX: Double = 0.0,
    val guestJoyY: Double = 0.0,
    val guestActionTick: Long = 0L,
    val guestActionType: String = "NONE",
    val matchMinute: Long = 0L,
    val lastEvent: String = "Waiting for opponent...",
    val winnerUid: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
