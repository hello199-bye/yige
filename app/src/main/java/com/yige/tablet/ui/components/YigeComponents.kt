package com.yige.tablet.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yige.tablet.ui.icons.YigeIcons
import com.yige.tablet.ui.theme.ButtonShape
import com.yige.tablet.ui.theme.Card
import com.yige.tablet.ui.theme.CardShape
import com.yige.tablet.ui.theme.DialogShape
import com.yige.tablet.ui.theme.Dimens
import com.yige.tablet.ui.theme.FillGray
import com.yige.tablet.ui.theme.FillGray2
import com.yige.tablet.ui.theme.Ink
import com.yige.tablet.ui.theme.Ink2
import com.yige.tablet.ui.theme.Ink3
import com.yige.tablet.ui.theme.Ink4
import com.yige.tablet.ui.theme.LineColor
import com.yige.tablet.ui.theme.OnInk
import com.yige.tablet.ui.theme.PageBg
import com.yige.tablet.ui.theme.SectionHeaderStyle
import com.yige.tablet.ui.theme.YigeSans

// ---------------------------------------------------------------------------
// 基础：图标
// ---------------------------------------------------------------------------

/** 统一细线图标：默认 20dp，颜色黑灰两档；tint = null 时保留矢量自身填色 */
@Composable
fun YigeIcon(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = Dimens.IconSize,
    tint: Color? = Ink2,
    contentDescription: String? = null,
) {
    Image(
        painter = rememberVectorPainter(icon),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        colorFilter = tint?.let { ColorFilter.tint(it) },
    )
}

/** 36dp 触控区包裹的 20dp 图标按钮 */
@Composable
fun IconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Ink2,
    size: Dp = Dimens.TouchTarget,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        YigeIcon(icon, tint = tint, contentDescription = contentDescription)
    }
}

// ---------------------------------------------------------------------------
// 容器
// ---------------------------------------------------------------------------

/** 页面内容容器：手机左右 16dp；平板左右 24dp 且限宽居中 */
@Composable
fun PageContainer(
    modifier: Modifier = Modifier,
    maxWidth: Dp = Dimens.ContentMaxWidth,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        val horizontal = if (this.maxWidth < Dimens.COMPACT_BREAKPOINT_DP.dp) Dimens.PagePaddingH else Dimens.PagePaddingHTablet
        Column(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .padding(horizontal = horizontal, vertical = Dimens.PagePaddingV),
            content = content,
        )
    }
}

/** 白色卡片：圆角 14、内边距 12、无阴影无描边 */
@Composable
fun YigeCard(
    modifier: Modifier = Modifier,
    padding: Dp = Dimens.CardPadding,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(CardShape)
            .background(Card)
            .padding(padding),
        content = content,
    )
}

/** iOS inset grouped 容器：纯白、圆角 14、无内边距；行之间用 Hairline 分隔 */
@Composable
fun GroupContainer(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(CardShape)
            .background(Card),
        content = content,
    )
}

/** 分组标题：灰色小字，上下留白 */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = SectionHeaderStyle,
        modifier = modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 6.dp),
    )
}

/** hairline 分隔线：0.5dp，左侧缩进 */
@Composable
fun Hairline(modifier: Modifier = Modifier, startIndent: Dp = Dimens.RowPaddingH, endIndent: Dp = 0.dp) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = startIndent, end = endIndent)
            .height(0.5.dp)
            .background(LineColor),
    )
}

/** iOS 列表行：高 44、左 16、右 12；右侧可放值文字 / 开关 / 箭头 */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    showChevron: Boolean = false,
    titleColor: Color = Ink,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val base = modifier
        .fillMaxWidth()
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    Row(
        modifier = base.padding(start = Dimens.RowPaddingH, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(fontFamily = YigeSans, fontSize = 15.sp, lineHeight = 19.sp, color = titleColor),
                modifier = Modifier.padding(vertical = if (subtitle != null) 0.dp else 12.dp),
            )
            if (subtitle != null) {
                Text(text = subtitle, style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 15.sp, color = Ink3))
            }
        }
        if (value != null) {
            Text(
                text = value,
                style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, color = Ink3, fontFeatureSettings = "tnum"),
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        if (trailing != null) {
            Box(Modifier.padding(start = 8.dp)) { trailing() }
        }
        if (showChevron) {
            YigeIcon(
                YigeIcons.AccessoryChevron,
                tint = Ink4,
                size = 14.dp,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 按钮
// ---------------------------------------------------------------------------

/** 主按钮：深色胶囊、高 40、14 semibold */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = Dimens.PrimaryButtonHeight,
) {
    Box(
        modifier = modifier
            .height(height)
            .clip(ButtonShape)
            .background(if (enabled) Ink else FillGray)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, fontWeight = FontWeight.W600, color = if (enabled) OnInk else Ink3),
        )
    }
}

/** 次按钮：浅灰填充、高 36、13 medium */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    danger: Boolean = false,
    height: Dp = Dimens.SecondaryButtonHeight,
) {
    Row(
        modifier = modifier
            .height(height)
            .clip(ButtonShape)
            .background(FillGray)
            .clickable(enabled = enabled, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            YigeIcon(icon, tint = if (danger) com.yige.tablet.ui.theme.DangerText else Ink2, size = 16.dp)
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = TextStyle(
                fontFamily = YigeSans, fontSize = 13.sp, fontWeight = FontWeight.W500,
                color = if (danger) com.yige.tablet.ui.theme.DangerText else Ink,
            ),
        )
    }
}

/** iOS 文字按钮：15 semibold（prominent）/ 15 regular */
@Composable
fun TextActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    prominent: Boolean = false,
    danger: Boolean = false,
    enabled: Boolean = true,
) {
    val color = when {
        danger -> com.yige.tablet.ui.theme.DangerText
        prominent -> Ink
        else -> Ink
    }
    Text(
        text = label,
        style = TextStyle(
            fontFamily = YigeSans, fontSize = 15.sp,
            fontWeight = if (prominent) FontWeight.W600 else FontWeight.W400,
            color = if (enabled) color else Ink4,
        ),
        modifier = modifier
            .clip(ButtonShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    )
}

// ---------------------------------------------------------------------------
// 胶囊 / 搜索框 / 开关
// ---------------------------------------------------------------------------

/** 筛选胶囊：高 32；未选中浅灰填充，选中深色白字 */
@Composable
fun YigeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(Dimens.ChipHeight)
            .clip(ButtonShape)
            .background(if (selected) Ink else FillGray)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = YigeSans, fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.W600 else FontWeight.W500,
                color = if (selected) OnInk else Ink,
            ),
        )
    }
}

/** 搜索框：浅灰填充、无描边、圆角 10、高 34 */
@Composable
fun YigeSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "搜索",
    focusRequester: FocusRequester? = null,
) {
    Row(
        modifier = modifier
            .height(Dimens.SearchHeight)
            .clip(com.yige.tablet.ui.theme.FieldShape)
            .background(FillGray)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        YigeIcon(YigeIcons.Search, tint = Ink3, size = 15.dp)
        Spacer(Modifier.width(6.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, color = Ink),
            cursorBrush = SolidColor(Ink),
            modifier = Modifier
                .weight(1f)
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
            decorationBox = { inner ->
                if (query.isEmpty()) {
                    Text(placeholder, style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, color = Ink3))
                }
                inner()
            },
        )
        if (query.isNotEmpty()) {
            IconButton(
                icon = YigeIcons.Close,
                onClick = { onQueryChange("") },
                contentDescription = "清除搜索",
                size = 22.dp,
                tint = Ink3,
            )
        }
    }
}

/** iOS 风格小开关：轨道 44×26，滑块 22 */
@Composable
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) Dimens.SwitchTrackW - Dimens.SwitchThumb - 2.dp else 2.dp,
        animationSpec = tween(180),
        label = "switchThumb",
    )
    Box(
        modifier = modifier
            .width(Dimens.SwitchTrackW)
            .height(Dimens.SwitchTrackH)
            .clip(ButtonShape)
            .background(if (checked) Ink else FillGray)
            .clickable { onCheckedChange(!checked) },
    ) {
        Box(
            modifier = Modifier
                .padding(start = thumbOffset)
                .size(Dimens.SwitchThumb)
                .clip(CircleShape)
                .background(Card),
        )
    }
}

// ---------------------------------------------------------------------------
// 环形陈列页专用小控件
// ---------------------------------------------------------------------------

/** 页码小圆点 */
@Composable
fun PageDots(count: Int, active: Int, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { index ->
            Box(
                Modifier
                    .size(if (index == active) 6.dp else 4.dp)
                    .clip(CircleShape)
                    .background(if (index == active) Ink else Ink.copy(alpha = 0.25f)),
            )
        }
    }
}

/** 小号半透明胶囊按钮（上一套 / 下一套） */
@Composable
fun FloatingCapsule(
    icon: ImageVector,
    onClick: () -> Unit,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    background: Color = com.yige.tablet.ui.theme.CardWhite80,
    tint: Color = Ink,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(ButtonShape)
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        YigeIcon(icon, tint = tint, size = 16.dp, contentDescription = contentDescription)
    }
}

/** 半透明小胶囊分段控件（RING / GRID） */
@Composable
fun SegmentedCapsule(
    segments: List<Pair<String, Boolean>>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(28.dp)
            .clip(ButtonShape)
            .background(Card)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        segments.forEachIndexed { index, (label, selected) ->
            Box(
                modifier = Modifier
                    .height(24.dp)
                    .clip(ButtonShape)
                    .background(if (selected) FillGray else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = TextStyle(
                        fontFamily = YigeSans, fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.W600 else FontWeight.W500,
                        color = if (selected) Ink else Ink3,
                    ),
                )
            }
        }
    }
}

/** 深灰 toast / 徽标用的小标签 */
@Composable
fun CaptionTag(text: String, modifier: Modifier = Modifier, color: Color = Ink3) {
    Text(
        text = text,
        style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, color = color),
        modifier = modifier
            .clip(ButtonShape)
            .background(FillGray2)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

// ---------------------------------------------------------------------------
// 二次确认弹窗
// ---------------------------------------------------------------------------

/** 危险操作统一二次确认：居中卡片 340 宽，取消 + 确认两个按钮 */
@Composable
fun YigeConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "删除",
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    danger: Boolean = true,
) {
    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.18f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onCancel),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .width(340.dp)
                    .clip(DialogShape)
                    .background(PageBg)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(20.dp),
            ) {
                Text(
                    title,
                    style = TextStyle(fontFamily = YigeSans, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.W600, color = Ink),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    message,
                    style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, lineHeight = 19.sp, color = Ink2),
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton("取消", onCancel, Modifier.weight(1f))
                    if (danger) {
                        SecondaryButton(confirmLabel, onConfirm, Modifier.weight(1f), danger = true)
                    } else {
                        PrimaryButton(confirmLabel, onConfirm, Modifier.weight(1f), height = Dimens.SecondaryButtonHeight)
                    }
                }
            }
        }
    }
}
