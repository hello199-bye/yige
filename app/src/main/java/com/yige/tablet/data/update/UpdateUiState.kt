package com.yige.tablet.data.update

import java.io.File

/** 设置页「检查更新」的界面状态 */
sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val current: String, val latestTag: String) : UpdateUiState
    data class Available(val release: GitHubUpdater.Release, val current: String) : UpdateUiState
    data class Downloading(val release: GitHubUpdater.Release, val progress: Float) : UpdateUiState
    data class Downloaded(val release: GitHubUpdater.Release, val apk: File) : UpdateUiState
    data class Failed(val message: String, val release: GitHubUpdater.Release? = null) : UpdateUiState
}
