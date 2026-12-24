package com.yige.tablet.data.fit

import android.net.Uri
import com.yige.tablet.data.db.ItemEntity
import com.yige.tablet.data.repo.OutfitWithItems

/**
 * 唯一联网能力：试穿生成。
 * 离线部分（日记 / 衣橱 / 陈列 / 历史结果）不经过这里。
 */
interface FitService {
    /** 生成期间按阶段回调（0..3） */
    suspend fun generate(
        photo: Uri,
        baseOutfit: OutfitWithItems,
        items: List<ItemEntity>,
        onStage: (Int) -> Unit = {},
    ): Result<Uri>
}
