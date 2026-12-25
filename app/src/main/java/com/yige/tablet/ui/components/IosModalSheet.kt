package com.yige.tablet.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yige.tablet.ui.theme.DialogShape
import com.yige.tablet.ui.theme.Ink
import com.yige.tablet.ui.theme.Ink3
import com.yige.tablet.ui.theme.Ink4
import com.yige.tablet.ui.theme.PageBg
import com.yige.tablet.ui.theme.SheetShape
import com.yige.tablet.ui.theme.YigeSans
import com.yige.tablet.util.ToastHost

/**
 * iOS 风格模态弹层：
 * - 手机（宽 < 600dp）：底部抽屉，顶部圆角，带 grabber，底色与页面一致 #F5F5F7
 * - 平板：居中卡片，宽 440，圆角 16
 * 顶部：左侧「取消」文字按钮（可选）、中间标题 semibold、右侧「完成」加粗文字按钮。
 */
@Composable
fun IosModalSheet(
    title: String,
    onDismiss: () -> Unit,
    confirmLabel: String = "完成",
    cancelLabel: String? = null,
    onConfirm: (() -> Unit)? = null,
    scrollable: Boolean = true,
    // 弹层是独立 Dialog 窗口，主窗口的 toast 会被弹层盖住；传入后在本窗口底部再渲染一份
    toastHost: ToastHost? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        var shown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { shown = true }

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val bottomSheet = maxWidth < 600.dp
            val contentWidth = if (bottomSheet) maxWidth else 440.dp
            val sheetMaxHeight = maxHeight * 0.9f
            val dialogMaxHeight = maxHeight * 0.86f

            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
                contentAlignment = if (bottomSheet) Alignment.BottomCenter else Alignment.Center,
            ) {
                AnimatedVisibility(
                    visible = shown,
                    enter = fadeIn(tween(200)) + slideInVertically(tween(240)) { if (bottomSheet) it / 3 else 0 },
                    exit = fadeOut(tween(160)) + slideOutVertically(tween(200)) { if (bottomSheet) it / 3 else 0 },
                ) {
                    Column(
                        modifier = Modifier
                            .width(contentWidth)
                            .then(if (bottomSheet) Modifier.heightIn(max = sheetMaxHeight) else Modifier.heightIn(max = dialogMaxHeight))
                            .clip(if (bottomSheet) SheetShape else DialogShape)
                            .background(PageBg)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
                    ) {
                        if (bottomSheet) {
                            Box(
                                Modifier
                                    .padding(top = 8.dp)
                                    .size(width = 36.dp, height = 5.dp)
                                    .clip(CircleShape)
                                    .background(Ink4.copy(alpha = 0.5f)),
                            )
                            Spacer(Modifier.height(4.dp))
                        } else {
                            Spacer(Modifier.height(14.dp))
                        }
                        // 顶部栏：取消 / 标题 / 完成
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (cancelLabel != null) {
                                TextActionButton(cancelLabel, onClick = onDismiss, modifier = Modifier.widthIn(min = 64.dp))
                            } else {
                                Spacer(Modifier.width(64.dp))
                            }
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = title,
                                style = TextStyle(fontFamily = YigeSans, fontSize = 16.sp, fontWeight = FontWeight.W600, color = Ink),
                            )
                            Spacer(Modifier.weight(1f))
                            Row(Modifier.widthIn(min = 64.dp), horizontalArrangement = Arrangement.End) {
                                if (onConfirm != null) {
                                    TextActionButton(confirmLabel, onClick = onConfirm, prominent = true)
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                            content = content,
                        )
                        Spacer(Modifier.height(if (bottomSheet) 24.dp else 20.dp))
                    }
                }
            }

            if (toastHost != null) {
                toastHost.Host()
            }
        }
    }
}
