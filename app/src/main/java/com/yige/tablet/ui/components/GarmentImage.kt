package com.yige.tablet.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.yige.tablet.data.closet.GarmentImageStore
import com.yige.tablet.data.db.ItemEntity

/** 单品图：自定义衣物照片优先，没有照片时回退到矢量插画 */
@Composable
fun GarmentImage(
    item: ItemEntity,
    modifier: Modifier = Modifier,
    vectorSize: Dp = 96.dp,
    photoScale: ContentScale = ContentScale.Fit,
) {
    val photo = GarmentImageStore.existing(LocalContext.current, item.imagePath)
    if (photo != null) {
        AsyncImage(
            model = photo,
            contentDescription = item.nameZh,
            contentScale = photoScale,
            modifier = modifier,
        )
    } else {
        YigeIcon(
            GarmentVectors.byKey(item.imageKey),
            size = vectorSize,
            tint = null,
            contentDescription = item.nameZh,
        )
    }
}
