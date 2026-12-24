package com.yige.tablet.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yige.tablet.ui.closet.ClosetSort
import com.yige.tablet.ui.closet.ClosetViewModel
import com.yige.tablet.ui.closet.PriceBand
import com.yige.tablet.ui.components.IosModalSheet
import com.yige.tablet.ui.components.SecondaryButton
import com.yige.tablet.ui.components.YigeChip
import com.yige.tablet.ui.diary.DiaryFigureFilter
import com.yige.tablet.ui.diary.DiaryViewModel
import com.yige.tablet.ui.fit.FitViewModel
import com.yige.tablet.ui.theme.ButtonShape
import com.yige.tablet.ui.theme.Dimens
import com.yige.tablet.ui.theme.FillGray
import com.yige.tablet.ui.theme.Ink
import com.yige.tablet.ui.theme.Ink3
import com.yige.tablet.ui.theme.Ink4
import com.yige.tablet.ui.theme.OnInk
import com.yige.tablet.ui.theme.YigeSans
import com.yige.tablet.util.seasonOptions

private val FilterSectionStyle: TextStyle
    get() = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, fontWeight = FontWeight.W600, color = Ink3)

private val closetCategoryOptions = listOf(
    null to "全部",
    "tops" to "上衣",
    "outerwear" to "外套",
    "dress" to "连衣裙",
    "bottoms" to "下装",
    "shoes" to "鞋履",
    "accessory" to "包配",
)

@Composable
private fun FilterSection(title: String, content: @Composable () -> Unit) {
    Text(
        title,
        style = FilterSectionStyle,
        modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
    )
    content()
    Spacer(Modifier.height(14.dp))
}

/** 衣橱筛选：品类 / 价格区间 / 颜色 / 排序 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ClosetFilterSheet(vm: ClosetViewModel, onDismiss: () -> Unit) {
    val allItems by vm.allItems.collectAsState()
    val colors = remember(allItems) {
        allItems.map { it.colorName to it.swatchHex }.distinctBy { it.first }.sortedBy { it.first }
    }
    IosModalSheet(title = "筛选", onDismiss = onDismiss, confirmLabel = "完成", onConfirm = onDismiss) {
        Text(
            "筛选即时生效，点「完成」返回衣橱",
            style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 16.sp, color = Ink3),
            modifier = Modifier.padding(start = 6.dp, bottom = 12.dp),
        )

        FilterSection("品类") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                closetCategoryOptions.forEach { (value, label) ->
                    YigeChip(
                        label = label,
                        selected = vm.category == value,
                        onClick = { vm.selectCategory(value) },
                    )
                }
            }
        }

        FilterSection("价格区间") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PriceBand.entries.forEach { band ->
                    YigeChip(
                        label = band.label,
                        selected = vm.priceBand == band,
                        onClick = { vm.selectPriceBand(band) },
                    )
                }
            }
        }

        if (colors.isNotEmpty()) {
            FilterSection("颜色") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    YigeChip(
                        label = "全部",
                        selected = vm.colorName == null,
                        onClick = { vm.selectColorName(null) },
                    )
                    colors.forEach { (name, hex) ->
                        ColorFilterChip(
                            name = name,
                            hex = hex,
                            selected = vm.colorName == name,
                            onClick = { vm.selectColorName(if (vm.colorName == name) null else name) },
                        )
                    }
                }
            }
        }

        FilterSection("排序") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ClosetSort.entries.forEach { option ->
                    YigeChip(
                        label = option.label,
                        selected = vm.sort == option,
                        onClick = { vm.selectSort(option) },
                    )
                }
            }
        }

        SecondaryButton("重置筛选", onClick = { vm.resetSheetFilters() }, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun ColorFilterChip(name: String, hex: Long, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .height(Dimens.ChipHeight)
            .clip(ButtonShape)
            .background(if (selected) Ink else FillGray)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(Color(hex))
                .border(1.dp, Ink4.copy(alpha = 0.6f), CircleShape),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            name,
            style = TextStyle(
                fontFamily = YigeSans,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = if (selected) FontWeight.W600 else FontWeight.W500,
                color = if (selected) OnInk else Ink,
            ),
        )
    }
}

/** 日记筛选：季节 / 360° 形象 / 日期排序 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DiaryFilterSheet(vm: DiaryViewModel, onDismiss: () -> Unit) {
    IosModalSheet(title = "筛选", onDismiss = onDismiss, confirmLabel = "完成", onConfirm = onDismiss) {
        Text(
            "筛选即时生效，点「完成」返回日记",
            style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 16.sp, color = Ink3),
            modifier = Modifier.padding(start = 6.dp, bottom = 12.dp),
        )

        FilterSection("季节") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                YigeChip(
                    label = "全部",
                    selected = vm.seasonFilter == null,
                    onClick = { vm.selectSeasonFilter(null) },
                )
                seasonOptions.forEach { (key, label) ->
                    YigeChip(
                        label = label,
                        selected = vm.seasonFilter == key,
                        onClick = { vm.selectSeasonFilter(if (vm.seasonFilter == key) null else key) },
                    )
                }
            }
        }

        FilterSection("360° 形象") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DiaryFigureFilter.entries.forEach { option ->
                    YigeChip(
                        label = option.label,
                        selected = vm.figureFilter == option,
                        onClick = { vm.selectFigureFilter(option) },
                    )
                }
            }
        }

        FilterSection("日期排序") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                YigeChip(
                    label = "最新在前",
                    selected = !vm.oldestFirst,
                    onClick = { vm.selectOldestFirst(false) },
                )
                YigeChip(
                    label = "最早在前",
                    selected = vm.oldestFirst,
                    onClick = { vm.selectOldestFirst(true) },
                )
            }
        }

        SecondaryButton("重置筛选", onClick = { vm.resetFilter() }, modifier = Modifier.fillMaxWidth())
    }
}

/** 试穿筛选：只影响「选择搭配」里的搭配列表 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FitFilterSheet(vm: FitViewModel, onDismiss: () -> Unit) {
    IosModalSheet(title = "筛选", onDismiss = onDismiss, confirmLabel = "完成", onConfirm = onDismiss) {
        Text(
            "仅影响「选择搭配」中展示的搭配，不影响换装结果。",
            style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 16.sp, color = Ink3),
            modifier = Modifier.padding(start = 6.dp, bottom = 12.dp),
        )

        FilterSection("季节") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                YigeChip(
                    label = "全部",
                    selected = vm.seasonFilter == null,
                    onClick = { vm.selectSeasonFilter(null) },
                )
                seasonOptions.forEach { (key, label) ->
                    YigeChip(
                        label = label,
                        selected = vm.seasonFilter == key,
                        onClick = { vm.selectSeasonFilter(if (vm.seasonFilter == key) null else key) },
                    )
                }
            }
        }

        SecondaryButton("重置筛选", onClick = { vm.selectSeasonFilter(null) }, modifier = Modifier.fillMaxWidth())
    }
}
