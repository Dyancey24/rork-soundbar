package com.rork.soundbar.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rork.soundbar.data.Avatar
import com.rork.soundbar.ui.theme.DisplaySerif
import com.rork.soundbar.ui.theme.LocalConcept

/** One brief, labelled line on the bearer's page. */
data class PassportField(val label: String, val value: String)

/** The reader's small book: a titled cover strip, one page at a time, and a page turner. */
@Composable
fun PassportBook(
    pages: List<String>,
    page: Int,
    onPage: (Int) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Int) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val current by rememberUpdatedState(page)
    val turn by rememberUpdatedState { next: Int ->
        if (next in pages.indices && next != current) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onPage(next)
        }
    }
    val accent = MaterialTheme.colorScheme.primary
    Card(
        shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 22.dp, bottomEnd = 22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                var travel = 0f
                detectHorizontalDragGestures(
                    onDragStart = { travel = 0f },
                    onDragEnd = {
                        if (travel < -60.dp.toPx()) turn(current + 1)
                        if (travel > 60.dp.toPx()) turn(current - 1)
                    }
                ) { _, amount -> travel += amount }
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().background(accent).padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                LocalConcept.current.passportTitle,
                fontFamily = DisplaySerif,
                fontSize = 22.sp,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(pages[page], fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimary)
        }
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val way = if (targetState > initialState) 1 else -1
                (slideInHorizontally { way * it / 3 } + fadeIn()) togetherWith
                    (slideOutHorizontally { -way * it / 3 } + fadeOut())
            },
            label = "passportPage"
        ) { index ->
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                content(index)
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
        ) {
            IconButton(onClick = { turn(page - 1) }, enabled = page > 0) {
                Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous page")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                pages.forEachIndexed { index, title ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(28.dp).clickable(onClickLabel = "Turn to $title") { turn(index) }
                    ) {
                        Box(
                            Modifier.size(if (index == page) 10.dp else 7.dp)
                                .background(if (index == page) accent else accent.copy(alpha = 0.3f), CircleShape)
                        )
                    }
                }
            }
            IconButton(onClick = { turn(page + 1) }, enabled = page < pages.lastIndex) {
                Icon(Icons.Filled.ChevronRight, contentDescription = "Next page")
            }
        }
    }
}

/** The photo page: the chosen mark as the portrait, brief lines beside and below it. */
@Composable
fun PassportDataPage(
    avatar: Avatar?,
    name: String,
    fields: List<PassportField>,
    details: List<PassportField>,
    onPhotoClick: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .clickable(onClickLabel = "Change your mark", onClick = onPhotoClick)
                    .padding(horizontal = 10.dp, vertical = 18.dp)
            ) {
                AvatarArt(avatar = avatar, fallbackText = name.ifBlank { null }, size = 88.dp, contentDescription = "Your mark")
            }
            Text("Tap to change", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            fields.forEach { PassportLine(it) }
        }
    }
    HairlineDivider()
    details.chunked(2).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            pair.forEach { PassportLine(it, Modifier.weight(1f)) }
        }
    }
    HairlineDivider()
    // The machine-readable strip every passport carries, spelled from the bearer's name.
    val code = name.uppercase().filter { it.isLetterOrDigit() || it == ' ' }.replace(' ', '<')
    listOf("P<SOUNDBAR<<$code", "${LocalConcept.current.passportTitle.uppercase().replace(' ', '<')}<<").forEach {
        Text(
            it.padEnd(44, '<'),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PassportLine(field: PassportField, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(field.label, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, maxLines = 1)
        Text(
            field.value,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PassportNote(text: String) {
    Text(
        text,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(4.dp)
    )
}
