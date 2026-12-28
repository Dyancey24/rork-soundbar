package com.rork.soundbar.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rork.soundbar.data.Blend
import com.rork.soundbar.data.LiveTrack
import com.rork.soundbar.data.Track

/**
 * The slim bar that sits directly above the tab bar whenever something is pouring.
 * It carries the blend artwork, the current track, and a fine gold progress hairline.
 * When Spotify's own player is pouring on this phone, [live] carries the real
 * song — its title, its cover, its true progress — and takes the stage.
 */
@Composable
fun NowPouringBar(
    blend: Blend,
    track: Track,
    platformName: String,
    isPlaying: Boolean,
    progress: Float,
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    live: LiveTrack? = null,
    addLabel: String = "Add to list",
    onAdd: (() -> Unit)? = null
) {
    val shownTitle = live?.title?.takeIf { it.isNotBlank() } ?: track.title
    val shownSubtitle = if (live != null) {
        "$platformName · ${live.artist}".trimEnd('·', ' ')
    } else {
        "$platformName · ${track.artist} · ${blend.name}"
    }
    val shownIsPlaying = live?.isPlaying ?: isPlaying
    val shownProgress = if (live != null && live.durationMs > 0) {
        live.positionNowMs().toFloat() / live.durationMs.toFloat()
    } else {
        progress
    }
    val animatedProgress by animateFloatAsState(
        targetValue = shownProgress.coerceIn(0f, 1f),
        animationSpec = tween(900),
        label = "trackProgress"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .height(2.dp)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
            Row(
                modifier = Modifier
                    .clickable(onClick = onOpen)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BlendArtwork(
                    imageUrl = live?.artworkUrl ?: blend.imageUrl,
                    scrim = false,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shownTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = shownSubtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (onAdd != null) {
                    IconButton(onClick = onAdd) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                            contentDescription = addLabel,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                } else if (shownIsPlaying) {
                    NowPouringBars()
                }
                PourButton(
                    onClick = onTogglePlay,
                    isPlaying = shownIsPlaying,
                    size = 38,
                    contentDescription = if (shownIsPlaying) "Pause" else "Resume"
                )
                IconButton(onClick = onSkip) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "Next track",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** Slides the bar in and out so playback state changes never jump the layout. */
@Composable
fun NowPouringBarHost(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = modifier
    ) {
        content()
    }
}
