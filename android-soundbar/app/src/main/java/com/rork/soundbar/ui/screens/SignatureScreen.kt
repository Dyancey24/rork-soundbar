package com.rork.soundbar.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rork.soundbar.data.Blend
import com.rork.soundbar.data.GenreCatalog
import com.rork.soundbar.data.SignatureCraft
import com.rork.soundbar.ui.components.SharingSwitch
import com.rork.soundbar.ui.components.GlassLayer
import com.rork.soundbar.ui.components.LiquidVessel
import com.rork.soundbar.ui.components.VesselLayer
import com.rork.soundbar.ui.components.MixingGlass
import com.rork.soundbar.ui.components.RaisedButton
import com.rork.soundbar.ui.theme.Concept
import com.rork.soundbar.ui.theme.DisplaySerif
import com.rork.soundbar.ui.theme.LocalConcept
import kotlin.math.roundToInt

private fun genreShares(blend: Blend): List<Pair<String, Int>> =
    blend.tracks.groupingBy { it.genreId }.eachCount().toList().sortedByDescending { it.second }

/** The hero on the profile page: the glass, the genre mix, and whether it is being passed. */
@Composable
internal fun SignatureCard(
    blend: Blend,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onOpen: () -> Unit,
    sharing: @Composable () -> Unit
) {
    val concept = LocalConcept.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.clickable(onClickLabel = "Show songs", onClick = onOpen).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SignatureGlass(blend, Modifier.size(width = 96.dp, height = 120.dp))
                Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(concept.signatureTitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    Text(blend.name, fontFamily = DisplaySerif, fontSize = 26.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "${blend.tracks.size} of ${SignatureCraft.MAX_SONGS} songs",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                RaisedButton(onClick = onPlay, shape = CircleShape, contentPadding = PaddingValues(12.dp)) {
                    Icon(
                        if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play"
                    )
                }
            }
            GenreLegend(blend, Modifier.padding(top = 12.dp))
            sharing()
        }
    }
}

/**
 * The pass switch on the signature itself, open to every signed-in listener.
 * [named] is true only for a public Access profile with anonymous passes off.
 */
@Composable
internal fun SignatureSharing(
    isSharing: Boolean,
    isAvailable: Boolean,
    named: Boolean,
    onSetSharing: (Boolean) -> Unit
) {
    val concept = LocalConcept.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = if (named) concept.signatureShareNamed else concept.signatureShareAnonymous,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = when {
                    !isAvailable -> concept.sharingUnavailable
                    named -> concept.signatureShareNamedHint
                    else -> concept.signatureShareAnonymousHint
                },
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SharingSwitch(checked = isSharing, onChecked = onSetSharing, enabled = isAvailable)
    }
}

@Composable
private fun SignatureGlass(blend: Blend, modifier: Modifier) {
    MixingGlass(
        layers = genreShares(blend).map { (id, count) -> GlassLayer(GenreCatalog.find(id).liquid, count) },
        bowl = LocalConcept.current == Concept.KITCHEN,
        accent = MaterialTheme.colorScheme.primary,
        accentSoft = MaterialTheme.colorScheme.primary,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GenreLegend(blend: Blend, modifier: Modifier = Modifier) {
    val total = blend.tracks.size.coerceAtLeast(1)
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        genreShares(blend).forEach { (id, count) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(GenreCatalog.find(id).liquid))
                Text(
                    "${GenreCatalog.name(id)} ${(count * 100f / total).roundToInt()}%",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 5.dp)
                )
            }
        }
    }
}

/** The whole signature: what it is made of and every song on it. */
@Composable
fun SignatureScreen(
    blend: Blend,
    builtFrom: List<String>,
    heard: Set<String>,
    isSharing: Boolean,
    isSharingAvailable: Boolean,
    named: Boolean,
    onSetSharing: (Boolean) -> Unit,
    playingIndex: Int?,
    onPlayTrack: (Int) -> Unit,
    onBack: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val concept = LocalConcept.current
    Box(modifier = modifier.fillMaxSize()) {
        BarGlow()
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item("header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        LiquidVessel(
                            layers = genreShares(blend).map { (id, count) ->
                                VesselLayer(id, GenreCatalog.find(id).liquid, count)
                            },
                            bowl = concept == Concept.KITCHEN,
                            accent = MaterialTheme.colorScheme.primary,
                            glass = MaterialTheme.colorScheme.onSurface,
                            description = concept.vesselDescription,
                            modifier = Modifier.fillMaxWidth().height(290.dp)
                        )
                        Text(
                            concept.vesselHint,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                        Text(blend.name, fontFamily = DisplaySerif, fontSize = 32.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            "${blend.tracks.size} of ${SignatureCraft.MAX_SONGS} songs · grows as you listen",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item("mix") {
                Column {
                    Row(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50))) {
                        genreShares(blend).forEach { (id, count) ->
                            Box(Modifier.weight(count.toFloat()).height(10.dp).background(GenreCatalog.find(id).liquid))
                        }
                    }
                    GenreLegend(blend, Modifier.padding(top = 10.dp))
                    if (builtFrom.isNotEmpty()) {
                        Text(
                            "Built from ${builtFrom.joinToString(", ")}",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                    RaisedButton(onClick = { onPlayTrack(0) }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        Text(concept.signaturePlayLabel, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            itemsIndexed(blend.tracks) { index, track ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onPlayTrack(index) }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(GenreCatalog.find(track.genreId).liquid))
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(
                            track.title,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (index == playingIndex) FontWeight.Bold else FontWeight.Normal,
                            color = if (index == playingIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(track.artist, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (SignatureCraft.songKey(track) !in heard) {
                        Text("New", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 10.dp))
                    }
                    Text(track.duration, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
