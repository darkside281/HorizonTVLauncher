package com.horizontv.launcher.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.horizontv.launcher.model.JellyfinSlide
import com.horizontv.launcher.model.WallpaperTheme
import com.horizontv.launcher.model.WeatherCondition
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AmbientBackground(
  theme: WallpaperTheme,
  customWallpaperUri: String?,
  jellyfinSlide: JellyfinSlide?,
  dimAlpha: Float,
  focusedTint: Color?,
  modifier: Modifier = Modifier,
  kenBurnsEnabled: Boolean = false,
  weatherCondition: WeatherCondition? = null,
  weatherAmbientMood: Boolean = false,
  weatherAmbientParticles: Boolean = false,
  weatherParticlesBottomOnly: Boolean = true,
) {
  val context = LocalContext.current
  val customBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = customWallpaperUri) {
    value = if (customWallpaperUri.isNullOrBlank()) {
      null
    } else {
      loadDownsampledWallpaper(context, customWallpaperUri)
    }
  }

  val hasImageBackdrop = jellyfinSlide != null || customBitmap != null
  val kenBurnsPhaseState = if (kenBurnsEnabled && hasImageBackdrop) {
    val infiniteTransition = rememberInfiniteTransition(label = "homeWallpaperMotion")
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 28_000, easing = LinearEasing),
        repeatMode = RepeatMode.Reverse,
      ),
      label = "homeKenBurnsPhase",
    )
  } else {
    null
  }

  val motionModifier = if (kenBurnsPhaseState != null) {
    Modifier.graphicsLayer {
      val phase = kenBurnsPhaseState.value
      val scale = 1.04f + (phase * 0.10f)
      scaleX = scale
      scaleY = scale
      translationX = (phase - 0.5f) * size.width * 0.045f
      translationY = (0.5f - phase) * size.height * 0.032f
    }
  } else {
    Modifier
  }

  val weatherMoodTint: Color? = if (weatherAmbientMood && weatherCondition != null) {
    when (weatherCondition) {
      WeatherCondition.CLEAR -> Color(0xFFFFB74D) // Warm golden glow
      WeatherCondition.PARTLY_CLOUDY -> Color(0xFF4FC3F7) // Crisp sky blue
      WeatherCondition.CLOUDY, WeatherCondition.FOG -> Color(0xFF78909C) // Misty cool slate
      WeatherCondition.DRIZZLE, WeatherCondition.RAIN -> Color(0xFF26A69A) // Deep rainy teal
      WeatherCondition.SNOW -> Color(0xFFB3E5FC) // Frosted winter ice
      WeatherCondition.STORM -> Color(0xFF7E57C2) // Electric twilight violet
    }
  } else {
    null
  }

  val targetTopGlow = when {
    weatherMoodTint != null && focusedTint != null -> lerp(lerp(theme.topGlow, weatherMoodTint, 0.35f), focusedTint, 0.25f)
    weatherMoodTint != null -> lerp(theme.topGlow, weatherMoodTint, 0.42f)
    focusedTint != null -> lerp(theme.topGlow, focusedTint, 0.32f)
    else -> theme.topGlow
  }

  val animatedTopGlow by animateColorAsState(
    targetValue = targetTopGlow,
    animationSpec = tween(durationMillis = 700),
    label = "ambientTopGlow",
  )
  val animatedBase by animateColorAsState(
    targetValue = theme.baseColor,
    animationSpec = tween(durationMillis = 450),
    label = "ambientBase",
  )
  val animatedMid by animateColorAsState(
    targetValue = theme.midColor,
    animationSpec = tween(durationMillis = 450),
    label = "ambientMid",
  )
  val animatedBottomGlow by animateColorAsState(
    targetValue = theme.bottomGlow,
    animationSpec = tween(durationMillis = 550),
    label = "ambientBottomGlow",
  )

  Box(modifier = modifier.fillMaxSize()) {
    if (jellyfinSlide != null) {
      // Smooth cinema-grade crossfade slideshow for Jellyfin movie & TV backdrops
      Crossfade(
        targetState = jellyfinSlide,
        animationSpec = tween(durationMillis = 1400),
        label = "jellyfinSlideshowCrossfade",
      ) { slide ->
        Image(
          bitmap = slide.image,
          contentDescription = slide.backdrop.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxSize()
            .then(motionModifier),
        )
      }
      WallpaperReadabilityScrim(dimAlpha = dimAlpha)
    } else if (customBitmap != null) {
      Image(
        bitmap = customBitmap!!,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .then(motionModifier),
      )
      WallpaperReadabilityScrim(dimAlpha = dimAlpha)
    } else {
      // Scenic Projectivy-inspired layered sky, celestial horizon glow, and mountain silhouettes
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              0.0f to animatedBase,
              0.38f to lerp(animatedMid, animatedTopGlow, 0.28f),
              0.62f to lerp(animatedMid, animatedBottomGlow, 0.24f),
              1.0f to animatedBase,
            ),
          ),
      )

      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        val sunCenter = Offset(w * 0.74f, h * 0.24f)
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              Color.White.copy(alpha = 0.24f),
              animatedBottomGlow.copy(alpha = 0.34f),
              animatedTopGlow.copy(alpha = 0.14f),
              Color.Transparent,
            ),
            center = sunCenter,
            radius = w * 0.42f,
          ),
          center = sunCenter,
          radius = w * 0.42f,
        )

        val leftGlow = Offset(w * 0.18f, h * 0.30f)
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              animatedTopGlow.copy(alpha = 0.24f),
              Color.Transparent,
            ),
            center = leftGlow,
            radius = w * 0.48f,
          ),
          center = leftGlow,
          radius = w * 0.48f,
        )

        val farRidge = Path().apply {
          moveTo(0f, h * 0.64f)
          lineTo(w * 0.14f, h * 0.44f)
          lineTo(w * 0.28f, h * 0.56f)
          lineTo(w * 0.47f, h * 0.36f)
          lineTo(w * 0.64f, h * 0.52f)
          lineTo(w * 0.81f, h * 0.40f)
          lineTo(w, h * 0.54f)
          lineTo(w, h)
          lineTo(0f, h)
          close()
        }
        drawPath(
          path = farRidge,
          brush = Brush.verticalGradient(
            colors = listOf(
              lerp(animatedMid, animatedBase, 0.35f).copy(alpha = 0.82f),
              animatedBase.copy(alpha = 0.96f),
            ),
            startY = h * 0.36f,
            endY = h,
          ),
        )

        val nearRidge = Path().apply {
          moveTo(0f, h * 0.72f)
          lineTo(w * 0.20f, h * 0.55f)
          lineTo(w * 0.38f, h * 0.68f)
          lineTo(w * 0.59f, h * 0.50f)
          lineTo(w * 0.77f, h * 0.65f)
          lineTo(w, h * 0.57f)
          lineTo(w, h)
          lineTo(0f, h)
          close()
        }
        drawPath(
          path = nearRidge,
          brush = Brush.verticalGradient(
            colors = listOf(
              animatedBase.copy(alpha = 0.90f),
              Color(0xFF04070D).copy(alpha = 0.97f),
            ),
            startY = h * 0.50f,
            endY = h,
          ),
        )
      }

      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              0.0f to Color.Transparent,
              0.55f to Color.Transparent,
              0.82f to Color.Black.copy(alpha = 0.38f),
              1.0f to Color.Black.copy(alpha = 0.65f),
            ),
          ),
      )
    }

    // Subtle weather-reactive atmospheric wash over custom/slideshow wallpapers too
    if (weatherMoodTint != null && hasImageBackdrop) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.radialGradient(
              colors = listOf(
                weatherMoodTint.copy(alpha = 0.16f),
                Color.Transparent,
              ),
              center = Offset(0.22f, 0.18f),
            ),
          ),
      )
    }

    // Ultra-light GPU-drawn ambient weather particles (zero recompositions)
    if (weatherAmbientMood && weatherAmbientParticles && weatherCondition != null) {
      WeatherParticlesOverlay(
        condition = weatherCondition,
        bottomOnly = weatherParticlesBottomOnly,
      )
    }
  }
}

private data class WeatherParticle(
  val x: Float,
  val y: Float,
  val speedCycles: Int,
  val swayCycles: Int,
  val size: Float,
  val alpha: Float,
  val phase: Float,
  val swayAmp: Float,
  val windSlant: Float,
)

@Composable
private fun WeatherParticlesOverlay(
  condition: WeatherCondition,
  bottomOnly: Boolean = true,
) {
  val durationMs = when (condition) {
    WeatherCondition.RAIN, WeatherCondition.STORM -> if (bottomOnly) 1_150 else 1_600
    WeatherCondition.DRIZZLE -> if (bottomOnly) 1_900 else 2_600
    WeatherCondition.SNOW -> if (bottomOnly) 8_500 else 12_000
    WeatherCondition.CLEAR -> 9_000
    WeatherCondition.FOG -> 24_000
    WeatherCondition.PARTLY_CLOUDY, WeatherCondition.CLOUDY -> 30_000
  }
  val count = when (condition) {
    WeatherCondition.RAIN, WeatherCondition.STORM -> if (bottomOnly) 60 else 75
    WeatherCondition.DRIZZLE -> if (bottomOnly) 34 else 42
    WeatherCondition.SNOW -> if (bottomOnly) 44 else 58
    WeatherCondition.CLEAR -> 3
    WeatherCondition.PARTLY_CLOUDY -> 7
    WeatherCondition.CLOUDY -> 11
    WeatherCondition.FOG -> 8
  }
  val particles = remember(condition, bottomOnly) {
    val rng = Random(4219 + condition.ordinal * 97)
    List(count) {
      val speedCycles = when (condition) {
        WeatherCondition.RAIN, WeatherCondition.STORM -> 2 + rng.nextInt(2) // 2 or 3 full loops/cycle -> fast, seamless
        WeatherCondition.DRIZZLE -> 1 + rng.nextInt(2)                      // 1 or 2 full loops/cycle -> gentle, seamless
        WeatherCondition.SNOW -> 1 + rng.nextInt(2)                         // 1 or 2 full loops/cycle -> soft, seamless
        else -> 1                                                           // 1 full horizontal drift/cycle -> zero seam
      }
      WeatherParticle(
        x = rng.nextFloat(),
        y = rng.nextFloat(),
        speedCycles = speedCycles,
        swayCycles = 1 + rng.nextInt(2),
        size = rng.nextFloat(),
        alpha = rng.nextFloat(),
        phase = rng.nextFloat() * 6.283185f,
        swayAmp = 10f + rng.nextFloat() * 24f,
        windSlant = 0.10f + rng.nextFloat() * 0.10f,
      )
    }
  }
  val infiniteTransition = rememberInfiniteTransition(label = "weatherParticles")
  val phaseState = infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = durationMs, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "weatherParticlePhase",
  )

  Canvas(modifier = Modifier.fillMaxSize()) {
    val t = phaseState.value
    val w = size.width
    val h = size.height
    val yStart = if (bottomOnly) h * 0.64f else 0f
    val bandH = h - yStart
    when (condition) {
      WeatherCondition.SNOW -> {
        for (p in particles) {
          val fracY = (p.y + t * p.speedCycles) % 1f
          val y = yStart + fracY * bandH
          val edgeFade = if (bottomOnly) (fracY / 0.25f).coerceIn(0f, 1f) else 1f
          val sway = sin((t * 6.283185f * p.swayCycles) + p.phase) * p.swayAmp
          val x = (p.x * w + sway + w) % w
          val r = 1.4f + p.size * 3.2f
          val a = (0.18f + p.alpha * 0.34f) * edgeFade
          drawCircle(
            color = Color.White.copy(alpha = a),
            radius = r,
            center = Offset(x, y),
          )
        }
      }
      WeatherCondition.RAIN, WeatherCondition.DRIZZLE, WeatherCondition.STORM -> {
        val baseLen = if (condition == WeatherCondition.DRIZZLE) 14f else 24f
        val extraLen = if (condition == WeatherCondition.DRIZZLE) 12f else 22f
        for (p in particles) {
          val fracY = (p.y + t * p.speedCycles) % 1f
          val y = yStart + fracY * (bandH + 40f) - 20f
          val edgeFade = if (bottomOnly) (fracY / 0.28f).coerceIn(0f, 1f) else 1f
          val x = ((p.x * w) - (fracY * bandH * p.windSlant) + w * 2f) % w
          val len = baseLen + p.size * extraLen
          val a = (
            if (condition == WeatherCondition.DRIZZLE) {
              0.12f + p.alpha * 0.14f
            } else {
              0.16f + p.alpha * 0.24f
            }
          ) * edgeFade
          drawLine(
            color = Color(0xFFB3E5FC).copy(alpha = a),
            start = Offset(x, y),
            end = Offset(x - len * p.windSlant, y + len),
            strokeWidth = 1.0f + p.size * 0.9f,
            cap = StrokeCap.Round,
          )
        }
        // Subtle distant lightning flash on Storm
        if (condition == WeatherCondition.STORM) {
          val flashAlpha = when {
            t in 0.14f..0.165f -> 0.14f
            t in 0.175f..0.19f -> 0.08f
            t in 0.72f..0.74f -> 0.11f
            else -> 0f
          }
          if (flashAlpha > 0f) {
            val flashCenter = if (bottomOnly) Offset(w * 0.55f, h * 0.92f) else Offset(w * 0.68f, h * 0.12f)
            val flashRadius = if (bottomOnly) w * 0.45f else w * 0.65f
            drawRect(
              brush = Brush.radialGradient(
                colors = listOf(Color(0xFFE0F2FE).copy(alpha = flashAlpha), Color.Transparent),
                center = flashCenter,
                radius = flashRadius,
              ),
            )
          }
        }
      }
      WeatherCondition.CLEAR -> {
        // Gentle breathing golden sun glow (bottom horizon if bottomOnly, upper sky if full screen)
        val pulse = 0.5f + 0.5f * sin(t * 6.283185f)
        val sunCenter = if (bottomOnly) Offset(w * 0.50f, h * 0.98f) else Offset(w * 0.80f, h * 0.16f)
        val radius = w * ((if (bottomOnly) 0.30f else 0.34f) + pulse * 0.04f)
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              Color(0xFFFFE082).copy(alpha = 0.14f + pulse * 0.06f),
              Color(0xFFFFB74D).copy(alpha = 0.06f + pulse * 0.03f),
              Color.Transparent,
            ),
            center = sunCenter,
            radius = radius,
          ),
          center = sunCenter,
          radius = radius,
        )
      }
      WeatherCondition.PARTLY_CLOUDY, WeatherCondition.CLOUDY -> {
        // Soft, wide translucent cloud wisps drifting seamlessly horizontally
        val maxAlpha = if (condition == WeatherCondition.CLOUDY) 0.11f else 0.075f
        for (p in particles) {
          val span = w * 1.60f
          val cx = ((p.x + t * p.speedCycles) % 1f) * span - w * 0.30f
          val cy = if (bottomOnly) yStart + bandH * (0.35f + p.y * 0.65f) else h * (0.08f + p.y * 0.42f)
          val radius = w * ((if (bottomOnly) 0.11f else 0.14f) + p.size * 0.13f)
          val a = maxAlpha * (0.45f + p.alpha * 0.55f)
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(
                Color(0xFFE2E8F0).copy(alpha = a),
                Color(0xFFCBD5E1).copy(alpha = a * 0.45f),
                Color.Transparent,
              ),
              center = Offset(cx, cy),
              radius = radius,
            ),
            center = Offset(cx, cy),
            radius = radius,
          )
        }
      }
      WeatherCondition.FOG -> {
        // Layered horizontal mist banks drifting seamlessly
        for (p in particles) {
          val span = w * 1.70f
          val cx = ((p.x + t * p.speedCycles) % 1f) * span - w * 0.35f
          val cy = if (bottomOnly) yStart + bandH * (0.30f + p.y * 0.70f) else h * (0.34f + p.y * 0.52f)
          val radius = w * ((if (bottomOnly) 0.14f else 0.20f) + p.size * 0.14f)
          val a = 0.08f + p.alpha * 0.07f
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(
                Color(0xFFCBD5E1).copy(alpha = a),
                Color(0xFF94A3B8).copy(alpha = a * 0.35f),
                Color.Transparent,
              ),
              center = Offset(cx, cy),
              radius = radius,
            ),
            center = Offset(cx, cy),
            radius = radius,
          )
        }
      }
    }
  }
}

@Composable
private fun WallpaperReadabilityScrim(dimAlpha: Float) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          0.0f to Color.Black.copy(alpha = (dimAlpha * 0.70f).coerceIn(0.18f, 0.58f)),
          0.38f to Color.Black.copy(alpha = (dimAlpha * 0.25f).coerceIn(0.08f, 0.42f)),
          0.70f to Color.Black.copy(alpha = (dimAlpha + 0.16f).coerceAtMost(0.86f)),
          1.0f to Color.Black.copy(alpha = (dimAlpha + 0.34f).coerceAtMost(0.94f)),
        ),
      ),
  )
}

private suspend fun loadDownsampledWallpaper(
  context: Context,
  uriString: String,
): ImageBitmap? = withContext(Dispatchers.IO) {
  runCatching {
    val uri = Uri.parse(uriString)
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, bounds)
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

    var sampleSize = 1
    val maxW = 1920
    val maxH = 1080
    while ((bounds.outWidth / sampleSize) > maxW * 2 || (bounds.outHeight / sampleSize) > maxH * 2) {
      sampleSize *= 2
    }

    val decodeOptions = BitmapFactory.Options().apply {
      inSampleSize = sampleSize
    }
    context.contentResolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, decodeOptions)?.asImageBitmap()
    }
  }.getOrNull()
}
