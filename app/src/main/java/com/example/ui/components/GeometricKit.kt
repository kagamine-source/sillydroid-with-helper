package com.example.ui.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DialogueBorderGlow
import com.example.ui.theme.StageElevatedCard
import com.example.ui.theme.StageMidnightSurface
import com.example.ui.theme.TextPrimarySnow

/**
 * Clean, restrained motion transitions modeled after modern flagship productivity/AI apps.
 * Fast, crisp, linear-eased reveals with zero cartoonish bounce or ambient bobbing.
 */
object GeometricMotion {
    fun <T> standardTween(durationMillis: Int = 190) = tween<T>(
        durationMillis = durationMillis,
        easing = FastOutSlowInEasing
    )

    fun panelEnterFromBottom(): EnterTransition =
        fadeIn(standardTween(170)) +
            expandVertically(
                animationSpec = standardTween(190),
                expandFrom = Alignment.Bottom
            )

    fun panelExitToBottom(): ExitTransition =
        fadeOut(standardTween(130)) +
            shrinkVertically(
                animationSpec = standardTween(160),
                shrinkTowards = Alignment.Bottom
            )

    fun dropDownEnter(): EnterTransition =
        fadeIn(standardTween(160)) +
            expandVertically(
                animationSpec = standardTween(180),
                expandFrom = Alignment.Top
            )

    fun dropDownExit(): ExitTransition =
        fadeOut(standardTween(130)) +
            shrinkVertically(
                animationSpec = standardTween(150),
                shrinkTowards = Alignment.Top
            )

    fun railExpandEnter(): EnterTransition =
        fadeIn(standardTween(160)) +
            expandHorizontally(
                animationSpec = standardTween(190),
                expandFrom = Alignment.End
            )

    fun railCollapseExit(): ExitTransition =
        fadeOut(standardTween(120)) +
            shrinkHorizontally(
                animationSpec = standardTween(160),
                shrinkTowards = Alignment.End
            )

    fun accordionEnter(): EnterTransition =
        fadeIn(standardTween(150)) + expandVertically(animationSpec = standardTween(180))

    fun accordionExit(): ExitTransition =
        fadeOut(standardTween(120)) + shrinkVertically(animationSpec = standardTween(150))
}

/**
 * Minimalist architectural geometric surface:
 * solid matte fill + crisp 1dp monochrome hairline border + clean Material ripple.
 */
@Composable
fun GeometricSurface(
    modifier: Modifier = Modifier,
    backgroundColor: Color = StageElevatedCard,
    borderColor: Color = DialogueBorderGlow,
    selectedBorderColor: Color = TextPrimarySnow.copy(alpha = 0.52f),
    shape: Shape = RoundedCornerShape(14.dp),
    borderWidth: Dp = 1.dp,
    isSelected: Boolean = false,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val activeBorder = if (isSelected) selectedBorderColor else borderColor
    val activeFill = if (isSelected && backgroundColor == StageElevatedCard) {
        Color(0xFF222630)
    } else {
        backgroundColor
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(activeFill, shape)
            .border(BorderStroke(borderWidth, activeBorder), shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(enabled = enabled, onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Crisp geometric chip / compact action control with squared-off modern radius.
 */
@Composable
fun GeometricChip(
    modifier: Modifier = Modifier,
    backgroundColor: Color = StageElevatedCard,
    borderColor: Color = DialogueBorderGlow,
    isSelected: Boolean = false,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(9.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    GeometricSurface(
        modifier = modifier,
        backgroundColor = if (isSelected) Color(0xFF262A35) else backgroundColor,
        borderColor = borderColor,
        selectedBorderColor = TextPrimarySnow.copy(alpha = 0.6f),
        shape = shape,
        isSelected = isSelected,
        enabled = enabled,
        contentPadding = contentPadding,
        onClick = onClick,
        content = content
    )
}

val GeometricSheetBackdrop: Color
    get() = StageMidnightSurface

val GeometricSheetShape: Shape
    get() = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)

@Composable
fun GeometricSheetDragHandle(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(top = 12.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 36.dp, height = 4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFF3B404E))
        )
    }
}
