package com.example.data

import com.example.game.LudoEngine
import com.example.model.GameRoom
import com.example.model.GameVariant
import com.example.model.LeaderboardEntry
import com.example.model.RoomPlayer
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LudoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileExists(displayNameHint: String): Result<UserProfile> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(id = uid, userId = uid)
                return Result.success(existing)
            }
            val safeName = displayNameHint.trim().ifBlank { "Player" }.take(24)
            val payload = mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "avatarId" to 0,
                "coins" to 2500L,
                "gems" to 30L,
                "xp" to 0L,
                "level" to 1,
                "gamesPlayed" to 0,
                "wins" to 0,
                "captures" to 0,
                "sixesRolled" to 0,
                "snakesWins" to 0,
                "currentStreak" to 0,
                "bestStreak" to 0,
                "selectedTheme" to "royal",
                "selectedDice" to "ivory",
                "selectedToken" to "pawn",
                "unlockedThemes" to listOf("royal"),
                "unlockedDice" to listOf("ivory"),
                "unlockedTokens" to listOf("pawn"),
                "dailyStreak" to 0,
                "lastDailyClaimDate" to "",
                "lastSpinDate" to "",
                "soundEnabled" to true,
                "vibrationEnabled" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            syncLeaderboardInternal(uid, safeName, 0, 0, 0, 2500L, 1)
            Result.success(UserProfile(id = uid, userId = uid, displayName = safeName, coins = 2500L, gems = 30L))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun syncLeaderboardInternal(
        uid: String,
        displayName: String,
        avatarId: Int,
        wins: Int,
        gamesPlayed: Int,
        coins: Long,
        level: Int
    ) {
        val lbRef = db.collection("leaderboard").document(uid)
        val payload = mapOf(
            "userId" to uid,
            "displayName" to displayName.trim().ifBlank { "Player" }.take(24),
            "avatarId" to avatarId.coerceIn(0, 20),
            "wins" to wins.coerceAtLeast(0),
            "gamesPlayed" to gamesPlayed.coerceAtLeast(0),
            "coins" to coins.coerceAtLeast(0L),
            "level" to level.coerceIn(1, 999),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        lbRef.set(payload).await()
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereGreaterThanOrEqualTo("wins", 0)
                .orderBy("wins", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser != null) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePublicWaitingRooms(): Flow<List<GameRoom>> = flow {
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .whereEqualTo("privateRoom", false)
                .whereEqualTo("status", "waiting")
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser != null) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRoom(roomCode: String): Flow<GameRoom?> = flow {
        val code = roomCode.trim().uppercase(Locale.US)
        val path = "rooms/$code"
        emitAll(
            db.collection("rooms").document(code)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser != null) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateProfileIdentity(profile: UserProfile, newName: String, newAvatar: Int): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val safeName = newName.trim().ifBlank { "Player" }.take(24)
            val safeAvatar = newAvatar.coerceIn(0, 20)
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to safeName,
                    "avatarId" to safeAvatar,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncLeaderboardInternal(uid, safeName, safeAvatar, profile.wins, profile.gamesPlayed, profile.coins, profile.level)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(soundEnabled: Boolean, vibrationEnabled: Boolean): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "soundEnabled" to soundEnabled,
                    "vibrationEnabled" to vibrationEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimDailyReward(profile: UserProfile, coinsReward: Long, gemsReward: Long, newStreak: Int): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val newCoins = (profile.coins + coinsReward).coerceAtMost(100000000L)
            val newGems = (profile.gems + gemsReward).coerceAtMost(10000000L)
            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to newCoins,
                    "gems" to newGems,
                    "dailyStreak" to newStreak.coerceIn(1, 365),
                    "lastDailyClaimDate" to todayKey(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncLeaderboardInternal(uid, profile.displayName, profile.avatarId, profile.wins, profile.gamesPlayed, newCoins, profile.level)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimSpinReward(profile: UserProfile, coinsReward: Long, gemsReward: Long): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val newCoins = (profile.coins + coinsReward).coerceAtMost(100000000L)
            val newGems = (profile.gems + gemsReward).coerceAtMost(10000000L)
            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to newCoins,
                    "gems" to newGems,
                    "lastSpinDate" to todayKey(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncLeaderboardInternal(uid, profile.displayName, profile.avatarId, profile.wins, profile.gamesPlayed, newCoins, profile.level)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addBonusCoins(profile: UserProfile, coinsAmount: Long): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val newCoins = (profile.coins + coinsAmount).coerceAtLeast(0L).coerceAtMost(100000000L)
            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to newCoins,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncLeaderboardInternal(uid, profile.displayName, profile.avatarId, profile.wins, profile.gamesPlayed, newCoins, profile.level)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun buyOrEquipItem(
        profile: UserProfile,
        category: String, // "theme", "dice", "token"
        itemId: String,
        priceCoins: Long
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            var nextCoins = profile.coins

            when (category) {
                "theme" -> {
                    val unlocked = profile.unlockedThemes.toMutableList()
                    if (itemId !in unlocked) {
                        require(profile.coins >= priceCoins) { "Not enough coins!" }
                        nextCoins -= priceCoins
                        unlocked.add(itemId)
                        updates["coins"] = nextCoins
                        updates["unlockedThemes"] = unlocked
                    }
                    updates["selectedTheme"] = itemId
                }
                "dice" -> {
                    val unlocked = profile.unlockedDice.toMutableList()
                    if (itemId !in unlocked) {
                        require(profile.coins >= priceCoins) { "Not enough coins!" }
                        nextCoins -= priceCoins
                        unlocked.add(itemId)
                        updates["coins"] = nextCoins
                        updates["unlockedDice"] = unlocked
                    }
                    updates["selectedDice"] = itemId
                }
                "token" -> {
                    val unlocked = profile.unlockedTokens.toMutableList()
                    if (itemId !in unlocked) {
                        require(profile.coins >= priceCoins) { "Not enough coins!" }
                        nextCoins -= priceCoins
                        unlocked.add(itemId)
                        updates["coins"] = nextCoins
                        updates["unlockedTokens"] = unlocked
                    }
                    updates["selectedToken"] = itemId
                }
            }

            db.collection("users").document(uid).update(updates).await()
            syncLeaderboardInternal(uid, profile.displayName, profile.avatarId, profile.wins, profile.gamesPlayed, nextCoins, profile.level)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordMatchResult(
        profile: UserProfile,
        didWin: Boolean,
        coinsDelta: Long,
        xpGained: Long,
        capturesAdded: Int,
        sixesAdded: Int,
        isSnakes: Boolean
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val newCoins = (profile.coins + coinsDelta).coerceAtLeast(0L).coerceAtMost(100000000L)
            val newXp = (profile.xp + xpGained).coerceAtLeast(0L)
            val newLevel = (1 + (newXp / 500L).toInt()).coerceIn(1, 999)
            val newGames = profile.gamesPlayed + 1
            val newWins = profile.wins + if (didWin) 1 else 0
            val newSnakesWins = profile.snakesWins + if (didWin && isSnakes) 1 else 0
            val newStreak = if (didWin) profile.currentStreak + 1 else 0
            val newBest = maxOf(profile.bestStreak, newStreak)

            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to newCoins,
                    "xp" to newXp,
                    "level" to newLevel,
                    "gamesPlayed" to newGames,
                    "wins" to newWins,
                    "captures" to (profile.captures + capturesAdded.coerceAtLeast(0)),
                    "sixesRolled" to (profile.sixesRolled + sixesAdded.coerceAtLeast(0)),
                    "snakesWins" to newSnakesWins,
                    "currentStreak" to newStreak,
                    "bestStreak" to newBest,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncLeaderboardInternal(uid, profile.displayName, profile.avatarId, newWins, newGames, newCoins, newLevel)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createRoom(
        profile: UserProfile,
        variant: GameVariant,
        entryFee: Long,
        maxPlayers: Int,
        privateRoom: Boolean
    ): Result<String> {
        var path = "rooms/unknown"
        return try {
            val uid = requireUserId()
            val code = LudoEngine.generateRoomCode()
            path = "rooms/$code"
            val hostColor = 0
            val playersList = listOf(
                mapOf(
                    "uid" to uid,
                    "name" to profile.displayName.take(24),
                    "avatarId" to profile.avatarId,
                    "colorIndex" to hostColor
                )
            )
            val payload = mapOf(
                "roomCode" to code,
                "hostId" to uid,
                "gameVariant" to variant.name,
                "entryFee" to entryFee.coerceIn(0L, 100000L),
                "maxPlayers" to maxPlayers.coerceIn(2, 4),
                "privateRoom" to privateRoom,
                "status" to "waiting",
                "players" to playersList,
                "playerUids" to listOf(uid),
                "currentTurnIndex" to 0,
                "diceValue" to 1,
                "diceRolled" to false,
                "consecutiveSixes" to 0,
                "positions" to List(16) { -1 },
                "winnerUid" to "",
                "lastChatText" to "",
                "lastChatSender" to "",
                "lastChatEmoji" to "",
                "lastChatSeq" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("rooms").document(code).set(payload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(profile: UserProfile, roomCode: String): Result<GameRoom> {
        val code = roomCode.trim().uppercase(Locale.US)
        val path = "rooms/$code"
        return try {
            val uid = requireUserId()
            require(code.length in 4..12) { "Enter a valid room code" }
            val ref = db.collection("rooms").document(code)
            val snap = ref.get().await()
            require(snap.exists()) { "Room $code not found" }
            val room = snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: error("Invalid room data")

            if (uid in room.playerUids) return Result.success(room)
            require(room.status == "waiting") { "Match already started" }
            require(room.playerUids.size < room.maxPlayers) { "Room is full" }

            val activeColors = LudoEngine.getActiveColors(room.maxPlayers, GameVariant.fromNameSafe(room.gameVariant))
            val usedColors = room.players.map { it.colorIndex }.toSet()
            val nextColor = activeColors.firstOrNull { it !in usedColors } ?: room.players.size

            val updatedPlayers = room.players.map {
                mapOf("uid" to it.uid, "name" to it.name, "avatarId" to it.avatarId, "colorIndex" to it.colorIndex)
            } + mapOf(
                "uid" to uid,
                "name" to profile.displayName.take(24),
                "avatarId" to profile.avatarId,
                "colorIndex" to nextColor
            )
            val updatedUids = room.playerUids + uid
            val newStatus = if (updatedUids.size >= room.maxPlayers) "playing" else "waiting"

            ref.update(
                mapOf(
                    "players" to updatedPlayers,
                    "playerUids" to updatedUids,
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(
                room.copy(
                    players = room.players + RoomPlayer(uid, profile.displayName.take(24), profile.avatarId, nextColor),
                    playerUids = updatedUids,
                    status = newStatus
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startRoomMatch(roomCode: String): Result<Unit> {
        val code = roomCode.trim().uppercase(Locale.US)
        return try {
            requireUserId()
            db.collection("rooms").document(code).update(
                mapOf(
                    "status" to "playing",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$code")
            Result.failure(e)
        }
    }

    suspend fun pushRoomState(
        roomCode: String,
        currentTurnIndex: Int,
        diceValue: Int,
        diceRolled: Boolean,
        consecutiveSixes: Int,
        positions: List<Int>,
        status: String = "playing",
        winnerUid: String = ""
    ): Result<Unit> {
        val code = roomCode.trim().uppercase(Locale.US)
        return try {
            requireUserId()
            db.collection("rooms").document(code).update(
                mapOf(
                    "status" to status,
                    "currentTurnIndex" to currentTurnIndex.coerceIn(0, 3),
                    "diceValue" to diceValue.coerceIn(1, 6),
                    "diceRolled" to diceRolled,
                    "consecutiveSixes" to consecutiveSixes.coerceIn(0, 3),
                    "positions" to positions.take(16),
                    "winnerUid" to winnerUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$code")
            Result.failure(e)
        }
    }

    suspend fun sendRoomChat(
        roomCode: String,
        senderName: String,
        text: String,
        emoji: String,
        nextSeq: Long
    ): Result<Unit> {
        val code = roomCode.trim().uppercase(Locale.US)
        return try {
            requireUserId()
            db.collection("rooms").document(code).update(
                mapOf(
                    "lastChatText" to text.take(100),
                    "lastChatSender" to senderName.take(24),
                    "lastChatEmoji" to emoji.take(12),
                    "lastChatSeq" to nextSeq,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$code")
            Result.failure(e)
        }
    }

    suspend fun leaveWaitingRoom(room: GameRoom): Result<Unit> {
        val code = room.roomCode.uppercase(Locale.US)
        return try {
            val uid = requireUserId()
            val ref = db.collection("rooms").document(code)
            if (room.hostId == uid && room.status != "playing") {
                ref.delete().await()
            } else if (room.status == "waiting" && uid in room.playerUids) {
                val updatedPlayers = room.players.filter { it.uid != uid }.map {
                    mapOf("uid" to it.uid, "name" to it.name, "avatarId" to it.avatarId, "colorIndex" to it.colorIndex)
                }
                val updatedUids = room.playerUids.filter { it != uid }
                if (updatedUids.isNotEmpty()) {
                    ref.update(
                        mapOf(
                            "players" to updatedPlayers,
                            "playerUids" to updatedUids,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "rooms/$code")
            Result.failure(e)
        }
    }
}
