package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BoardIvory
import com.example.ui.theme.BoardLine
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GemCyan
import com.example.ui.theme.GemPurple
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenDark
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoRedDark
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.LudoYellowDark
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldBright
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.RoyalNavyCard
import com.example.ui.theme.RoyalNavyDeep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PlayerColor(
    val index: Int,
    val label: String,
    val primary: Color,
    val dark: Color,
    val soft: Color,
    val startOffset: Int
) {
    RED(0, "Red", LudoRed, LudoRedDark, Color(0xFFFFE0E0), 0),
    GREEN(1, "Green", LudoGreen, LudoGreenDark, Color(0xFFD8F7E3), 13),
    YELLOW(2, "Yellow", LudoYellow, LudoYellowDark, Color(0xFFFFF4CC), 26),
    BLUE(3, "Blue", LudoBlue, LudoBlueDark, Color(0xFFD9EDFF), 39);

    companion object {
        fun fromIndex(index: Int): PlayerColor =
            entries.firstOrNull { it.index == index } ?: RED
    }
}

enum class GameVariant(val label: String, val subtitle: String, val tokensToWin: Int, val requiresCapture: Boolean) {
    CLASSIC("Classic", "All 4 tokens home", 4, false),
    QUICK("Quick", "First token home wins", 1, false),
    RUSH("Rush", "Fast roll & capture bonus", 2, false),
    MASTER("Master", "Capture required to enter home", 4, true),
    TEAM_UP("Team Up 2v2", "Red+Yellow vs Green+Blue", 4, false);

    companion object {
        fun fromNameSafe(raw: String): GameVariant =
            entries.firstOrNull { it.name == raw } ?: CLASSIC
    }
}

enum class MatchType {
    ONLINE,
    FRIENDS_ROOM,
    COMPUTER,
    PASS_AND_PLAY
}

enum class BoardThemeId(
    val id: String,
    val displayName: String,
    val priceCoins: Int,
    val boardBg: Color,
    val tileBg: Color,
    val gridLine: Color,
    val frameOuter: Color,
    val frameInner: Color,
    val red: Color,
    val green: Color,
    val yellow: Color,
    val blue: Color,
    val starColor: Color
) {
    ROYAL(
        "royal", "Royal Classic", 0,
        Color(0xFFFAF3E0), BoardIvory, Color(0xFFCBBBA0),
        Color(0xFF1A2858), RoyalGold,
        LudoRed, LudoGreen, LudoYellow, LudoBlue, RoyalGold
    ),
    WOODEN(
        "wooden", "Wooden Heritage", 500,
        Color(0xFFF3E2C7), Color(0xFFF9EEDB), Color(0xFFB38B59),
        Color(0xFF5D3A1A), Color(0xFFD9A45B),
        Color(0xFFC62828), Color(0xFF2E7D32), Color(0xFFE5A100), Color(0xFF1565C0), Color(0xFF8D5524)
    ),
    NEON(
        "neon", "Midnight Neon", 1200,
        Color(0xFF0E1630), Color(0xFF162247), Color(0xFF2F467A),
        Color(0xFF070C1E), GemCyan,
        Color(0xFFFF3B6B), Color(0xFF00E676), Color(0xFFFFEA00), Color(0xFF00E5FF), Color(0xFFFFD86B)
    ),
    MARBLE(
        "marble", "Emerald Marble", 1500,
        Color(0xFFE8F5EF), Color(0xFFF5FBF8), Color(0xFF9AC2B0),
        Color(0xFF0C3B2E), Color(0xFFD4AF37),
        Color(0xFFD32F2F), Color(0xFF00897B), Color(0xFFFBC02D), Color(0xFF1976D2), Color(0xFFD4AF37)
    ),
    SUNSET(
        "sunset", "Sunset Gold", 2000,
        Color(0xFFFFF0E0), Color(0xFFFFF7EE), Color(0xFFD4A373),
        Color(0xFF4A154B), RoyalGoldBright,
        Color(0xFFE63946), Color(0xFF2A9D8F), Color(0xFFF4A261), Color(0xFF457B9D), Color(0xFFE9C46A)
    );

    companion object {
        fun fromId(id: String): BoardThemeId =
            entries.firstOrNull { it.id == id } ?: ROYAL
    }
}

enum class DiceSkinId(
    val id: String,
    val displayName: String,
    val priceCoins: Int,
    val bodyColor: Color,
    val rimColor: Color,
    val pipColor: Color,
    val sixPipColor: Color
) {
    IVORY("ivory", "Classic Ivory", 0, Color(0xFFFFFDF7), Color(0xFFD6CBB5), Color(0xFF1F2937), LudoRed),
    GOLD("gold", "Royal Gold", 400, Color(0xFFFFD86B), Color(0xFFB47D00), Color(0xFF3E2723), Color(0xFFB71C1C)),
    RUBY("ruby", "Ruby Gem", 800, Color(0xFFD32F2F), Color(0xFF7F0000), Color(0xFFFFF8E1), Color(0xFFFFD54F)),
    EMERALD("emerald", "Emerald Jade", 1000, Color(0xFF15803D), Color(0xFF052E16), Color(0xFFF0FDF4), Color(0xFFFDE047)),
    OBSIDIAN("obsidian", "Obsidian Dark", 1500, Color(0xFF1E293B), Color(0xFF64748B), Color(0xFFF8FAFC), Color(0xFFF5B82E)),
    CYBER("cyber", "Cyber Cyan", 1800, Color(0xFF0B2545), Color(0xFF38BDF8), Color(0xFF7DD3FC), Color(0xFFFF3B6B));

    companion object {
        fun fromId(id: String): DiceSkinId =
            entries.firstOrNull { it.id == id } ?: IVORY
    }
}

enum class TokenStyleId(
    val id: String,
    val displayName: String,
    val priceCoins: Int
) {
    CLASSIC_PAWN("pawn", "Classic Pawn", 0),
    ROYAL_GEM("gem", "Royal Gem", 600),
    CROWN_DISC("crown", "Crown Disc", 1100),
    STAR_EMBLEM("star", "Star Shield", 1600);

    companion object {
        fun fromId(id: String): TokenStyleId =
            entries.firstOrNull { it.id == id } ?: CLASSIC_PAWN
    }
}

data class DailyRewardDay(
    val day: Int,
    val coins: Int,
    val gems: Int
)

val DAILY_REWARDS = listOf(
    DailyRewardDay(1, 150, 0),
    DailyRewardDay(2, 250, 2),
    DailyRewardDay(3, 400, 3),
    DailyRewardDay(4, 600, 5),
    DailyRewardDay(5, 800, 8),
    DailyRewardDay(6, 1100, 12),
    DailyRewardDay(7, 2000, 25)
)

data class SpinSlice(
    val label: String,
    val coins: Int,
    val gems: Int,
    val color: Color
)

val SPIN_SLICES = listOf(
    SpinSlice("50", 50, 0, Color(0xFF2563EB)),
    SpinSlice("250", 250, 0, Color(0xFFE53935)),
    SpinSlice("5 Gem", 0, 5, Color(0xFF9333EA)),
    SpinSlice("100", 100, 0, Color(0xFF16A34A)),
    SpinSlice("500", 500, 0, Color(0xFFF59E0B)),
    SpinSlice("150", 150, 0, Color(0xFF0891B2)),
    SpinSlice("1000", 1000, 0, Color(0xFFDC2626)),
    SpinSlice("15 Gem", 0, 15, Color(0xFF7C3AED))
)

val QUICK_CHAT_MESSAGES = listOf(
    "Good luck!",
    "Nice move!",
    "Oops!",
    "Hurry up!",
    "Well played!",
    "Rematch?"
)

val QUICK_EMOJIS = listOf("😂", "😎", "🔥", "😭", "👏", "👑")

val AVATAR_COLORS = listOf(
    Pair("Royal Lion", Color(0xFFF5B82E)),
    Pair("Crimson Knight", Color(0xFFE53935)),
    Pair("Emerald Wizard", Color(0xFF16A34A)),
    Pair("Sapphire Prince", Color(0xFF1E88E5)),
    Pair("Amethyst Queen", Color(0xFFA855F7)),
    Pair("Phoenix Star", Color(0xFFFF7043)),
    Pair("Jade Dragon", Color(0xFF14B8A6)),
    Pair("Midnight Ace", Color(0xFF6366F1))
)

val ENTRY_FEES = listOf(100, 500, 1000, 2500, 5000)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Player",
    val avatarId: Int = 0,
    val coins: Long = 2000L,
    val gems: Long = 25L,
    val xp: Long = 0L,
    val level: Int = 1,
    val gamesPlayed: Int = 0,
    val wins: Int = 0,
    val captures: Int = 0,
    val sixesRolled: Int = 0,
    val snakesWins: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val selectedTheme: String = "royal",
    val selectedDice: String = "ivory",
    val selectedToken: String = "pawn",
    val unlockedThemes: List<String> = listOf("royal"),
    val unlockedDice: List<String> = listOf("ivory"),
    val unlockedTokens: List<String> = listOf("pawn"),
    val dailyStreak: Int = 0,
    val lastDailyClaimDate: String = "",
    val lastSpinDate: String = "",
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Player",
    val avatarId: Int = 0,
    val wins: Int = 0,
    val gamesPlayed: Int = 0,
    val coins: Long = 0L,
    val level: Int = 1,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomPlayer(
    val uid: String = "",
    val name: String = "Player",
    val avatarId: Int = 0,
    val colorIndex: Int = 0
)

@Keep
@IgnoreExtraProperties
data class GameRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostId: String = "",
    val gameVariant: String = GameVariant.CLASSIC.name,
    val entryFee: Long = 100L,
    val maxPlayers: Int = 2,
    val privateRoom: Boolean = false,
    val status: String = "waiting", // "waiting", "playing", "finished"
    val players: List<RoomPlayer> = emptyList(),
    val playerUids: List<String> = emptyList(),
    val currentTurnIndex: Int = 0,
    val diceValue: Int = 1,
    val diceRolled: Boolean = false,
    val consecutiveSixes: Int = 0,
    val positions: List<Int> = List(16) { -1 },
    val winnerUid: String = "",
    val lastChatText: String = "",
    val lastChatSender: String = "",
    val lastChatEmoji: String = "",
    val lastChatSeq: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ActiveMatchConfig(
    val matchType: MatchType,
    val variant: GameVariant,
    val playerCount: Int,
    val entryFee: Long = 0L,
    val humanColors: Set<Int> = setOf(0),
    val playerNames: Map<Int, String> = emptyMap(),
    val playerAvatars: Map<Int, Int> = emptyMap(),
    val roomCode: String? = null
)

data class SnakesMatchConfig(
    val vsComputer: Boolean,
    val playerCount: Int,
    val boardTheme: Int = 0, // 0 = Jungle Temple, 1 = Royal Gold
    val playerNames: List<String> = emptyList()
)

data class FloatingChatBubble(
    val id: Long,
    val senderName: String,
    val colorIndex: Int,
    val text: String,
    val emoji: String
)

data class MatchResult(
    val rankings: List<PlayerRanking>,
    val coinsWon: Long,
    val xpGained: Long,
    val isSnakes: Boolean = false
)

data class PlayerRanking(
    val colorIndex: Int,
    val name: String,
    val isHuman: Boolean,
    val rank: Int,
    val captures: Int,
    val sixes: Int,
    val finishedCount: Int
)

enum class NavTab {
    HOME, SHOP, REWARDS, RANKS, PROFILE
}

sealed interface AppScreen {
    data object MainHub : AppScreen
    data object OnlineLobby : AppScreen
    data object FriendsLobby : AppScreen
    data class RoomWaiting(val roomCode: String) : AppScreen
    data class LudoGame(val config: ActiveMatchConfig) : AppScreen
    data class SnakesGame(val config: SnakesMatchConfig) : AppScreen
}
