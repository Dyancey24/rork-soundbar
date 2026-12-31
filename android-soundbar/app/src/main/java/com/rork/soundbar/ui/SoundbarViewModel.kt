package com.rork.soundbar.ui

import android.app.Application
import android.app.SearchManager
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rork.soundbar.data.AddFriendResult
import com.rork.soundbar.data.AuthManager
import com.rork.soundbar.data.AuthState
import com.rork.soundbar.data.savedMixCount
import com.rork.soundbar.data.mergeVisit
import com.rork.soundbar.data.VisitSong
import com.rork.soundbar.data.Plan
import com.rork.soundbar.data.MembershipState
import com.rork.soundbar.data.Membership
import com.rork.soundbar.data.GuestVisit
import com.rork.soundbar.data.COMMUNITY_MIX_LIMIT
import com.rork.soundbar.data.ACCESS_MIX_LIMIT
import com.rork.soundbar.data.Avatar
import com.rork.soundbar.data.Blend
import com.rork.soundbar.data.BlendBar
import com.rork.soundbar.data.CloudSync
import com.rork.soundbar.data.Garnish
import com.rork.soundbar.data.GarnishBar
import com.rork.soundbar.data.GenreCatalog
import com.rork.soundbar.data.GuestCard
import com.rork.soundbar.data.GuestExchange
import com.rork.soundbar.data.Ingredient
import com.rork.soundbar.data.LiveTrack
import com.rork.soundbar.data.LeaderboardData
import com.rork.soundbar.data.LeaderboardSync
import com.rork.soundbar.data.Profile
import com.rork.soundbar.data.Rewards
import com.rork.soundbar.data.randomAlias
import com.rork.soundbar.data.ShelfRepository
import com.rork.soundbar.data.ShelfState
import com.rork.soundbar.data.SignatureCraft
import com.rork.soundbar.data.SpotifyConnection
import com.rork.soundbar.data.SpotifyManager
import com.rork.soundbar.data.SpotifyQueueResult
import com.rork.soundbar.data.SpotifyRemote
import com.rork.soundbar.data.StreamingPlatform
import com.rork.soundbar.data.Track
import com.rork.soundbar.data.TrackLibrary
import com.rork.soundbar.data.TrackMatch
import com.rork.soundbar.ui.theme.Concept
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.TimeZone
import kotlin.coroutines.resume

/** What the simulated bar player is currently pouring through the speakers. */
data class Playback(
    val blendId: String,
    val trackIndex: Int,
    val positionSeconds: Int,
    val isPlaying: Boolean,
    /** Spotify is playing a song this blend doesn't hold, so no row is current. */
    val isOutsideBlend: Boolean = false
)

/**
 * Shelf-wide taste numbers. The detail fields back the tappable stat cards on
 * the shelf: the genre tally counts every genre appearance across saved and
 * served blends (garnishes included), totalPours sums every play, and
 * mixDaysCount is how many distinct days something was mixed.
 */
data class TasteStats(
    val blendsMixed: Int,
    val genresExplored: Int,
    val hoursListened: Int,
    val streakDays: Int,
    val genreTally: List<Pair<String, Int>> = emptyList(),
    val totalPours: Int = 0,
    val mixDaysCount: Int = 0,
    /** Last seven day keys ending today, oldest first — true where something was mixed. */
    val recentMixDays: List<Boolean> = emptyList()
)

data class SoundbarUiState(
    val baseGenreId: String = "jazz",
    val concept: Concept = Concept.BAR,
    val mix: List<Ingredient> = emptyList(),
    val shelf: List<Blend> = emptyList(),
    val playCounts: Map<String, Int> = emptyMap(),
    val notes: Map<String, String> = emptyMap(),
    val lastPlayed: Map<String, Long> = emptyMap(),
    val signatureId: String? = null,
    val signatureBlend: Blend? = null,
    /** Names of the most played mixes behind the signature. */
    val signatureSources: List<String> = emptyList(),
    val trackPlays: Map<String, Int> = emptyMap(),
    val shareId: String = "",
    val listenedSeconds: Long = 0L,
    val servedBlends: List<Blend> = emptyList(),
    val guests: List<GuestCard> = emptyList(),
    val isSharing: Boolean = false,
    val isSharingAvailable: Boolean = true,
    val playback: Playback? = null,
    /** Spotify's player is being watched, so its word outranks the house clock. */
    val isPlayerWatched: Boolean = false,
    /** Songs added from Spotify, by blend id. */
    val addedTracks: Map<String, List<Track>> = emptyMap(),
    val isShaking: Boolean = false,
    val selectedPlatform: StreamingPlatform = StreamingPlatform.SPOTIFY,
    /** The reader's Spotify account, once the PKCE handshake has connected it. */
    val spotify: SpotifyConnection = SpotifyConnection.Disconnected,
    val isPouring: Boolean = false,
    /** The Premium heads-up stands between the reader and Spotify's door. */
    val isSpotifyPromptVisible: Boolean = false,
    /** Before the house crosses to the bar, a quick check at the door. */
    val isBarPromptVisible: Boolean = false,
    /** The clean-listening choice: explicit tracks hide from menu, shelf, and skips. */
    val isExplicitFiltered: Boolean = false,
    /** True once the catalogue actually holds explicit tracks, so the offer is worth showing. */
    val hasExplicitContent: Boolean = false,
    /** The kitchen's soft evening lighting, when the bright morning is too loud. */
    val isKitchenDark: Boolean = false,
    /** The bar with its blinds up; off is the usual evening room. */
    val isBarBright: Boolean = false,
    val stats: TasteStats = TasteStats(0, 0, 0, 0),
    val isSyncing: Boolean = false,
    /** Rewards ledger: total points, badges with levels, and limited event badges. */
    val points: Long = 0L,
    val listenedTracks: Set<String> = emptySet(),
    val completedAlbums: Set<String> = emptySet(),
    val genreBadges: Set<String> = emptySet(),
    val genreSongs: Map<String, Int> = emptyMap(),
    val eventBadges: Set<String> = emptySet(),
    /** The reader's chosen name, mark, and the public-profile opt-in. */
    val profile: Profile = Profile(),
    /** The friends leaderboard, once this account has one in the cloud. */
    val leaderboard: LeaderboardData? = null,
    val isLeaderboardLoading: Boolean = false,
    /** The Access membership; Community until it says otherwise. */
    val membership: MembershipState = MembershipState()
)

/** How a cloud meeting ended, so a manual refresh can tell the reader what happened. */
private enum class SyncResult { APPLIED, CURRENT, FAILED }

class SoundbarViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ShelfRepository(application)
    private val _uiState = MutableStateFlow(SoundbarUiState())
    val uiState: StateFlow<SoundbarUiState> = _uiState.asStateFlow()

    /**
     * The song Spotify's own player is pouring right now — real title,
     * artist, artwork and progress. Null until Spotify has answered for the
     * blend in play.
     */
    private val _liveNow = MutableStateFlow<LiveTrack?>(null)
    val liveNow: StateFlow<LiveTrack?> = _liveNow.asStateFlow()

    private var mixDays: List<Long> = emptyList()

    /**
     * The last saved shelf — the values a guest's session-only settings,
     * profile and rewards fall back to, since guests are never written.
     */
    private var trackedBaseline: ShelfState? = null
    private var tickerJob: Job? = null

    /** The Spotify pour in flight, cancelled whenever a newer play arrives. */
    private var pourJob: Job? = null

    /** The conductor's door into the Spotify app on this very phone. */
    private val spotifyRemote: SpotifyRemote by lazy { SpotifyRemote.get(getApplication()) }

    /** The exact recordings of the latest pour, each tied to its blend position. */
    @Volatile
    private var pouredBlendId: String? = null
    @Volatile
    private var pouredUris: Map<String, Int> = emptyMap()

    /**
     * Right after a play press Spotify still reports the previous song; until
     * this moment passes, reports from outside the blend are not believed.
     */
    @Volatile
    private var settleUntil = 0L
    private var settleJob: Job? = null
    private var noteSaveJob: Job? = null
    private var profilePushJob: Job? = null
    private var exchange: GuestExchange? = null
    private var sharingEnabled: Boolean = false
    private val auth: AuthManager by lazy { AuthManager.get(getApplication()) }
    private val cloudSync: CloudSync by lazy { CloudSync(auth) }
    private val leaderboardSync: LeaderboardSync by lazy { LeaderboardSync(auth) }
    private val spotifyManager: SpotifyManager by lazy { SpotifyManager.get(getApplication()) }
    private val syncScope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO +
            CoroutineExceptionHandler { _, e ->
                android.util.Log.w("SoundbarViewModel", "Background task failed", e)
            }
    )
    private var syncJob: Job? = null
    private var hasSynced = false

    /**
     * The account whose shelf this phone is holding. Until a sign-in's merge is
     * done it differs from the signed-in id, and writes stay guest-safe.
     */
    @Volatile
    private var mergedUserId: String? = null
    private var visit = GuestVisit()
    private var holdsVisit = false
    private val cloudLock = Mutex()

    private val isGuestSession: Boolean
        get() {
            val user = (auth.state.value as? AuthState.SignedIn)?.user
            return user == null || user.id != mergedUserId
        }

    init {
        Membership.configure(application)
        val stored = restore()
        applyStored(stored)
        val signedInId = (auth.state.value as? AuthState.SignedIn)?.user?.id
        val held = repository.loadVisit()
        if (held != null) {
            // Back from the inbox: the visit carries on where it was left.
            visit = held
            holdsVisit = true
            applyStored(mergeVisit(stored, stored, held, stored.blends))
            trackedBaseline = stored
        } else if (signedInId != null) {
            // Already signed in when the app opened: this shelf is theirs.
            if (repository.ownerId == null) repository.ownerId = signedInId
            if (repository.ownerId == signedInId) mergedUserId = signedInId
        }
        // The clean-filter offer only matters once the catalogue holds explicit tracks.
        _uiState.update { it.copy(hasExplicitContent = TrackLibrary.hasExplicit) }
        // Deal a board name once, on first run — the leaderboard always has
        // something to call this reader before they pick a username.
        if (_uiState.value.profile.boardAlias.isBlank()) {
            _uiState.update { it.copy(profile = it.profile.copy(boardAlias = randomAlias())) }
            persist()
        }
        _uiState.update {
            it.copy(mix = listOf(Ingredient("dreampop", 1), Ingredient("soul", 2)))
        }
        if (_uiState.value.shareId.isBlank()) {
            _uiState.update { it.copy(shareId = java.util.UUID.randomUUID().toString()) }
            persist()
        }
        refreshSignature()
        startSignature()
        if (sharingEnabled) setSharing(true)

        // Whenever an account signs in, meet its shelf in the cloud and put
        // its fresh score on the friends board.
        syncScope.launch {
            var wasSignedIn = auth.state.value is AuthState.SignedIn
            var lastId: String? = null
            auth.state.collect { signed ->
                if (signed is AuthState.SignedIn) {
                    wasSignedIn = true
                    if (signed.user.id != lastId) {
                        lastId = signed.user.id
                        launch { Membership.signIn(signed.user.id) }
                        syncNow()
                        withContext(Dispatchers.Main) { shareSignature() }
                    }
                } else {
                    if (wasSignedIn) {
                        wasSignedIn = false
                        lastId = null
                        endMemberSession()
                        withContext(Dispatchers.Main) { shareSignature() }
                    }
                    if (signed is AuthState.EmailConfirmationPending) {
                        holdsVisit = true
                        withContext(Dispatchers.Main) { persist() }
                    }
                }
            }
        }

        // A change of tier changes what the board and the pass may show.
        viewModelScope.launch {
            Membership.state.collect { membership ->
                val before = _uiState.value.membership
                _uiState.update { it.copy(membership = membership) }
                if (before.isKnown != membership.isKnown || before.isAccess != membership.isAccess) {
                    exchange?.setSender(publicSenderName(), publicSenderAvatar())
                    pushLeaderboardScore()
                }
            }
        }

        // The reader's Spotify connection rides along with the house's own
        // state, and every turn of it is said out loud: connected, cancelled,
        // or failed — never dead air. A play pressed before connecting pours
        // the moment the connection lands.
        syncScope.launch {
            var previous: SpotifyConnection = spotifyManager.state.value
            spotifyManager.state.collect { connection ->
                _uiState.update { it.copy(spotify = connection) }
                val concept = _uiState.value.concept
                when {
                    connection is SpotifyConnection.Connected &&
                        previous is SpotifyConnection.Connecting -> {
                        toast(concept.spotifyJustConnectedMessage(connection.displayName))
                        // The conductor's door opens with the account's: the
                        // next pour plays on this phone without leaving the house.
                        spotifyRemote.whenConnected(onReady = {})
                    }
                    connection is SpotifyConnection.Failed -> {
                        toast(connection.message)
                        spotifyManager.acknowledgeFailure()
                    }
                    connection is SpotifyConnection.Disconnected &&
                        previous is SpotifyConnection.Connecting -> {
                        toast(concept.spotifyConnectCancelledMessage)
                    }
                }
                previous = connection
            }
        }

        // Spotify's real player is the truth about what is playing.
        viewModelScope.launch {
            spotifyRemote.live.collect { applyLive(it) }
        }
        viewModelScope.launch {
            spotifyRemote.watching.collect { watched ->
                _uiState.update { it.copy(isPlayerWatched = watched) }
            }
        }

        // A house that opens already connected gets its conductor warmed up
        // right away, so the first play press is heard without a wait.
        if (spotifyManager.state.value is SpotifyConnection.Connected) {
            spotifyRemote.whenConnected(onReady = {})
        }
    }

    /**
     * Maps a stored shelf onto the house — used for the local file and the
     * cloud snapshot alike. Playback and sharing are left alone.
     */
    private fun applyStored(stored: ShelfState) {
        _uiState.update {
            it.copy(
                shelf = stored.blends,
                playCounts = stored.playCounts,
                listenedSeconds = stored.listenedSeconds,
                concept = Concept.fromId(stored.concept),
                notes = stored.notes,
                lastPlayed = stored.lastPlayed,
                signatureId = stored.signatureId,
                signatureBlend = stored.signatureBlend,
                trackPlays = stored.trackPlays,
                shareId = stored.shareId.ifBlank { it.shareId },
                guests = stored.guestRecipes,
                selectedPlatform = StreamingPlatform.fromId(stored.platform),
                isExplicitFiltered = stored.isExplicitFiltered,
                isKitchenDark = stored.isKitchenDark,
                isBarBright = stored.isBarBright,
                points = stored.points,
                listenedTracks = stored.listenedTracks,
                completedAlbums = stored.completedAlbums,
                genreBadges = stored.genreBadges,
                genreSongs = stored.genreSongs,
                eventBadges = stored.eventBadges,
                profile = stored.profile,
                addedTracks = stored.addedTracks
            )
        }
        mixDays = stored.mixDays
        sharingEnabled = stored.sharingEnabled
        trackedBaseline = stored
        recomputeStats()
    }

    /**
     * Meets the account's cloud shelf. A guest's visit, or a shelf that last
     * belonged to someone else, is merged so the account loses nothing; the
     * same member's own shelf follows the newest write.
     */
    private fun syncNow() {
        syncScope.launch {
            meetCloud()
            pushLeaderboardScore()
        }
    }

    /** The shared pull/merge/push core behind sign-in sync and manual refresh. */
    private suspend fun meetCloud(): SyncResult = cloudLock.withLock {
        val userId = (auth.state.value as? AuthState.SignedIn)?.user?.id ?: return SyncResult.FAILED
        val snapshot = cloudSync.pull()
        // Signed out, or someone else signed in, while the cloud was answering.
        if ((auth.state.value as? AuthState.SignedIn)?.user?.id != userId) return SyncResult.FAILED
        val owner = repository.ownerId
        val sameOwner = owner == userId
        if (snapshot == null) {
            if (sameOwner && captureVisit().isEmpty) {
                finishMerge(userId)
            } else {
                // Keep the visit safe until the cloud can be reached.
                holdsVisit = true
                withContext(Dispatchers.Main) { persist() }
            }
            return SyncResult.FAILED
        }
        return withContext(Dispatchers.Main) {
            val remote = snapshot.state
            val current = captureVisit()
            val local = repository.load()
            val result = if (mergedUserId != userId && (!current.isEmpty || !sameOwner)) {
                val anotherAccount = owner != null && !sameOwner
                val base = when {
                    remote == null && anotherAccount -> seedShelf()
                    remote == null -> local
                    sameOwner && local.updatedAt > remote.updatedAt -> local
                    else -> remote
                }
                // Another member's mixes stay theirs; only this visit's come along.
                val adopted = _uiState.value.shelf.filter {
                    it.id in current.savedMixIds || (owner == null && !it.id.startsWith("house-"))
                }
                val source = if (anotherAccount) ShelfState() else local
                val merged = mergeVisit(base, source, current, adopted)
                repository.save(merged)
                applyStored(merged)
                SyncResult.APPLIED
            } else if (remote != null && remote.updatedAt >= local.updatedAt) {
                repository.save(remote)
                applyStored(remote)
                SyncResult.APPLIED
            } else {
                SyncResult.CURRENT
            }
            finishMerge(userId)
            refreshSignature()
            if (result != SyncResult.APPLIED || remote == null || repository.load() != remote) {
                val latest = repository.load()
                syncScope.launch { cloudSync.push(latest) }
            }
            result
        }
    }

    private fun finishMerge(userId: String) {
        repository.ownerId = userId
        repository.saveVisit(null)
        visit = GuestVisit()
        holdsVisit = false
        mergedUserId = userId
        hasSynced = true
    }

    private suspend fun endMemberSession() {
        syncJob?.cancel()
        profilePushJob?.cancel()
        hasSynced = false
        mergedUserId = null
        visit = GuestVisit()
        holdsVisit = false
        repository.saveVisit(null)
        _uiState.update { it.copy(leaderboard = null) }
        Membership.signOut()
    }

    /** The visit so far: what was heard and saved, plus the settings changed from the stored ones. */
    private fun captureVisit(): GuestVisit {
        if (!isGuestSession) return GuestVisit()
        val state = _uiState.value
        val base = trackedBaseline ?: return visit
        return visit.copy(
            concept = state.concept.id.takeIf { it != base.concept },
            platform = state.selectedPlatform.id.takeIf { it != base.platform },
            isExplicitFiltered = state.isExplicitFiltered.takeIf { it != base.isExplicitFiltered },
            isKitchenDark = state.isKitchenDark.takeIf { it != base.isKitchenDark },
            isBarBright = state.isBarBright.takeIf { it != base.isBarBright },
            sharingEnabled = sharingEnabled.takeIf { it != base.sharingEnabled },
            username = state.profile.username.takeIf { it != base.profile.username },
            avatar = state.profile.avatar.takeIf { it != base.profile.avatar },
            anonymousPass = state.profile.anonymousPass.takeIf { it != base.profile.anonymousPass }
        )
    }

    /**
     * Manual pull-to-refresh: fetches the account's cloud shelf right now and
     * tells the reader what came of it.
     */
    fun refreshFromCloud() {
        if (_uiState.value.isSyncing) return
        if (auth.state.value !is AuthState.SignedIn) return
        _uiState.update { it.copy(isSyncing = true) }
        syncScope.launch {
            val outcome = meetCloud()
            Membership.refresh()
            _uiState.update { it.copy(isSyncing = false) }
            withContext(Dispatchers.Main) {
                val concept = _uiState.value.concept
                val message = when (outcome) {
                    SyncResult.APPLIED -> concept.syncUpdatedMessage
                    SyncResult.CURRENT -> concept.syncCurrentMessage
                    SyncResult.FAILED -> concept.syncFailedMessage
                }
                Toast.makeText(getApplication(), message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    // region leaderboard

    /** Pulls the friends leaderboard, registering the account under its name first. */
    fun loadLeaderboard() {
        if (_uiState.value.isLeaderboardLoading) return
        if (auth.state.value !is AuthState.SignedIn) return
        _uiState.update { it.copy(isLeaderboardLoading = true) }
        syncScope.launch {
            // While the tier is still unanswered, read the board without renaming on it.
            val name = boardName()
            val data = if (name == null || leaderboardSync.ensureProfile(name, boardAvatar()) != null) {
                leaderboardSync.fetch()
            } else {
                null
            }
            _uiState.update { it.copy(leaderboard = data, isLeaderboardLoading = false) }
        }
    }

    /** Adds the player behind a friend code, then re-reads the board. */
    fun addFriend(rawCode: String) {
        val code = rawCode.trim()
        if (code.isEmpty()) return
        syncScope.launch {
            val outcome = leaderboardSync.addFriend(code)
            if (outcome is AddFriendResult.Confirmed || outcome is AddFriendResult.Invited) {
                leaderboardSync.fetch()?.let { data ->
                    _uiState.update { it.copy(leaderboard = data) }
                }
            }
            val concept = _uiState.value.concept
            val message = when (outcome) {
                is AddFriendResult.Confirmed -> concept.friendClinkedMessage(outcome.player.name)
                is AddFriendResult.Invited -> concept.friendInvitedMessage(outcome.player.name)
                AddFriendResult.UnknownCode -> concept.friendNotFoundMessage
                AddFriendResult.OwnCode -> concept.friendOwnCodeMessage
                AddFriendResult.Failed -> concept.leaderboardFailedMessage
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(getApplication(), message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    /** Clinks back on an incoming invite, then re-reads the board. */
    fun acceptInvite(playerId: String) {
        syncScope.launch {
            val friend = leaderboardSync.acceptInvite(playerId)
            if (friend != null) {
                leaderboardSync.fetch()?.let { data ->
                    _uiState.update { it.copy(leaderboard = data) }
                }
            }
            val concept = _uiState.value.concept
            val message = if (friend != null) {
                concept.friendClinkedMessage(friend.name)
            } else {
                concept.leaderboardFailedMessage
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(getApplication(), message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    /** Passes on an incoming invite — or takes back one we sent — then refreshes. */
    fun declineInvite(playerId: String) {
        syncScope.launch {
            val declined = leaderboardSync.declineInvite(playerId)
            if (declined) {
                leaderboardSync.fetch()?.let { data ->
                    _uiState.update { it.copy(leaderboard = data) }
                }
            }
            val concept = _uiState.value.concept
            val message = if (declined) {
                concept.friendPassedMessage
            } else {
                concept.leaderboardFailedMessage
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(getApplication(), message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    /** Takes a friend off the board, then re-reads it. */
    fun removeFriend(friendId: String) {
        syncScope.launch {
            val removed = leaderboardSync.removeFriend(friendId)
            if (removed) {
                leaderboardSync.fetch()?.let { data ->
                    _uiState.update { it.copy(leaderboard = data) }
                }
            }
            val concept = _uiState.value.concept
            withContext(Dispatchers.Main) {
                val message = if (removed) {
                    concept.friendRemovedMessage
                } else {
                    concept.leaderboardFailedMessage
                }
                Toast.makeText(getApplication(), message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    /** Offers the current point total to the cloud board; cheap, monotonic, idempotent. */
    private fun pushLeaderboardScore() {
        val name = boardName() ?: return
        val points = _uiState.value.points
        syncScope.launch { leaderboardSync.pushScore(points, name, boardAvatar()) }
    }

    /**
     * The name the board shows: the chosen username, otherwise the house-dealt
     * alias — the account's own name never leaves the device for the board.
     */
    private fun boardName(): String? {
        if (auth.state.value !is AuthState.SignedIn) return null
        val state = _uiState.value
        if (!state.membership.isKnown) return null
        val profile = state.profile
        val chosen = if (state.membership.isAccess) profile.username else ""
        return chosen.ifBlank { profile.boardAlias }.ifBlank { null }
    }

    /** A public profile is an Access perk; a lapsed one stays private until they return. */
    private fun publicProfile(): Profile? =
        _uiState.value.takeIf { it.membership.isAccess }?.profile?.takeIf { it.isPublic }

    /** The mark the board shows — only when the profile is public. */
    private fun boardAvatar(): Avatar? = publicProfile()?.avatar

    // endregion

    // region profile

    /**
     * Saves the reader's username, mark, and opt-in. The shelf persists right
     * away, the pass updates what it advertises, and the cloud board follows
     * on a short debounce so typing never spams it.
     */
    fun updateProfile(username: String, avatar: Avatar?, isPublic: Boolean, anonymousPass: Boolean) {
        val cleaned = username.trim().replace(Regex("\\s+"), " ").take(MAX_USERNAME)
        _uiState.update {
            it.copy(
                profile = it.profile.copy(
                    username = cleaned,
                    avatar = avatar,
                    isPublic = isPublic,
                    anonymousPass = anonymousPass
                )
            )
        }
        persist()
        exchange?.setSender(publicSenderName(), publicSenderAvatar())
        scheduleProfilePush()
    }

    /** Deals a fresh board name for a reader who hasn't chosen a username. */
    fun regenerateAlias() {
        val state = _uiState.value
        if (state.membership.isAccess && state.profile.username.isNotBlank()) return
        _uiState.update { it.copy(profile = it.profile.copy(boardAlias = randomAlias())) }
        persist()
        scheduleProfilePush()
    }

    /**
     * The identity riding the pass: name and mark only when the profile is
     * public AND anonymous passes are off — otherwise the playlist travels
     * alone, exactly as a private reader's does.
     */
    private fun publicSenderName(): String? =
        publicProfile()?.takeIf { !it.anonymousPass }?.username?.takeIf { it.isNotBlank() }

    private fun publicSenderAvatar(): Avatar? = publicProfile()?.takeIf { !it.anonymousPass }?.avatar

    private fun scheduleProfilePush() {
        if (auth.state.value !is AuthState.SignedIn) return
        profilePushJob?.cancel()
        profilePushJob = syncScope.launch {
            delay(PROFILE_PUSH_DEBOUNCE_MILLIS)
            val name = boardName() ?: return@launch
            leaderboardSync.pushScore(_uiState.value.points, name, boardAvatar())
        }
    }

    // endregion

    /** Debounced cloud push after every local save. */
    private fun scheduleSync() {
        if (!hasSynced || auth.state.value !is AuthState.SignedIn) return
        syncJob?.cancel()
        syncJob = syncScope.launch {
            delay(SYNC_DEBOUNCE_MILLIS)
            cloudSync.push(repository.load())
        }
    }

    /**
     * On open, the house automatically pours the user's signature playlist —
     * no play-count bump, it is simply what greets them.
     */
    private fun startSignature() {
        val state = _uiState.value
        val blend = state.signatureBlend ?: return
        if (blend.tracks.isEmpty()) return
        _uiState.update { it.copy(playback = Playback(blend.id, 0, 0, true)) }
        startTicker()
    }

    /**
     * Recrafts the signature from the listening history. While it is the thing
     * pouring, songs are only added at the end so the needle never jumps.
     */
    fun refreshSignature() {
        val state = _uiState.value
        val ids = state.shelf.map { it.id } + state.playCounts.keys + listOfNotNull(state.signatureId)
        val mixes = ids.distinct().filter { it != SignatureCraft.ID }.mapNotNull { findBlendIn(state, it) }
        val crafted = SignatureCraft.craft(
            mixes = mixes,
            playCounts = state.playCounts,
            trackPlays = state.trackPlays,
            heard = state.listenedTracks,
            genreSongs = state.genreSongs,
            starredId = state.signatureId,
            cleanOnly = state.isExplicitFiltered,
            seed = state.shareId,
            concept = state.concept
        )
        var blend = crafted?.blend
        val current = state.signatureBlend
        if (blend != null && current != null && state.playback?.blendId == SignatureCraft.ID) {
            val have = current.tracks.map(::songKey).toSet()
            val added = blend.tracks.filter { songKey(it) !in have }
                .take((SignatureCraft.MAX_SONGS - current.tracks.size).coerceAtLeast(0))
            blend = blend.copy(tracks = current.tracks + added)
        }
        val sources = crafted?.builtFrom.orEmpty()
        if (blend == current && sources == state.signatureSources) return
        _uiState.update { it.copy(signatureBlend = blend, signatureSources = sources) }
        if (blend != current) {
            persist()
            shareSignature()
        }
    }

    private fun shareSignature() {
        exchange?.updateSignature(currentSignature(), _uiState.value.shareId)
    }

    /** First launch stocks the shelf so the cabinet never opens empty. */
    private fun restore(): ShelfState {
        val stored = repository.load()
        if (stored.seeded) return stored
        val seeded = seedShelf()
        repository.save(seeded)
        return seeded
    }

    /** The house examples and history a new shelf starts with. */
    private fun seedShelf(): ShelfState = ShelfState(
            blends = BlendBar.classics(Concept.BAR) + BlendBar.tonight(Concept.BAR).drop(1),
            playCounts = mapOf(
                "house-midnight-espresso" to 21,
                "house-velvet-tiramisu" to 14,
                "house-bitter-sunset" to 9,
                "house-gin-tonicic" to 5,
                "house-caramel-apple" to 3
            ),
            lastPlayed = mapOf(
                "house-midnight-espresso" to System.currentTimeMillis() - 3L * 60 * 60 * 1000,
                "house-velvet-tiramisu" to System.currentTimeMillis() - 26L * 60 * 60 * 1000,
                "house-bitter-sunset" to System.currentTimeMillis() - 3L * 24 * 60 * 60 * 1000,
                "house-gin-tonicic" to System.currentTimeMillis() - 6L * 24 * 60 * 60 * 1000,
                "house-caramel-apple" to System.currentTimeMillis() - 9L * 24 * 60 * 60 * 1000
            ),
            listenedSeconds = 86L * 3600L,
            mixDays = listOf(today()),
            seeded = true
        )

    // region mixing

    fun selectBase(genreId: String) {
        _uiState.update { it.copy(baseGenreId = genreId, mix = emptyList()) }
    }

    fun addIngredient(genreId: String) {
        _uiState.update { state ->
            if (state.mix.any { it.genreId == genreId } || state.mix.size >= MAX_INGREDIENTS) {
                state
            } else {
                state.copy(mix = state.mix + Ingredient(genreId, 1))
            }
        }
    }

    fun removeIngredient(genreId: String) {
        _uiState.update { state -> state.copy(mix = state.mix.filterNot { it.genreId == genreId }) }
    }

    fun adjustDose(genreId: String, delta: Int) {
        _uiState.update { state ->
            val updated = state.mix.mapNotNull { ingredient ->
                if (ingredient.genreId != genreId) {
                    ingredient
                } else {
                    val parts = ingredient.parts + delta
                    if (parts <= 0) null else ingredient.copy(parts = parts.coerceAtMost(MAX_PARTS))
                }
            }
            state.copy(mix = updated)
        }
    }

    fun clearMix() {
        _uiState.update { it.copy(mix = emptyList()) }
    }

    /**
     * Shakes the current recipe into a served blend. Runs a short shake beat so
     * the button press has weight, then returns the new blend id to navigate to.
     */
    fun shake(onServed: (String) -> Unit) {
        if (_uiState.value.isShaking) return
        _uiState.update { it.copy(isShaking = true) }
        viewModelScope.launch {
            delay(SHAKE_MILLIS)
            val state = _uiState.value
            val blend = BlendBar.mix(state.baseGenreId, state.mix, concept = state.concept)
            mixDays = (mixDays + today()).distinct().takeLast(120)
            _uiState.update {
                it.copy(servedBlends = it.servedBlends + blend, isShaking = false)
            }
            persist()
            recomputeStats()
            refreshSignature()
            onServed(blend.id)
        }
    }

    // endregion

    // region concept

    /**
     * Swaps the house between the bright kitchen and the dark bar. The bar is a
     * different room entirely — lights down, different wood, different words —
     * so the reader confirms the crossing before it happens.
     */
    fun toggleConcept() {
        if (_uiState.value.concept == Concept.KITCHEN) {
            _uiState.update { it.copy(isBarPromptVisible = true) }
            return
        }
        switchConcept(Concept.KITCHEN)
    }

    /** The reader confirmed the crossing — lights down, the bar opens. */
    fun confirmBarSwitch() {
        _uiState.update { it.copy(isBarPromptVisible = false) }
        switchConcept(Concept.BAR)
    }

    /** The reader stays in the kitchen after all. */
    fun dismissBarSwitch() {
        _uiState.update { it.copy(isBarPromptVisible = false) }
    }

    private fun switchConcept(target: Concept) {
        _uiState.update { it.copy(concept = target) }
        persist()
        refreshSignature()
    }

    /** Chooses the streaming house that play presses open. */
    fun setPlatform(platform: StreamingPlatform) {
        if (_uiState.value.selectedPlatform == platform) return
        _uiState.update { it.copy(selectedPlatform = platform) }
        persist()
    }

    /** Turns the clean filter on or off — explicit tracks hide everywhere at once. */
    fun setExplicitFiltered(enabled: Boolean) {
        if (_uiState.value.isExplicitFiltered == enabled) return
        _uiState.update { it.copy(isExplicitFiltered = enabled) }
        persist()
        refreshSignature()
    }

    /** The "Lights?" switch: daytime when on, evening when off, remembered per room. */
    fun setLights(on: Boolean) {
        _uiState.update {
            if (it.concept == Concept.KITCHEN) it.copy(isKitchenDark = !on) else it.copy(isBarBright = on)
        }
        persist()
    }

    // endregion

    // region shelf

    fun findBlend(id: String): Blend? = findBlendIn(_uiState.value, id)

    private fun findBlendIn(state: SoundbarUiState, id: String): Blend? {
        if (id == SignatureCraft.ID) return state.signatureBlend
        val stored = state.servedBlends.firstOrNull { it.id == id }
            ?: state.shelf.firstOrNull { it.id == id }
            ?: state.guests.firstOrNull { it.blend.id == id }?.blend
        val blend = if (stored != null) BlendBar.adapt(stored, state.concept) else BlendBar.findHouseBlend(id, state.concept)
        return blend?.let { withAdded(it, state.addedTracks[id].orEmpty()) }
    }

    private fun withAdded(blend: Blend, added: List<Track>): Blend {
        val fresh = added.filter { extra -> blend.tracks.none { songKey(it) == songKey(extra) } }
        return if (fresh.isEmpty()) blend else blend.copy(tracks = blend.tracks + fresh)
    }

    // region following Spotify

    /** Moves the house to whatever Spotify says it is playing. */
    private fun applyLive(live: LiveTrack?) {
        if (live == null) {
            _liveNow.value = null
            return
        }
        val state = _uiState.value
        val playback = state.playback
        val blend = playback?.let { findBlendIn(state, it.blendId) }
        if (playback != null && blend != null) {
            val poured = if (pouredBlendId == blend.id) pouredUris else emptyMap()
            val match = TrackMatch.indexOf(blend, live, poured, playback.trackIndex)
            if (System.currentTimeMillis() < settleUntil) {
                if (match == null || (poured.isNotEmpty() && live.uri !in poured)) return
                settleUntil = 0L
            }
            // The report is accepted: record it, then move the house to it.
            _liveNow.value = live
            val next = playback.copy(
                trackIndex = match ?: playback.trackIndex,
                positionSeconds = (live.positionNowMs() / 1000).toInt(),
                isPlaying = live.isPlaying,
                isOutsideBlend = match == null
            )
            if (next != playback) _uiState.update { it.copy(playback = next) }
            if (next.isPlaying && tickerJob?.isActive != true) startTicker()
            return
        }
        // No house session behind this song: the chosen player's report
        // stands on its own, and the bar shows what Spotify is pouring.
        _liveNow.value = live
    }

    /** Holds off stale reports, then reads Spotify again once the wait is over. */
    private fun settle(millis: Long) {
        settleUntil = System.currentTimeMillis() + millis
        settleJob?.cancel()
        settleJob = viewModelScope.launch {
            delay(millis + 100)
            applyLive(spotifyRemote.live.value)
        }
    }

    /** Adds the song Spotify is playing to the loaded blend's track list. */
    fun addPlayingTrack() {
        val live = _liveNow.value ?: return
        val uri = live.uri?.takeIf { it.startsWith("spotify:track:") } ?: return
        val playback = _uiState.value.playback ?: return
        val blend = findBlend(playback.blendId) ?: return
        val track = Track(
            title = live.title,
            artist = live.artist,
            seconds = (live.durationMs / 1000).toInt(),
            genreId = blend.baseGenreId,
            spotifyUri = uri
        )
        if (blend.tracks.any { songKey(it) == songKey(track) }) return
        _uiState.update { state ->
            fun grow(b: Blend) = if (b.id == blend.id) withAdded(b, listOf(track)) else b
            state.copy(
                addedTracks = state.addedTracks + (blend.id to (state.addedTracks[blend.id].orEmpty() + track)),
                shelf = state.shelf.map(::grow),
                servedBlends = state.servedBlends.map(::grow),
                guests = state.guests.map { it.copy(blend = grow(it.blend)) }
            )
        }
        applyLive(spotifyRemote.live.value)
        persist()
        Toast.makeText(getApplication(), _uiState.value.concept.trackAddedMessage(blend.name), Toast.LENGTH_SHORT).show()
    }

    // endregion

    fun isOnShelf(id: String): Boolean = _uiState.value.shelf.any { it.id == id }

    /** Saves or removes a mix. False means the shelf is full for this tier and nothing changed. */
    fun toggleShelf(blend: Blend): Boolean {
        val current = _uiState.value
        val removing = current.shelf.any { it.id == blend.id }
        val isAccess = current.membership.isAccess
        val limit = if (isAccess) ACCESS_MIX_LIMIT else COMMUNITY_MIX_LIMIT
        if (!removing && !blend.id.startsWith("house-") && savedMixCount(current.shelf) >= limit) {
            if (isAccess) viewModelScope.launch { toast(current.concept.shelfFullMessage) }
            return false
        }
        if (isGuestSession) {
            visit = visit.copy(
                savedMixIds = if (removing) visit.savedMixIds - blend.id else visit.savedMixIds + blend.id
            )
        }
        _uiState.update { state ->
            if (removing) {
                state.copy(shelf = state.shelf.filterNot { it.id == blend.id })
            } else {
                // Saving a guest recipe adopts it into the personal book; the
                // guest- prefix stays on the id, so the badge follows it
                // everywhere and across restarts.
                state.copy(
                    shelf = state.shelf + blend,
                    guests = state.guests.filterNot { it.blend.id == blend.id }
                )
            }
        }
        persist()
        recomputeStats()
        refreshSignature()
        return true
    }

    /** Gives a saved mix a new name — an Access perk; house examples keep theirs. */
    fun renameBlend(id: String, rawName: String) {
        val name = rawName.trim().replace(Regex("\\s+"), " ").take(MAX_MIX_NAME)
        if (name.isEmpty() || id.startsWith("house-") || !_uiState.value.membership.isAccess) return
        fun rename(blend: Blend) = if (blend.id == id) blend.copy(name = name) else blend
        _uiState.update { state ->
            state.copy(
                shelf = state.shelf.map(::rename),
                servedBlends = state.servedBlends.map(::rename),
                guests = state.guests.map { it.copy(blend = rename(it.blend)) },
                signatureBlend = state.signatureBlend?.let(::rename)
            )
        }
        persist()
        refreshSignature()
    }

    fun openMembership() {
        Membership.clearNotice()
        viewModelScope.launch { Membership.refresh() }
    }

    fun purchase(activity: android.app.Activity, plan: Plan) {
        viewModelScope.launch { Membership.purchase(activity, plan) }
    }

    fun restorePurchases() {
        viewModelScope.launch {
            Membership.restore()
            Membership.state.value.notice?.let { toast(_uiState.value.concept.membershipNotice(it)) }
        }
    }

    /** Stars or unstars a blend as the user's signature playlist. */
    fun toggleSignature(blend: Blend) {
        _uiState.update { state ->
            state.copy(signatureId = if (state.signatureId == blend.id) null else blend.id)
        }
        persist()
        refreshSignature()
    }

    /**
     * Tops a served blend with a garnish — a splash of a genre, a twist of an
     * artist, or one more song. The updated blend replaces itself everywhere it
     * lives: tonight's serves and the shelf, if it was saved.
     */
    fun applyGarnish(blend: Blend, garnish: Garnish) {
        val updated = GarnishBar.apply(blend, garnish)
        if (updated == blend) return
        _uiState.update { state ->
            state.copy(
                servedBlends = state.servedBlends.map { if (it.id == updated.id) updated else it },
                shelf = state.shelf.map { if (it.id == updated.id) updated else it }
            )
        }
        persist()
        recomputeStats()
    }

    /** Saves a margin note written on a recipe card; blank notes are erased. */
    fun updateNote(blendId: String, note: String) {
        _uiState.update { state ->
            val cleaned = note.trim()
            if (cleaned.isEmpty()) {
                if (state.notes.containsKey(blendId)) state.copy(notes = state.notes - blendId) else state
            } else {
                state.copy(notes = state.notes + (blendId to cleaned))
            }
        }
        scheduleNoteSave()
    }

    private fun scheduleNoteSave() {
        noteSaveJob?.cancel()
        noteSaveJob = viewModelScope.launch {
            delay(NOTE_SAVE_MILLIS)
            persist()
        }
    }

    // endregion

    // region guests

    /** Only signed-in listeners pass their signature; guests just collect. */
    private fun currentSignature(): Blend? {
        if (auth.state.value !is AuthState.SignedIn) return null
        return _uiState.value.signatureBlend
    }

    /**
     * Opts in or out of the nearby guest exchange. While on, the signature
     * playlist is advertised automatically and guest recipes are collected
     * without any prompt — only playlist data ever crosses the air.
     */
    fun setSharing(enabled: Boolean) {
        sharingEnabled = enabled
        if (enabled) {
            val client = exchange ?: GuestExchange(
                getApplication(),
                onGuestBlend = ::addGuestBlend,
                onStateChanged = ::onExchangeState
            ).also { exchange = it }
            client.setSender(publicSenderName(), publicSenderAvatar())
            client.start(currentSignature(), _uiState.value.shareId)
        } else {
            exchange?.stop()
        }
        persist()
    }

    private fun onExchangeState(state: GuestExchange.State) {
        _uiState.update {
            it.copy(
                isSharing = state == GuestExchange.State.RUNNING,
                isSharingAvailable = when (state) {
                    GuestExchange.State.RUNNING -> true
                    GuestExchange.State.UNAVAILABLE -> false
                    GuestExchange.State.STOPPED -> it.isSharingAvailable
                }
            )
        }
    }

    /**
     * Removes a guest recipe from the collection. If it happens to be pouring,
     * the needle is lifted first so nothing plays from a cleared card.
     */
    fun removeGuestRecipe(blendId: String) {
        val stopPlayback = _uiState.value.playback?.blendId == blendId
        if (stopPlayback) {
            tickerJob?.cancel()
            tickerJob = null
        }
        _uiState.update { state ->
            state.copy(
                guests = state.guests.filterNot { it.blend.id == blendId },
                playback = if (stopPlayback) null else state.playback
            )
        }
        persist()
    }

    /** Files a recipe that drifted in from a guest; duplicates are ignored. */
    private fun addGuestBlend(blend: Blend, senderName: String?, senderAvatar: Avatar?, shareId: String?) {
        val card = GuestCard(
            // One card per person: a later pass replaces what they sent before.
            blend = blend.copy(id = "guest-${blend.id}" + shareId?.let { "-$it" }.orEmpty()),
            receivedAtMillis = System.currentTimeMillis(),
            senderName = senderName?.takeIf { it.isNotBlank() },
            senderAvatar = senderAvatar
        )
        _uiState.update { state ->
            if (state.shelf.any { it.id == card.blend.id }) {
                // Already adopted onto the shelf: the saved copy stays as it is.
                state
            } else {
                val others = state.guests.filterNot { it.blend.id == card.blend.id }
                state.copy(guests = (others + card).takeLast(MAX_GUESTS))
            }
        }
        persist()
    }

    // endregion

    // region playback

    fun playBlend(requested: Blend, trackIndex: Int = 0) {
        if (requested.id == SignatureCraft.ID) refreshSignature()
        val blend = findBlend(requested.id) ?: requested
        if (blend.tracks.isEmpty()) return
        val startIndex = cleanStartIndex(blend, trackIndex)
        _uiState.update { state ->
            state.copy(
                playback = Playback(blend.id, startIndex.coerceIn(0, blend.tracks.lastIndex), 0, true),
                playCounts = state.playCounts + (blend.id to (state.playCounts[blend.id] ?: 0) + 1),
                servedBlends = if (blend.id == SignatureCraft.ID ||
                    state.servedBlends.any { it.id == blend.id } ||
                    BlendBar.findHouseBlend(blend.id, state.concept) != null ||
                    state.shelf.any { it.id == blend.id } ||
                    state.guests.any { it.blend.id == blend.id }
                ) state.servedBlends else state.servedBlends + blend
            )
        }
        pouredBlendId = null
        pouredUris = emptyMap()
        _liveNow.value = null
        settle(PLAY_SETTLE_MILLIS)
        persist()
        startTicker()
        refreshSignature()
        if (_uiState.value.spotify is SpotifyConnection.Connected) {
            // The blend pours through the Spotify app on this very phone —
            // the reader stays in the house while the music starts — with
            // the Web API pour (Spotify awake on any device) as the fallback.
            pourNow(blend, startIndex)
        } else {
            // No account connected: Spotify itself is asked to start the
            // exact song right now, the way a voice assistant would. No
            // browser, no search page, no sign-in — play just plays.
            playExternalNow(blend, startIndex)
            // Once Spotify has woken, ask to watch what it plays.
            viewModelScope.launch {
                delay(EXTERNAL_WATCH_DELAY_MILLIS)
                spotifyRemote.whenConnected(onReady = {})
            }
        }
    }

    fun togglePlayPause() {
        val playback = _uiState.value.playback
        if (playback == null) {
            // Spotify is pouring on its own — the bar's button still conducts it.
            val live = _liveNow.value
            if (live != null && spotifyRemote.isConnected) {
                if (live.isPlaying) spotifyRemote.pause() else spotifyRemote.resume()
            }
            return
        }
        val resume = !playback.isPlaying
        _uiState.update { it.copy(playback = playback.copy(isPlaying = resume)) }
        if (resume) startTicker() else tickerJob?.cancel()
        // The real player follows the house's pause and resume — through the
        // phone's Spotify when the conductor's door is open, through the
        // Web API when the music lives on another awake device.
        if (spotifyRemote.isConnected) {
            if (resume) spotifyRemote.resume() else spotifyRemote.pause()
        } else if (_uiState.value.spotify is SpotifyConnection.Connected) {
            syncScope.launch { spotifyManager.setPlaying(resume) }
        }
    }

    fun skipToNext() {
        if (_uiState.value.playback == null) {
            if (_liveNow.value != null && spotifyRemote.isConnected) spotifyRemote.skipNext()
            return
        }
        val playback = _uiState.value.playback ?: return
        // While Spotify is reporting, it decides what comes next.
        if (spotifyRemote.isConnected && _liveNow.value != null) {
            spotifyRemote.skipNext()
            return
        }
        val blend = findBlend(playback.blendId) ?: return
        val next = neighbourIndex(blend, playback.trackIndex, step = 1)
        _uiState.update { it.copy(playback = playback.copy(trackIndex = next, positionSeconds = 0, isPlaying = true)) }
        startTicker()
        if (spotifyRemote.isConnected) spotifyRemote.skipNext()
    }

    fun skipToPrevious() {
        if (_uiState.value.playback == null) {
            if (_liveNow.value != null && spotifyRemote.isConnected) spotifyRemote.skipPrevious()
            return
        }
        val playback = _uiState.value.playback ?: return
        if (spotifyRemote.isConnected && _liveNow.value != null) {
            spotifyRemote.skipPrevious()
            return
        }
        val blend = findBlend(playback.blendId) ?: return
        if (playback.positionSeconds > 4) {
            _uiState.update { it.copy(playback = playback.copy(positionSeconds = 0)) }
            if (spotifyRemote.isConnected) spotifyRemote.skipPrevious()
            return
        }
        val previous = neighbourIndex(blend, playback.trackIndex, step = -1)
        _uiState.update { it.copy(playback = playback.copy(trackIndex = previous, positionSeconds = 0, isPlaying = true)) }
        startTicker()
        if (spotifyRemote.isConnected) spotifyRemote.skipPrevious()
    }

    /**
     * Where playback may start: with the clean filter on, an explicit opening
     * track hands the needle to the first song the filter allows.
     */
    private fun cleanStartIndex(blend: Blend, requested: Int): Int {
        val filterOn = _uiState.value.isExplicitFiltered
        if (!filterOn || blend.tracks.getOrNull(requested)?.isExplicit != true) return requested
        return blend.tracks.indexOfFirst { !it.isExplicit }.takeIf { it >= 0 } ?: requested
    }

    /** Steps to the neighbouring song the clean filter allows, wrapping both ways. */
    private fun neighbourIndex(blend: Blend, from: Int, step: Int): Int {
        var index = from
        repeat(blend.tracks.size) {
            index = (index + step + blend.tracks.size) % blend.tracks.size
            if (!_uiState.value.isExplicitFiltered || !blend.tracks[index].isExplicit) return index
        }
        return index
    }

    /**
     * The quick pour, for a house with no connected account: Spotify itself
     * is asked to start the exact song right now — the same request a voice
     * assistant makes. The song starts with no browser and no search page;
     * the reader comes back with a single back gesture, and a toast points
     * the way. Spotify not installed at all? The store page is one tap away.
     */
    private fun playExternalNow(blend: Blend, startIndex: Int) {
        val context = getApplication<Application>()
        val track = blend.tracks.getOrNull(startIndex) ?: return
        val query = "${track.artist} ${track.title}"
        try {
            context.startActivity(
                Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH)
                    .setPackage(SPOTIFY_PACKAGE)
                    .putExtra(SearchManager.QUERY, query)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (error: Exception) {
            try {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("spotify:search:${Uri.encode(query)}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (inner: Exception) {
                try {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(SPOTIFY_STORE_URL))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (last: Exception) {
                    Log.w(TAG, "Could not open Spotify or its store page")
                }
                Toast.makeText(context, _uiState.value.concept.spotifyMissingMessage, Toast.LENGTH_SHORT).show()
                return
            }
        }
        Toast.makeText(context, _uiState.value.concept.nowPouringExternalMessage("Spotify"), Toast.LENGTH_SHORT).show()
    }

    /** Offers the Premium heads-up before Spotify's consent screen opens. */
    fun connectSpotify() {
        _uiState.update { it.copy(isSpotifyPromptVisible = true) }
    }

    /** The reader accepted the Premium note — open Spotify's consent screen. */
    fun confirmConnectSpotify() {
        _uiState.update { it.copy(isSpotifyPromptVisible = false) }
        Toast.makeText(getApplication(), _uiState.value.concept.spotifyOpeningMessage, Toast.LENGTH_SHORT).show()
        spotifyManager.startConnect()
    }

    /** The reader stepped back from the door. */
    fun dismissSpotifyPrompt() {
        _uiState.update { it.copy(isSpotifyPromptVisible = false) }
    }

    /** The reader is back in the app; a handshake left unfinished lets go. */
    fun onAppResumed() {
        spotifyManager.abandonIfStillConnecting()
        if (_uiState.value.playback != null) {
            spotifyRemote.whenConnected(onReady = { applyLive(spotifyRemote.live.value) })
        }
    }

    private suspend fun toast(message: String) = withContext(Dispatchers.Main) {
        Toast.makeText(getApplication(), message, Toast.LENGTH_SHORT).show()
    }

    /** Forgets the reader's Spotify tokens. */
    fun disconnectSpotify() = spotifyManager.disconnect()

    /**
     * Lines the whole blend up in Spotify's own player queue — every track
     * matched and handed to the reader's active device. When no account is
     * connected yet, the Premium heads-up comes before Spotify is ever opened.
     */
    fun pourToSpotify(blend: Blend) = playBlend(blend, 0)

    /**
     * Lines the blend up in Spotify's real player and says where it went —
     * the shared pour behind the dish screen's queue button and every play
     * press when Spotify is connected. The phone's own Spotify is tried
     * first, so the music starts while the reader stays in the house.
     */
    private fun pourNow(blend: Blend, startIndex: Int) {
        // The newest press always wins: any pour still in flight is called
        // off, so switching playlists never waits on (or is eaten by) the last.
        pourJob?.cancel()
        _uiState.update { it.copy(isPouring = true) }
        lateinit var job: Job
        job = syncScope.launch(start = CoroutineStart.LAZY) {
            val outcome = try {
                pourThroughSpotify(blend, startIndex)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("SoundbarViewModel", "Pour failed", e)
                SpotifyQueueResult.FAILED
            } finally {
                if (pourJob === job && settleUntil != 0L) {
                    withContext(Dispatchers.Main) { settle(POURED_SETTLE_MILLIS) }
                }
                if (pourJob === job) _uiState.update { it.copy(isPouring = false) }
            }
            withContext(Dispatchers.Main) {
                val concept = _uiState.value.concept
                val message = when (outcome) {
                    SpotifyQueueResult.QUEUED -> concept.spotifyQueuedMessage(blend.tracks.size)
                    SpotifyQueueResult.NO_DEVICE -> concept.spotifyNoDeviceMessage
                    SpotifyQueueResult.NOT_PREMIUM -> concept.spotifyPremiumMessage
                    SpotifyQueueResult.NEEDS_CONNECT -> concept.spotifyConnectFirstMessage
                    SpotifyQueueResult.FAILED -> concept.spotifyFailedMessage
                }
                Toast.makeText(getApplication(), message, Toast.LENGTH_SHORT).show()
            }
        }
        pourJob = job
        job.start()
    }

    /**
     * The pour, heard immediately: first through the Spotify app on this
     * phone (the music plays while the reader stays put), then through the
     * Web API — which reaches whatever device Spotify is awake on.
     */
    private suspend fun pourThroughSpotify(blend: Blend, startIndex: Int): SpotifyQueueResult {
        val matched = spotifyManager.resolveUris(blend.tracks, startIndex)
        if (!matched.isNullOrEmpty()) {
            pouredBlendId = blend.id
            pouredUris = matched.associate { (index, uri) -> uri to index }
            val uris = matched.map { it.second }
            val connected = withTimeoutOrNull(REMOTE_CONNECT_TIMEOUT_MILLIS) { connectRemote() } == true
            if (connected) {
                // Once the phone's Spotify has the order, the music stays on this
                // phone: a slow answer is never followed by a second Web API pour,
                // which could hand the sound to another device on the account.
                val played = withTimeoutOrNull(REMOTE_PLAY_TIMEOUT_MILLIS) { playOnRemote(uris) }
                if (played != false) {
                    return SpotifyQueueResult.QUEUED
                }
            }
        }
        return spotifyManager.queueAndPlay(blend.tracks, startIndex)
    }

    /** Opens the door to the phone's Spotify; false when it stays shut. */
    private suspend fun connectRemote(): Boolean =
        suspendCancellableCoroutine { cont ->
            try {
                spotifyRemote.whenConnected(
                    onReady = { if (cont.isActive) cont.resume(true, null) },
                    onError = { if (cont.isActive) cont.resume(false, null) }
                )
            } catch (e: Exception) {
                if (cont.isActive) cont.resume(false, null)
            }
        }

    /** The phone's Spotify, asked to play; false only on an explicit refusal. */
    private suspend fun playOnRemote(uris: List<String>): Boolean =
        suspendCancellableCoroutine { cont ->
            spotifyRemote.play(uris) { played ->
                if (cont.isActive) cont.resume(played, null)
            }
        }

    fun stopPlayback() {
        tickerJob?.cancel()
        tickerJob = null
        _uiState.update { it.copy(playback = null) }
        _liveNow.value = null
        persist()
    }

    private fun startTicker() {
        tickerJob?.cancel()
        // With Spotify connected the stopwatch answers to the real player: it
        // checks every so often, and a silent player holds the clock — no
        // position, no credit — until the music pours again. Unconnected, the
        // plain clock keeps working as it always has.
        val playerCheckTicks = 20
        var ticksSinceCheck = playerCheckTicks
        var playerLive = true
        tickerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                val state = _uiState.value
                val playback = state.playback ?: break
                if (!playback.isPlaying) break
                val blend = findBlend(playback.blendId) ?: break
                // Spotify is reporting: it keeps the needle, the clock only
                // counts what is really heard from this blend.
                val live = _liveNow.value
                if (live != null && spotifyRemote.isConnected) {
                    if (live.isPlaying && !playback.isOutsideBlend) {
                        _uiState.update { it.copy(listenedSeconds = it.listenedSeconds + 1) }
                        val heard = (live.positionNowMs() / 1000).toInt()
                        creditListening(playback.blendId, playback.trackIndex, blend, heard)
                        if (heard % 30 == 0) {
                            persist()
                            recomputeStats()
                        }
                    }
                    continue
                }
                val track = blend.tracks.getOrNull(playback.trackIndex) ?: break
                if (state.spotify is SpotifyConnection.Connected) {
                    ticksSinceCheck++
                    if (ticksSinceCheck >= playerCheckTicks) {
                        playerLive = spotifyManager.isPlayerActive()
                        ticksSinceCheck = 0
                    }
                    if (!playerLive) continue
                }
                val position = playback.positionSeconds + 1
                if (position >= track.seconds) {
                    val next = (playback.trackIndex + 1) % blend.tracks.size
                    _uiState.update {
                        it.copy(
                            playback = playback.copy(trackIndex = next, positionSeconds = 0),
                            listenedSeconds = it.listenedSeconds + 1
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            playback = playback.copy(positionSeconds = position),
                            listenedSeconds = it.listenedSeconds + 1
                        )
                    }
                }
                countPlay(playback.blendId, playback.trackIndex, blend, position)
                creditListening(playback.blendId, playback.trackIndex, blend, position)
                if (position % 30 == 0) {
                    persist()
                    recomputeStats()
                }
            }
        }
    }

    /** The song already counted this time through, so one play counts once. */
    private var countedPlay: String? = null

    /** Tallies a play once a song passes the credit line, repeats included. */
    private fun countPlay(blendId: String, trackIndex: Int, blend: Blend, position: Int) {
        val track = blend.tracks.getOrNull(trackIndex) ?: return
        val play = "$blendId#$trackIndex"
        if (position < minOf(Rewards.SONG_CREDIT_SECONDS, track.seconds)) {
            if (countedPlay == play) countedPlay = null
            return
        }
        if (countedPlay == play) return
        countedPlay = play
        val key = songKey(track)
        _uiState.update { it.copy(trackPlays = it.trackPlays + (key to (it.trackPlays[key] ?: 0) + 1)) }
        persist()
        refreshSignature()
    }

    /**
     * Pays the listening ledger: a song pays once it has been heard past the
     * credit line, its genre's badge gains a song toward its next level, an
     * album pays when its last unheard song is heard, and guests whose first
     * credited song lands inside the launch window mint the founder badge.
     * Every badge level lifts the multiplier for the payouts that follow.
     */
    private fun creditListening(blendId: String, trackIndex: Int, blend: Blend, position: Int) {
        val track = blend.tracks.getOrNull(trackIndex) ?: return
        if (position < Rewards.SONG_CREDIT_SECONDS && position < track.seconds) return
        // The credit belongs to the song itself, wherever it pours — the same
        // song in a second blend has already been paid. Older history carries
        // blend-keyed keys; it stays as already-paid and never re-pays.
        val key = songKey(track)
        val state = _uiState.value
        if (state.listenedTracks.contains(key)) return
        val listenedTracks = state.listenedTracks + key

        // The song's own genre counts toward its badge; the badge itself is
        // minted the first time the genre is heard.
        val genreId = track.genreId
        val isNewBadge = genreId !in state.genreBadges
        val genreBadges = if (isNewBadge) state.genreBadges + genreId else state.genreBadges
        val genreSongs = state.genreSongs + (genreId to (state.genreSongs[genreId] ?: 0) + 1)

        // The founder badge is limited: only guests whose first credited song
        // lands inside the launch window ever hold it.
        var eventBadges = state.eventBadges
        var founderMinted = false
        if (Rewards.FOUNDER_BADGE !in eventBadges && Rewards.isFounderWindowOpen()) {
            eventBadges = eventBadges + Rewards.FOUNDER_BADGE
            founderMinted = true
        }

        val multiplier = Rewards.multiplier(genreBadges, genreSongs, eventBadges)
        val songPoints = Rewards.payout(Rewards.SONG_POINTS, multiplier)
        var albumPoints = 0L
        var points = state.points + songPoints
        var completedAlbums = state.completedAlbums
        if (!completedAlbums.contains(blendId) &&
            blend.tracks.all { listenedTracks.contains(songKey(it)) }
        ) {
            completedAlbums = completedAlbums + blendId
            albumPoints = Rewards.payout(Rewards.ALBUM_POINTS, multiplier)
            points += albumPoints
        }
        if (isGuestSession) {
            visit = visit.copy(
                songs = visit.songs + (key to VisitSong(genreId, songPoints)),
                albums = if (albumPoints > 0) visit.albums + (blendId to albumPoints) else visit.albums,
                eventBadges = if (founderMinted) visit.eventBadges + Rewards.FOUNDER_BADGE else visit.eventBadges
            )
        }
        _uiState.update {
            it.copy(
                points = points,
                listenedTracks = listenedTracks,
                completedAlbums = completedAlbums,
                genreBadges = genreBadges,
                genreSongs = genreSongs,
                eventBadges = eventBadges
            )
        }
        val concept = _uiState.value.concept
        if (isNewBadge) {
            Toast.makeText(getApplication(), concept.badgeEarnedMessage(GenreCatalog.name(genreId)), Toast.LENGTH_SHORT).show()
        }
        if (founderMinted) {
            Toast.makeText(getApplication(), concept.founderEarnedMessage, Toast.LENGTH_SHORT).show()
        }
        persist()
        recomputeStats()
        pushLeaderboardScore()
    }

    /** The song's credit key: title and artist, spelled the same wherever it pours. */
    private fun songKey(track: Track): String = SignatureCraft.songKey(track)

    // endregion

    private fun recomputeStats() {
        val state = _uiState.value
        val tally = mutableMapOf<String, Int>()
        fun count(genres: List<String>) {
            genres.forEach { genre -> tally[genre] = (tally[genre] ?: 0) + 1 }
        }
        val tasted = buildSet {
            state.shelf.forEach {
                addAll(it.genreIds); count(it.genreIds)
                it.garnishes.forEach { g -> add(g.genreId); count(listOf(g.genreId)) }
            }
            state.servedBlends.forEach {
                addAll(it.genreIds); count(it.genreIds)
                it.garnishes.forEach { g -> add(g.genreId); count(listOf(g.genreId)) }
            }
            state.playCounts.keys.forEach { id ->
                BlendBar.findHouseBlend(id, state.concept)?.let { addAll(it.genreIds); count(it.genreIds) }
            }
        }
        _uiState.update {
            it.copy(
                stats = TasteStats(
                    blendsMixed = state.shelf.size + state.servedBlends.size,
                    genresExplored = tasted.size,
                    hoursListened = (state.listenedSeconds / 3600L).toInt(),
                    streakDays = streakFrom(mixDays),
                    genreTally = tally.entries.sortedByDescending { it.value }.map { it.key to it.value },
                    totalPours = state.playCounts.values.sum(),
                    mixDaysCount = mixDays.size,
                    recentMixDays = recentMixFlags(mixDays)
                )
            )
        }
    }

    /** True-flags for the last seven days, oldest first — feeds the ledger's streak strip. */
    private fun recentMixFlags(days: List<Long>): List<Boolean> {
        val mixed = days.toHashSet()
        val anchor = today()
        return (6 downTo 0).map { offset -> mixed.contains(anchor - offset) }
    }

    private fun persist() {
        val state = _uiState.value
        // Guests browse on a session pass: their settings, profile and
        // rewards live only in memory for this visit. What is written back
        // for those is the last saved shelf, so nothing guest-made is
        // tracked once the visit ends — and signing in never pushes it.
        val base = trackedBaseline.takeIf { isGuestSession }
        if (holdsVisit && base != null) {
            val held = captureVisit()
            val heldAt = held.heldAt.takeIf { it > 0 } ?: System.currentTimeMillis()
            visit = visit.copy(heldAt = heldAt)
            repository.saveVisit(held.copy(heldAt = heldAt))
        }
        val snapshot = ShelfState(
            blends = state.shelf,
            playCounts = state.playCounts,
            listenedSeconds = state.listenedSeconds,
            mixDays = mixDays,
            concept = base?.concept ?: state.concept.id,
            notes = state.notes,
            lastPlayed = state.lastPlayed,
            signatureId = state.signatureId,
            signatureBlend = state.signatureBlend,
            trackPlays = base?.trackPlays ?: state.trackPlays,
            shareId = state.shareId,
            guestRecipes = state.guests,
            sharingEnabled = base?.sharingEnabled ?: sharingEnabled,
            platform = base?.platform ?: state.selectedPlatform.id,
            isExplicitFiltered = base?.isExplicitFiltered ?: state.isExplicitFiltered,
            isKitchenDark = base?.isKitchenDark ?: state.isKitchenDark,
            isBarBright = base?.isBarBright ?: state.isBarBright,
            points = base?.points ?: state.points,
            listenedTracks = base?.listenedTracks ?: state.listenedTracks,
            completedAlbums = base?.completedAlbums ?: state.completedAlbums,
            genreBadges = base?.genreBadges ?: state.genreBadges,
            genreSongs = base?.genreSongs ?: state.genreSongs,
            eventBadges = base?.eventBadges ?: state.eventBadges,
            profile = base?.profile ?: state.profile,
            addedTracks = state.addedTracks,
            seeded = true,
            updatedAt = System.currentTimeMillis()
        )
        repository.save(snapshot)
        if (base == null) trackedBaseline = snapshot
        scheduleSync()
    }

    override fun onCleared() {
        super.onCleared()
        tickerJob?.cancel()
        noteSaveJob?.cancel()
        exchange?.stop()
        persist()
    }

    private companion object {
        private const val TAG = "SoundbarViewModel"
        const val MAX_INGREDIENTS = 4
        const val MAX_PARTS = 4
        const val SHAKE_MILLIS = 850L
        const val NOTE_SAVE_MILLIS = 400L
        const val MAX_GUESTS = 60
        const val SYNC_DEBOUNCE_MILLIS = 3000L
        const val MAX_USERNAME = 24
        const val MAX_MIX_NAME = 40
        const val PROFILE_PUSH_DEBOUNCE_MILLIS = 2000L
        const val SPOTIFY_PACKAGE = "com.spotify.music"
        const val SPOTIFY_STORE_URL = "https://play.google.com/store/apps/details?id=com.spotify.music"

        /** How long the phone's Spotify gets to answer the door mid-pour. */
        const val REMOTE_CONNECT_TIMEOUT_MILLIS = 12000L
        const val REMOTE_PLAY_TIMEOUT_MILLIS = 10000L

        /** Longest a play press waits for Spotify before believing other songs. */
        const val PLAY_SETTLE_MILLIS = 30000L
        const val POURED_SETTLE_MILLIS = 4000L
        const val EXTERNAL_WATCH_DELAY_MILLIS = 2500L

        /** Local calendar day index, kept free of java.time so minSdk 24 stays happy. */
        fun today(): Long {
            val now = System.currentTimeMillis()
            val offset = TimeZone.getDefault().getOffset(now)
            return (now + offset) / 86_400_000L
        }

        /** Counts back from today over the days the user actually mixed something. */
        fun streakFrom(days: List<Long>): Int {
            if (days.isEmpty()) return 0
            val mixed = days.toHashSet()
            var cursor = today()
            if (!mixed.contains(cursor)) cursor -= 1
            var streak = 0
            while (mixed.contains(cursor)) {
                streak++
                cursor -= 1
            }
            return streak
        }
    }
}
