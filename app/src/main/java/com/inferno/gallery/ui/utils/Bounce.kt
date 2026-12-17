package com.inferno.gallery.ui.utils

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.launch

/** Loose spring used for every "rubbery" reaction in the app. */
fun <T> rubberSpring() = spring<T>(dampingRatio = 0.35f, stiffness = 450f)

/** Squeezes while held and springs back past its size; works for quick taps too. */
fun Modifier.bouncePress(interactionSource: MutableInteractionSource): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = remember { Animatable(1f) }
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is androidx.compose.foundation.interaction.PressInteraction.Press ->
                    launch { scale.animateTo(0.86f, spring(stiffness = 1500f)) }
                is androidx.compose.foundation.interaction.PressInteraction.Release,
                is androidx.compose.foundation.interaction.PressInteraction.Cancel ->
                    launch {
                        if (scale.value > 0.93f) scale.snapTo(0.9f)
                        scale.animateTo(1f, rubberSpring())
                    }
            }
        }
    }
    graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/** clickable + haptic tick + rubber bounce. */
fun Modifier.bounceClick(onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val view = LocalView.current
    bouncePress(source).clickable(interactionSource = source, indication = LocalIndication.current) {
        view.tick()
        onClick()
    }
}
