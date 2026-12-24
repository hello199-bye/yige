package com.yige.tablet

import android.app.Application
import com.yige.tablet.data.db.Seed
import com.yige.tablet.data.db.YigeDatabase
import com.yige.tablet.data.fit.FitService
import com.yige.tablet.data.fit.RemoteFitService
import com.yige.tablet.data.prefs.SettingsStore
import com.yige.tablet.data.repo.FigureRepository
import com.yige.tablet.data.repo.ItemRepository
import com.yige.tablet.data.repo.OutfitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** 手写 DI 容器（贯穿始终，未使用 Hilt） */
class AppContainer(app: Application) {
    val appContext: android.content.Context = app
    val database: YigeDatabase by lazy { YigeDatabase.build(app) }
    val settingsStore: SettingsStore by lazy { SettingsStore(app) }
    val outfitRepository: OutfitRepository by lazy { OutfitRepository(database) }
    val itemRepository: ItemRepository by lazy { ItemRepository(database) }
    val figureRepository: FigureRepository by lazy { FigureRepository(database) }
    val fitService: FitService by lazy { RemoteFitService.create(app) }
}

class YigeApp : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // 首次启动种子数据（异步，不阻塞首帧）
        appScope.launch { Seed.seedIfEmpty(container.database) }
    }
}
