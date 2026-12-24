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
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** 陈列页自建人物（图片存于 files/looks/<id>.png 与 files/thumbs/<id>.png） */
data class ExtraLook(val id: String, val name: String)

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
        val cur = it[Keys.customLookIds]?.split(',')?.filter { v -> v.isNotBlank() }?.toSet() ?: emptySet()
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

    /** 系统「开发者选项 → 动画时长」为 0 时视作减动效 */
    fun systemAnimationsDisabled(): Boolean = runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE) == 0f
    }.getOrDefault(false)
}
