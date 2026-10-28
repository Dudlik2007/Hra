package com.example.dopravce.games

import android.app.Activity
import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object PlayGamesManager {
    private const val TAG = "PlayGamesManager"
    const val RC_ACHIEVEMENTS = 9003

    private val _isSignedIn = MutableStateFlow(false)
    val isSignedIn: StateFlow<Boolean> = _isSignedIn.asStateFlow()

    private val _isSdkAvailable = MutableStateFlow(false)
    val isSdkAvailable: StateFlow<Boolean> = _isSdkAvailable.asStateFlow()

    fun initialize(context: Context) {
        // Kept safe in offline mode to eliminate background IPC Binder transaction leaks
        _isSdkAvailable.value = false
        _isSignedIn.value = false
        Log.d(TAG, "PlayGamesManager running in safe local mode")
    }

    fun checkAuthentication(activity: Activity) {
        // Safe no-op in local mode
    }

    fun requestSignIn(activity: Activity, onComplete: (Boolean) -> Unit = {}) {
        onComplete(false)
    }

    fun unlockAchievement(activity: Activity?, playGamesAchievementId: String) {
        // In-game achievements are tracked and awarded via GameViewModel
    }

    fun showAchievementsUi(activity: Activity, onFallback: () -> Unit = {}) {
        onFallback()
    }
}
