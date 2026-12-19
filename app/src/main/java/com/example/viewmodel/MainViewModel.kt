package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LudoRepository
import com.example.model.GameRoom
import com.example.model.GameVariant
import com.example.model.LeaderboardEntry
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainViewModel(
    val repository: LudoRepository,
    val currentUserId: String,
    initialDisplayName: String
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            if (profile != null) UiState.Success(profile) else UiState.Loading
        }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Profile stream error", root)
            emit(UiState.Error(root.message ?: "Unable to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = repository.observeLeaderboard()
        .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Leaderboard stream error", root)
            emit(UiState.Error(root.message ?: "Unable to load leaderboard"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val publicRoomsState: StateFlow<UiState<List<GameRoom>>> = repository.observePublicWaitingRooms()
        .map<List<GameRoom>, UiState<List<GameRoom>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Public rooms stream error", root)
            emit(UiState.Error(root.message ?: "Unable to load rooms"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    init {
        viewModelScope.launch {
            repository.ensureProfileExists(initialDisplayName).onFailure {
                _toastMessage.value = "Syncing profile failed: ${it.localizedMessage ?: "retry shortly"}"
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun updateIdentity(newName: String, newAvatar: Int) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.updateProfileIdentity(profile, newName, newAvatar)
                .onSuccess { _toastMessage.value = "Profile updated!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun updateSettings(soundEnabled: Boolean, vibrationEnabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings(soundEnabled, vibrationEnabled)
        }
    }

    fun claimDailyReward(coins: Long, gems: Long, newStreak: Int) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        if (profile.lastDailyClaimDate == todayKey()) {
            _toastMessage.value = "Today's bonus already claimed!"
            return
        }
        viewModelScope.launch {
            repository.claimDailyReward(profile, coins, gems, newStreak)
                .onSuccess { _toastMessage.value = "+$coins Coins" + if (gems > 0) " & +$gems Gems!" else "!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to claim" }
        }
    }

    fun claimSpinReward(coins: Long, gems: Long) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.claimSpinReward(profile, coins, gems)
                .onSuccess {
                    _toastMessage.value = if (gems > 0) "Spin Won: +$gems Gems!" else "Spin Won: +$coins Coins!"
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Spin save failed" }
        }
    }

    fun claimFreeCoinGift() {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.addBonusCoins(profile, 250L)
                .onSuccess { _toastMessage.value = "+250 Free Coins added!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Unable to add coins" }
        }
    }

    fun buyOrEquipItem(category: String, itemId: String, priceCoins: Long) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.buyOrEquipItem(profile, category, itemId, priceCoins)
                .onSuccess { _toastMessage.value = "Equipped!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Purchase failed" }
        }
    }

    fun recordMatchResult(
        didWin: Boolean,
        coinsDelta: Long,
        xpGained: Long,
        captures: Int,
        sixes: Int,
        isSnakes: Boolean = false
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.recordMatchResult(profile, didWin, coinsDelta, xpGained, captures, sixes, isSnakes)
        }
    }

    fun createOnlineRoom(
        variant: GameVariant,
        entryFee: Long,
        maxPlayers: Int,
        privateRoom: Boolean,
        onCreated: (String) -> Unit
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        if (profile.coins < entryFee) {
            _toastMessage.value = "Not enough coins for this stake!"
            return
        }
        viewModelScope.launch {
            repository.createRoom(profile, variant, entryFee, maxPlayers, privateRoom)
                .onSuccess { code -> onCreated(code) }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to create room" }
        }
    }

    fun joinRoomByCode(code: String, onJoined: (GameRoom) -> Unit) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val cleaned = code.trim().uppercase(Locale.US)
        if (cleaned.length < 4) {
            _toastMessage.value = "Enter a valid room code"
            return
        }
        viewModelScope.launch {
            repository.joinRoom(profile, cleaned)
                .onSuccess { room -> onJoined(room) }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not join room" }
        }
    }

    companion object {
        private const val TAG = "MainViewModel"
    }
}
