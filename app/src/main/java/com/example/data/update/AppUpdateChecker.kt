package com.example.data.update

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import com.example.BuildConfig
import com.example.R
import com.example.domain.model.AppUpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

object AppUpdateChecker {
    const val TELEGRAM_CHANNEL_URL = "https://t.me/aplirim2026"
    private const val TELEGRAM_PUBLIC_WEB_URL = "https://t.me/s/aplirim2026"
    private const val TELEGRAM_CHANNEL_USERNAME = "aplirim2026"

    data class TelegramClientOption(
        val packageName: String,
        val label: String
    )

    private val KNOWN_TELEGRAM_PACKAGES = listOf(
        "org.telegram.messenger",
        "org.telegram.plus",
        "org.telegram.messenger.web",
        "com.iMe.android",
        "com.iMe.android.web",
        "org.telegram.BifToGram",
        "org.forkgram.messenger",
        "app.nicegram",
        "tw.nekomimi.nekogram",
        "nekox.messenger",
        "xyz.nextalone.nagram",
        "com.radolyn.ayugram",
        "org.thunderdog.challegram",
        "ir.ilmili.telegraph",
        "org.vidogram.messenger",
        "org.aka.messenger"
    )

    private val versionRegex = Regex("""(?i)(?:v|version|نەشرى|نەشىرى|karluk[^0-9]{0,16})?\s*\b(\d+\.\d+(?:\.\d+)?)\b""")

    suspend fun checkTelegramChannelForUpdate(
        currentVersion: String = BuildConfig.VERSION_NAME
    ): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val html = fetchUrlText(TELEGRAM_PUBLIC_WEB_URL)
                ?: fetchUrlText(TELEGRAM_CHANNEL_URL)
                ?: throw IllegalStateException("Unable to reach Telegram channel")
            parseChannelHtml(html, currentVersion)
        }
    }

    private fun fetchUrlText(targetUrl: String): String? {
        return runCatching {
            val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 KarlukMP3Pro/${BuildConfig.VERSION_NAME}"
                )
                setRequestProperty("Accept", "text/html,application/xhtml+xml")
            }
            try {
                if (conn.responseCode in 200..299) {
                    conn.inputStream.bufferedReader().use { it.readText() }
                } else {
                    null
                }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    fun getInstalledTelegramClients(context: Context): List<TelegramClientOption> {
        val pm = context.packageManager
        val discovered = linkedMapOf<String, TelegramClientOption>()

        for (pkg in KNOWN_TELEGRAM_PACKAGES) {
            if (isPackageInstalled(pm, pkg)) {
                discovered[pkg] = TelegramClientOption(
                    packageName = pkg,
                    label = resolveClientLabel(pm, pkg)
                )
            }
        }

        val tgProbe = Intent(Intent.ACTION_VIEW, buildTelegramDeepLink(TELEGRAM_CHANNEL_URL))
        for (pkg in queryHandlers(pm, tgProbe, context.packageName)) {
            if (pkg !in discovered) {
                discovered[pkg] = TelegramClientOption(
                    packageName = pkg,
                    label = resolveClientLabel(pm, pkg)
                )
            }
        }

        return discovered.values.toList()
    }

    private fun resolveClientLabel(pm: PackageManager, pkg: String): String {
        val appLabel = runCatching {
            @Suppress("DEPRECATION")
            val info = pm.getApplicationInfo(pkg, 0)
            pm.getApplicationLabel(info).toString()
        }.getOrNull()?.trim()
        if (!appLabel.isNullOrBlank() && appLabel != pkg) {
            return appLabel
        }
        return when (pkg) {
            "org.telegram.plus" -> "Plus Messenger"
            "org.telegram.messenger", "org.telegram.messenger.web" -> "Telegram"
            "com.iMe.android", "com.iMe.android.web" -> "iMe"
            "org.telegram.BifToGram" -> "BifToGram"
            "org.forkgram.messenger" -> "Forkgram"
            "app.nicegram" -> "Nicegram"
            "tw.nekomimi.nekogram" -> "Nekogram"
            "nekox.messenger" -> "NekoX"
            "xyz.nextalone.nagram" -> "Nagram"
            "com.radolyn.ayugram" -> "AyuGram"
            "org.thunderdog.challegram" -> "Telegram X"
            "ir.ilmili.telegraph" -> "Telegraph"
            "org.vidogram.messenger" -> "Vidogram"
            "org.aka.messenger" -> "AKA"
            else -> pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }

    fun openTelegramChannel(
        context: Context,
        url: String = TELEGRAM_CHANNEL_URL,
        preferredPackage: String? = null
    ): Boolean {
        val targetUrl = url.ifBlank { TELEGRAM_CHANNEL_URL }
        val pm = context.packageManager
        val tgDeepLink = buildTelegramDeepLink(targetUrl)

        fun launchPackageDirect(pkg: String): Boolean {
            val directIntent = Intent(Intent.ACTION_VIEW, tgDeepLink).apply {
                setPackage(pkg)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryStartActivity(context, directIntent)) return true

            val httpsDirectIntent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                setPackage(pkg)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return tryStartActivity(context, httpsDirectIntent)
        }

        // 0. If user explicitly picked a client (e.g., Plus Messenger or Telegram), launch it directly
        if (!preferredPackage.isNullOrBlank() && launchPackageDirect(preferredPackage)) {
            return true
        }

        val installedClients = getInstalledTelegramClients(context)
        if (installedClients.size == 1) {
            if (launchPackageDirect(installedClients.first().packageName)) return true
        } else if (installedClients.size > 1) {
            val baseIntent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val initialIntents = installedClients.map { client ->
                Intent(Intent.ACTION_VIEW, tgDeepLink).apply {
                    setPackage(client.packageName)
                    if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }.toTypedArray()
            val chooser = Intent.createChooser(baseIntent, context.getString(R.string.update_open_channel)).apply {
                putExtra(Intent.EXTRA_INITIAL_INTENTS, initialIntents)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryStartActivity(context, chooser)) return true

            for (client in installedClients) {
                if (launchPackageDirect(client.packageName)) return true
            }
        }

        // 2. Query any app registered to handle tg:// scheme
        val tgIntent = Intent(Intent.ACTION_VIEW, tgDeepLink).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val tgHandlers = queryHandlers(pm, tgIntent, context.packageName)
        if (tgHandlers.isNotEmpty()) {
            val chosen = Intent(tgIntent).setPackage(tgHandlers.first())
            if (tryStartActivity(context, chosen)) return true
        }

        // 3. Query installed browsers / web handlers for https://t.me/aplirim2026 and https://t.me/s/aplirim2026
        val webCandidates = listOf(targetUrl, TELEGRAM_PUBLIC_WEB_URL).distinct()
        for (candidate in webCandidates) {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(candidate)).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val webHandlers = queryHandlers(pm, webIntent, context.packageName)
            if (webHandlers.size == 1) {
                if (tryStartActivity(context, Intent(webIntent).setPackage(webHandlers.first()))) return true
            } else if (webHandlers.size > 1) {
                val chooser = Intent.createChooser(webIntent, context.getString(R.string.update_open_channel)).apply {
                    if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (tryStartActivity(context, chooser)) return true
            }
        }

        // 4. Last-resort direct startActivity without chooser (never forces an empty system chooser)
        for (candidate in listOf(tgDeepLink.toString(), targetUrl, TELEGRAM_PUBLIC_WEB_URL)) {
            val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(candidate)).apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryStartActivity(context, fallbackIntent)) return true
        }

        // 5. Copy link to clipboard and notify user cleanly
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Telegram", targetUrl))
        }
        runCatching {
            Toast.makeText(
                context,
                "${context.getString(R.string.update_open_channel)}: $targetUrl",
                Toast.LENGTH_LONG
            ).show()
        }
        return false
    }

    private fun buildTelegramDeepLink(url: String): Uri {
        val parsed = runCatching { Uri.parse(url) }.getOrNull()
        val segments = parsed?.pathSegments?.filter { it.isNotBlank() }.orEmpty()
        val username = when {
            segments.isEmpty() -> TELEGRAM_CHANNEL_USERNAME
            segments.first() == "s" && segments.size >= 2 -> segments[1]
            else -> segments.first()
        }
        val postId = when {
            segments.firstOrNull() == "s" && segments.size >= 3 -> segments[2].toIntOrNull()
            segments.size >= 2 -> segments[1].toIntOrNull()
            else -> null
        }
        return if (postId != null) {
            Uri.parse("tg://resolve?domain=$username&post=$postId")
        } else {
            Uri.parse("tg://resolve?domain=$username")
        }
    }

    private fun isPackageInstalled(pm: PackageManager, pkg: String): Boolean {
        return runCatching {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(pkg, 0)
            true
        }.getOrDefault(false)
    }

    private fun queryHandlers(pm: PackageManager, intent: Intent, selfPkg: String): List<String> {
        return runCatching {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
                .mapNotNull { it.activityInfo?.packageName }
                .filter { it.isNotBlank() && it != selfPkg }
                .distinct()
        }.getOrDefault(emptyList())
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean {
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun parseChannelHtml(
        html: String,
        currentVersion: String = BuildConfig.VERSION_NAME
    ): AppUpdateInfo {
        if (html.isBlank()) {
            return AppUpdateInfo(
                latestVersion = currentVersion,
                currentVersion = currentVersion,
                releaseNotes = "",
                downloadUrl = TELEGRAM_CHANNEL_URL,
                isUpdateAvailable = false
            )
        }

        // Extract Telegram message texts, document titles, and channel description
        val textRegex = Regex(
            """<div class="tgme_widget_message_(?:text|document_title)[^"]*"[^>]*>(.*?)</div>|<div class="tgme_channel_info_description"[^>]*>(.*?)</div>""",
            RegexOption.DOT_MATCHES_ALL
        )
        val postBlocks = textRegex
            .findAll(html)
            .map { match ->
                val raw = match.groupValues[1].ifEmpty { match.groupValues[2] }
                raw
                    .replace(Regex("""<br\s*/?>"""), "\n")
                    .replace(Regex("""<[^>]+>"""), " ")
                    .replace("&amp;", "&")
                    .replace("&lt;", "<")
                    .replace("&gt;", ">")
                    .replace("&quot;", "\"")
                    .replace("&#39;", "'")
                    .replace(Regex("""[ \t]+"""), " ")
                    .trim()
            }
            .filter { it.isNotBlank() }
            .toList()

        var bestVersion = currentVersion
        var bestNotes = ""
        for (post in postBlocks) {
            val explicitMatches = Regex("""(?i)\bv?(\d+\.\d+\.\d+)\b|\bv(\d+\.\d+)\b""").findAll(post)
            for (m in explicitMatches) {
                val candidate = (m.groupValues[1].ifEmpty { m.groupValues[2] }).trim()
                if (compareVersions(candidate, bestVersion) > 0) {
                    bestVersion = candidate
                    bestNotes = post.take(280)
                } else if (bestNotes.isBlank() && compareVersions(candidate, currentVersion) == 0) {
                    bestNotes = post.take(280)
                }
            }
        }

        val hasUpdate = compareVersions(bestVersion, currentVersion) > 0
        return AppUpdateInfo(
            latestVersion = bestVersion,
            currentVersion = currentVersion,
            releaseNotes = bestNotes,
            downloadUrl = TELEGRAM_CHANNEL_URL,
            isUpdateAvailable = hasUpdate
        )
    }

    fun compareVersions(v1: String, v2: String): Int {
        val parts1 = v1.trimStart('v', 'V').split('.').mapNotNull { it.toIntOrNull() }
        val parts2 = v2.trimStart('v', 'V').split('.').mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(parts1.size, parts2.size)
        for (i in 0 until maxLen) {
            val p1 = parts1.getOrElse(i) { 0 }
            val p2 = parts2.getOrElse(i) { 0 }
            if (p1 != p2) return p1.compareTo(p2)
        }
        return 0
    }
}
