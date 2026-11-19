package com.example.dopravce.games

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.R
import com.example.dopravce.model.AchievementCatalog
import com.google.android.gms.games.PlayGames
import com.google.android.gms.games.PlayGamesSdk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object PlayGamesManager {
    private const val TAG = "PlayGamesManager"
    const val RC_ACHIEVEMENTS = 9003
    private const val PLACEHOLDER_PROJECT_ID = "000000000000"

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

    fun isProjectIdConfigured(context: Context): Boolean {
        return try {
            val id = context.getString(R.string.game_services_project_id).trim()
            id.isNotEmpty() && id != PLACEHOLDER_PROJECT_ID && id.any { it != '0' }
        } catch (_: Exception) {
            false
        }
    }

    fun initialize(context: Context) {
        val configured = isProjectIdConfigured(context)
        _isConfigured.value = configured

        if (!configured) {
            _isSdkAvailable.value = false
            _isSignedIn.value = false
            _playerName.value = null
            _lastStatusMessage.value = "Čeká na doplnění Project ID v Google Play Console."
            Log.d(TAG, "Play Games project ID is still placeholder; running in local achievement mode.")
            return
        }

        try {
            PlayGamesSdk.initialize(context.applicationContext)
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
        unlockedAchievementIds: Set<String> = emptySet()
    ) {
        if (!_isSdkAvailable.value || !_isConfigured.value) return

        try {
            val gamesSignInClient = PlayGames.getGamesSignInClient(activity)
            gamesSignInClient.isAuthenticated.addOnCompleteListener { task ->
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

    fun unlockAchievement(activity: Activity?, internalAchievementId: String) {
        if (activity == null || !_isSdkAvailable.value || !_isConfigured.value || !_isSignedIn.value) {
            return
        }
        val playGamesId = AchievementCatalog.getPlayGamesAchievementId(activity, internalAchievementId)
        if (playGamesId.isBlank()) {
            return
        }

        try {
            PlayGames.getAchievementsClient(activity).unlock(playGamesId)
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to unlock Play Games achievement $internalAchievementId", t)
        }
    }

    fun syncUnlockedAchievements(activity: Activity?, unlockedAchievementIds: Set<String>): Int {
        if (activity == null || !_isSdkAvailable.value || !_isConfigured.value || !_isSignedIn.value) {
            return 0
        }
        var syncedCount = 0
        try {
            val client = PlayGames.getAchievementsClient(activity)
            unlockedAchievementIds.forEach { internalId ->
                val playGamesId = AchievementCatalog.getPlayGamesAchievementId(activity, internalId)
                if (playGamesId.isNotBlank()) {
                    client.unlock(playGamesId)
                    syncedCount++
                }
            }
            if (syncedCount > 0) {
                _lastStatusMessage.value = "Synchronizováno $syncedCount odemčených trofejí do Google Play Her."
            } else if (unlockedAchievementIds.isNotEmpty()) {
                _lastStatusMessage.value = "Trofeje jsou odemčené lokálně. Pro cloudovou synchronizaci doplňte kódy úspěchů do strings.xml."
            }
        } catch (t: Throwable) {
            Log.w(TAG, "syncUnlockedAchievements failed gracefully", t)
        }
        return syncedCount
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
