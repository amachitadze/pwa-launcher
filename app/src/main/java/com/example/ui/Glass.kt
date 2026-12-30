package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

/**
 * Frosted glass that is solid at the screen edge and dissolves towards the content. Phones without
 * blur get a see-through tint with the same fade.
 */
private fun Modifier.glassBar(state: HazeState, colors: LauncherColors, atTop: Boolean): Modifier {
    val fade = if (atTop) {
        Brush.verticalGradient(0f to Color.Black, 0.78f to Color.Black, 1f to Color.Transparent)
    } else {
        Brush.verticalGradient(0f to Color.Transparent, 0.22f to Color.Black, 1f to Color.Black)
    }
    val style = HazeStyle(
        backgroundColor = colors.canvas,
        tints = listOf(HazeTint(colors.canvas.copy(alpha = 0.6f))),
        blurRadius = 24.dp,
        noiseFactor = 0f,
        fallbackTint = HazeTint(colors.canvas.copy(alpha = 0.9f))
    )
    return hazeEffect(state, style) { mask = fade }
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
                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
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
                        .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 4.dp),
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
