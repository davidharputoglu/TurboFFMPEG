package fr.turboffmpeg.android.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import fr.turboffmpeg.android.R
import fr.turboffmpeg.android.engine.RuneScript

/**
 * Anneau de runes de TAMGA qui tourne pendant chaque tâche (portage de RuneRing.java).
 */
@Composable
fun RuneRingOverlay(active: Boolean, modifier: Modifier = Modifier) {
    if (!active) return
    val context = LocalContext.current
    val density = LocalDensity.current
    val transition = rememberInfiniteTransition(label = "runes")
    val angle by transition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(30000, easing = LinearEasing)),
        label = "rotation"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.94f, targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val glyphs = remember {
        val text = RuneScript.transliterate(RuneScript.DEFAULT_WORDS.joinToString(" "))
        val cps = text.codePoints().toArray()
        cps.filter { it in 0x10C00..0x10C4F }.map { String(Character.toChars(it)) }
    }
    val typeface: Typeface? = remember {
        runCatching { ResourcesCompat.getFont(context, R.font.noto_sans_old_turkic) }.getOrNull()
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xCC0B0E13)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(320.dp)
                .graphicsLayer { rotationZ = angle }
        ) {
            drawIntoCanvas { canvas ->
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface?.let { this.typeface = it }
                    textAlign = Paint.Align.CENTER
                    color = android.graphics.Color.rgb(212, 164, 55)
                    if (typeface == null) {
                        // Sans la police, on n'affiche pas de carrés vides.
                        alpha = 0
                    }
                }
                if (glyphs.isNotEmpty() && typeface != null) {
                    val n = minOf(glyphs.size, 72)
                    val radius = size.minDimension * 0.40f
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val base = (21f * 32f / n).toInt().coerceIn(10, 21) * (density.density * 1.8f)
                    paint.textSize = base
                    paint.setShadowLayer(base * 0.35f, 0f, 0f, android.graphics.Color.argb(150, 255, 210, 110))
                    for (i in 0 until n) {
                        val a = i * 2.0 * Math.PI / n
                        val x = cx + (radius * Math.sin(a)).toFloat()
                        val y = cy - (radius * Math.cos(a)).toFloat()
                        canvas.nativeCanvas.save()
                        canvas.nativeCanvas.rotate((a * 180.0 / Math.PI).toFloat(), x, y)
                        canvas.nativeCanvas.drawText(glyphs[i], x, y + base * 0.35f, paint)
                        canvas.nativeCanvas.restore()
                    }
                }
            }
        }
        Image(
            painter = painterResource(R.drawable.turboffmpeg),
            contentDescription = null,
            modifier = Modifier
                .size(72.dp)
                .graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                }
        )
    }
}
