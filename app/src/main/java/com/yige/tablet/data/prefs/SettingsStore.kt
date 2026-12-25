package com.yige.tablet.data.prefs

import android.content.Context
import android.provider.Settings
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** 陈列页自建人物（图片存于 files/looks/<id>.png 与 files/thumbs/<id>.png） */
data class ExtraLook(val id: String, val name: String)

/** 外观模式：跟随系统 / 浅色 / 深色 */
enum class ThemeMode(val label: String, val storage: String) {
    SYSTEM("跟随系统", "system"),
    LIGHT("浅色", "light"),
    DARK("深色", "dark"),
    ;

    companion object {
        fun fromStorage(raw: String?): ThemeMode =
            entries.firstOrNull { it.storage == raw?.trim()?.lowercase() } ?: SYSTEM
    }
}

fun resolveDark(mode: ThemeMode, systemDark: Boolean): Boolean = when (mode) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/** 界面字号档位 */
enum class FontScaleOption(val label: String, val storage: String, val scale: Float) {
    STANDARD("标准", "standard", 1f),
    LARGE("大", "large", 1.15f),
    XLARGE("特大", "xlarge", 1.3f),
    ;

    companion object {
        fun fromStorage(raw: String?): FontScaleOption =
            entries.firstOrNull { it.storage == raw?.trim()?.lowercase() } ?: STANDARD
    }
}

/** 陈列页自动播放可选的切换间隔（秒） */
val AUTOPLAY_INTERVAL_OPTIONS = listOf(4, 6, 10)
const val DEFAULT_AUTOPLAY_INTERVAL_SEC = 6

internal fun normalizeAutoplayIntervalSec(raw: Int?): Int =
    if (raw != null && raw in AUTOPLAY_INTERVAL_OPTIONS) raw else DEFAULT_AUTOPLAY_INTERVAL_SEC

/** 衣橱筛选快照（不含搜索词）：重启后恢复上次的筛选与排序 */
data class StoredClosetFilter(
    val category: String? = null,
    val priceBand: String = "ALL",
    val colorName: String? = null,
    val sort: String = "DEFAULT",
)

/** 日记筛选快照：季节 / 360° 形象 / 日期排序 */
data class StoredDiaryFilter(
    val season: String? = null,
    val figure: String = "ALL",
    val oldestFirst: Boolean = false,
)

/** 试穿筛选快照：搭配季节 */
data class StoredFitFilter(
    val season: String? = null,
)

/** 一次换装记录：结果图 / 原图 / 所用单品，可回看对比并存入日记 */
data class FitRecord(
    val id: String,
    val createdAt: Long,
    val resultUri: String,
    val photoUri: String,
    val outfitLabel: String,
    val itemIds: List<String> = emptyList(),
    val itemNames: List<String> = emptyList(),
    val savedToDiary: Boolean = false,
)

private fun JsonObject.strOrNull(key: String): String? =
    runCatching { this[key]?.jsonPrimitive?.contentOrNull }.getOrNull()?.takeIf { it.isNotBlank() }

private fun JsonObject.str(key: String, fallback: String = ""): String =
    strOrNull(key) ?: fallback

private fun JsonObject.longOr(key: String, fallback: Long = 0L): Long =
    runCatching { this[key]?.jsonPrimitive?.long }.getOrNull() ?: fallback

private fun JsonObject.boolOr(key: String, fallback: Boolean = false): Boolean =
    runCatching { this[key]?.jsonPrimitive?.boolean }.getOrNull() ?: fallback

private fun JsonObject.strList(key: String): List<String> =
    runCatching {
        (this[key] as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList()
    }.getOrDefault(emptyList())

private fun parseObj(raw: String?): JsonObject? {
    if (raw.isNullOrBlank()) return null
    return runCatching { Json.parseToJsonElement(raw).jsonObject }.getOrNull()
}

internal fun encodeClosetFilter(category: String?, priceBand: String, colorName: String?, sort: String): String =
    buildJsonObject {
        if (category != null) put("category", JsonPrimitive(category))
        put("priceBand", JsonPrimitive(priceBand))
        if (colorName != null) put("colorName", JsonPrimitive(colorName))
        put("sort", JsonPrimitive(sort))
    }.toString()

internal fun parseClosetFilter(raw: String?): StoredClosetFilter? {
    val o = parseObj(raw) ?: return null
    return StoredClosetFilter(
        category = o.strOrNull("category"),
        priceBand = o.str("priceBand", "ALL"),
        colorName = o.strOrNull("colorName"),
        sort = o.str("sort", "DEFAULT"),
    )
}

internal fun encodeDiaryFilter(season: String?, figure: String, oldestFirst: Boolean): String =
    buildJsonObject {
        if (season != null) put("season", JsonPrimitive(season))
        put("figure", JsonPrimitive(figure))
        put("oldestFirst", JsonPrimitive(oldestFirst))
    }.toString()

internal fun parseDiaryFilter(raw: String?): StoredDiaryFilter? {
    val o = parseObj(raw) ?: return null
    return StoredDiaryFilter(
        season = o.strOrNull("season"),
        figure = o.str("figure", "ALL"),
        oldestFirst = o.boolOr("oldestFirst"),
    )
}

internal fun encodeFitFilter(season: String?): String =
    buildJsonObject {
        if (season != null) put("season", JsonPrimitive(season))
    }.toString()

internal fun parseFitFilter(raw: String?): StoredFitFilter? {
    val o = parseObj(raw) ?: return null
    return StoredFitFilter(season = o.strOrNull("season"))
}

internal fun encodeFitHistory(records: List<FitRecord>): String =
    buildJsonArray {
        records.forEach { r ->
            add(
                buildJsonObject {
                    put("id", JsonPrimitive(r.id))
                    put("createdAt", JsonPrimitive(r.createdAt))
                    put("resultUri", JsonPrimitive(r.resultUri))
                    put("photoUri", JsonPrimitive(r.photoUri))
                    put("outfitLabel", JsonPrimitive(r.outfitLabel))
                    put("itemIds", buildJsonArray { r.itemIds.forEach { add(JsonPrimitive(it)) } })
                    put("itemNames", buildJsonArray { r.itemNames.forEach { add(JsonPrimitive(it)) } })
                    put("savedToDiary", JsonPrimitive(r.savedToDiary))
                }
            )
        }
    }.toString()

internal fun parseFitHistory(raw: String?): List<FitRecord> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        Json.parseToJsonElement(raw).jsonArray.mapNotNull { el ->
            val o = runCatching { el.jsonObject }.getOrNull() ?: return@mapNotNull null
            val id = o.strOrNull("id") ?: return@mapNotNull null
            val resultUri = o.strOrNull("resultUri") ?: return@mapNotNull null
            FitRecord(
                id = id,
                createdAt = o.longOr("createdAt"),
                resultUri = resultUri,
                photoUri = o.str("photoUri"),
                outfitLabel = o.str("outfitLabel"),
                itemIds = o.strList("itemIds"),
                itemNames = o.strList("itemNames"),
                savedToDiary = o.boolOr("savedToDiary"),
            )
        }
    }.getOrDefault(emptyList())
}

private fun parseIdList(raw: String?): List<String> =
    raw?.split(',')?.map { it.trim() }?.filter { it.isNotBlank() }?.distinct() ?: emptyList()

private fun parseAddedLooks(raw: String?): List<ExtraLook> =
    raw?.split(',')?.mapNotNull { entry ->
        val sep = entry.indexOf('|')
        if (sep <= 0) null else ExtraLook(entry.substring(0, sep), entry.substring(sep + 1))
    } ?: emptyList()

private fun parseIdSet(raw: String?): Set<String> =
    raw?.split(',')?.filter { it.isNotBlank() }?.toSet() ?: emptySet()

/** 陈列单品 → 衣橱单品的手动关联（key = lookId/pieceId） */
internal fun parsePieceLinks(raw: String?): Map<String, String> =
    raw?.split(',')?.mapNotNull { entry ->
        val sep = entry.indexOf('=')
        if (sep <= 0 || sep >= entry.lastIndex) null else entry.substring(0, sep) to entry.substring(sep + 1)
    }?.toMap() ?: emptyMap()

internal fun encodePieceLinks(links: Map<String, String>): String =
    links.entries.joinToString(",") { e -> "${e.key}=${e.value}" }

/** 陈列人物自定义昵称：lookId → 昵称（JSON 存储，昵称可含标点/空格/等号） */
internal fun parseLookNicknames(raw: String?): Map<String, String> {
    if (raw.isNullOrBlank()) return emptyMap()
    return runCatching {
        Json.parseToJsonElement(raw).jsonObject.mapNotNull { (key, value) ->
            val name = value.jsonPrimitive.content
            if (name.isBlank()) null else key to name
        }.toMap()
    }.getOrDefault(emptyMap())
}

internal fun encodeLookNicknames(names: Map<String, String>): String =
    buildJsonObject { names.forEach { (id, name) -> put(id, JsonPrimitive(name)) } }.toString()

data class YigeSettings(
    val autoplay: Boolean = true,
    val reduceMotion: Boolean = false,
    val currency: String = "¥",
    val lastView: String = "diary",
    val lookbookActive: Int = 0,
    val cartJson: String = "[]",
    /** 已替换为自定义人体图的造型 id（对应 files/looks/<id>.png） */
    val customLookIds: Set<String> = emptySet(),
    /** 陈列页被删除的默认人物 id */
    val deletedLookIds: Set<String> = emptySet(),
    /** 陈列页自建人物列表（按添加顺序追加到环末尾） */
    val addedLooks: List<ExtraLook> = emptyList(),
    /** 陈列单品手动关联的衣橱单品：key = lookId/pieceId，value = 衣橱单品 id */
    val pieceLinks: Map<String, String> = emptyMap(),
    /** 陈列人物自定义昵称：lookId → 昵称（缺省时用人物默认名） */
    val lookNicknames: Map<String, String> = emptyMap(),
    /** 半身照 AI 补全全身：local = 本机模板离线补全；openai / deepseek / custom = 外部 AI */
    val aiProvider: String = "local",
    val aiApiKey: String = "",
    val aiBaseUrl: String = "",
    val aiModel: String = "",
    /** 个人昵称（留空时头像显示默认「LX」） */
    val nickname: String = "",
    /** 自定义头像文件名（files/profile/ 下）；空串 = 使用文字头像 */
    val avatarName: String = "",
    /** 外观：跟随系统 / 浅色 / 深色 */
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** 界面字号：标准 / 大 / 特大 */
    val fontScale: FontScaleOption = FontScaleOption.STANDARD,
    /** 陈列页自动播放间隔（秒）：4 / 6 / 10 */
    val autoplayIntervalSec: Int = DEFAULT_AUTOPLAY_INTERVAL_SEC,
    /** 衣橱上次的筛选与排序（重启后恢复） */
    val closetFilter: StoredClosetFilter? = null,
    /** 日记上次的筛选（重启后恢复） */
    val diaryFilter: StoredDiaryFilter? = null,
    /** 试穿上次的季节筛选（重启后恢复） */
    val fitFilter: StoredFitFilter? = null,
    /** 换装历史（最新在前） */
    val fitHistory: List<FitRecord> = emptyList(),
    /** 陈列人物拖动排序后的 id 顺序（未列出的按默认顺序追加） */
    val lookOrder: List<String> = emptyList(),
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val autoplay = booleanPreferencesKey("autoplay")
        val reduceMotion = booleanPreferencesKey("reduceMotion")
        val currency = stringPreferencesKey("currency")
        val lastView = stringPreferencesKey("lastView")
        val lookbookActive = stringPreferencesKey("lookbookActive")
        val cartJson = stringPreferencesKey("cartJson")
        val customLookIds = stringPreferencesKey("customLookIds")
        val deletedLookIds = stringPreferencesKey("deletedLookIds")
        val addedLooks = stringPreferencesKey("addedLooks")
        val pieceLinks = stringPreferencesKey("pieceLinks")
        val lookNicknames = stringPreferencesKey("lookNicknames")
        val aiProvider = stringPreferencesKey("aiProvider")
        val aiApiKey = stringPreferencesKey("aiApiKey")
        val aiBaseUrl = stringPreferencesKey("aiBaseUrl")
        val aiModel = stringPreferencesKey("aiModel")
        val nickname = stringPreferencesKey("nickname")
        val avatarName = stringPreferencesKey("avatarName")
        val themeMode = stringPreferencesKey("themeMode")
        val fontScale = stringPreferencesKey("fontScale")
        val autoplayIntervalSec = stringPreferencesKey("autoplayIntervalSec")
        val closetFilter = stringPreferencesKey("closetFilter")
        val diaryFilter = stringPreferencesKey("diaryFilter")
        val fitFilter = stringPreferencesKey("fitFilter")
        val fitHistory = stringPreferencesKey("fitHistory")
        val lookOrder = stringPreferencesKey("lookOrder")
    }

    val settings: Flow<YigeSettings> = context.settingsDataStore.data.map { p ->
        YigeSettings(
            autoplay = p[Keys.autoplay] ?: true,
            reduceMotion = p[Keys.reduceMotion] ?: false,
            currency = p[Keys.currency] ?: "¥",
            lastView = p[Keys.lastView] ?: "diary",
            lookbookActive = p[Keys.lookbookActive]?.toIntOrNull() ?: 0,
            cartJson = p[Keys.cartJson] ?: "[]",
            customLookIds = parseIdSet(p[Keys.customLookIds]),
            deletedLookIds = parseIdSet(p[Keys.deletedLookIds]),
            addedLooks = parseAddedLooks(p[Keys.addedLooks]),
            pieceLinks = parsePieceLinks(p[Keys.pieceLinks]),
            lookNicknames = parseLookNicknames(p[Keys.lookNicknames]),
            aiProvider = p[Keys.aiProvider] ?: "local",
            aiApiKey = p[Keys.aiApiKey] ?: "",
            aiBaseUrl = p[Keys.aiBaseUrl] ?: "",
            aiModel = p[Keys.aiModel] ?: "",
            nickname = p[Keys.nickname] ?: "",
            avatarName = p[Keys.avatarName] ?: "",
            themeMode = ThemeMode.fromStorage(p[Keys.themeMode]),
            fontScale = FontScaleOption.fromStorage(p[Keys.fontScale]),
            autoplayIntervalSec = normalizeAutoplayIntervalSec(p[Keys.autoplayIntervalSec]?.toIntOrNull()),
            closetFilter = parseClosetFilter(p[Keys.closetFilter]),
            diaryFilter = parseDiaryFilter(p[Keys.diaryFilter]),
            fitFilter = parseFitFilter(p[Keys.fitFilter]),
            fitHistory = parseFitHistory(p[Keys.fitHistory]),
            lookOrder = parseIdList(p[Keys.lookOrder]),
        )
    }

    suspend fun setAutoplay(value: Boolean) = context.settingsDataStore.edit { it[Keys.autoplay] = value }

    suspend fun setReduceMotion(value: Boolean) = context.settingsDataStore.edit { it[Keys.reduceMotion] = value }

    suspend fun setCurrency(value: String) = context.settingsDataStore.edit { it[Keys.currency] = value }

    suspend fun setLastView(value: String) = context.settingsDataStore.edit { it[Keys.lastView] = value }

    suspend fun setLookbookActive(value: Int) =
        context.settingsDataStore.edit { it[Keys.lookbookActive] = value.toString() }

    suspend fun setCartJson(value: String) = context.settingsDataStore.edit { it[Keys.cartJson] = value }

    suspend fun addCustomLookId(id: String) = context.settingsDataStore.edit {
        val cur = parseIdSet(it[Keys.customLookIds])
        it[Keys.customLookIds] = (cur + id).joinToString(",")
    }

    suspend fun removeCustomLookId(id: String) = context.settingsDataStore.edit {
        val cur = parseIdSet(it[Keys.customLookIds])
        it[Keys.customLookIds] = (cur - id).joinToString(",")
    }

    suspend fun addDeletedLookId(id: String) = context.settingsDataStore.edit {
        val cur = parseIdSet(it[Keys.deletedLookIds])
        it[Keys.deletedLookIds] = (cur + id).joinToString(",")
    }

    suspend fun addAddedLook(look: ExtraLook) = context.settingsDataStore.edit {
        val cur = parseAddedLooks(it[Keys.addedLooks])
        it[Keys.addedLooks] = (cur.filter { l -> l.id != look.id } + look).joinToString(",") { l -> "${l.id}|${l.name}" }
    }

    suspend fun removeAddedLook(id: String) = context.settingsDataStore.edit {
        val cur = parseAddedLooks(it[Keys.addedLooks])
        it[Keys.addedLooks] = cur.filter { l -> l.id != id }.joinToString(",") { l -> "${l.id}|${l.name}" }
    }

    suspend fun setPieceLink(key: String, itemId: String) = context.settingsDataStore.edit {
        val cur = parsePieceLinks(it[Keys.pieceLinks]) + (key to itemId)
        it[Keys.pieceLinks] = encodePieceLinks(cur)
    }

    suspend fun clearPieceLink(key: String) = context.settingsDataStore.edit {
        val cur = parsePieceLinks(it[Keys.pieceLinks]) - key
        it[Keys.pieceLinks] = encodePieceLinks(cur)
    }

    /** 保存人物昵称；传空串则清除自定义昵称，恢复人物默认名 */
    suspend fun setLookNickname(lookId: String, nickname: String) = context.settingsDataStore.edit {
        val cur = parseLookNicknames(it[Keys.lookNicknames])
        val name = nickname.trim()
        it[Keys.lookNicknames] = encodeLookNicknames(if (name.isEmpty()) cur - lookId else cur + (lookId to name))
    }

    suspend fun clearLookNickname(lookId: String) = context.settingsDataStore.edit {
        val cur = parseLookNicknames(it[Keys.lookNicknames])
        it[Keys.lookNicknames] = encodeLookNicknames(cur - lookId)
    }

    suspend fun setAiConfig(provider: String, apiKey: String, baseUrl: String, model: String) =
        context.settingsDataStore.edit {
            it[Keys.aiProvider] = provider
            it[Keys.aiApiKey] = apiKey
            it[Keys.aiBaseUrl] = baseUrl
            it[Keys.aiModel] = model
        }

    suspend fun setProfile(nickname: String, avatarName: String) = context.settingsDataStore.edit {
        it[Keys.nickname] = nickname
        it[Keys.avatarName] = avatarName
    }

    suspend fun setThemeMode(value: ThemeMode) = context.settingsDataStore.edit { it[Keys.themeMode] = value.storage }

    suspend fun setFontScale(value: FontScaleOption) = context.settingsDataStore.edit { it[Keys.fontScale] = value.storage }

    suspend fun setAutoplayIntervalSec(value: Int) = context.settingsDataStore.edit {
        it[Keys.autoplayIntervalSec] = normalizeAutoplayIntervalSec(value).toString()
    }

    suspend fun setClosetFilter(json: String) = context.settingsDataStore.edit { it[Keys.closetFilter] = json }

    suspend fun setDiaryFilter(json: String) = context.settingsDataStore.edit { it[Keys.diaryFilter] = json }

    suspend fun setFitFilter(json: String) = context.settingsDataStore.edit { it[Keys.fitFilter] = json }

    suspend fun setFitHistory(json: String) = context.settingsDataStore.edit { it[Keys.fitHistory] = json }

    suspend fun setLookOrder(ids: List<String>) = context.settingsDataStore.edit {
        it[Keys.lookOrder] = ids.joinToString(",")
    }

    /** 重置用户数据：清空购物袋、陈列自定义、试穿历史与筛选记忆，保留外观 / 货币 / AI / 个人资料 */
    suspend fun resetUserData() = context.settingsDataStore.edit { p ->
        p.remove(Keys.cartJson)
        p.remove(Keys.customLookIds)
        p.remove(Keys.deletedLookIds)
        p.remove(Keys.addedLooks)
        p.remove(Keys.pieceLinks)
        p.remove(Keys.lookNicknames)
        p.remove(Keys.lookOrder)
        p.remove(Keys.lookbookActive)
        p.remove(Keys.fitHistory)
        p.remove(Keys.closetFilter)
        p.remove(Keys.diaryFilter)
        p.remove(Keys.fitFilter)
    }

    /** 系统「开发者选项 → 动画时长」为 0 时视作减动效 */
    fun systemAnimationsDisabled(): Boolean = runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE) == 0f
    }.getOrDefault(false)
}
