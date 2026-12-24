package com.yige.tablet.ui.fit

import android.net.Uri

/** 试穿生成状态机（§9.2 显式建模） */
sealed interface FitPhase {
    /** 无照片 */
    data object Idle : FitPhase

    /** 有照片可生成 */
    data class Ready(val photo: Uri) : FitPhase

    /** 生成中：stage 0..3，progress 0..1 */
    data class Generating(val stage: Int, val progress: Float) : FitPhase

    data class Done(val result: Uri, val saved: Boolean) : FitPhase

    data class Failed(val message: String, val retryable: Boolean) : FitPhase
}

val fitStageTexts = listOf(
    "解析人体与姿态…",
    "分割并替换衣物…",
    "匹配原始场景与光线…",
    "输出高清结果…",
)
