package com.yige.tablet.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * 原型内联 SVG path → ImageVector（24×24，细线条风格，统一按 20dp 渲染）。
 * 全部自建，未引入散装图标库；颜色由 Icon(tint) 决定。
 */
private fun strokeIcon(name: String, vararg paths: String): ImageVector {
    val builder = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
    paths.forEach { path ->
        builder.addPath(
            pathData = addPathNodes(path),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.5f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }
    return builder.build()
}

private fun filledIcon(name: String, vararg paths: String): ImageVector {
    val builder = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
    paths.forEach { path ->
        builder.addPath(
            pathData = addPathNodes(path),
            fill = SolidColor(Color.Black),
        )
    }
    return builder.build()
}

object YigeIcons {

    /** 日记：纸笔 */
    val Diary: ImageVector by lazy {
        strokeIcon(
            "diary",
            "M4 5.5A2.5 2.5 0 0 1 6.5 3H17l3 3v12.5A2.5 2.5 0 0 1 17.5 21H6.5A2.5 2.5 0 0 1 4 18.5V5.5Z",
            "M8 8.5H15",
            "M8 12H15",
            "M8 15.5H12.5",
        )
    }

    /** 衣橱：双开门衣柜 */
    val Closet: ImageVector by lazy {
        strokeIcon(
            "closet",
            "M5 3.5H19V20.5H5V3.5Z",
            "M12 3.5V20.5",
            "M8.4 9V13",
            "M15.6 9V13",
            "M4 20.5H20",
        )
    }

    /** 试穿：衣架 */
    val Fit: ImageVector by lazy {
        strokeIcon(
            "fit",
            "M12 6.2A2 2 0 1 1 14 8.2C14 9.3 13.2 9.6 12.7 9.9L12 10.4",
            "M12 10.4 4.4 16.2A1.2 1.2 0 0 0 5.2 18.4H18.8A1.2 1.2 0 0 0 19.6 16.2L12 10.4Z",
        )
    }

    /** 陈列：环形（三个旋转椭圆） */
    val Lookbook: ImageVector by lazy {
        strokeIcon(
            "lookbook",
            "M12 4C16.4 4 20 7.6 20 12C20 16.4 16.4 20 12 20C7.6 20 4 16.4 4 12C4 7.6 7.6 4 12 4Z",
            "M7.2 6.6C9.9 4.1 14.1 4.1 16.8 6.6",
            "M16.8 17.4C14.1 19.9 9.9 19.9 7.2 17.4",
            "M12 2.8V5.2",
        )
    }

    val Settings: ImageVector by lazy {
        strokeIcon(
            "settings",
            "M12 9.2A2.8 2.8 0 1 0 12 14.8A2.8 2.8 0 1 0 12 9.2Z",
            "M19.2 12C19.2 11.5 19.1 11 19 10.5L20.8 9.2L19 6.1L16.9 6.9C16 6.2 15.1 5.8 14 5.6L13.6 3.4H10.4L10 5.6C8.9 5.8 8 6.2 7.1 6.9L5 6.1L3.2 9.2L5 10.5C4.9 11 4.8 11.5 4.8 12C4.8 12.5 4.9 13 5 13.5L3.2 14.8L5 17.9L7.1 17.1C8 17.8 8.9 18.2 10 18.4L10.4 20.6H13.6L14 18.4C15.1 18.2 16 17.8 16.9 17.1L19 17.9L20.8 14.8L19 13.5C19.1 13 19.2 12.5 19.2 12Z",
        )
    }

    val Search: ImageVector by lazy {
        strokeIcon(
            "search",
            "M10.8 4.5A6.3 6.3 0 1 0 10.8 17.1A6.3 6.3 0 1 0 10.8 4.5Z",
            "M15.5 15.5L20 20",
        )
    }

    val Filter: ImageVector by lazy {
        strokeIcon(
            "filter",
            "M4 7H13",
            "M17 7H20",
            "M4 17H9",
            "M13 17H20",
            "M15 7A2 2 0 1 0 15 7.01",
            "M11 17A2 2 0 1 0 11 17.01",
        )
    }

    val More: ImageVector by lazy {
        filledIcon(
            "more",
            "M6 10.6A1.4 1.4 0 1 0 6 13.4A1.4 1.4 0 1 0 6 10.6Z",
            "M12 10.6A1.4 1.4 0 1 0 12 13.4A1.4 1.4 0 1 0 12 10.6Z",
            "M18 10.6A1.4 1.4 0 1 0 18 13.4A1.4 1.4 0 1 0 18 10.6Z",
        )
    }

    val Upload: ImageVector by lazy {
        strokeIcon(
            "upload",
            "M12 15V4.5",
            "M7.5 8.5 12 4L16.5 8.5",
            "M4.5 15.5V18A2 2 0 0 0 6.5 20H17.5A2 2 0 0 0 19.5 18V15.5",
        )
    }

    val Heart: ImageVector by lazy {
        strokeIcon(
            "heart",
            "M12 19.6C12 19.6 3.8 14.4 4.4 8.9C4.8 5.7 7.4 4.2 9.7 4.9C11 5.3 11.7 6.1 12 6.7C12.3 6.1 13 5.3 14.3 4.9C16.6 4.2 19.2 5.7 19.6 8.9C20.2 14.4 12 19.6 12 19.6Z",
        )
    }

    val Share: ImageVector by lazy {
        strokeIcon(
            "share",
            "M12 3.8V14",
            "M8 7.3 12 3.3 16 7.3",
            "M6 11H4.8A1.8 1.8 0 0 0 3 12.8V19.2A1.8 1.8 0 0 0 4.8 21H19.2A1.8 1.8 0 0 0 21 19.2V12.8A1.8 1.8 0 0 0 19.2 11H18",
        )
    }

    val Delete: ImageVector by lazy {
        strokeIcon(
            "delete",
            "M4.5 6.5H19.5",
            "M9.5 6.5V4.5A1 1 0 0 1 10.5 3.5H13.5A1 1 0 0 1 14.5 4.5V6.5",
            "M6.5 6.5L7.4 19.2A1.5 1.5 0 0 0 8.9 20.5H15.1A1.5 1.5 0 0 0 16.6 19.2L17.5 6.5",
            "M10 10.5V16.5",
            "M14 10.5V16.5",
        )
    }

    /** 环形箭头（旋转提示 / 生成 360°） */
    val Rotate: ImageVector by lazy {
        strokeIcon(
            "rotate",
            "M19.4 12A7.4 7.4 0 1 1 17.2 6.7",
            "M19.8 3.2V7.4H15.6",
        )
    }

    val Plus: ImageVector by lazy {
        strokeIcon(
            "plus",
            "M12 5V19",
            "M5 12H19",
        )
    }

    val Close: ImageVector by lazy {
        strokeIcon(
            "close",
            "M6 6L18 18",
            "M18 6L6 18",
        )
    }

    val Check: ImageVector by lazy {
        strokeIcon(
            "check",
            "M4.5 12.5L9.5 17.5L19.5 6.8",
        )
    }

    val Bag: ImageVector by lazy {
        strokeIcon(
            "bag",
            "M5 8H19L18 20.5H6L5 8Z",
            "M8.6 10.5V6.6A3.4 3.4 0 0 1 12 3.2A3.4 3.4 0 0 1 15.4 6.6V10.5",
        )
    }

    val ChevronLeft: ImageVector by lazy {
        strokeIcon("chevronLeft", "M14.5 5.5L8 12L14.5 18.5")
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon("chevronRight", "M9.5 5.5L16 12L9.5 18.5")
    }

    val ArrowRight: ImageVector by lazy {
        strokeIcon("arrowRight", "M4.5 12H19", "M14 6.8L19.2 12L14 17.2")
    }

    /** 播放（细线三角） */
    val Play: ImageVector by lazy {
        strokeIcon("play", "M8.5 5.5L18 12L8.5 18.5V5.5Z")
    }

    /** 列表（索引入口） */
    val List: ImageVector by lazy {
        strokeIcon(
            "list",
            "M8 7H19",
            "M8 12H19",
            "M8 17H19",
            "M5 7H5.01",
            "M5 12H5.01",
            "M5 17H5.01",
        )
    }

    /** 右侧小箭头（iOS 列表 accessory） */
    val AccessoryChevron: ImageVector by lazy {
        strokeIcon("accessoryChevron", "M9 6L15 12L9 18")
    }

    /** 图片 / 照片 */
    val Photo: ImageVector by lazy {
        strokeIcon(
            "photo",
            "M4.5 6.5A2 2 0 0 1 6.5 4.5H17.5A2 2 0 0 1 19.5 6.5V17.5A2 2 0 0 1 17.5 19.5H6.5A2 2 0 0 1 4.5 17.5V6.5Z",
            "M4.5 15.5L9 11L13 15L15.5 12.5L19.5 16.5",
            "M9 9A1 1 0 1 0 9 9.01",
        )
    }

    /** 衣架 + 加号（挑单品） */
    val Hanger: ImageVector by lazy {
        strokeIcon(
            "hanger",
            "M12 6.2A2 2 0 1 1 14 8.2C14 9.3 13.2 9.6 12.7 9.9L12 10.4",
            "M12 10.4 4.4 16.2A1.2 1.2 0 0 0 5.2 18.4H18.8A1.2 1.2 0 0 0 19.6 16.2L12 10.4Z",
        )
    }

    /** 拖动手柄：两列点阵 */
    val DragHandle: ImageVector by lazy {
        strokeIcon(
            "drag-handle",
            "M9 7H9.01",
            "M15 7H15.01",
            "M9 12H9.01",
            "M15 12H15.01",
            "M9 17H9.01",
            "M15 17H15.01",
        )
    }
}
