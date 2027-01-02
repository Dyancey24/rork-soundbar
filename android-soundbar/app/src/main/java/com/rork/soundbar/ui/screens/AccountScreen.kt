package com.rork.soundbar.ui.screens

import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.animation.AnimatedVisibility
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rork.soundbar.data.Genre
import com.rork.soundbar.data.GenreCatalog
import com.rork.soundbar.data.LegalLinks
import com.rork.soundbar.data.MembershipState
import com.rork.soundbar.data.ACCESS_MIX_LIMIT
import com.rork.soundbar.ui.theme.DisplaySerif
import com.rork.soundbar.data.Profile
import com.rork.soundbar.data.Rewards
import com.rork.soundbar.data.StreamingPlatform
import com.rork.soundbar.ui.components.AvatarArt
import com.rork.soundbar.ui.components.ConceptToggle
import com.rork.soundbar.ui.components.LightsSwitch
import com.rork.soundbar.ui.components.HairlineDivider
import com.rork.soundbar.ui.components.SectionTitle
import com.rork.soundbar.ui.components.SharingSwitch
import com.rork.soundbar.ui.theme.LocalConcept
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * The members' desk: the account plaque, the rewards hub where listening pays
 * points and genre badges lift the multiplier, and the house settings. Open to
 * guests too — signing in is offered, never demanded.
 */
@Composable
fun AccountScreen(
    signedIn: Boolean,
    accountName: String?,
    accountEmail: String?,
    accountVerified: Boolean,
    deletionScheduledAt: Long?,
    onRequestDeleteAccount: () -> Unit,
    onCancelDeleteAccount: () -> Unit,
    eventBadges: Set<String>,
    profile: Profile,
    selectedPlatform: StreamingPlatform,
    onSelectPlatform: (StreamingPlatform) -> Unit,
    onToggleConcept: () -> Unit,
    isSharing: Boolean,
    isSharingAvailable: Boolean,
    onSetSharing: (Boolean) -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    spotifyConnectedName: String?,
    isSpotifyConnecting: Boolean,
    onConnectSpotify: () -> Unit,
    onDisconnectSpotify: () -> Unit,
    isExplicitFiltered: Boolean,
    onSetExplicitFilter: (Boolean) -> Unit,
    onOpenProfile: () -> Unit,
    membership: MembershipState,
    mixCount: Int,
    onOpenMembership: () -> Unit,
    onRestorePurchases: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val concept = LocalConcept.current
    var showDeleteDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        BarGlow()
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item("header") {
                Column {
                    Text(
                        text = concept.accountTitle,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = concept.openLine,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            if (signedIn && membership.isAccess) {
                item("member-card") { MemberCard(membership = membership, mixCount = mixCount) }
            }

            item("account") {
                if (signedIn && accountName != null) {
                    AccountCard(
                        name = accountName,
                        email = accountEmail,
                        emailVerified = accountVerified,
                        deletionScheduledAt = deletionScheduledAt,
                        onSignOut = onSignOut,
                        onUndoDeletion = onCancelDeleteAccount
                    )
                } else {
                    SignInInvitation(onClick = onSignIn)
                }
            }

            if (signedIn && deletionScheduledAt == null) {
                item("delete") {
                    DeleteAccountCard(onClick = { showDeleteDialog = true })
                }
            }

            if (signedIn) item("membership") {
                MembershipRows(
                    onOpen = onOpenMembership,
                    onRestore = onRestorePurchases
                )
            }

            if (signedIn) item("profile") {
                ProfileCard(profile = profile, onOpen = onOpenProfile)
            }

            if (signedIn && (eventBadges.contains(Rewards.FOUNDER_BADGE) || Rewards.isFounderWindowOpen())) {
                item("founder") {
                    FounderCard(isEarned = eventBadges.contains(Rewards.FOUNDER_BADGE))
                }
            }

            if (signedIn) item("settings") {
                SettingsCard(
                    spotifyConnectedName = spotifyConnectedName,
                    isSpotifyConnecting = isSpotifyConnecting,
                    onConnectSpotify = onConnectSpotify,
                    onDisconnectSpotify = onDisconnectSpotify,
                    isExplicitFiltered = isExplicitFiltered,
                    onSetExplicitFilter = onSetExplicitFilter,
                    selectedPlatform = selectedPlatform,
                    onSelectPlatform = onSelectPlatform,
                    onToggleConcept = onToggleConcept,
                    isSharing = isSharing,
                    isSharingAvailable = isSharingAvailable,
                    onSetSharing = onSetSharing
                )
            }

            if (signedIn) item("legal") {
                LegalCard()
            }
        }

        if (showDeleteDialog) {
            // The permanent decision, spelled out before anything is asked of the door.
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text(text = concept.deleteDialogTitle) },
                text = {
                    Text(
                        text = concept.deleteDialogBody,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDeleteDialog = false
                            onRequestDeleteAccount()
                        }
                    ) {
                        Text(
                            text = concept.deleteDialogConfirm,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDialog = false }) {
                        Text(text = concept.deleteDialogCancel)
                    }
                }
            )
        }
    }
}

/** The member's leather card: tier, year joined, room used, and the house seal. */
@Composable
private fun MemberCard(membership: MembershipState, mixCount: Int) {
    val gold = Color(0xFFD4A853)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF4A2A1C),
        border = BorderStroke(1.dp, gold.copy(alpha = 0.6f)),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (membership.isLifetime) "Lifetime+" else "Access",
                    fontFamily = DisplaySerif,
                    fontSize = 30.sp,
                    color = gold
                )
                membership.memberSinceYear?.let {
                    Text("Member since $it", fontSize = 13.sp, color = Color(0xFFF3E9DC))
                }
                Text(
                    "$mixCount of $ACCESS_MIX_LIMIT mixes",
                    fontSize = 13.sp,
                    color = Color(0xFFCBB59D),
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            Surface(shape = CircleShape, color = Color(0xFF8E2F25), modifier = Modifier.size(56.dp)) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = if (membership.isLifetime) Icons.Filled.Star else Icons.Filled.Verified,
                        contentDescription = null,
                        tint = gold,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MembershipRows(onOpen: () -> Unit, onRestore: () -> Unit) {
    val concept = LocalConcept.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        listOf(concept.membershipRowLabel to onOpen, concept.restoreLabel to onRestore)
            .forEachIndexed { index, (label, action) ->
                if (index > 0) HairlineDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = action).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        label,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
    }
}

/** The signed-in reader's plaque: initial, name, email, and the way out. */
@Composable
private fun AccountCard(
    name: String,
    email: String?,
    emailVerified: Boolean,
    deletionScheduledAt: Long?,
    onSignOut: () -> Unit,
    onUndoDeletion: () -> Unit,
    modifier: Modifier = Modifier
) {
    val concept = LocalConcept.current
    val now = rememberTickingNow()
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = name.trim().take(1).uppercase(),
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                Text(
                    text = name,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (!email.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = email,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                        if (emailVerified) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = concept.emailVerifiedBadge,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(start = 4.dp)
                                    .size(14.dp)
                            )
                        }
                    }
                }
            }
            TextButton(onClick = onSignOut) {
                Text(text = "Sign out", fontSize = 12.sp)
            }
        }
        if (deletionScheduledAt != null) {
            // The countdown strip: the tab closes, unless the request is taken back.
            val timeLeft = formatTimeLeft(deletionScheduledAt - now)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = concept.deletionPendingTitle(timeLeft),
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = concept.deletionPendingBody,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
                TextButton(onClick = onUndoDeletion, modifier = Modifier.padding(top = 2.dp)) {
                    Text(
                        text = concept.deletionUndoLabel,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        }
    }
}

/**
 * The paperwork: the privacy policy and house rules, published on the web.
 * A quiet card at the foot of the desk — the links open in the browser.
 */
@Composable
private fun LegalCard(modifier: Modifier = Modifier) {
    val concept = LocalConcept.current
    val context = LocalContext.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = concept.legalHint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
            Row(modifier = Modifier.padding(top = 2.dp)) {
                TextButton(onClick = { openInBrowser(context, LegalLinks.PRIVACY_URL) }) {
                    Text(
                        text = concept.privacyPolicyLabel,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(onClick = { openInBrowser(context, LegalLinks.TERMS_URL) }) {
                    Text(
                        text = concept.termsLabel,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/** Opens a web address in whatever browser the reader has. */
private fun openInBrowser(context: android.content.Context, url: String) {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}

/** The quiet but unmistakable way out, offered beneath the account plaque. */
@Composable
private fun DeleteAccountCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val concept = LocalConcept.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Surface(onClick = onClick, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = concept.deleteAccountLabel,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = concept.deleteAccountHint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = concept.deleteAccountLabel,
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/** Spotify's standing with the house, as one more row among the settings. */
@Composable
private fun SpotifyRow(
    connectedName: String?,
    isConnecting: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val concept = LocalConcept.current
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = concept.spotifyAccountTitle,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = connectedName?.let { concept.spotifyConnectedAs(it) }
                    ?: if (isConnecting) concept.spotifyConnectingLabel else concept.spotifyNotConnectedLabel,
                color = if (isConnecting) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        TextButton(
            onClick = if (connectedName == null) onConnect else onDisconnect,
            modifier = Modifier.padding(start = 8.dp)
        ) {
            Text(
                text = if (connectedName == null) concept.spotifyConnectLabel else concept.spotifyDisconnectLabel,
                fontSize = 12.sp
            )
        }
    }
}

/** Told plainly at the members' desk: a guest's settings, profile and
 * rewards live only for the visit and are never saved. */
@Composable
internal fun GuestSessionNotice(modifier: Modifier = Modifier) {
    val concept = LocalConcept.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.padding(start = 10.dp)) {
                Text(
                    text = concept.guestSessionTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = concept.guestSessionBody,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

/** The reader's card: the chosen name and mark, and whether the house shares them. */
@Composable
private fun ProfileCard(profile: Profile, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val concept = LocalConcept.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarArt(
                avatar = profile.avatar,
                fallbackText = profile.username.ifBlank { null },
                size = 48.dp,
                contentDescription = concept.profileTitle
            )
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                Text(
                    text = profile.username.ifBlank { concept.profileTitle },
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (profile.isPublic) concept.profilePublicOnTag else concept.profilePublicOffTag,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = concept.profileTitle,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

/**
 * The rewards card, two-sided: the points ledger on the front, the genre
 * badges and the leaderboard patch on the back. A tap turns it over.
 */
@Composable
internal fun FlipRewardsCard(
    points: Long,
    genreBadges: Set<String>,
    genreSongs: Map<String, Int>,
    eventBadges: Set<String>,
    songsHeard: Int,
    albumsCompleted: Int,
    onOpenLeaderboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    var flipped by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val angle by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "rewardsFlip"
    )
    val flip = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        flipped = !flipped
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(tween(durationMillis = 350))
            .graphicsLayer {
                rotationY = angle
                cameraDistance = 16f * density
            }
    ) {
        if (angle <= 90f) {
            RewardsCard(
                points = points,
                genreBadges = genreBadges,
                genreSongs = genreSongs,
                eventBadges = eventBadges,
                songsHeard = songsHeard,
                albumsCompleted = albumsCompleted,
                onFlip = flip
            )
        } else {
            // Turned back round so the far side doesn't read mirrored.
            BadgeGrid(
                earned = genreBadges,
                songsByGenre = genreSongs,
                onFlip = flip,
                onOpenLeaderboard = onOpenLeaderboard,
                modifier = Modifier.graphicsLayer { rotationY = 180f }
            )
        }
    }
}

/** The quiet cue at the foot of each face that the card turns over. */
@Composable
private fun FlipHint(label: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Autorenew,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 6.dp)
        )
    }
}

/** A stitched patch, the way through to the friends leaderboard. */
@Composable
private fun LeaderboardPatch(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val concept = LocalConcept.current
    val accent = MaterialTheme.colorScheme.primary
    val thread = MaterialTheme.colorScheme.onPrimary
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onOpen,
            shape = CircleShape,
            color = accent,
            shadowElevation = 4.dp,
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
                    drawCircle(
                        color = thread,
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
                        )
                    )
                }
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = concept.leaderboardTitle,
                    tint = thread,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Text(
            text = "Leaderboard",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

/** The ledger: points earned, the badge multiplier in force, and how they accrue. */
@Composable
private fun RewardsCard(
    points: Long,
    genreBadges: Set<String>,
    genreSongs: Map<String, Int>,
    eventBadges: Set<String>,
    songsHeard: Int,
    albumsCompleted: Int,
    onFlip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val concept = LocalConcept.current
    val genreLevels = Rewards.totalLevels(genreBadges, genreSongs)
    val multiplier = Rewards.multiplier(genreBadges, genreSongs, eventBadges)
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.clickable(onClickLabel = "Show badges", onClick = onFlip).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = concept.rewardsTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = concept.rewardsTagline,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                    modifier = Modifier.padding(start = 10.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "×%.2f", multiplier),
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 10.dp)) {
                Text(
                    text = points.toString(),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = " points",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 7.dp)
                )
            }
            HairlineDivider(modifier = Modifier.padding(top = 12.dp))
            RewardRow(label = "Songs heard", value = songsHeard.toString(), note = "+${Rewards.SONG_POINTS} pts each")
            RewardRow(label = "Albums finished", value = albumsCompleted.toString(), note = "+${Rewards.ALBUM_POINTS} pts each")
            RewardRow(label = concept.badgesTitle, value = "$genreLevels lv", note = "up to ×10 a badge")
            RewardRow(label = concept.eventBadgesTitle, value = eventBadges.size.toString(), note = "+25% each · founder ×50")
            Text(
                text = concept.rewardsExplainer,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 10.dp)
            )
            FlipHint("Tap to see your badges")
        }
    }
}

@Composable
private fun RewardRow(label: String, value: String, note: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = note,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp
        )
        Text(
            text = value,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 10.dp)
        )
    }
}

/** The card's back: every genre in the house, one badge each, beside the leaderboard patch. */
@Composable
private fun BadgeGrid(
    earned: Set<String>,
    songsByGenre: Map<String, Int>,
    onFlip: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val concept = LocalConcept.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.clickable(onClickLabel = "Show points", onClick = onFlip).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = concept.badgesTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${earned.size} of ${GenreCatalog.all.size} badges · each badge climbs to ×10",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                LeaderboardPatch(onOpen = onOpenLeaderboard, modifier = Modifier.padding(start = 10.dp))
            }
            GenreCatalog.all.chunked(4).forEachIndexed { rowIndex, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (rowIndex == 0) 14.dp else 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { genre ->
                        BadgeTile(
                            genre = genre,
                            isEarned = earned.contains(genre.id),
                            level = maxOf(1, Rewards.level(songsByGenre[genre.id] ?: 0)),
                            progress = Rewards.levelProgress(songsByGenre[genre.id] ?: 0),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(4 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
            FlipHint("Tap to see your points")
        }
    }
}

@Composable
private fun BadgeTile(
    genre: Genre,
    isEarned: Boolean,
    level: Int,
    progress: Float,
    modifier: Modifier = Modifier
) {
    val concept = LocalConcept.current
    val tileAlpha = if (isEarned) 1f else 0.35f
    val ringFill by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 600),
        label = "badgeRingFill"
    )
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(54.dp).alpha(tileAlpha)
        ) {
            // The ring: a quiet track with the genre's own liquid colour filling
            // around it as the next level draws near.
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 3.dp.toPx()
                val topLeft = Offset(stroke / 2, stroke / 2)
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                if (ringFill > 0f) {
                    drawArc(
                        color = genre.liquid,
                        startAngle = -90f,
                        sweepAngle = 360f * ringFill,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = genre.liquid,
                border = BorderStroke(
                    1.dp,
                    if (isEarned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = GenreCatalog.icon(genre.id),
                        contentDescription = if (isEarned) genre.name else null,
                        tint = if (isEarned) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
        Text(
            text = genre.name,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 10.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier
                .padding(top = 4.dp)
                .alpha(tileAlpha)
        )
        if (isEarned) {
            Text(
                text = if (level >= Rewards.MAX_LEVEL) "Lv $level · max" else "Lv $level",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold
            )
        } else {
            Text(
                text = concept.badgeLocked,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 9.sp,
                modifier = Modifier.alpha(tileAlpha)
            )
        }
    }
}

/**
 * The limited event badge: minted for the house's earliest guests during the
 * launch window, kept forever, and worth a flat bonus on top of the genre board.
 */
@Composable
private fun FounderCard(isEarned: Boolean, modifier: Modifier = Modifier) {
    val concept = LocalConcept.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = if (isEarned) concept.founderTitle else null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                Text(
                    text = concept.founderTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = concept.founderDescription,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isEarned) MaterialTheme.colorScheme.primary else Color.Transparent,
                border = if (isEarned) {
                    null
                } else {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                },
                modifier = Modifier.padding(start = 10.dp)
            ) {
                Text(
                    text = if (isEarned) concept.founderEarnedLabel else concept.founderBonusLabel,
                    color = if (isEarned) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/** The switches of the house: theme, streaming house, and nearby sharing. */
@Composable
private fun SettingsCard(
    spotifyConnectedName: String?,
    isSpotifyConnecting: Boolean,
    onConnectSpotify: () -> Unit,
    onDisconnectSpotify: () -> Unit,
    isExplicitFiltered: Boolean,
    onSetExplicitFilter: (Boolean) -> Unit,
    selectedPlatform: StreamingPlatform,
    onSelectPlatform: (StreamingPlatform) -> Unit,
    onToggleConcept: () -> Unit,
    isSharing: Boolean,
    isSharingAvailable: Boolean,
    onSetSharing: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val concept = LocalConcept.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    val chevron by animateFloatAsState(if (expanded) 180f else 0f, label = "settingsChevron")
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = if (expanded) "Collapse" else "Expand") { expanded = !expanded }
                .semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" }
                .padding(16.dp)
        ) {
            Text(
                text = concept.settingsTitle,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.graphicsLayer { rotationZ = chevron }
            )
        }
        AnimatedVisibility(visible = expanded) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            HairlineDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = concept.themeSettingLabel,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                ConceptToggle(concept = concept, onToggle = onToggleConcept)
            }
            HairlineDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = concept.lightsLabel,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = concept.lightsHint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                LightsSwitch()
            }
            HairlineDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = concept.cleanFilterTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = concept.cleanFilterHint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Switch(
                    checked = isExplicitFiltered,
                    onCheckedChange = onSetExplicitFilter,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
            HairlineDivider()
            PlatformRow(
                label = concept.streamingLabel,
                selected = selectedPlatform,
                onSelect = onSelectPlatform
            )
            HairlineDivider()
            SpotifyRow(
                connectedName = spotifyConnectedName,
                isConnecting = isSpotifyConnecting,
                onConnect = onConnectSpotify,
                onDisconnect = onDisconnectSpotify
            )
            HairlineDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = concept.sharingTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isSharingAvailable) concept.sharingHint else concept.sharingUnavailable,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                SharingSwitch(
                    checked = isSharing,
                    onChecked = onSetSharing,
                    enabled = isSharingAvailable,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        }
        }
        }
    }
}

/** A wall clock that keeps ticking so countdowns stay honest. */
@Composable
internal fun rememberTickingNow(intervalMs: Long = 30_000L): Long {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(intervalMs) {
        while (true) {
            delay(intervalMs)
            now = System.currentTimeMillis()
        }
    }
    return now
}

/** "2 hr 14 min" / "9 min" — the countdown's voice; past due it softens to moments. */
internal fun formatTimeLeft(millisLeft: Long): String {
    if (millisLeft <= 0L) return "moments"
    val totalMinutes = (millisLeft + 59_999L) / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return if (hours > 0L) "$hours hr $minutes min" else "$minutes min"
}
