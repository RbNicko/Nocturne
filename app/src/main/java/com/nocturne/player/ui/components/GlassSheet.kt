package com.nocturne.player.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.ui.theme.*

@Composable
fun BoxScope.GlassSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    heightFraction: Float = 0.8f,
    content: @Composable ColumnScope.() -> Unit
) {
    BackHandler(enabled = visible, onBack = onDismiss)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(durationMillis = Motion.FADE_IN_MS)),
        exit = fadeOut(tween(durationMillis = Motion.FADE_OUT_MS))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .pointerInput(Unit) {
                    detectTapGestures { onDismiss() }
                }
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            animationSpec = tween(
                durationMillis = Motion.SHEET_ENTER_MS,
                easing = Motion.Emphasized
            )
        ) { it } + fadeIn(tween(durationMillis = Motion.FADE_IN_MS)),
        exit = slideOutVertically(
            animationSpec = tween(
                durationMillis = Motion.SHEET_EXIT_MS,
                easing = Motion.Emphasized
            )
        ) { it } + fadeOut(tween(durationMillis = Motion.FADE_OUT_MS)),
        modifier = modifier.align(Alignment.BottomCenter)
    ) {
        SheetPanel(
            onDismiss = onDismiss,
            title = title,
            subtitle = subtitle,
            heightFraction = heightFraction,
            content = content
        )
    }
}

@Composable
private fun SheetPanel(
    onDismiss: () -> Unit,
    title: String,
    subtitle: String?,
    heightFraction: Float,
    content: @Composable ColumnScope.() -> Unit
) {
    var dragY by remember { mutableFloatStateOf(0f) }
    var panelHeightPx by remember { mutableIntStateOf(0) }

    val dragState = rememberDraggableState { delta ->
        dragY = (dragY + delta).coerceAtLeast(0f)
    }

    val shape = skinTopShape(28.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(heightFraction)
            .onSizeChanged { panelHeightPx = it.height }
            .graphicsLayer { translationY = dragY }
            .clip(shape)
            .background(SurfaceDark.copy(alpha = 0.90f))
            .border(
                skinBorderWidth,
                if (isPixelSkin) skinPanelBorder else Color.White.copy(alpha = 0.08f),
                shape
            )
            .pointerInput(Unit) { detectTapGestures { } }
            .draggable(
                state = dragState,
                orientation = Orientation.Vertical,
                onDragStopped = { velocity ->
                    if (dragY > panelHeightPx * 0.25f || velocity > 1500f) {
                        onDismiss()
                    } else {
                        animate(
                            initialValue = dragY,
                            targetValue = 0f,
                            animationSpec = spring()
                        ) { value, _ -> dragY = value }
                    }
                }
            )
            .navigationBarsPadding()
    ) {

        Box(
            modifier = Modifier
                .padding(top = 10.dp)
                .align(Alignment.CenterHorizontally)
                .size(width = 40.dp, height = if (isPixelSkin) 6.dp else 4.dp)
                .clip(if (isPixelSkin) skinShape(3.dp) else CircleShape)
                .background(Color.White.copy(alpha = 0.25f))
        )

        Text(
            text = title,
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp)
        )

        if (subtitle != null) {
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        content()
    }
}