package com.yige.tablet.ui.lookbook

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yige.tablet.data.cutout.PersonCutout
import com.yige.tablet.ui.components.PrimaryButton
import com.yige.tablet.ui.components.SecondaryButton
import com.yige.tablet.ui.components.TextActionButton
import com.yige.tablet.ui.theme.Card
import com.yige.tablet.ui.theme.DialogShape
import com.yige.tablet.ui.theme.Ink
import com.yige.tablet.ui.theme.Ink2
import com.yige.tablet.ui.theme.Ink3
import com.yige.tablet.ui.theme.PageBg
import com.yige.tablet.ui.theme.YigeSans

/** 抠图流程用途：更换现有造型的人体图 / 添加一个新的自建人物 */
enum class CutoutMode { REPLACE, ADD }

/** 人体图更换流程的界面状态（宿主 YigeShell 持有） */
sealed interface CutoutUiState {
    data object Idle : CutoutUiState
    data class Processing(
        val lookId: String,
        val lookName: String,
        val completing: Boolean = false,
        val external: Boolean = false,
        val mode: CutoutMode = CutoutMode.REPLACE,
    ) : CutoutUiState
    data class Ready(
        val lookId: String,
        val lookName: String,
        val cutout: PersonCutout.Cutout,
        val mode: CutoutMode = CutoutMode.REPLACE,
    ) : CutoutUiState
}

/** 抠图 / AI 补全处理中：不可取消的模态进度卡片 */
@Composable
internal fun CutoutProcessingDialog(lookName: String, completing: Boolean = false, external: Boolean = false) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier.width(320.dp).clip(DialogShape).background(PageBg).padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator(color = Ink, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
                Spacer(Modifier.height(16.dp))
                Text(
                    when {
                        completing && external -> "外部 AI 正在补全全身…"
                        completing -> "AI 正在补全全身…"
                        else -> "正在抠出人像…"
                    },
                    style = TextStyle(fontFamily = YigeSans, fontSize = 16.sp, fontWeight = FontWeight.W600, color = Ink),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    when {
                        completing && external -> "「$lookName」识别为半身照，正在调用外部 AI 延展为全身人像，请稍候"
                        completing -> "「$lookName」识别为半身照，正在用 AI 延展为全身人像，请稍候"
                        else -> "正在为「$lookName」识别并去除背景，请稍候"
                    },
                    style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 17.sp, color = Ink3),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** 抠图结果预览：确认后应用到当前造型，也可重新选图或取消 */
@Composable
internal fun CutoutPreviewDialog(
    state: CutoutUiState.Ready,
    onApply: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
) {
    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.22f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onCancel),
            contentAlignment = Alignment.Center,
        ) {
            val compact = maxWidth < 640.dp
            val cardWidth = if (compact) maxWidth - 32.dp else 760.dp
            Column(
                Modifier
                    .width(cardWidth)
                    .clip(DialogShape)
                    .background(PageBg)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (state.mode == CutoutMode.ADD) "添加人物" else "更换人体图",
                            style = TextStyle(fontFamily = YigeSans, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.W600, color = Ink),
                        )
                        Text(
                            when {
                                state.cutout.completed && state.cutout.byExternal -> "「${state.lookName}」· 已自动抠出人像并由外部 AI 补全全身"
                                state.cutout.completed -> "「${state.lookName}」· 已自动抠出人像并 AI 补全全身"
                                else -> "「${state.lookName}」· 已自动抠出人像"
                            },
                            style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, color = Ink3),
                        )
                    }
                    TextActionButton("取消", onClick = onCancel)
                }
                Spacer(Modifier.height(12.dp))
                if (compact) {
                    PreviewCard(state, Modifier.fillMaxWidth().height(260.dp))
                    Spacer(Modifier.height(12.dp))
                    ReplaceHint(state.mode)
                    Spacer(Modifier.height(12.dp))
                    PreviewActions(state, onApply, onRetry)
                } else {
                    Row {
                        PreviewCard(state, Modifier.width(252.dp).height(440.dp))
                        Spacer(Modifier.width(18.dp))
                        Column(Modifier.weight(1f).height(440.dp)) {
                            ReplaceHint(state.mode)
                            Spacer(Modifier.weight(1f))
                            PreviewActions(state, onApply, onRetry)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewCard(state: CutoutUiState.Ready, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(12.dp)).background(Card),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            bitmap = state.cutout.canvas.asImageBitmap(),
            contentDescription = "抠出的人像预览",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().padding(8.dp),
        )
    }
}

@Composable
private fun ReplaceHint(mode: CutoutMode) {
    Column {
        Text(
            "抠图预览",
            style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, fontWeight = FontWeight.W600, color = Ink),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (mode == CutoutMode.ADD) {
                "人像已自动去除背景，并按陈列画布比例对齐；添加后会作为新的自建人物出现在环形陈列中。"
            } else {
                "人像已自动去除背景，并按陈列画布比例对齐；应用后会替换当前造型的人物，单品热点仍保留原位置。"
            },
            style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 18.sp, color = Ink2),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            if (mode == CutoutMode.ADD) {
                "· 支持全身或半身照，半身照会自动 AI 补全为全身\n· 建议选择正面、背景干净、人像清晰的照片\n· 抠图与补全在本机完成，图片不会上传\n· 陈列最多 $MAX_LOOKS 个人物，可随时删除"
            } else {
                "· 支持全身或半身照，半身照会自动 AI 补全为全身\n· 建议选择正面、背景干净、人像清晰的照片\n· 抠图与补全在本机完成，图片不会上传\n· 可随时在详情里恢复默认人体图"
            },
            style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 19.sp, color = Ink3),
        )
    }
}

@Composable
private fun PreviewActions(state: CutoutUiState.Ready, onApply: () -> Unit, onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        PrimaryButton(
            if (state.mode == CutoutMode.ADD) "添加为新人物" else "应用到「${state.lookName}」",
            onClick = onApply,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        SecondaryButton("重新选图", onClick = onRetry, modifier = Modifier.fillMaxWidth())
    }
}
