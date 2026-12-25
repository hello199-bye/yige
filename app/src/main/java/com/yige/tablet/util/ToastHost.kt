package com.yige.tablet.util

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yige.tablet.ui.theme.ButtonShape
import com.yige.tablet.ui.theme.Motion
import com.yige.tablet.ui.theme.Scrim
import com.yige.tablet.ui.theme.YigeSans
import kotlinx.coroutines.delay

/** 全局 toast：底部居中深色胶囊，13sp，1900ms 自动消失，新 toast 覆盖旧的 */
class ToastHost {
    internal var message by mutableStateOf<String?>(null)
        private set
    private var version by mutableIntStateOf(0)

    fun show(text: String) {
        message = text
        version++
    }

    @Composable
    fun Host(modifier: Modifier = Modifier) {
        val currentVersion = version
        // 弹层内的 Host 会随弹层反复挂载：只播挂载之后新触发的 toast，避免重播上一次的旧提示
        val startVersion = remember { currentVersion }
        var visible by remember { mutableStateOf(false) }
        LaunchedEffect(currentVersion, message) {
            if (message != null && currentVersion > startVersion) {
                visible = true
                delay(Motion.TOAST_MS)
                visible = false
            }
        }
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            AnimatedVisibility(
                visible = visible && message != null,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(200)),
            ) {
                Text(
                    text = message ?: "",
                    style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.W500, color = androidx.compose.ui.graphics.Color.White),
                    modifier = Modifier
                        .padding(bottom = 72.dp)
                        .background(Scrim, ButtonShape)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }
    }
}
