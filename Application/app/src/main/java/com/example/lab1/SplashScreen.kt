package com.example.lab1

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// A rendszer splash háttere világos, ezért a szöveg sötét (a téma sötét módjától függetlenül)
private val SplashTextColor = Color(0xFF12403C)

// Animált indító képernyő: a logó beúszik, az oszlopok sorban "kinőnek", a cím és az alcím
// felfedődik, alul pedig az auto-login ellenőrzés állapota látszik
// [Splash Screen 13] Az animált splash: logó, cím, alcím és állapotüzenet. Animatable értékekkel (belépő
//     animáció) és végtelen pulzálással.
@Composable
fun AnimatedSplash(message: String, modifier: Modifier = Modifier) {
    val accent = colorResource(R.color.teal_700)
    val background = colorResource(R.color.my_splash_background)

    // [Splash Screen 14] Az animációs értékek (skála, átlátszóság, oszlopok haladása, cím, alcím). Az Animatable
    //     korutinból léptethető, ezért a LaunchedEffect-ben vezéreljük.
    val logoScale = remember { Animatable(0.4f) }
    val logoAlpha = remember { Animatable(0f) }
    val barsProgress = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val taglineAlpha = remember { Animatable(0f) }

    // Finom pulzálás a logón, amíg a háttérben az ellenőrzés fut
    // [Splash Screen 15] Végtelen, finom pulzálás a logón: jelzi, hogy az app dolgozik, amíg az ellenőrzés fut.
    val pulseTransition = rememberInfiniteTransition(label = "logoPulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    // [Splash Screen 16] Az animáció forgatókönyve időrendben: logó beúszik és rugózik, az oszlopok kinőnek, majd
    //     a cím, végül az alcím jelenik meg.
    LaunchedEffect(Unit) {
        launch { logoAlpha.animateTo(1f, tween(350)) }
        launch {
            logoScale.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
            )
        }
        delay(350)
        barsProgress.animateTo(1f, tween(1000, easing = FastOutSlowInEasing))
        launch { titleAlpha.animateTo(1f, tween(500)) }
        delay(200)
        taglineAlpha.animateTo(1f, tween(500))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background)
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // [Splash Screen 17] A logó rajzolása Canvas-szal; a graphicsLayer skálázza és halványítja, így az animáció
            //     nem komponál újra, csak rajzol.
            Canvas(
                modifier = Modifier
                    .size(160.dp)
                    .graphicsLayer {
                        val scale = logoScale.value * pulse
                        scaleX = scale
                        scaleY = scale
                        alpha = logoAlpha.value
                    }
            ) {
                drawLogo(accent, barsProgress.value)
            }

            Spacer(Modifier.height(24.dp))

            // A "3" kiemelt színt kap, mint a márkanévben
            // [Splash Screen 19] A Progr3SS cím: az AnnotatedString-gel a 3-as kiemelt színt kap; felcsúszva és
            //     halványodva jelenik meg.
            Text(
                text = buildAnnotatedString {
                    append("Progr")
                    withStyle(SpanStyle(color = accent)) { append("3") }
                    append("SS")
                },
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = SplashTextColor,
                modifier = Modifier.graphicsLayer {
                    alpha = titleAlpha.value
                    translationY = (1f - titleAlpha.value) * 24.dp.toPx()
                }
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = "Habit Planner & Tracker",
                style = MaterialTheme.typography.bodyLarge,
                color = SplashTextColor,
                modifier = Modifier.graphicsLayer { alpha = taglineAlpha.value }
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // [Splash Screen 20] Alul végtelen folyamatjelző és az állapotüzenet (pl. Üdv újra, Név!); ez az auto-login
            //     eredménye.
            LinearProgressIndicator(
                modifier = Modifier.width(160.dp),
                color = accent,
                trackColor = accent.copy(alpha = 0.2f)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = SplashTextColor
            )
        }
    }
}

// A logó: hatszög, benne három növekvő oszlop és egy emelkedő trendvonal.
// A progress (0..1) vezérli az animációt: az oszlopok egymás után nőnek, a vonal a végén rajzolódik ki.
// [Splash Screen 18] A logó rajza: hatszög + 3 növekvő oszlop + trendvonal. A progress (0..1) vezérli, hogy
//     mennyi látszik belőle.
private fun DrawScope.drawLogo(accent: Color, progress: Float) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = size.minDimension / 2f

    val hexagon = Path().apply {
        for (i in 0 until 6) {
            val angle = PI / 180.0 * (60.0 * i - 90.0)
            val x = center.x + (radius * cos(angle)).toFloat()
            val y = center.y + (radius * sin(angle)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(hexagon, color = accent)

    val barWidth = radius * 0.28f
    val gap = radius * 0.14f
    val baseY = center.y + radius * 0.45f
    val totalWidth = barWidth * 3 + gap * 2
    val startX = center.x - totalWidth / 2f
    val barHeights = listOf(0.35f, 0.6f, 0.9f)

    barHeights.forEachIndexed { index, fraction ->
        val barProgress = (progress * 3f - index).coerceIn(0f, 1f)
        val height = radius * fraction * barProgress
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(startX + index * (barWidth + gap), baseY - height),
            size = Size(barWidth, height),
            cornerRadius = CornerRadius(barWidth / 4f)
        )
    }

    // Trendvonal az oszlopok fölött, az animáció második felében
    val lineProgress = ((progress - 0.5f) * 2f).coerceIn(0f, 1f)
    if (lineProgress > 0f) {
        val lineStart = Offset(startX, baseY - radius * 0.6f)
        val lineEnd = Offset(startX + totalWidth, baseY - radius * 1.1f)
        val current = lerp(lineStart, lineEnd, lineProgress)
        val strokeWidth = radius * 0.07f
        drawLine(
            color = Color.White,
            start = lineStart,
            end = current,
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawCircle(color = Color.White, radius = strokeWidth * 1.4f, center = current)
    }
}
