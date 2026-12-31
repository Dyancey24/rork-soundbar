package com.rork.soundbar.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rork.soundbar.ui.theme.Concept
import com.rork.soundbar.ui.theme.LocalConcept

/** Whether the current room's lights are on, and how to flip them. */
data class Lights(val on: Boolean, val set: (Boolean) -> Unit)

val LocalLights = compositionLocalOf { Lights(on = false, set = {}) }

@Composable
fun LightsSwitch(modifier: Modifier = Modifier) {
    val lights = LocalLights.current
    val question = LocalConcept.current.lightsQuestion
    val haptics = LocalHapticFeedback.current
    Switch(
        checked = lights.on,
        onCheckedChange = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            lights.set(it)
        },
        thumbContent = {
            Icon(
                if (lights.on) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = null,
                modifier = Modifier.size(SwitchDefaults.IconSize)
            )
        },
        modifier = modifier.semantics { contentDescription = question }
    )
}

/** The top corner of each main page: cross rooms, and work the lights. */
@Composable
fun HeaderControls(concept: Concept, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.End) {
        ConceptToggle(concept = concept, onToggle = onToggle)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = concept.lightsQuestion,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
            LightsSwitch()
        }
    }
}
