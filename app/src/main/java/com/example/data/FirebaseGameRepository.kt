package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirebaseGameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    fun observeCloudProfile(userId: String): Flow<CloudClubProfile?> = flow {
        if (userId.isBlank()) return@flow
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { it.toObject(CloudClubProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.GET, path, userId) }
        )
    }

    fun observeClubRankings(): Flow<List<ClubRanking>> = flow {
        val uid = requireUserId()
        val path = "club_rankings"
        emitAll(
            db.collection("club_rankings")
                .whereEqualTo("isPublic", true)
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ClubRanking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<ClubRanking> { it.mpWins }
                                .thenByDescending { it.trophies }
                                .thenByDescending { it.teamOvr }
                        )
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeOpenMatchRooms(): Flow<List<MatchRoom>> = flow {
        val uid = requireUserId()
        val path = "match_rooms"
        emitAll(
            db.collection("match_rooms")
                .whereEqualTo("status", "WAITING")
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeMyMatchRooms(): Flow<List<MatchRoom>> = flow {
        val uid = requireUserId()
        val path = "match_rooms"
        emitAll(
            db.collection("match_rooms")
                .whereArrayContains("participantUids", uid)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeMatchRoom(roomId: String): Flow<MatchRoom?> = flow {
        val uid = requireUserId()
        val path = "match_rooms/$roomId"
        emitAll(
            db.collection("match_rooms").document(roomId)
                .snapshots()
                .map { it.toObject(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.GET, path, uid) }
        )
    }

    suspend fun syncClubAndRanking(
        club: ClubEntity,
        teamOvr: Int,
        addMpWin: Int = 0,
    ): Result<Unit> {
        var currentPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val safeName = club.clubName.trim().take(24).ifEmpty { "Marisel FC" }
            val safeCode = club.clubCode.trim().uppercase().take(3).ifEmpty { "MFC" }
            val clampedOvr = teamOvr.coerceIn(40, 99)

            val userRef = db.collection("users").document(uid)
            currentPath = userRef.path
            val existingUser = userRef.get().await()
            val existingMpWins = (existingUser.getLong("mpWins") ?: 0L).toInt()
            val totalMpWins = existingMpWins + addMpWin

            if (!existingUser.exists()) {
                val createPayload = mapOf(
                    "userId" to uid,
                    "clubName" to safeName,
                    "clubCode" to safeCode,
                    "coins" to club.coins.coerceIn(0, 10_000_000),
                    "division" to club.division.coerceIn(1, 4),
                    "seasonNumber" to club.seasonNumber.coerceIn(1, 9999),
                    "matchday" to club.matchday.coerceIn(1, 7),
                    "trophies" to club.trophies.coerceIn(0, 9999),
                    "careerGoals" to club.careerGoals.coerceIn(0, 1_000_000),
                    "mpWins" to totalMpWins,
                    "formation" to club.formation,
                    "teamOvr" to clampedOvr,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                userRef.set(createPayload).await()
            } else {
                val updatePayload = mapOf(
                    "clubName" to safeName,
                    "clubCode" to safeCode,
                    "coins" to club.coins.coerceIn(0, 10_000_000),
                    "division" to club.division.coerceIn(1, 4),
                    "seasonNumber" to club.seasonNumber.coerceIn(1, 9999),
                    "matchday" to club.matchday.coerceIn(1, 7),
                    "trophies" to club.trophies.coerceIn(0, 9999),
                    "careerGoals" to club.careerGoals.coerceIn(0, 1_000_000),
                    "mpWins" to totalMpWins,
                    "formation" to club.formation,
                    "teamOvr" to clampedOvr,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                userRef.update(updatePayload).await()
            }

            val rankRef = db.collection("club_rankings").document(uid)
            currentPath = rankRef.path
            val existingRank = rankRef.get().await()
            if (!existingRank.exists()) {
                rankRef.set(
                    mapOf(
                        "userId" to uid,
                        "clubName" to safeName,
                        "clubCode" to safeCode,
                        "division" to club.division.coerceIn(1, 4),
                        "teamOvr" to clampedOvr,
                        "trophies" to club.trophies.coerceIn(0, 9999),
                        "mpWins" to totalMpWins,
                        "careerGoals" to club.careerGoals.coerceIn(0, 1_000_000),
                        "isPublic" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                rankRef.update(
                    mapOf(
                        "clubName" to safeName,
                        "clubCode" to safeCode,
                        "division" to club.division.coerceIn(1, 4),
                        "teamOvr" to clampedOvr,
                        "trophies" to club.trophies.coerceIn(0, 9999),
                        "mpWins" to totalMpWins,
                        "careerGoals" to club.careerGoals.coerceIn(0, 1_000_000),
                        "isPublic" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun syncPlayerToCloud(player: PlayerEntity): Result<Unit> {
        var path = "users/unauthenticated/players"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("players").document("p_${player.id}")
            path = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "playerId" to player.id,
                        "name" to player.name.take(32),
                        "position" to player.position,
                        "ovr" to player.ovr.coerceIn(40, 99),
                        "isStarter" to player.isStarter,
                        "slotIndex" to player.slotIndex.coerceIn(-1, 10),
                        "goalsScored" to player.goalsScored.coerceAtLeast(0),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to player.name.take(32),
                        "position" to player.position,
                        "ovr" to player.ovr.coerceIn(40, 99),
                        "isStarter" to player.isStarter,
                        "slotIndex" to player.slotIndex.coerceIn(-1, 10),
                        "goalsScored" to player.goalsScored.coerceAtLeast(0),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createMatchRoom(club: ClubEntity, teamOvr: Int): Result<String> {
        var path = "match_rooms"
        return try {
            val uid = requireUserId()
            val roomId = "room_${System.currentTimeMillis()}_${Random.nextInt(100, 999)}"
            val roomCode = "MR" + Random.nextInt(1000, 9999)
            val docRef = db.collection("match_rooms").document(roomId)
            path = docRef.path

            val payload = mapOf(
                "roomCode" to roomCode,
                "hostUid" to uid,
                "hostClubName" to club.clubName.trim().take(24).ifEmpty { "Marisel FC" },
                "hostClubCode" to club.clubCode.trim().uppercase().take(3).ifEmpty { "MFC" },
                "hostTeamOvr" to teamOvr.coerceIn(40, 99),
                "hostScore" to 0,
                "guestScore" to 0,
                "status" to "WAITING",
                "participantUids" to listOf(uid),
                "ballX" to 0.5,
                "ballY" to 0.5,
                "hostPlayerX" to 0.5,
                "hostPlayerY" to 0.72,
                "guestPlayerX" to 0.5,
                "guestPlayerY" to 0.28,
                "matchMinute" to 0,
                "lastEvent" to "Lobby $roomCode open — waiting for opponent",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(roomId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinMatchRoom(room: MatchRoom, club: ClubEntity, teamOvr: Int): Result<String> {
        var path = "match_rooms/${room.id}"
        return try {
            val uid = requireUserId()
            require(room.id.isNotBlank()) { "Room ID is blank" }
            require(room.hostUid != uid) { "Cannot join your own lobby" }
            val docRef = db.collection("match_rooms").document(room.id)
            path = docRef.path
            val guestName = club.clubName.trim().take(24).ifEmpty { "Marisel FC" }
            val guestCode = club.clubCode.trim().uppercase().take(3).ifEmpty { "MFC" }

            docRef.update(
                mapOf(
                    "guestUid" to uid,
                    "guestClubName" to guestName,
                    "guestClubCode" to guestCode,
                    "guestTeamOvr" to teamOvr.coerceIn(40, 99),
                    "participantUids" to listOf(room.hostUid, uid),
                    "status" to "PLAYING",
                    "lastEvent" to "$guestName joined! Kick-off!",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(room.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinMatchRoomByCode(code: String, club: ClubEntity, teamOvr: Int): Result<String> {
        val cleanCode = code.trim().uppercase()
        if (cleanCode.length < 4) {
            return Result.failure(IllegalArgumentException("Enter a valid room code"))
        }
        return try {
            requireUserId()
            val snap = db.collection("match_rooms")
                .whereEqualTo("status", "WAITING")
                .limit(20)
                .get()
                .await()
            val rooms = snap.toObjects(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val match = rooms.firstOrNull { it.roomCode.equals(cleanCode, ignoreCase = true) }
                ?: return Result.failure(IllegalStateException("No open lobby found for code $cleanCode"))
            joinMatchRoom(match, club, teamOvr)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "match_rooms")
            Result.failure(e)
        }
    }

    suspend fun syncHostMatchFrame(
        roomId: String,
        hostScore: Int,
        guestScore: Int,
        ballX: Float,
        ballY: Float,
        hostPlayerX: Float,
        hostPlayerY: Float,
        guestPlayerX: Float,
        guestPlayerY: Float,
        matchMinute: Int,
        lastEvent: String,
        status: String,
        winnerUid: String?,
    ): Result<Unit> {
        val path = "match_rooms/$roomId"
        return try {
            requireUserId()
            val payload = mapOf(
                "hostScore" to hostScore.coerceIn(0, 50),
                "guestScore" to guestScore.coerceIn(0, 50),
                "ballX" to ballX.toDouble().coerceIn(0.0, 1.0),
                "ballY" to ballY.toDouble().coerceIn(0.0, 1.0),
                "hostPlayerX" to hostPlayerX.toDouble().coerceIn(0.0, 1.0),
                "hostPlayerY" to hostPlayerY.toDouble().coerceIn(0.0, 1.0),
                "guestPlayerX" to guestPlayerX.toDouble().coerceIn(0.0, 1.0),
                "guestPlayerY" to guestPlayerY.toDouble().coerceIn(0.0, 1.0),
                "matchMinute" to matchMinute.coerceIn(0, 120),
                "lastEvent" to lastEvent.take(140),
                "status" to status,
                "winnerUid" to winnerUid,
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.collection("match_rooms").document(roomId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendGuestInput(
        roomId: String,
        guestPlayerX: Float,
        guestPlayerY: Float,
        joyX: Float,
        joyY: Float,
        actionTick: Long,
        actionType: String,
    ): Result<Unit> {
        val path = "match_rooms/$roomId"
        return try {
            requireUserId()
            val payload = mapOf(
                "guestPlayerX" to guestPlayerX.toDouble().coerceIn(0.0, 1.0),
                "guestPlayerY" to guestPlayerY.toDouble().coerceIn(0.0, 1.0),
                "guestJoyX" to joyX.toDouble().coerceIn(-1.0, 1.0),
                "guestJoyY" to joyY.toDouble().coerceIn(-1.0, 1.0),
                "guestActionTick" to actionTick.coerceAtLeast(0L),
                "guestActionType" to actionType,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("match_rooms").document(roomId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun finishOrCancelRoom(
        roomId: String,
        winnerUid: String?,
        lastEvent: String,
    ): Result<Unit> {
        val path = "match_rooms/$roomId"
        return try {
            requireUserId()
            val payload = mapOf(
                "status" to "FINISHED",
                "winnerUid" to winnerUid,
                "lastEvent" to lastEvent.take(140),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.collection("match_rooms").document(roomId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun logFlowError(error: Throwable, op: OperationType, path: String, expectedUid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }
}
