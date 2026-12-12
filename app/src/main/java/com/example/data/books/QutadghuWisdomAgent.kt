package com.example.data.books

import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

enum class WisdomCategory(val id: String) {
    ALL("all"),
    ETHICS("ethics"),
    STATECRAFT("statecraft"),
    SOCIAL("social");

    companion object {
        fun fromId(raw: String): WisdomCategory = when (raw.lowercase()) {
            "ethics" -> ETHICS
            "statecraft" -> STATECRAFT
            "social" -> SOCIAL
            else -> ETHICS
        }
    }
}

@Immutable
data class QutadghuWisdomItem(
    val id: Int,
    val category: WisdomCategory,
    val title: String,
    val text: String,
    val source: String
)

/**
 * Ultra-lightweight on-device loader for the 50 curated Qutadghu Bilik wisdoms
 * produced by the dedicated `qutadghu-50-wisdom-curator` skill (`tools/qutadghu_curator_agent.py`).
 *
 * Keeps ZERO full-book text in memory or DEX — lazily loads the 23 KB JSON asset once.
 */
object QutadghuWisdomAgent {

    private const val ASSET_NAME = "karluk_qutadghu_50_wisdoms.json"

    private val jsonParser = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Serializable
    private data class PayloadDto(
        val skill: String = "",
        val total: Int = 0,
        val wisdoms: List<WisdomDto> = emptyList()
    )

    @Serializable
    private data class WisdomDto(
        val id: Int,
        val category: String,
        val title: String,
        val text: String,
        val source: String = "قۇتادغۇبىلىك"
    )

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var cachedWisdoms: List<QutadghuWisdomItem>? = null

    fun attachContext(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
        }
    }

    fun getWisdoms(): List<QutadghuWisdomItem> {
        cachedWisdoms?.let { return it }
        synchronized(this) {
            cachedWisdoms?.let { return it }
            val loaded = loadJsonText()
                ?.let { parseWisdoms(it) }
                ?.takeIf { it.isNotEmpty() }
                ?: fallbackWisdoms()
            cachedWisdoms = loaded
            return loaded
        }
    }

    fun getByCategory(category: WisdomCategory): List<QutadghuWisdomItem> {
        val all = getWisdoms()
        if (category == WisdomCategory.ALL) return all
        return all.filter { it.category == category }
    }

    private fun loadJsonText(): String? {
        appContext?.let { ctx ->
            runCatching {
                ctx.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrNull()?.let { return it }
        }
        val localPaths = listOf(
            File("app/src/main/assets/$ASSET_NAME"),
            File("src/main/assets/$ASSET_NAME"),
            File("../app/src/main/assets/$ASSET_NAME")
        )
        for (file in localPaths) {
            if (file.isFile && file.canRead()) {
                runCatching { file.readText(Charsets.UTF_8) }.getOrNull()?.let { return it }
            }
        }
        return null
    }

    private fun parseWisdoms(rawJson: String): List<QutadghuWisdomItem>? = runCatching {
        val payload = jsonParser.decodeFromString<PayloadDto>(rawJson)
        payload.wisdoms.map { dto ->
            QutadghuWisdomItem(
                id = dto.id,
                category = WisdomCategory.fromId(dto.category),
                title = dto.title,
                text = dto.text,
                source = dto.source
            )
        }
    }.getOrNull()

    private fun fallbackWisdoms(): List<QutadghuWisdomItem> = listOf(
        QutadghuWisdomItem(
            id = 1,
            category = WisdomCategory.ETHICS,
            title = "تىلنىڭ پەزىلىتى ۋە سۆز ئەدەبى",
            text = "كۆپ ئاڭلاپ ئاز سۆزلەش، ئويلاپ پىچىپ سۆزلەش ۋە يالغانچىلىقتىن يىراق تۇرۇش ئىنسانغا ئىززەت ئېلىپ كېلىدۇ.",
            source = "قۇتادغۇبىلىك"
        ),
        QutadghuWisdomItem(
            id = 2,
            category = WisdomCategory.STATECRAFT,
            title = "ئادالەت ۋە توغرا قانۇن",
            text = "ئادالەت قۇياش نۇرىغا ئوخشاش بارچە خەلققە تەڭ چۈشكەندىلا دۆلەتتە تىنچلىق ۋە ئامانلىق مۇستەھكەم بولىدۇ.",
            source = "قۇتادغۇبىلىك"
        ),
        QutadghuWisdomItem(
            id = 3,
            category = WisdomCategory.SOCIAL,
            title = "ئاۋام خەلق بىلەن گۈزەل مۇئامىلە",
            text = "ھەرقانداق ئادەمگە تۇز-نان بېرىپ، خۇش چىراي ۋە سىلىق سۆز بىلەن مۇئامىلە قىلىش جەمئىيەتتە مېھىر-مۇھەببەتنى ئاشۇرىدۇ.",
            source = "قۇتادغۇبىلىك"
        )
    )
}
