package com.rork.soundbar.ui.navigation

import com.rork.soundbar.ui.components.FitText
import com.rork.soundbar.ui.components.RaisedButton
import android.graphics.Color
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Blender
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Liquor
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SoupKitchen
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Blender
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.Liquor
import androidx.compose.material.icons.outlined.LocalBar
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SoupKitchen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rork.soundbar.data.Track
import com.rork.soundbar.data.Blend
import com.rork.soundbar.data.AuthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import com.rork.soundbar.data.FeedbackSender
import com.rork.soundbar.data.AuthState
import com.rork.soundbar.data.AuthUser
import com.rork.soundbar.data.SpotifyConnection
import com.rork.soundbar.ui.SoundbarViewModel
import com.rork.soundbar.ui.components.FeedbackSheet
import com.rork.soundbar.ui.components.NowPouringBar
import com.rork.soundbar.ui.components.ShakeDetector
import com.rork.soundbar.ui.components.NowPouringBarHost
import com.rork.soundbar.ui.screens.AccountScreen
import com.rork.soundbar.ui.screens.FlipRewardsCard
import com.rork.soundbar.ui.screens.CookbookScreen
import com.rork.soundbar.ui.screens.DishScreen
import com.rork.soundbar.ui.screens.LeaderboardScreen
import com.rork.soundbar.ui.screens.MenuScreen
import com.rork.soundbar.ui.screens.MembershipScreen
import com.rork.soundbar.ui.screens.SignatureScreen
import com.rork.soundbar.data.SignatureCraft
import com.rork.soundbar.data.savedMixCount
import com.rork.soundbar.data.COMMUNITY_MIX_LIMIT
import com.rork.soundbar.ui.screens.formatTimeLeft
import com.rork.soundbar.ui.screens.rememberTickingNow
import com.rork.soundbar.ui.screens.MixScreen
import com.rork.soundbar.ui.screens.ProfileScreen
import com.rork.soundbar.ui.screens.ShelfScreen
import com.rork.soundbar.ui.screens.SignInScreen
import com.rork.soundbar.ui.theme.AppTheme
import com.rork.soundbar.ui.components.Lights
import com.rork.soundbar.ui.components.LocalLights
import com.rork.soundbar.ui.theme.Concept
import com.rork.soundbar.ui.theme.LocalConcept

private data class TabSpec(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)

/** The tab bar re-labels and re-icons itself with the active concept. */
private fun tabsFor(concept: Concept): List<TabSpec> = if (concept == Concept.KITCHEN) {
    listOf(
        TabSpec("menu", concept.menuTab, Icons.Outlined.Restaurant, Icons.Filled.Restaurant),
        TabSpec("mix", concept.mixTab, Icons.Outlined.SoupKitchen, Icons.Filled.SoupKitchen),
        TabSpec("shelf", concept.shelfTab, Icons.Outlined.Kitchen, Icons.Filled.Kitchen),
        TabSpec("cookbook", concept.cookbookTab, Icons.Outlined.MenuBook, Icons.Filled.MenuBook),
        TabSpec("account", concept.accountTab, Icons.Outlined.Person, Icons.Filled.Person)
    )
} else {
    listOf(
        TabSpec("menu", concept.menuTab, Icons.Outlined.LocalBar, Icons.Filled.LocalBar),
        TabSpec("mix", concept.mixTab, Icons.Outlined.Blender, Icons.Filled.Blender),
        TabSpec("shelf", concept.shelfTab, Icons.Outlined.Liquor, Icons.Filled.Liquor),
        TabSpec("cookbook", concept.cookbookTab, Icons.Outlined.AutoStories, Icons.Filled.AutoStories),
        TabSpec("account", concept.accountTab, Icons.Outlined.Person, Icons.Filled.Person)
    )
}

private const val DISH_ROUTE = "dish/{blendId}"

@Composable
fun AppNavigation() {
    val appContext = LocalContext.current
    val auth = remember { AuthManager.get(appContext) }
    val authState by auth.state.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val viewModel: SoundbarViewModel = viewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val concept = state.concept

    // The bar serves after dark with light status icons; the kitchen flips
    // them — and its soft evening service dims the icons again.
    val activity = LocalContext.current as? ComponentActivity
    val lightsOn = if (concept == Concept.KITCHEN) !state.isKitchenDark else state.isBarBright
    LaunchedEffect(lightsOn) {
        val darkIcons = lightsOn
        activity?.enableEdgeToEdge(
            statusBarStyle = if (darkIcons) {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            } else {
                SystemBarStyle.dark(Color.TRANSPARENT)
            },
            navigationBarStyle = if (darkIcons) {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            } else {
                SystemBarStyle.dark(Color.TRANSPARENT)
            }
        )
    }

    AppTheme(concept = concept, isKitchenDark = state.isKitchenDark, isBarBright = state.isBarBright) {
        CompositionLocalProvider(
            LocalConcept provides concept,
            LocalLights provides Lights(lightsOn, viewModel::setLights)
        ) {
            // The house serves every guest right away — signing in is an
            // invitation from the menu, not a door at the entrance.
            AppShell(
                navController = navController,
                viewModel = viewModel,
                authState = authState,
                account = (authState as? AuthState.SignedIn)?.user,
                onEmailSubmit = { isSignUp, email, password ->
                    if (isSignUp) auth.signUpWithEmail(email, password) else auth.signInWithEmail(email, password)
                },
                onForgotPassword = auth::requestPasswordReset,
                onNewPassword = auth::updatePassword,
                onLeaveReset = auth::leavePasswordReset,
                onRequestDeletion = auth::requestAccountDeletion,
                onCancelDeletion = auth::cancelAccountDeletion,
                onSignOut = auth::signOut
            )
        }
    }
}

@Composable
private fun AppShell(
    navController: NavHostController,
    viewModel: SoundbarViewModel,
    authState: AuthState,
    account: AuthUser?,
    onEmailSubmit: (isSignUp: Boolean, email: String, password: String) -> Unit,
    onForgotPassword: (String) -> Unit,
    onNewPassword: (String) -> Unit,
    onLeaveReset: () -> Unit,
    onRequestDeletion: () -> Unit,
    onCancelDeletion: () -> Unit,
    onSignOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val concept = state.concept

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val onTab = tabsFor(concept).any { it.route == currentRoute }

    // Guests browse freely. After they have moved through a few screens,
    // a soft, dismissible invitation appears above the tabs — once per
    // visit, never a locked door.
    var guestNavCount by rememberSaveable { mutableIntStateOf(0) }
    var guestLastRoute by rememberSaveable { mutableStateOf("") }
    var guestPromptDismissed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(currentRoute) {
        val route = currentRoute ?: return@LaunchedEffect
        if (route != guestLastRoute) {
            if (guestLastRoute.isNotEmpty() && route != "signin" && account == null) {
                guestNavCount++
            }
            guestLastRoute = route
        }
    }
    val showGuestPrompt = account == null && !guestPromptDismissed && guestNavCount >= 3 && onTab

    // A password-reset link can land anywhere in the house — the new-password
    // door is on the sign-in page, so bring the reader there.
    LaunchedEffect(authState) {
        if (authState is AuthState.PasswordRecovery && currentRoute != "signin") {
            navController.navigate("signin")
        }
    }

    val playback = state.playback
    val playingBlend = playback?.let { viewModel.findBlend(it.blendId) }
    val playingTrack = playingBlend?.tracks?.getOrNull(playback.trackIndex)
    // The real song Spotify's own player is pouring on this phone, when it
    // belongs to the blend in play — the bar wears its title and cover.
    val liveNow by viewModel.liveNow.collectAsStateWithLifecycle()
    // The bar belongs to the chosen player: while Spotify is reporting, its
    // song, its play state and its progress are the truth — even for a song
    // this session never asked for. When the player is watched and silent,
    // or paused, nothing is playing and the bar steps away until it is.
    // Only with no report at all does the house's own pour carry the bar.
    val livePlaying = liveNow?.takeIf { it.title.isNotBlank() }
    val shownTrack = playingTrack ?: livePlaying?.let { live ->
        Track(
            title = live.title,
            artist = live.artist,
            seconds = (live.durationMs / 1000).toInt().coerceAtLeast(1),
            genreId = playingBlend?.baseGenreId ?: "jazz",
            spotifyUri = live.uri
        )
    }
    val shownBlend = playingBlend ?: livePlaying?.let { live ->
        Blend(
            id = "spotify-live",
            name = state.selectedPlatform.displayName,
            tagline = "",
            baseGenreId = shownTrack?.genreId ?: "jazz",
            ingredients = emptyList(),
            imageUrl = "",
            tracks = listOfNotNull(shownTrack)
        )
    }
    val playerActivelyPlaying = when {
        livePlaying != null -> livePlaying.isPlaying
        state.isPlayerWatched -> false
        else -> playback?.isPlaying == true
    }
    val showNowPouring = playerActivelyPlaying && shownBlend != null && shownTrack != null

    // Only a real song Spotify plays from outside the blend can be added.
    val addable = liveNow?.takeIf {
        playback?.isOutsideBlend == true && it.uri?.startsWith("spotify:track:") == true
    }

    // Shake for feedback: a deliberate shake anywhere opens the sheet over
    // the page showing now. The draft lives here in the shell, so dismissing
    // the sheet (Not now) changes nothing beneath it, and typed words kept
    // for the rest of the visit survive an accidental shake.
    val shellContext = LocalContext.current
    val feedbackScope = rememberCoroutineScope()
    var feedbackOpen by remember { mutableStateOf(false) }
    var feedbackPage by remember { mutableStateOf("") }
    var feedbackHouse by remember { mutableStateOf("") }
    var feedbackVersion by remember { mutableStateOf("") }
    var feedbackMessage by remember { mutableStateOf("") }
    var feedbackEmail by remember { mutableStateOf("") }
    var feedbackDraftId by remember { mutableStateOf(UUID.randomUUID().toString()) }
    var feedbackSending by remember { mutableStateOf(false) }
    var feedbackError by remember { mutableStateOf<String?>(null) }

    fun feedbackPageLabel(route: String?): String =
        tabsFor(concept).firstOrNull { it.route == route }?.label
            ?: when (route) {
                "signin" -> "Sign in"
                "membership" -> "Membership"
                "leaderboard" -> "Leaderboard"
                "profile" -> "Profile"
                "signature" -> "Signature"
                DISH_ROUTE -> "Dish"
                else -> "Soundbar"
            }

    ShakeDetector(enabled = !feedbackOpen) {
        feedbackPage = feedbackPageLabel(navController.currentDestination?.route)
        feedbackHouse = if (concept == Concept.KITCHEN) "Kitchen" else "Bar"
        feedbackVersion = try {
            shellContext.packageManager.getPackageInfo(shellContext.packageName, 0).versionName ?: "unknown"
        } catch (e: Exception) {
            "unknown"
        }
        feedbackError = null
        feedbackOpen = true
    }

    fun openDish(blendId: String) {
        navController.navigate(if (blendId == SignatureCraft.ID) "signature" else "dish/$blendId")
    }

    // Back from the browser without finishing the Spotify handshake? The
    // Connect button lets go of its "Connecting" state and works again.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onAppResumed()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (onTab) {
                // One navigation-bar inset for the whole bottom chrome — the
                // Now Pouring bar, the shake button, and the tabs all sit
                // above the phone's navigation buttons, never beneath them.
                Column(modifier = Modifier.navigationBarsPadding()) {
                    if (showGuestPrompt) {
                        GuestSignInPrompt(
                            onSignIn = { navController.navigate("signin") },
                            onDismiss = { guestPromptDismissed = true }
                        )
                    }
                    if (currentRoute == "mix") {
                        ShakeBar(
                            enabled = !state.isShaking,
                            isShaking = state.isShaking,
                            onShake = {
                                viewModel.shake { blendId ->
                                    navController.navigate(if (blendId == SignatureCraft.ID) "signature" else "dish/$blendId")
                                }
                            }
                        )
                    } else {
                        NowPouringBarHost(visible = showNowPouring) {
                            if (showNowPouring && shownBlend != null && shownTrack != null) {
                                NowPouringBar(
                                    blend = shownBlend,
                                    track = shownTrack,
                                    platformName = state.selectedPlatform.displayName,
                                    isPlaying = livePlaying?.isPlaying ?: (playback?.isPlaying == true),
                                    progress = ((playback?.positionSeconds ?: 0).toFloat() /
                                        shownTrack.seconds.coerceAtLeast(1).toFloat()),
                                    onOpen = { playingBlend?.let { openDish(it.id) } },
                                    onTogglePlay = viewModel::togglePlayPause,
                                    onSkip = viewModel::skipToNext,
                                    live = liveNow,
                                    addLabel = concept.addTrackLabel,
                                    onAdd = if (addable != null) viewModel::addPlayingTrack else null
                                )
                            }
                        }
                    }
                    BarTabs(
                        navController = navController,
                        currentRoute = currentRoute,
                        concept = concept
                    )
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize()) {
            // The prevalent heads-up: this account is on its way out, and the timer runs.
            if (account?.deletionScheduledAt != null) {
                DeletionBanner(
                    scheduledAt = account.deletionScheduledAt,
                    onUndo = onCancelDeletion,
                    onOpenAccount = { navController.navigate("account") }
                )
            }
            NavHost(
                navController = navController,
                startDestination = "menu"
            ) {
            composable("menu") {
                MenuScreen(
                    playingBlendId = playback?.blendId,
                    isPlaying = playback?.isPlaying == true,
                    onOpenBlend = ::openDish,
                    onPlayBlend = { viewModel.playBlend(it) },
                    onTogglePlay = viewModel::togglePlayPause,
                    selectedPlatform = state.selectedPlatform,
                    onSelectPlatform = viewModel::setPlatform,
                    onToggleConcept = viewModel::toggleConcept,
                    isExplicitFiltered = state.isExplicitFiltered,
                    onSetExplicitFilter = viewModel::setExplicitFiltered,
                    accountName = account?.name,
                    onOpenAccount = { navController.navigate("account") },
                    contentPadding = padding
                )
            }
            composable("signin") {
                // Back to the menu the moment the account is through the door.
                LaunchedEffect(authState) {
                    if (authState is AuthState.SignedIn) navController.popBackStack()
                }
                SignInScreen(
                    state = authState,
                    onEmailSubmit = onEmailSubmit,
                    onForgotPassword = onForgotPassword,
                    onNewPassword = onNewPassword,
                    onLeaveReset = onLeaveReset,
                    onBack = { navController.popBackStack() },
                onContinueAsGuest = {
                    // Leaving the reset door spends its session, like cancel.
                    if (authState is AuthState.PasswordRecovery) onLeaveReset()
                    if (!navController.popBackStack()) {
                        navController.navigate("menu") { launchSingleTop = true }
                    }
                }
                )
            }
            composable("mix") {
                MixScreen(
                    baseGenreId = state.baseGenreId,
                    mix = state.mix,
                    isShaking = state.isShaking,
                    onSelectBase = viewModel::selectBase,
                    onAddIngredient = viewModel::addIngredient,
                    onRemoveIngredient = viewModel::removeIngredient,
                    onAdjustDose = viewModel::adjustDose,
                    onToggleConcept = viewModel::toggleConcept,
                    contentPadding = padding
                )
            }
            composable("shelf") {
                ShelfScreen(
                    shelf = state.shelf,
                    playCounts = state.playCounts,
                    stats = state.stats,
                    onOpenBlend = ::openDish,
                    onStartMixing = { navController.navigate("mix") },
                    onToggleConcept = viewModel::toggleConcept,
                    isExplicitFiltered = state.isExplicitFiltered,
                    onSetExplicitFilter = viewModel::setExplicitFiltered,
                    isSyncing = state.isSyncing,
                    onRefresh = viewModel::refreshFromCloud,
                    isAccess = state.membership.isAccess,
                    onOpenMembership = { navController.navigate("membership") },
                    onRename = viewModel::renameBlend,
                    onRemove = { viewModel.toggleShelf(it) },
                    contentPadding = padding
                )
            }
            composable("cookbook") {
                CookbookScreen(
                    shelf = state.shelf,
                    guests = state.guests,
                    notes = state.notes,
                    lastPlayed = state.lastPlayed,
                    signatureId = state.signatureId,
                    playingBlendId = playback?.blendId,
                    isPlaying = playback?.isPlaying == true,
                    isSharing = state.isSharing,
                    isSharingAvailable = state.isSharingAvailable,
                    onSetSharing = viewModel::setSharing,
                    onRemoveGuest = viewModel::removeGuestRecipe,
                    onOpenBlend = ::openDish,
                    onPlayBlend = { viewModel.playBlend(it) },
                    onTogglePlay = viewModel::togglePlayPause,
                    onUpdateNote = viewModel::updateNote,
                    onStartMixing = { navController.navigate("mix") },
                    onToggleConcept = viewModel::toggleConcept,
                    contentPadding = padding
                )
            }
            composable("account") {
                AccountScreen(
                    signedIn = account != null,
                    accountName = account?.name,
                    accountEmail = account?.email,
                    accountVerified = account?.emailVerified == true,
                    deletionScheduledAt = account?.deletionScheduledAt,
                    onRequestDeleteAccount = onRequestDeletion,
                    onCancelDeleteAccount = onCancelDeletion,
                    eventBadges = state.eventBadges,
                    profile = state.profile,
                    selectedPlatform = state.selectedPlatform,
                    onSelectPlatform = viewModel::setPlatform,
                    onToggleConcept = viewModel::toggleConcept,
                    isExplicitFiltered = state.isExplicitFiltered,
                    onSetExplicitFilter = viewModel::setExplicitFiltered,
                    isSharing = state.isSharing,
                    isSharingAvailable = state.isSharingAvailable,
                    onSetSharing = viewModel::setSharing,
                    onSignIn = { navController.navigate("signin") },
                    onSignOut = onSignOut,
                    spotifyConnectedName = (state.spotify as? SpotifyConnection.Connected)?.displayName,
                    isSpotifyConnecting = state.spotify is SpotifyConnection.Connecting,
                    onConnectSpotify = viewModel::connectSpotify,
                    onDisconnectSpotify = viewModel::disconnectSpotify,
                    onOpenProfile = { navController.navigate("profile") },
                    membership = state.membership,
                    mixCount = savedMixCount(state.shelf),
                    onOpenMembership = { navController.navigate("membership") },
                    onRestorePurchases = viewModel::restorePurchases,
                    contentPadding = padding
                )
            }
            composable("leaderboard") {
                LeaderboardScreen(
                    signedIn = account != null,
                    points = state.points,
                    leaderboard = state.leaderboard,
                    isLoading = state.isLeaderboardLoading,
                    onRefresh = viewModel::loadLeaderboard,
                    onAddFriend = viewModel::addFriend,
                    onAcceptInvite = viewModel::acceptInvite,
                    onDeclineInvite = viewModel::declineInvite,
                    onRemoveFriend = viewModel::removeFriend,
                    onBack = { navController.popBackStack() },
                    onSignIn = { navController.navigate("signin") },
                    contentPadding = padding
                )
            }
            composable("profile") {
                ProfileScreen(
                    profile = state.profile,
                    onUpdate = viewModel::updateProfile,
                    onShuffleAlias = viewModel::regenerateAlias,
                    onBack = { navController.popBackStack() },
                    memberSinceYear = state.membership.memberSinceYear,
                    genreSongs = state.genreSongs,
                    songsHeard = state.listenedTracks.size,
                    platformName = state.selectedPlatform.name.lowercase().split('_')
                        .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } },
                    showGuestNote = account == null,
                    isAccess = state.membership.isAccess,
                    onUnlock = { navController.navigate("membership") },
                    signature = state.signatureBlend.takeIf { account != null },
                    rewards = if (account == null) null else {
                        {
                            FlipRewardsCard(
                                points = state.points,
                                genreBadges = state.genreBadges,
                                genreSongs = state.genreSongs,
                                eventBadges = state.eventBadges,
                                songsHeard = state.listenedTracks.size,
                                albumsCompleted = state.completedAlbums.size,
                                onOpenLeaderboard = { navController.navigate("leaderboard") }
                            )
                        }
                    },
                    isSharing = state.isSharing,
                    isSharingAvailable = state.isSharingAvailable,
                    onSetSharing = viewModel::setSharing,
                    isPlayingSignature = playback?.blendId == SignatureCraft.ID && playback.isPlaying,
                    onPlaySignature = {
                        if (playback?.blendId == SignatureCraft.ID) viewModel.togglePlayPause()
                        else state.signatureBlend?.let { viewModel.playBlend(it) }
                    },
                    onOpenSignature = { navController.navigate("signature") },
                    contentPadding = padding
                )
            }
            composable("signature") {
                LaunchedEffect(Unit) { viewModel.refreshSignature() }
                state.signatureBlend?.let { blend ->
                    SignatureScreen(
                        blend = blend,
                        builtFrom = state.signatureSources,
                        isSharing = state.isSharing,
                        isSharingAvailable = state.isSharingAvailable,
                        named = state.membership.isAccess && state.profile.isPublic &&
                            !state.profile.anonymousPass && state.profile.username.isNotBlank(),
                        onSetSharing = viewModel::setSharing,
                        heard = state.listenedTracks + state.trackPlays.keys,
                        playingIndex = playback?.takeIf { it.blendId == blend.id && !it.isOutsideBlend }?.trackIndex,
                        onPlayTrack = { viewModel.playBlend(blend, it) },
                        onBack = { navController.popBackStack() },
                        contentPadding = padding
                    )
                }
            }
            composable("membership") {
                LaunchedEffect(Unit) { viewModel.openMembership() }
                MembershipScreen(
                    membership = state.membership,
                    signedIn = account != null,
                    atLimit = savedMixCount(state.shelf) >= COMMUNITY_MIX_LIMIT,
                    onPurchase = viewModel::purchase,
                    onRestore = viewModel::restorePurchases,
                    onSignIn = { navController.navigate("signin") },
                    onClose = { navController.popBackStack() },
                    contentPadding = padding
                )
            }
            composable(DISH_ROUTE) { entry ->
                val blendId = entry.arguments?.getString("blendId").orEmpty()
                val blend = viewModel.findBlend(blendId)
                if (blend == null) {
                    MissingBlend(onBack = { navController.popBackStack() })
                } else {
                    val isSaved = state.shelf.any { it.id == blend.id }
                    DishScreen(
                        blend = blend,
                        playingTrackIndex = if (playback?.blendId == blend.id && !playback.isOutsideBlend) playback.trackIndex else null,
                        addableTitle = addable?.takeIf { playback?.blendId == blend.id }
                            ?.let { "${it.title} · ${it.artist}" },
                        onAddTrack = viewModel::addPlayingTrack,
                        isPlaying = playback?.blendId == blend.id && playback.isPlaying && !playback.isOutsideBlend,
                        isSaved = isSaved,
                        isSignature = blend.id == state.signatureId,
                        isGuest = blendId.startsWith("guest-"),
                        canRemove = blendId.startsWith("guest-") && !isSaved,
                        onRemove = {
                            viewModel.removeGuestRecipe(blendId)
                            navController.popBackStack()
                        },
                        onToggleSignature = { viewModel.toggleSignature(blend) },
                        canGarnish = blendId.startsWith("mix-"),
                        onApplyGarnish = { garnish -> viewModel.applyGarnish(blend, garnish) },
                        note = state.notes[blendId].orEmpty(),
                        onNoteChange = { viewModel.updateNote(blendId, it) },
                        onBack = { navController.popBackStack() },
                        onPlayTrack = { index -> viewModel.playBlend(blend, index) },
                        onTogglePlay = viewModel::togglePlayPause,
                        onToggleSave = {
                            if (!viewModel.toggleShelf(blend) && !state.membership.isAccess) {
                                navController.navigate("membership")
                            }
                        },
                        isQueueing = state.isPouring,
                        onQueueSpotify = { viewModel.pourToSpotify(blend) }
                    )
                }
            }
        }
        }
    }

    if (feedbackOpen) {
        FeedbackSheet(
            concept = concept,
            message = feedbackMessage,
            onMessageChange = { feedbackMessage = it; feedbackError = null },
            email = feedbackEmail,
            onEmailChange = { feedbackEmail = it; feedbackError = null },
            isSending = feedbackSending,
            error = feedbackError,
            onSend = {
                val note = feedbackMessage.trim()
                val reply = feedbackEmail.trim()
                when {
                    note.isEmpty() -> feedbackError = concept.feedbackEmpty
                    reply.isNotEmpty() && (!reply.contains('@') || !reply.contains('.')) ->
                        feedbackError = concept.feedbackEmailInvalid
                    else -> {
                        feedbackSending = true
                        feedbackError = null
                        feedbackScope.launch {
                            val sent = try {
                                FeedbackSender.send(
                                    id = feedbackDraftId,
                                    message = note,
                                    replyEmail = reply,
                                    page = feedbackPage,
                                    conceptLabel = feedbackHouse,
                                    appVersion = feedbackVersion
                                )
                            } catch (e: Exception) {
                                false
                            }
                            withContext(Dispatchers.Main) {
                                feedbackSending = false
                                if (sent) {
                                    feedbackOpen = false
                                    feedbackMessage = ""
                                    feedbackEmail = ""
                                    feedbackDraftId = UUID.randomUUID().toString()
                                    Toast.makeText(
                                        shellContext,
                                        concept.feedbackSent,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    feedbackError = concept.feedbackFailed
                                }
                            }
                        }
                    }
                }
            },
            onDismiss = { if (!feedbackSending) feedbackOpen = false }
        )
    }

    // The Premium heads-up stands between the reader and Spotify's door —
    // shown wherever the connect flow starts, before any browser opens.
    if (state.isSpotifyPromptVisible) {
        AlertDialog(
            onDismissRequest = viewModel::dismissSpotifyPrompt,
            title = {
                Text(
                    text = concept.spotifyPremiumTitle,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = concept.spotifyPremiumNotice,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmConnectSpotify) {
                    Text(text = concept.spotifyPremiumContinueLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissSpotifyPrompt) {
                    Text(text = concept.spotifyPremiumCancelLabel)
                }
            }
        )
    }

    // Before the house crosses to the bar, a quick check at the door — the
    // toggle only proposes the switch; this dialog seals it.
    if (state.isBarPromptVisible) {
        AlertDialog(
            onDismissRequest = viewModel::dismissBarSwitch,
            title = {
                Text(
                    text = concept.barSwitchTitle,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = concept.barSwitchNotice,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmBarSwitch) {
                    Text(text = concept.barSwitchConfirm)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissBarSwitch) {
                    Text(text = concept.barSwitchCancel)
                }
            }
        )
    }
}

@Composable
/** The invitation for guests after a little browsing: sign in, or wave it away. */
private fun GuestSignInPrompt(
    onSignIn: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val concept = LocalConcept.current
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = concept.guestPromptTitle, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(text = concept.guestPromptBody, fontSize = 11.sp, lineHeight = 14.sp)
            }
            TextButton(onClick = onSignIn) {
                Text(text = concept.guestPromptSignInLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = concept.guestPromptDismissLabel,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun BarTabs(
    navController: NavHostController,
    currentRoute: String?,
    concept: Concept
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 0.dp,
        // The shell's column already carries the navigation-bar inset.
        windowInsets = WindowInsets(0, 0, 0, 0)
    ) {
        val backStackEntry by navController.currentBackStackEntryAsState()
        tabsFor(concept).forEach { tab ->
            val selected = backStackEntry?.destination?.hierarchy?.any { it.route == tab.route } == true ||
                currentRoute == tab.route
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (!selected) {
                        navController.navigate(tab.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.icon,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                },
                label = {
                    FitText(
                        text = tab.label,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

/** The Mix tab's primary action, seated directly above the tab bar. */
@Composable
private fun ShakeBar(
    enabled: Boolean,
    isShaking: Boolean,
    onShake: () -> Unit,
    modifier: Modifier = Modifier
) {
    val concept = LocalConcept.current
    val accent = MaterialTheme.colorScheme.primary
    val scale by animateFloatAsState(
        targetValue = if (isShaking) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = 600f),
        label = "shakeScale"
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            RaisedButton(
                onClick = onShake,
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(54.dp)
                    .scale(scale),
                shape = RoundedCornerShape(50)
            ) {
                FitText(
                    text = if (isShaking) concept.shakingLabel else concept.shakeLabel,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun MissingBlend(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(24.dp)) {
        Text(
            text = "That one has been cleared away.",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        RaisedButton(
            onClick = onBack,
            modifier = Modifier.padding(top = 16.dp)
        ) {
            Text("Back to the menu")
        }
    }
}

/** The house-wide notice of a scheduled deletion: countdown, undo, and the way to the desk. */
@Composable
private fun DeletionBanner(
    scheduledAt: Long,
    onUndo: () -> Unit,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val concept = LocalConcept.current
    val now = rememberTickingNow()
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onOpenAccount)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = concept.deletionPendingTitle(formatTimeLeft(scheduledAt - now)),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = concept.deletionBannerBody,
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                )
            }
            TextButton(onClick = onUndo) {
                Text(text = concept.deletionUndoLabel, fontSize = 12.sp)
            }
        }
    }
}
