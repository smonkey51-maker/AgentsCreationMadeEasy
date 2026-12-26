package app.agenti

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Sotto il dito l'elemento si stringe appena e torna con una molla. Guarda il tocco senza consumarlo,
 * quindi click e scorrimento restano come sono. La scala si legge in graphicsLayer: niente ricomposizioni.
 * Con le animazioni di Android spente la molla arriva subito.
 */
@Composable
fun Modifier.rimbalzo(): Modifier {
    var premuto by remember { mutableStateOf(false) }
    val scala = animateFloatAsState(
        if (premuto) 0.97f else 1f,
        spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "rimbalzo",
    )
    return graphicsLayer {
        scaleX = scala.value
        scaleY = scala.value
    }.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            premuto = true
            waitForUpOrCancellation()
            premuto = false
        }
    }
}
