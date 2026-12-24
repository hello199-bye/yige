package com.yige.tablet.ui.lookbook

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yige.tablet.ui.theme.Motion
import com.yige.tablet.ui.theme.PageBg
import com.yige.tablet.ui.theme.SheetShape
import com.yige.tablet.ui.theme.YigeSans

/**
 * 详情层：人物上的小圆点热点 + 右侧（手机：底部）iOS 分组列表面板。
 * 人物 FLIP 由 LookbookRingLayer 的节点内层驱动。
 */
@Composable
internal fun LookbookDetailOverlay(
    options: LookbookOptions,
    controller: LookbookController,
    widthPx: Float,
    heightPx: Float,
    density: Float,
    isMobile: Boolean,
    rows: Map<String, ReceiptRowState>,
    onRowChange: (pieceId: String, state: ReceiptRowState) -> Unit,
    onAddPiece: (piece: LookPiece, size: String) -> Unit,
    onAddFullLook: (missing: List<LookPiece>) -> Unit,
    onClose: () -> Unit,
    isCustomFigure: Boolean,
    isAddedFigure: Boolean,
    canResetFigure: Boolean,
    onReplaceFigure: () -> Unit,
    onResetFigure: () -> Unit,
    onDeleteFigure: () -> Unit,
) {
    val detailIndex = controller.detail ?: return
    val look = options.looks[detailIndex]
    val stage = RingMath.stageRect(widthPx, heightPx, density, isMobile)
    val stageXDp = (stage.x / density).dp
    val stageYDp = (stage.y / density).dp
    val stageWDp = (stage.w / density).dp
    val stageHDp = (stage.h / density).dp
    val widthDp = (widthPx / density).dp
    val heightDp = (heightPx / density).dp

    Box(Modifier.fillMaxSize()) {
        // 呼吸脉冲：0→1 往返，驱动白点光晕与轻微缩放；减弱动效时保持静止
        val pulseState = if (options.reducedMotion) {
            null
        } else {
            rememberInfiniteTransition(label = "hotspotPulse").animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1200, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "hotspotPulseValue",
            )
        }
        val pulse = pulseState?.value ?: 0f

        // 热点：白色小圆点 + 柔和投影 + 呼吸光晕；600 + i×110ms 延迟入场，900ms
        look.pieces.forEachIndexed { index, piece ->
            val hotspot = piece.hotspot ?: return@forEachIndexed
            val scaleAnim = remember(look.id, piece.id) { Animatable(0f) }
            LaunchedEffect(look.id, piece.id) {
                scaleAnim.snapTo(0f)
                scaleAnim.animateTo(
                    1f,
                    tween(
                        durationMillis = Motion.HOTSPOT_MS,
                        delayMillis = Motion.HOTSPOT_DELAY_MS + index * Motion.HOTSPOT_STAGGER_MS,
                        easing = Motion.HotspotEasing,
                    ),
                )
            }
            val hx = stageXDp.value + stageWDp.value * (hotspot.x / 100f)
            val hy = stageYDp.value + stageHDp.value * ((hotspot.y + look.foot * 100f) / 100f)
            Box(
                modifier = Modifier
                    .offset(x = (hx - 22f).dp, y = (hy - 22f).dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable {
                        val row = rows[piece.id] ?: ReceiptRowState()
                        onRowChange(
                            piece.id,
                            row.copy(
                                expanded = true,
                                selectedSize = row.selectedSize ?: piece.sizesOrDefault().firstOrNull(),
                            ),
                        )
                        controller.focusPieceId = piece.id
                    },
                contentAlignment = Alignment.Center,
            ) {
                // 呼吸光晕：白点外圈柔和扩散
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer {
                            val s = scaleAnim.value * (1f + pulse * 0.9f)
                            scaleX = s
                            scaleY = s
                            alpha = scaleAnim.value * (0.20f - pulse * 0.14f)
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                        }
                        .clip(CircleShape)
                        .background(com.yige.tablet.ui.theme.Ink),
                )
                // 白色小圆点：细描边 + 轻投影 + 轻微呼吸缩放
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .graphicsLayer {
                            val s = scaleAnim.value * (1f + pulse * 0.08f)
                            scaleX = s
                            scaleY = s
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                        }
                        .shadow(3.dp, CircleShape, clip = false)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, com.yige.tablet.ui.theme.Ink.copy(alpha = 0.10f), CircleShape),
                )
            }
        }

        // 面板：桌面右侧；手机底部抽屉样式
        if (isMobile) {
            androidx.compose.foundation.layout.Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    // 陈列页全幅铺在悬浮玻璃任务栏之下，底部抽屉需避开左侧 92dp 任务栏
                    .padding(start = com.yige.tablet.ui.theme.Dimens.RailWidth)
                    .fillMaxWidth()
                    .clip(SheetShape)
                    .background(PageBg)
                    .heightIn(max = heightDp * 0.56f),
            ) {
                Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.size(width = 36.dp, height = 5.dp).clip(CircleShape).background(com.yige.tablet.ui.theme.Ink4.copy(alpha = 0.5f)))
                }
                LookbookDetailPanel(
                    options = options, look = look, controller = controller, isMobile = true,
                    lookIndex = detailIndex,
                    rows = rows, onRowChange = onRowChange, onAddPiece = onAddPiece, onAddFullLook = onAddFullLook, onClose = onClose,
                    isCustomFigure = isCustomFigure, isAddedFigure = isAddedFigure, canResetFigure = canResetFigure,
                    onReplaceFigure = onReplaceFigure, onResetFigure = onResetFigure, onDeleteFigure = onDeleteFigure,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            LookbookDetailPanel(
                options = options, look = look, controller = controller, isMobile = false,
                lookIndex = detailIndex,
                rows = rows, onRowChange = onRowChange, onAddPiece = onAddPiece, onAddFullLook = onAddFullLook, onClose = onClose,
                isCustomFigure = isCustomFigure, isAddedFigure = isAddedFigure, canResetFigure = canResetFigure,
                onReplaceFigure = onReplaceFigure, onResetFigure = onResetFigure, onDeleteFigure = onDeleteFigure,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    // 底部主按钮固定露出，距屏幕底 24dp
                    .padding(top = 12.dp, end = 16.dp, bottom = 24.dp)
                    .heightIn(max = heightDp - 36.dp),
            )
        }

        // 加购播报（Polite liveRegion）
        val lastCart = controller.cart.lastOrNull()
        Text(
            text = lastCart?.let { "已加入购物袋：${it.pieceName}，尺码 ${it.size}" } ?: "",
            style = TextStyle(fontFamily = YigeSans, fontSize = 1.sp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .size(0.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}
