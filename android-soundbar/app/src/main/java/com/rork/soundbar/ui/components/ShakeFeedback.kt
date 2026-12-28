package com.rork.soundbar.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rork.soundbar.ui.theme.Concept
import kotlin.math.sqrt

/**
 * Listens for a deliberate shake while [enabled] — a short, firm jiggle:
 * several hard swings inside a breath, never a single bump or a walk.
 * The listener lives only while the effect is active, so it costs nothing
 * while the feedback sheet itself is open.
 */
@Composable
fun ShakeDetector(enabled: Boolean, onShake: () -> Unit) {
    val context = LocalContext.current
    val latestOnShake by rememberUpdatedState(onShake)
    DisposableEffect(context, enabled) {
        if (!enabled) {
            onDispose { }
        } else {
            val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val sensor = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            if (manager == null || sensor == null) {
                onDispose { }
            } else {
                val listener = object : SensorEventListener {
                    private var windowStart = 0L
                    private var swings = 0
                    private var lastTriggerAt = 0L

                    override fun onSensorChanged(event: SensorEvent?) {
                        val values = event?.values ?: return
                        val g = sqrt(
                            values[0] * values[0] + values[1] * values[1] + values[2] * values[2]
                        ) / SensorManager.GRAVITY_EARTH
                        val now = System.currentTimeMillis()
                        if (now - lastTriggerAt < 2_500L) return
                        if (g < 2.3f) return
                        if (now - windowStart > 900L) {
                            windowStart = now
                            swings = 0
                        }
                        swings++
                        if (swings >= 3) {
                            swings = 0
                            lastTriggerAt = now
                            latestOnShake()
                        }
                    }

                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                }
                manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
                onDispose { manager.unregisterListener(listener) }
            }
        }
    }
}

/**
 * The shake-for-feedback sheet: it floats over the page the reader was on.
 * Dismissing it (Not now, a swipe down, or back) simply returns them there;
 * the draft is held by the caller, never typed into the page beneath.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackSheet(
    concept: Concept,
    message: String,
    onMessageChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    isSending: Boolean,
    error: String?,
    onSend: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            Text(
                text = concept.feedbackTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = concept.feedbackPrompt,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = message,
                onValueChange = { onMessageChange(it.take(2000)) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(concept.feedbackMessageHint) },
                minLines = 3,
                maxLines = 6,
                enabled = !isSending
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = email,
                onValueChange = onEmailChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(concept.feedbackEmailHint) },
                singleLine = true,
                enabled = !isSending,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
            if (error != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = error,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss, enabled = !isSending) {
                    Text(concept.feedbackNotNow)
                }
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = onSend,
                    enabled = !isSending && message.isNotBlank()
                ) {
                    if (isSending) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(concept.feedbackSending)
                    } else {
                        Text(concept.feedbackSend)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
