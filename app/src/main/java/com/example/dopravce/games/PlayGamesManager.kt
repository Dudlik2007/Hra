package com.example.dopravce.games

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.util.Log
import com.example.R
import com.example.dopravce.model.AchievementCatalog
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.games.PlayGames
import com.google.android.gms.games.PlayGamesSdk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object PlayGamesManager {
    private const val TAG = "PlayGamesManager"
    const val RC_ACHIEVEMENTS = 9003
    private const val PLACEHOLDER_PROJECT_ID = "000000000000"
    private const val PREFS_NAME = "dopravce_play_games_prefs"
    private const val KEY_SYNCED_IDS = "synced_play_games_achievement_ids"
    private const val PLAY_STORE_PACKAGE = "com.android.vending"
    private const val PLAY_GAMES_APP_PACKAGE = "com.google.android.play.games"
    private const val AUTH_CHECK_COOLDOWN_MS = 60_000L

    private val _isSignedIn = MutableStateFlow(false)
    val isSignedIn: StateFlow<Boolean> = _isSignedIn.asStateFlow()

    private val _isSdkAvailable = MutableStateFlow(false)
    val isSdkAvailable: StateFlow<Boolean> = _isSdkAvailable.asStateFlow()

    private val _isConfigured = MutableStateFlow(false)
    val isConfigured: StateFlow<Boolean> = _isConfigured.asStateFlow()

    private val _playerName = MutableStateFlow<String?>(null)
    val playerName: StateFlow<String?> = _playerName.asStateFlow()

    private val _lastStatusMessage = MutableStateFlow<String?>(null)
    val lastStatusMessage: StateFlow<String?> = _lastStatusMessage.asStateFlow()

    @Volatile
    private var isInitialized = false
    @Volatile
    private var isAuthCheckInFlight = false
    @Volatile
    private var lastAuthCheckElapsedMs = 0L

    fun isProjectIdConfigured(context: Context): Boolean {
        return try {
            val id = context.getString(R.string.game_services_project_id).trim()
            id.isNotEmpty() && id != PLACEHOLDER_PROJECT_ID && id.any { it != '0' }
        } catch (_: Exception) {
            false
        }
    }

    private fun isPackageEnabled(context: Context, packageName: String): Boolean {
        return try {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            info.enabled
        } catch (_: Throwable) {
            false
        }
    }

    private fun isInstalledFromPlayStore(context: Context): Boolean {
        return try {
            val pm = context.packageManager
            val installer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(context.packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(context.packageName)
            }
            installer == PLAY_STORE_PACKAGE
        } catch (_: Throwable) {
            false
        }
    }

    private fun isPlayServicesEnvironmentReady(context: Context): Boolean {
        return try {
            val availability = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
            if (availability != ConnectionResult.SUCCESS) {
                return false
            }
            if (!isPackageEnabled(context, "com.google.android.gms")) {
                return false
            }
            // Vyhneme se zbytecnym GMS/Binder IPC transakcim na emulatorech a sideload buildech bez Play Her
            isInstalledFromPlayStore(context) || isPackageEnabled(context, PLAY_GAMES_APP_PACKAGE)
        } catch (_: Throwable) {
            false
        }
    }

    fun initialize(context: Context) {
        val appContext = context.applicationContext
        val configured = isProjectIdConfigured(appContext)
        _isConfigured.value = configured

        if (!configured) {
            _isSdkAvailable.value = false
            _isSignedIn.value = false
            _playerName.value = null
            _lastStatusMessage.value = "Čeká na doplnění Project ID v Google Play Console."
            Log.d(TAG, "Play Games project ID is still placeholder; running in local achievement mode.")
            return
        }

        if (!isPlayServicesEnvironmentReady(appContext)) {
            _isSdkAvailable.value = false
            _isSignedIn.value = false
            _playerName.value = null
            _lastStatusMessage.value = "Služba Google Play Her není na tomto zařízení dostupná."
            return
        }

        if (isInitialized && _isSdkAvailable.value) {
            return
        }

        try {
            PlayGamesSdk.initialize(appContext)
            isInitialized = true
            _isSdkAvailable.value = true
            _lastStatusMessage.value = "Google Play Hry jsou připraveny."
        } catch (t: Throwable) {
            _isSdkAvailable.value = false
            _isSignedIn.value = false
            _lastStatusMessage.value = "Služba Google Play Her není na tomto zařízení dostupná."
            Log.w(TAG, "PlayGamesSdk.initialize failed gracefully", t)
        }
    }

    fun checkAuthentication(
        activity: Activity,
        unlockedAchievementIds: Set<String> = emptySet(),
        force: Boolean = false
    ) {
        if (!_isSdkAvailable.value || !_isConfigured.value) return
        val now = SystemClock.elapsedRealtime()
        if (!force && (isAuthCheckInFlight || (lastAuthCheckElapsedMs > 0L && now - lastAuthCheckElapsedMs < AUTH_CHECK_COOLDOWN_MS))) {
            if (_isSignedIn.value && unlockedAchievementIds.isNotEmpty()) {
                syncUnlockedAchievements(activity, unlockedAchievementIds)
            }
            return
        }

        isAuthCheckInFlight = true
        lastAuthCheckElapsedMs = now
        try {
            val gamesSignInClient = PlayGames.getGamesSignInClient(activity)
            gamesSignInClient.isAuthenticated.addOnCompleteListener { task ->
                isAuthCheckInFlight = false
                val authenticated = task.isSuccessful && (task.result?.isAuthenticated == true)
                _isSignedIn.value = authenticated
                if (authenticated) {
                    _lastStatusMessage.value = "Připojeno k účtu Google Play Her."
                    fetchCurrentPlayerName(activity)
                    if (unlockedAchievementIds.isNotEmpty()) {
                        syncUnlockedAchievements(activity, unlockedAchievementIds)
                    }
                } else {
                    _playerName.value = null
                    _lastStatusMessage.value = "Nepřihlášeno ke službě Google Play Hry."
                }
            }
        } catch (t: Throwable) {
            isAuthCheckInFlight = false
            _isSignedIn.value = false
            Log.w(TAG, "checkAuthentication failed gracefully", t)
        }
    }

    fun requestSignIn(
        activity: Activity,
        unlockedAchievementIds: Set<String> = emptySet(),
        onComplete: (Boolean) -> Unit = {}
    ) {
        if (!_isConfigured.value) {
            _lastStatusMessage.value = "Doplňte game_services_project_id z Google Play Console."
            onComplete(false)
            return
        }
        if (!_isSdkAvailable.value) {
            _lastStatusMessage.value = "Služby Google Play Her nejsou na tomto zařízení dostupné."
            onComplete(false)
            return
        }

        try {
            val gamesSignInClient = PlayGames.getGamesSignInClient(activity)
            gamesSignInClient.signIn().addOnCompleteListener { task ->
                val authenticated = task.isSuccessful && (task.result?.isAuthenticated == true)
                _isSignedIn.value = authenticated
                lastAuthCheckElapsedMs = SystemClock.elapsedRealtime()
                if (authenticated) {
                    _lastStatusMessage.value = "Úspěšně přihlášeno ke službě Google Play Hry."
                    fetchCurrentPlayerName(activity)
                    if (unlockedAchievementIds.isNotEmpty()) {
                        syncUnlockedAchievements(activity, unlockedAchievementIds)
                    }
                } else {
                    _playerName.value = null
                    _lastStatusMessage.value = "Přihlášení do Google Play Her nebylo dokončeno."
                }
                onComplete(authenticated)
            }
        } catch (t: Throwable) {
            _isSignedIn.value = false
            _lastStatusMessage.value = "Nepodařilo se zahájit přihlášení do Google Play Her."
            Log.w(TAG, "requestSignIn failed gracefully", t)
            onComplete(false)
        }
    }

    private fun fetchCurrentPlayerName(activity: Activity) {
        if (!_playerName.value.isNullOrBlank()) return
        try {
            PlayGames.getPlayersClient(activity).currentPlayer
                .addOnSuccessListener { player ->
                    _playerName.value = player.displayName
                }
                .addOnFailureListener {
                    // Display name is optional UI polish
                }
        } catch (_: Throwable) {
            // Safe ignore
        }
    }

    private fun getSyncedIds(context: Context): MutableSet<String> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return (prefs.getStringSet(KEY_SYNCED_IDS, emptySet()) ?: emptySet()).toMutableSet()
    }

    private fun markSyncedIds(context: Context, newlySynced: Collection<String>) {
        if (newlySynced.isEmpty()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val updated = (prefs.getStringSet(KEY_SYNCED_IDS, emptySet()) ?: emptySet()).toMutableSet()
        if (updated.addAll(newlySynced)) {
            prefs.edit().putStringSet(KEY_SYNCED_IDS, updated).apply()
        }
    }

    fun unlockAchievement(activity: Activity?, internalAchievementId: String) {
        if (activity == null || !_isSdkAvailable.value || !_isConfigured.value || !_isSignedIn.value) {
            return
        }
        val playGamesId = AchievementCatalog.getPlayGamesAchievementId(activity, internalAchievementId)
        if (playGamesId.isBlank()) {
            return
        }
        if (getSyncedIds(activity).contains(internalAchievementId)) {
            return
        }

        try {
            PlayGames.getAchievementsClient(activity).unlock(playGamesId)
            markSyncedIds(activity, listOf(internalAchievementId))
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to unlock Play Games achievement $internalAchievementId", t)
        }
    }

    fun syncUnlockedAchievements(activity: Activity?, unlockedAchievementIds: Set<String>): Int {
        if (activity == null || !_isSdkAvailable.value || !_isConfigured.value || !_isSignedIn.value) {
            return 0
        }
        if (unlockedAchievementIds.isEmpty()) return 0

        val alreadySynced = getSyncedIds(activity)
        val pendingIds = unlockedAchievementIds.filter { it !in alreadySynced }
        if (pendingIds.isEmpty()) {
            return unlockedAchievementIds.size
        }

        var syncedNow = 0
        val newlySynced = mutableListOf<String>()
        try {
            val client = PlayGames.getAchievementsClient(activity)
            pendingIds.forEach { internalId ->
                val playGamesId = AchievementCatalog.getPlayGamesAchievementId(activity, internalId)
                if (playGamesId.isNotBlank()) {
                    client.unlock(playGamesId)
                    newlySynced.add(internalId)
                    syncedNow++
                }
            }
            if (newlySynced.isNotEmpty()) {
                markSyncedIds(activity, newlySynced)
            }
            if (syncedNow > 0) {
                _lastStatusMessage.value = "Synchronizováno $syncedNow nových trofejí do Google Play Her."
            }
        } catch (t: Throwable) {
            Log.w(TAG, "syncUnlockedAchievements failed gracefully", t)
        }
        return syncedNow + alreadySynced.intersect(unlockedAchievementIds).size
    }

    fun launchAchievementsUi(
        activity: Activity,
        onIntentReady: (Intent) -> Unit,
        onFallback: (String) -> Unit = {}
    ) {
        if (!_isConfigured.value) {
            onFallback("Google Play Hry vyžadují vyplnění ID projektu v Play Console.")
            return
        }
        if (!_isSdkAvailable.value || !_isSignedIn.value) {
            onFallback("Pro zobrazení nativního žebříčku trofejí se nejprve přihlaste ke službě Google Play Hry.")
            return
        }

        try {
            PlayGames.getAchievementsClient(activity)
                .achievementsIntent
                .addOnSuccessListener { intent ->
                    onIntentReady(intent)
                }
                .addOnFailureListener { exc ->
                    Log.w(TAG, "getAchievementsIntent failed", exc)
                    onFallback("Nepodařilo se otevřít přehled úspěchů Google Play Her.")
                }
        } catch (t: Throwable) {
            Log.w(TAG, "launchAchievementsUi failed", t)
            onFallback("Google Play Hry nejsou momentálně dostupné.")
        }
    }

    /**
     * Zpětná kompatibilita pro starší volání bez launcheru.
     */
    @Suppress("DEPRECATION")
    fun showAchievementsUi(activity: Activity, onFallback: () -> Unit = {}) {
        launchAchievementsUi(
            activity = activity,
            onIntentReady = { intent ->
                try {
                    activity.startActivityForResult(intent, RC_ACHIEVEMENTS)
                } catch (_: Throwable) {
                    onFallback()
                }
            },
            onFallback = { onFallback() }
        )
    }
}
