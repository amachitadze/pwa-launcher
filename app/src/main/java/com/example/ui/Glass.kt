package com.example.ui

import androidx.compose.animation.core.Easing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

/** How much of the glass is left at [fraction] of the way from the screen edge: full, then a soft fall to nothing. */
private fun glassStrength(fraction: Float): Float {
    val t = ((fraction - SOLID_PART) / (1f - SOLID_PART)).coerceIn(0f, 1f)
    return 1f - t * t * (3f - 2f * t)
}

private const val SOLID_PART = 0.4f

/**
 * Frosted glass whose blur and tint both thin out gradually towards the content, so that no edge
 * can be seen. Phones without blur get the tint alone.
 */
private fun Modifier.glassBar(state: HazeState, colors: LauncherColors, atTop: Boolean): Modifier {
    val style = HazeStyle(
        backgroundColor = colors.canvas,
        tints = emptyList(),
        blurRadius = 28.dp,
        noiseFactor = 0f,
        fallbackTint = HazeTint(Color.Transparent)
    )
    // Many close stops of one smooth curve: a gradient with few stops shows lines where it bends
    val stops = Array(17) { i ->
        val y = i / 16f
        y to colors.canvas.copy(alpha = 0.78f * glassStrength(if (atTop) y else 1f - y))
    }
    return hazeEffect(state, style) {
        progressive = HazeProgressive.verticalGradient(
            easing = Easing { y -> if (atTop) 1f - glassStrength(y) else glassStrength(1f - y) },
            startIntensity = if (atTop) 1f else 0f,
            endIntensity = if (atTop) 0f else 1f
        )
    }.background(Brush.verticalGradient(*stops))
}

/**
 * A page whose content scrolls beneath its header and footer. [content] must add the given
 * padding inside its scrolling area, so that nothing starts out hidden.
 */
@Composable
fun GlassPage(
    colors: LauncherColors,
    header: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    val haze = remember { HazeState() }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBar(haze, colors, atTop = true)
                    .statusBarsPadding()
                    .padding(start = 14.dp, end = 14.dp, bottom = 24.dp),
                content = header
            )
        },
        bottomBar = {
            if (footer == null) {
                Spacer(Modifier.navigationBarsPadding())
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassBar(haze, colors, atTop = false)
                        .navigationBarsPadding()
                        .padding(start = 14.dp, end = 14.dp, top = 20.dp, bottom = 4.dp),
                    content = footer
                )
            }
        }
    ) { insets ->
        Box(Modifier.fillMaxSize().hazeSource(haze).background(colors.canvas)) {
            content(insets)
        }
    }
}
