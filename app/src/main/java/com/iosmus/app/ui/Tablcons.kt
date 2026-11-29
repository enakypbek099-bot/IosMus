package com.iosmus.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Главная.html ішіндегі SVG иконкалардың дәл көшірмесі (viewBox 24x24).
 * Material иконкалары емес — сондықтан эталонмен бірдей көрінеді.
 */

private const val HOME_D = "M3 11l9-8 9 8v9a1 1 0 01-1 1h-5v-6H9v6H4a1 1 0 01-1-1z"

private const val GEAR_D =
    "M 19.4 15a1.7 1.7 0 0 0 .3 1.8 l .1 .1a2 2 0 1 1 -2.8 2.8 l -.1 -.1a1.7 1.7 0 0 0 -1.8 -.3 1.7 1.7 0 0 0 -1 1.5 V 21a2 2 0 1 1 -4 0 v -.1a1.7 1.7 0 0 0 -1.1 -1.5 1.7 1.7 0 0 0 -1.8 .3 l -.1 .1a2 2 0 1 1 -2.8 -2.8 l .1 -.1a1.7 1.7 0 0 0 .3 -1.8 1.7 1.7 0 0 0 -1.5 -1 H 3a2 2 0 1 1 0 -4 h .1a1.7 1.7 0 0 0 1.5 -1.1 1.7 1.7 0 0 0 -.3 -1.8 l -.1 -.1a2 2 0 1 1 2.8 -2.8 l .1 .1a1.7 1.7 0 0 0 1.8 .3 H 9a1.7 1.7 0 0 0 1 -1.5 V 3a2 2 0 1 1 4 0 v .1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8 -.3 l .1 -.1a2 2 0 1 1 2.8 2.8 l -.1 .1a1.7 1.7 0 0 0 -.3 1.8 V 9a1.7 1.7 0 0 0 1.5 1 H 21a2 2 0 1 1 0 4 h -.1a1.7 1.7 0 0 0 -1.5 1 z"

private fun rr(x: Float, y: Float, w: Float, h: Float, r: Float) =
    Path().apply { addRoundRect(RoundRect(x, y, x + w, y + h, CornerRadius(r, r))) }

private fun ell(cx: Float, cy: Float, rx: Float, ry: Float, deg: Float) =
    Path().apply {
        addOval(Rect(cx - rx, cy - ry, cx + rx, cy + ry))
        transform(Matrix().apply { translate(cx, cy); rotateZ(deg); translate(-cx, -cy) })
    }

private fun union(vararg p: Path): Path = p.reduce { a, b -> Path.combine(PathOperation.Union, a, b) }

/** Медиатека: 3 жуан қабат (стек). */
private fun stackPath(): Path = union(
    rr(7f, 2f, 10f, 3f, 1.5f),
    rr(4.5f, 6.5f, 15f, 4f, 2f),
    rr(2f, 12f, 20f, 10f, 4f),
)

/** Плейлисты: 3 қабат, ортасынан нота тесілген (HTML-дегі mask). */
private fun playlistPath(): Path {
    val body = union(
        rr(6.2f, 1.1f, 11.6f, 1.5f, .75f),
        rr(4.2f, 4.2f, 15.6f, 1.6f, .8f),
        rr(2.6f, 7.9f, 18.8f, 14.7f, 3.7f),
    )
    val para = Path().apply {
        moveTo(9.8f, 12.5f); lineTo(17.4f, 10.8f); lineTo(17.4f, 13f); lineTo(9.8f, 14.7f); close()
    }
    val note = union(
        ell(9.3f, 19f, 2.2f, 1.7f, -20f),
        ell(15.3f, 17.6f, 2.2f, 1.7f, -20f),
        rr(9.8f, 12.9f, 1.6f, 6.1f, 0f),
        rr(15.8f, 11.7f, 1.6f, 5.9f, 0f),
        para,
    )
    return Path.combine(PathOperation.Difference, body, note)
}

@Composable
fun TabIcon(tab: Tab, tint: Color, size: Dp = 22.dp) {
    val homePath = remember { PathParser().parsePathString(HOME_D).toPath() }
    val stack = remember { stackPath() }
    val list = remember { playlistPath() }
    val line = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    Canvas(Modifier.size(size)) {
        scale(size.toPx() / 24f, pivot = Offset.Zero) {
            when (tab) {
                Tab.Home -> drawPath(homePath, tint, style = line)
                Tab.Library -> drawPath(stack, tint)
                Tab.Playlists -> drawPath(list, tint)
                Tab.Search -> {
                    drawCircle(tint, radius = 7f, center = Offset(11f, 11f), style = line)
                    drawLine(tint, Offset(20f, 20f), Offset(16f, 16f), strokeWidth = 2f, cap = StrokeCap.Round)
                }
            }
        }
    }
}

/** Главная тақырыбының оң жағындағы шестерня (эталондағыдай). */
@Composable
fun GearIcon(tint: Color = Color.White, size: Dp = 22.dp) {
    val gear = remember { PathParser().parsePathString(GEAR_D).toPath() }
    val line = Stroke(width = 1.8f, join = StrokeJoin.Round)
    Canvas(Modifier.size(size)) {
        scale(size.toPx() / 24f, pivot = Offset.Zero) {
            drawCircle(tint, radius = 3f, center = Offset(12f, 12f), style = line)
            drawPath(gear, tint, style = line)
        }
    }
}
