package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.LudoRepository
import com.example.game.SoundHaptics
import com.example.model.AppScreen
import com.example.model.NavTab
import com.example.model.UiState
import com.example.ui.components.RoyalBackground
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FriendsLobbyScreen
import com.example.ui.screens.HomeHubScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LudoGameScreen
import com.example.ui.screens.OnlineLobbyScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RewardsScreen
import com.example.ui.screens.RoomWaitingScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.SnakesGameScreen
import com.example.ui.theme.LudoCrownTheme
import com.example.ui.theme.RoyalCream
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldBright
import com.example.ui.theme.RoyalMuted
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.RoyalNavyDeep
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.performSignOut
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LudoCrownTheme {
                LudoCrownApp()
            }
        }
    }
}

@Composable
private fun LudoCrownApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedRoot(
                currentUserId = user.uid,
                initialDisplayName = user.displayName ?: "Royal Player"
            )
        }
    }
}

@Composable
private fun AuthenticatedRoot(
    currentUserId: String,
    initialDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val soundHaptics = remember { SoundHaptics(context.applicationContext) }
    DisposableEffect(Unit) {
        onDispose { soundHaptics.release() }
    }

    val vm: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                MainViewModel(
                    repository = LudoRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName
                )
            }
        }
    )

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val leaderboardState by vm.leaderboardState.collectAsStateWithLifecycle()
    val publicRoomsState by vm.publicRoomsState.collectAsStateWithLifecycle()
    val toastMsg by vm.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var activeTab by remember { mutableStateOf(NavTab.HOME) }
    var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.MainHub) }

    LaunchedEffect(toastMsg) {
        toastMsg?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearToast()
        }
    }

    when (val pState = profileState) {
        is UiState.Loading -> RoyalBackground {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = RoyalGold)
            }
        }
        is UiState.Error -> RoyalBackground {
            Box(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(pState.message, color = RoyalCream, textAlign = TextAlign.Center)
            }
        }
        is UiState.Success -> {
            val profile = pState.data
            LaunchedEffect(profile.soundEnabled, profile.vibrationEnabled) {
                soundHaptics.soundEnabled = profile.soundEnabled
                soundHaptics.vibrationEnabled = profile.vibrationEnabled
            }

            when (val screen = currentScreen) {
                is AppScreen.MainHub -> Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        NavigationBar(
                            containerColor = RoyalNavy.copy(alpha = 0.96f),
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            val tabs = listOf(
                                Triple(NavTab.HOME, stringResource(R.string.nav_home), Icons.Filled.Home to Icons.Outlined.Home),
                                Triple(NavTab.SHOP, stringResource(R.string.nav_shop), Icons.Filled.Palette to Icons.Outlined.Palette),
                                Triple(NavTab.REWARDS, stringResource(R.string.nav_rewards), Icons.Filled.CardGiftcard to Icons.Outlined.CardGiftcard),
                                Triple(NavTab.RANKS, stringResource(R.string.nav_ranks), Icons.Filled.EmojiEvents to Icons.Outlined.EmojiEvents),
                                Triple(NavTab.PROFILE, stringResource(R.string.nav_profile), Icons.Filled.Person to Icons.Outlined.Person)
                            )
                            tabs.forEach { (tab, label, icons) ->
                                val selected = activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        soundHaptics.tap()
                                        activeTab = tab
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) icons.first else icons.second,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = RoyalNavyDeep,
                                        selectedTextColor = RoyalGoldBright,
                                        indicatorColor = RoyalGold,
                                        unselectedIconColor = RoyalMuted,
                                        unselectedTextColor = RoyalMuted
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    RoyalBackground {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .safeDrawingPadding(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            when (activeTab) {
                                NavTab.HOME -> HomeHubScreen(
                                    profile = profile,
                                    canClaimDaily = profile.lastDailyClaimDate != vm.todayKey(),
                                    onOpenProfile = { soundHaptics.tap(); activeTab = NavTab.PROFILE },
                                    onOpenRewards = { soundHaptics.tap(); activeTab = NavTab.REWARDS },
                                    onOpenSettings = { soundHaptics.tap(); activeTab = NavTab.PROFILE },
                                    onClaimFreeCoins = { soundHaptics.tap(); vm.claimFreeCoinGift() },
                                    onOpenOnlineLobby = { soundHaptics.tap(); currentScreen = AppScreen.OnlineLobby },
                                    onOpenFriendsLobby = { soundHaptics.tap(); currentScreen = AppScreen.FriendsLobby },
                                    onStartLudo = { cfg -> soundHaptics.tap(); currentScreen = AppScreen.LudoGame(cfg) },
                                    onStartSnakes = { cfg -> soundHaptics.tap(); currentScreen = AppScreen.SnakesGame(cfg) }
                                )
                                NavTab.SHOP -> ShopScreen(
                                    profile = profile,
                                    onBuyOrEquip = { cat, id, price ->
                                        soundHaptics.tap()
                                        vm.buyOrEquipItem(cat, id, price)
                                    },
                                    onClaimFreeCoins = { soundHaptics.tap(); vm.claimFreeCoinGift() }
                                )
                                NavTab.REWARDS -> RewardsScreen(
                                    profile = profile,
                                    todayKey = vm.todayKey(),
                                    onClaimDaily = { c, g, s ->
                                        soundHaptics.homeGoal()
                                        vm.claimDailyReward(c, g, s)
                                    },
                                    onSpinWon = { c, g ->
                                        soundHaptics.homeGoal()
                                        vm.claimSpinReward(c, g)
                                    }
                                )
                                NavTab.RANKS -> LeaderboardScreen(
                                    leaderboardState = leaderboardState,
                                    currentUserId = currentUserId
                                )
                                NavTab.PROFILE -> ProfileScreen(
                                    profile = profile,
                                    onUpdateIdentity = { name, av -> vm.updateIdentity(name, av) },
                                    onToggleSettings = { s, v -> vm.updateSettings(s, v) },
                                    onSignOut = { performSignOut(credentialManager, scope) }
                                )
                            }
                        }
                    }
                }

                is AppScreen.OnlineLobby -> OnlineLobbyScreen(
                    profile = profile,
                    publicRoomsState = publicRoomsState,
                    onCreateRoom = { variant, fee, maxP ->
                        vm.createOnlineRoom(variant, fee, maxP, privateRoom = false) { code ->
                            currentScreen = AppScreen.RoomWaiting(code)
                        }
                    },
                    onJoinRoom = { code ->
                        vm.joinRoomByCode(code) { room ->
                            currentScreen = AppScreen.RoomWaiting(room.roomCode)
                        }
                    },
                    onBack = { currentScreen = AppScreen.MainHub }
                )

                is AppScreen.FriendsLobby -> FriendsLobbyScreen(
                    profile = profile,
                    onCreatePrivateRoom = { variant, fee, maxP ->
                        vm.createOnlineRoom(variant, fee, maxP, privateRoom = true) { code ->
                            currentScreen = AppScreen.RoomWaiting(code)
                        }
                    },
                    onJoinByCode = { code ->
                        vm.joinRoomByCode(code) { room ->
                            currentScreen = AppScreen.RoomWaiting(room.roomCode)
                        }
                    },
                    onBack = { currentScreen = AppScreen.MainHub }
                )

                is AppScreen.RoomWaiting -> RoomWaitingScreen(
                    roomCode = screen.roomCode,
                    currentUserId = currentUserId,
                    repository = vm.repository,
                    onMatchStarted = { cfg -> currentScreen = AppScreen.LudoGame(cfg) },
                    onLeave = { currentScreen = AppScreen.MainHub },
                    onToast = { vm.showToast(it) }
                )

                is AppScreen.LudoGame -> LudoGameScreen(
                    config = screen.config,
                    profile = profile,
                    currentUserId = currentUserId,
                    repository = vm.repository,
                    soundHaptics = soundHaptics,
                    onToggleSound = { vm.updateSettings(!profile.soundEnabled, profile.vibrationEnabled) },
                    onMatchFinished = { didWin, coinsDelta, xp, captures, sixes ->
                        vm.recordMatchResult(didWin, coinsDelta, xp, captures, sixes, isSnakes = false)
                    },
                    onExit = { currentScreen = AppScreen.MainHub }
                )

                is AppScreen.SnakesGame -> SnakesGameScreen(
                    config = screen.config,
                    profile = profile,
                    soundHaptics = soundHaptics,
                    onToggleSound = { vm.updateSettings(!profile.soundEnabled, profile.vibrationEnabled) },
                    onMatchFinished = { didWin, coinsDelta, xp, sixes ->
                        vm.recordMatchResult(didWin, coinsDelta, xp, 0, sixes, isSnakes = true)
                    },
                    onExit = { currentScreen = AppScreen.MainHub }
                )
            }
        }
    }
}
