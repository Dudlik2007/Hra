package com.example.dopravce.updates

import android.content.Context
import android.content.SharedPreferences
import com.example.BuildConfig
import org.json.JSONArray
import org.json.JSONObject

data class InstalledVersionEntry(
    val versionCode: Int,
    val versionName: String,
    val firstInstalledAt: Long,
    val upgradedFromCode: Int? = null
)

enum class UpdateCheckStatus {
    IDLE,
    CHECKING,
    UP_TO_DATE,
    UPDATE_AVAILABLE,
    PLAY_UNAVAILABLE,
    ERROR
}

data class AppUpdateUiState(
    val currentVersionCode: Int = BuildConfig.VERSION_CODE,
    val currentVersionName: String = BuildConfig.VERSION_NAME,
    val availableVersionCode: Int? = null,
    val updatePriority: Int = 0,
    val clientVersionStalenessDays: Int? = null,
    val isUpdateAvailable: Boolean = false,
    val isImmediateAllowed: Boolean = false,
    val isFlexibleAllowed: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val isUpdateDownloaded: Boolean = false,
    val shouldShowPromptDialog: Boolean = false,
    val upgradedFromVersionName: String? = null,
    val checkStatus: UpdateCheckStatus = UpdateCheckStatus.IDLE,
    val lastCheckedAt: Long? = null,
    val versionHistory: List<InstalledVersionEntry> = emptyList(),
    val statusMessage: String? = null
)

/**
 * Lokální sledování nainstalovaných verzí aplikace, historie aktualizací
 * a správa potlačení dialogu pro konkrétní odmítnutou verzi.
 */
class VersionTracker(
    private val prefs: SharedPreferences
) {
    constructor(context: Context) : this(
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    )

    /**
     * Zaznamená aktuálně spuštěnou verzi do lokální historie.
     * Pokud jde o přechod na novější verzi oproti poslední spuštěné, vrátí předchozí záznam.
     */
    fun recordCurrentVersionIfChanged(
        currentCode: Int = BuildConfig.VERSION_CODE,
        currentName: String = BuildConfig.VERSION_NAME,
        nowMillis: Long = System.currentTimeMillis()
    ): InstalledVersionEntry? {
        val lastCode = prefs.getInt(KEY_LAST_SEEN_CODE, -1)
        val lastName = prefs.getString(KEY_LAST_SEEN_NAME, null)
        val history = getVersionHistory().toMutableList()

        val previousEntry = if (lastCode in 1 until currentCode) {
            InstalledVersionEntry(
                versionCode = lastCode,
                versionName = lastName ?: lastCode.toString(),
                firstInstalledAt = history.firstOrNull { it.versionCode == lastCode }?.firstInstalledAt ?: nowMillis
            )
        } else {
            null
        }

        val alreadyRecorded = history.any { it.versionCode == currentCode && it.versionName == currentName }
        if (!alreadyRecorded) {
            val newEntry = InstalledVersionEntry(
                versionCode = currentCode,
                versionName = currentName,
                firstInstalledAt = nowMillis,
                upgradedFromCode = if (lastCode in 1 until currentCode) lastCode else null
            )
            history.removeAll { it.versionCode == currentCode }
            history.add(0, newEntry)
            saveVersionHistory(history.take(MAX_HISTORY_ENTRIES))
        }

        if (lastCode != currentCode || lastName != currentName) {
            prefs.edit()
                .putInt(KEY_LAST_SEEN_CODE, currentCode)
                .putString(KEY_LAST_SEEN_NAME, currentName)
                .apply()
        }

        return previousEntry
    }

    fun getVersionHistory(): List<InstalledVersionEntry> {
        val raw = prefs.getString(KEY_VERSION_HISTORY, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val entries = mutableListOf<InstalledVersionEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val code = obj.optInt("versionCode", -1)
                if (code <= 0) continue
                val name = obj.optString("versionName", code.toString())
                val installedAt = obj.optLong("firstInstalledAt", 0L)
                val upgradedFrom = if (obj.has("upgradedFromCode") && !obj.isNull("upgradedFromCode")) {
                    obj.optInt("upgradedFromCode")
                } else {
                    null
                }
                entries.add(
                    InstalledVersionEntry(
                        versionCode = code,
                        versionName = name,
                        firstInstalledAt = installedAt,
                        upgradedFromCode = upgradedFrom
                    )
                )
            }
            entries.sortedByDescending { it.versionCode }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun shouldPromptUpdate(
        availableCode: Int,
        currentCode: Int = BuildConfig.VERSION_CODE,
        forcePrompt: Boolean = false
    ): Boolean {
        if (availableCode <= currentCode) return false
        if (forcePrompt) return true
        val dismissedCode = prefs.getInt(KEY_DISMISSED_UPDATE_CODE, -1)
        return dismissedCode != availableCode
    }

    fun dismissUpdatePrompt(versionCode: Int) {
        prefs.edit().putInt(KEY_DISMISSED_UPDATE_CODE, versionCode).apply()
    }

    fun clearDismissedUpdate() {
        prefs.edit().remove(KEY_DISMISSED_UPDATE_CODE).apply()
    }

    private fun saveVersionHistory(entries: List<InstalledVersionEntry>) {
        val arr = JSONArray()
        entries.forEach { entry ->
            arr.put(JSONObject().apply {
                put("versionCode", entry.versionCode)
                put("versionName", entry.versionName)
                put("firstInstalledAt", entry.firstInstalledAt)
                if (entry.upgradedFromCode != null) {
                    put("upgradedFromCode", entry.upgradedFromCode)
                }
            })
        }
        prefs.edit().putString(KEY_VERSION_HISTORY, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "dopravce_version_prefs"
        private const val KEY_LAST_SEEN_CODE = "last_seen_version_code"
        private const val KEY_LAST_SEEN_NAME = "last_seen_version_name"
        private const val KEY_VERSION_HISTORY = "version_history"
        private const val KEY_DISMISSED_UPDATE_CODE = "dismissed_update_version_code"
        private const val MAX_HISTORY_ENTRIES = 20
    }
}
