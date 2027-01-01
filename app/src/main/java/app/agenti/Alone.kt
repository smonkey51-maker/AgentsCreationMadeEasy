package app.agenti

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * La scheda principale della schermata: quasi nera al centro, accesa lungo i bordi. Ci si scrive in
 * bianco anche col tema chiaro. Una sola per schermata; un riflesso ne percorre piano il bordo.
 */
@Composable
internal fun Modifier.alone(colore: Color, raggio: Dp = 32.dp): Modifier {
    val forma = RoundedCornerShape(raggio)
    return clip(forma)
        .background(lerp(colore, Color.Black, 0.94f))
        .bordiAccesi(colore, forma)
        .luceSulBordo(colore)
        .border(1.dp, lerp(colore, Color.White, 0.35f).copy(alpha = 0.55f), forma)
}

/** Solo la luce lungo i bordi, dal più largo e scuro al più stretto e acceso. */
internal fun Modifier.bordiAccesi(colore: Color, forma: RoundedCornerShape): Modifier =
    innerShadow(forma, Shadow(radius = 64.dp, color = lerp(colore, Color.Black, 0.45f), spread = 6.dp))
        .innerShadow(forma, Shadow(radius = 26.dp, color = colore.copy(alpha = 0.75f), spread = 1.dp))
        .innerShadow(forma, Shadow(radius = 7.dp, color = lerp(colore, Color.White, 0.3f)))

/** Un giro dura 16 secondi: bastano venti passi al secondo, e da fermo il telefono non lavora. */
@Composable
private fun Modifier.luceSulBordo(colore: Color): Modifier {
    val animato = remember { android.animation.ValueAnimator.areAnimatorsEnabled() }
    val giro = remember { mutableFloatStateOf(0.62f) }
    val proprietario = LocalLifecycleOwner.current
    LaunchedEffect(animato, proprietario) {
        if (animato) proprietario.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(50)
                giro.floatValue = (giro.floatValue + 50f / 16_000f) % 1f
            }
        }
    }
    return graphicsLayer().drawWithCache {
        val raggio = size.width * 0.38f
        val luce = Brush.radialGradient(listOf(lerp(colore, Color.White, 0.2f).copy(alpha = 0.34f), Color.Transparent), Offset.Zero, raggio)
        onDrawBehind {
            val a = giro.floatValue * 2f * PI.toFloat()
            translate(size.width * (0.5f + 0.5f * cos(a)), size.height * (0.5f + 0.5f * sin(a))) { drawCircle(luce, raggio, Offset.Zero) }
        }
    }
}
