package com.rork.soundbar.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Light from above: a soft highlight along the top of a button face and a
 * shade along its foot. Place it on a Surface's content, which clips it to
 * the button's shape and keeps it underneath the label.
 */
fun Modifier.sheen(): Modifier = background(
    Brush.verticalGradient(
        0f to Color.White.copy(alpha = 0.18f),
        0.5f to Color.Transparent,
        1f to Color.Black.copy(alpha = 0.16f)
    )
)

/** The lift under a button: it sinks while held and lies flat when disabled. */
@Composable
fun raisedElevation(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    resting: Dp = 4.dp
): Dp {
    val pressed by interactionSource.collectIsPressedAsState()
    val elevation by animateDpAsState(
        targetValue = when {
            !enabled -> 0.dp
            pressed -> 1.dp
            else -> resting
        },
        label = "buttonLift"
    )
    return elevation
}

/** The house button: shaded face, soft shadow, and a press you can see. */
@Composable
fun RaisedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(50),
    color: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val background = MaterialTheme.colorScheme.background
    Surface(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        color = if (enabled) color else color.copy(alpha = 0.5f).compositeOver(background),
        contentColor = if (enabled) contentColor else contentColor.copy(alpha = 0.7f),
        border = border,
        shadowElevation = raisedElevation(interaction, enabled),
        interactionSource = interaction
    ) {
        Row(
            modifier = Modifier
                .sheen()
                .defaultMinSize(minWidth = 52.dp, minHeight = 40.dp)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/**
 * A one-line label that always reads cleanly: it steps the type down to fit
 * its space, and only if it still cannot fit does it end in an ellipsis.
 */
@Composable
fun FitText(
    text: String,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    minFontSize: TextUnit = 10.sp
) {
    var size by remember(text, fontSize, fontWeight) { mutableStateOf(fontSize) }
    var settled by remember(text, fontSize, fontWeight) { mutableStateOf(false) }
    Text(
        text = text,
        modifier = modifier.drawWithContent { if (settled) drawContent() },
        color = color,
        fontSize = size,
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { result ->
            val cut = result.hasVisualOverflow || result.isLineEllipsized(0)
            if (cut && size.value - 0.5f >= minFontSize.value) {
                size = (size.value - 0.5f).sp
            } else {
                settled = true
            }
        }
    )
}
