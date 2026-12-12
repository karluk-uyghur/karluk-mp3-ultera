package com.example.core.common

import android.content.Context
import com.example.R
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class KarlukLocalLogger(private val context: Context) {

    enum class Level {
        INFO,
        WARN,
        ERROR
    }

    private val lock = Any()

    private val logDir: File
        get() = File(context.filesDir, LOG_DIR_NAME)

    private val activeLogFile: File
        get() = File(logDir, ACTIVE_LOG_NAME)

    private val previousLogFile: File
        get() = File(logDir, PREV_LOG_NAME)

    fun logEvent(
        level: Level,
        category: String,
        message: String,
        error: Throwable? = null
    ) {
        val safeCategory = sanitizeSegment(category, maxLen = 32).ifBlank { "app" }
        val errorLabel = error?.let { "${it::class.java.simpleName}: ${it.message.orEmpty()}" }.orEmpty()
        val combined = if (errorLabel.isNotBlank()) "$message | $errorLabel" else message
        val safeMsg = sanitizeMessage(combined)
        val ts = utcTimestamp()
        val line = """{"ts":"$ts","level":"${level.name}","cat":"$safeCategory","msg":"$safeMsg"}"""

        synchronized(lock) {
            runCatching {
                val dir = logDir
                if (!dir.exists()) {
                    dir.mkdirs()
                }
                val file = activeLogFile
                if (file.exists() && file.length() >= MAX_LOG_BYTES) {
                    val prev = previousLogFile
                    if (prev.exists()) prev.delete()
                    file.renameTo(prev)
                }
                file.appendText(line + "\n", Charsets.UTF_8)
            }
        }
    }

    fun readRecentLogs(limit: Int = 50): List<String> {
        synchronized(lock) {
            return runCatching {
                val collected = mutableListOf<String>()
                if (previousLogFile.exists()) {
                    collected.addAll(previousLogFile.readLines(Charsets.UTF_8))
                }
                if (activeLogFile.exists()) {
                    collected.addAll(activeLogFile.readLines(Charsets.UTF_8))
                }
                if (collected.size <= limit) collected else collected.takeLast(limit)
            }.getOrDefault(emptyList())
        }
    }

    fun totalLogBytes(): Long {
        synchronized(lock) {
            val active = if (activeLogFile.exists()) activeLogFile.length() else 0L
            val prev = if (previousLogFile.exists()) previousLogFile.length() else 0L
            return active + prev
        }
    }

    fun clearLogs(): Boolean {
        synchronized(lock) {
            return runCatching {
                var ok = true
                if (activeLogFile.exists() && !activeLogFile.delete()) ok = false
                if (previousLogFile.exists() && !previousLogFile.delete()) ok = false
                if (logDir.exists()) {
                    logDir.listFiles()?.forEach { f ->
                        if (!f.delete()) ok = false
                    }
                }
                ok
            }.getOrDefault(false)
        }
    }

    companion object {
        private const val LOG_DIR_NAME = "logs"
        private const val ACTIVE_LOG_NAME = "karluk_events.log"
        private const val PREV_LOG_NAME = "karluk_events.prev.log"
        private const val MAX_LOG_BYTES = 128 * 1024L

        private val SECRET_KEY_VALUE_REGEX = Regex(
            """(?i)\b(token|password|passwd|secret|api[_-]?key|auth|bearer)\s*[:=]\s*[^\s,;"]+"""
        )
        private val BEARER_REGEX = Regex("""(?i)\bBearer\s+[A-Za-z0-9._\-]+""")
        private val EMAIL_REGEX = Regex("""[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}""")
        private val EXTERNAL_PATH_REGEX = Regex("""/(?:storage/emulated/\d+|sdcard|data/user/\d+)/[^\s,;"]*""")

        fun sanitizeMessage(raw: String): String {
            var clean = raw
                .replace('\n', ' ')
                .replace('\r', ' ')
                .replace('"', '\'')
                .trim()
            clean = SECRET_KEY_VALUE_REGEX.replace(clean) { match ->
                val key = match.groupValues[1]
                "$key=[REDACTED]"
            }
            clean = BEARER_REGEX.replace(clean, "Bearer [REDACTED]")
            clean = EMAIL_REGEX.replace(clean, "[EMAIL_REDACTED]")
            clean = EXTERNAL_PATH_REGEX.replace(clean, "[LOCAL_PATH]")
            return clean.take(280)
        }

        private fun sanitizeSegment(raw: String, maxLen: Int): String {
            return raw
                .replace(Regex("""[^A-Za-z0-9._\-]"""), "_")
                .take(maxLen)
        }

        fun toFriendlyUyghurError(context: Context, error: Throwable?): String {
            return when (error) {
                is SecurityException -> context.getString(R.string.err_friendly_permission)
                is java.net.UnknownHostException,
                is java.net.SocketTimeoutException,
                is java.net.ConnectException -> context.getString(R.string.err_friendly_network)
                is IOException -> context.getString(R.string.err_friendly_io)
                else -> context.getString(R.string.err_friendly_generic)
            }
        }

        private fun utcTimestamp(): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            fmt.timeZone = TimeZone.getTimeZone("UTC")
            return fmt.format(Date())
        }
    }
}
