package com.deskpulse.app.widget

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.glance.appwidget.updateAll
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

private val Context.aihotCacheStore by preferencesDataStore(name = "aihot_widget_cache")

object AihotWidgetCache {
    private val KEY_ITEMS_JSON = stringPreferencesKey("items_json")
    private val KEY_UPDATED_AT = stringPreferencesKey("updated_at")

    suspend fun save(context: Context, titles: List<String>) {
        val arr = JSONArray()
        titles.take(6).forEach { arr.put(it) }
        val now = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
        context.aihotCacheStore.edit {
            it[KEY_ITEMS_JSON] = arr.toString()
            it[KEY_UPDATED_AT] = now
        }
    }

    suspend fun read(context: Context): Pair<List<String>, String> {
        val prefs = context.aihotCacheStore.data.first()
        val raw = prefs[KEY_ITEMS_JSON]
        val updated = prefs[KEY_UPDATED_AT] ?: "等待刷新"
        if (raw.isNullOrBlank()) {
            return Pair(
                listOf(
                    "点击右上角刷新，或打开 AIhot 查看最新 AI 热点",
                    "每小时自动同步 aihot.news 精选动态"
                ),
                updated
            )
        }
        val list = mutableListOf<String>()
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            list.add(arr.optString(i))
        }
        return Pair(list, updated)
    }
}

class AihotRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val fetched = fetchAihotHeadlines()
        if (fetched.isNotEmpty()) {
            AihotWidgetCache.save(applicationContext, fetched)
        }
        AihotDigestWidget().updateAll(applicationContext)
        return Result.success()
    }

    private fun fetchAihotHeadlines(): List<String> {
        return try {
            val conn = (URL("https://aihot.news").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Android) DeskPulse/1.0")
            }
            val html = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            // Extract visible headline text inside h2/h3 or anchor titles cleanly
            val regex = Regex("<(?:h2|h3)[^>]*>([^<]{8,90})</(?:h2|h3)>")
            regex.findAll(html)
                .map { it.groupValues[1].trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .take(5)
                .toList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "deskpulse_aihot_hourly_refresh"

        fun scheduleHourly(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<AihotRefreshWorker>(1, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        }

        fun refreshNow(context: Context) {
            val req = OneTimeWorkRequestBuilder<AihotRefreshWorker>().build()
            WorkManager.getInstance(context).enqueue(req)
        }
    }
}
