package com.yige.tablet.util

import android.os.Build
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.Composable

/**
 * 模糊封装：API 31+ 用 RenderEffect 真模糊；
 * API < 31 退化为降低不透明度（原型观感近似）。
 */
@Composable
fun Modifier.blurCompat(radiusDp: Float): Modifier {
    if (radiusDp <= 0.05f) return this
    val density = LocalDensity.current
    return if (Build.VERSION.SDK_INT >= 31) {
        val px = with(density) { radiusDp.dp.toPx() }
        this.graphicsLayer {
            renderEffect = BlurEffect(px, px, TileMode.Decal)
        }
    } else {
        this.graphicsLayer { alpha = (1f - radiusDp / 12f).coerceIn(0.25f, 1f) }
    }
}
