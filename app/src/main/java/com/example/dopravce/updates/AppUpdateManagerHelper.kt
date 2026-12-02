package com.example.dopravce.updates

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.example.BuildConfig
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallException
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallErrorCode
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Spravuje sledování nainstalované verze aplikace a kontrolu nových aktualizací
 * prostřednictvím Google Play In-App Updates (s bezpečným fallbackem mimo Obchod Play).
 */
class AppUpdateManagerHelper(
    private val context: Context
) {
    private val versionTracker = VersionTracker(context)
    private var appUpdateManager: AppUpdateManager? = null
    private var cachedAppUpdateInfo: AppUpdateInfo? = null
    private var isListenerRegistered = false
    @Volatile
    private var isCheckInFlight = false
    @Volatile
    private var lastCheckElapsedMs = 0L

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<AppUpdateUiState> = _uiState.asStateFlow()

    private val installStateListener = InstallStateUpdatedListener { installState ->
        when (installState.installStatus()) {
            InstallStatus.DOWNLOADING -> {
                val total = installState.totalBytesToDownload()
                val progress = if (total > 0L) {
                    (installState.bytesDownloaded().toFloat() / total.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                _uiState.update {
                    it.copy(
                        isDownloading = true,
                        downloadProgress = progress,
                        isUpdateDownloaded = false
                    )
                }
            }
            InstallStatus.DOWNLOADED -> {
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = 1f,
                        isUpdateDownloaded = true,
                        shouldShowPromptDialog = false,
                        statusMessage = "Aktualizace byla stažena a je připravena k instalaci."
                    )
                }
            }
            InstallStatus.INSTALLED -> {
                unregisterInstallListener()
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        isUpdateDownloaded = false,
                        isUpdateAvailable = false,
                        checkStatus = UpdateCheckStatus.UP_TO_DATE
                    )
                }
            }
            InstallStatus.FAILED -> {
                unregisterInstallListener()
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        statusMessage = "Stahování aktualizace se nezdařilo. Zkuste prosím Obchod Play."
                    )
                }
            }
            InstallStatus.CANCELED -> {
                unregisterInstallListener()
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        statusMessage = "Aktualizace byla zrušena."
                    )
                }
            }
            else -> Unit
        }
    }

    private fun createInitialState(): AppUpdateUiState {
        val previous = versionTracker.recordCurrentVersionIfChanged(
            currentCode = BuildConfig.VERSION_CODE,
            currentName = BuildConfig.VERSION_NAME
        )
        val history = versionTracker.getVersionHistory()
        return AppUpdateUiState(
            currentVersionCode = BuildConfig.VERSION_CODE,
            currentVersionName = BuildConfig.VERSION_NAME,
            upgradedFromVersionName = previous?.versionName,
            versionHistory = history
        )
    }

    private fun isPlayStoreAvailable(): Boolean {
        return try {
            val pm = context.packageManager
            val storeInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(PLAY_STORE_PACKAGE, PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(PLAY_STORE_PACKAGE, 0)
            }
            storeInfo.enabled
        } catch (_: Throwable) {
            false
        }
    }

    private fun isInstalledFromPlayStore(): Boolean {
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

    private fun getUpdateManagerOrNull(requirePlayInstaller: Boolean): AppUpdateManager? {
        if (!isPlayStoreAvailable()) {
            return null
        }
        if (requirePlayInstaller && !isInstalledFromPlayStore()) {
            return null
        }
        if (appUpdateManager == null) {
            appUpdateManager = try {
                AppUpdateManagerFactory.create(context.applicationContext)
            } catch (t: Throwable) {
                Log.w(TAG, "AppUpdateManager unavailable: ${t.message}")
                null
            }
        }
        return appUpdateManager
    }

    private fun registerInstallListenerIfNeeded(manager: AppUpdateManager) {
        if (!isListenerRegistered) {
            try {
                manager.registerListener(installStateListener)
                isListenerRegistered = true
            } catch (t: Throwable) {
                Log.w(TAG, "Unable to register install state listener: ${t.message}")
            }
        }
    }

    private fun unregisterInstallListener() {
        if (isListenerRegistered) {
            try {
                appUpdateManager?.unregisterListener(installStateListener)
            } catch (_: Throwable) {
            }
            isListenerRegistered = false
        }
    }

    /**
     * Zkontroluje dostupnost nové verze v Obchodě Google Play.
     * Pokud je nalezena novější verze a hráč ji pro toto vydání ještě neodložil (nebo je [forcePrompt] true),
     * nastaví [AppUpdateUiState.shouldShowPromptDialog] na true.
     */
    fun checkForUpdates(forcePrompt: Boolean = false) {
        val manager = getUpdateManagerOrNull(requirePlayInstaller = !forcePrompt)
        if (manager == null) {
            _uiState.update {
                it.copy(
                    checkStatus = UpdateCheckStatus.PLAY_UNAVAILABLE,
                    lastCheckedAt = System.currentTimeMillis(),
                    statusMessage = if (forcePrompt) {
                        "Obchod Google Play není na tomto zařízení dostupný."
                    } else null
                )
            }
            return
        }

        val nowElapsed = SystemClock.elapsedRealtime()
        if (!forcePrompt && (isCheckInFlight || (lastCheckElapsedMs > 0L && nowElapsed - lastCheckElapsedMs < CHECK_COOLDOWN_MS))) {
            return
        }

        isCheckInFlight = true
        lastCheckElapsedMs = nowElapsed
        _uiState.update {
            it.copy(
                checkStatus = UpdateCheckStatus.CHECKING,
                statusMessage = null
            )
        }

        try {
            manager.appUpdateInfo
                .addOnSuccessListener { info ->
                    isCheckInFlight = false
                    cachedAppUpdateInfo = info
                    val now = System.currentTimeMillis()
                    val availability = info.updateAvailability()
                    val downloaded = info.installStatus() == InstallStatus.DOWNLOADED

                    if (downloaded) {
                        _uiState.update {
                            it.copy(
                                availableVersionCode = info.availableVersionCode(),
                                isUpdateAvailable = true,
                                isUpdateDownloaded = true,
                                isDownloading = false,
                                checkStatus = UpdateCheckStatus.UPDATE_AVAILABLE,
                                lastCheckedAt = now
                            )
                        }
                        return@addOnSuccessListener
                    }

                    val availableCode = info.availableVersionCode()
                    val isNewerAvailable =
                        availability == UpdateAvailability.UPDATE_AVAILABLE &&
                            availableCode > BuildConfig.VERSION_CODE

                    if (isNewerAvailable) {
                        if (forcePrompt) {
                            versionTracker.clearDismissedUpdate()
                        }
                        val shouldPrompt = versionTracker.shouldPromptUpdate(
                            availableCode = availableCode,
                            currentCode = BuildConfig.VERSION_CODE,
                            forcePrompt = forcePrompt
                        )
                        _uiState.update {
                            it.copy(
                                availableVersionCode = availableCode,
                                updatePriority = info.updatePriority(),
                                clientVersionStalenessDays = info.clientVersionStalenessDays(),
                                isUpdateAvailable = true,
                                isImmediateAllowed = info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE),
                                isFlexibleAllowed = info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE),
                                shouldShowPromptDialog = shouldPrompt,
                                checkStatus = UpdateCheckStatus.UPDATE_AVAILABLE,
                                lastCheckedAt = now,
                                statusMessage = if (forcePrompt && !shouldPrompt) {
                                    "Je dostupná nová verze (kód $availableCode)."
                                } else null
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isUpdateAvailable = false,
                                availableVersionCode = null,
                                shouldShowPromptDialog = false,
                                checkStatus = UpdateCheckStatus.UP_TO_DATE,
                                lastCheckedAt = now,
                                statusMessage = if (forcePrompt) {
                                    "Používáte nejnovější verzi aplikace (${BuildConfig.VERSION_NAME})."
                                } else null
                            )
                        }
                    }
                }
                .addOnFailureListener { exception ->
                    isCheckInFlight = false
                    val isPlayUnavailable = exception is InstallException && (
                        exception.errorCode == InstallErrorCode.ERROR_APP_NOT_OWNED ||
                            exception.errorCode == InstallErrorCode.ERROR_API_NOT_AVAILABLE ||
                            exception.errorCode == InstallErrorCode.ERROR_PLAY_STORE_NOT_FOUND
                        )
                    Log.d(TAG, "Update check skipped/failed: ${exception.message}")
                    _uiState.update {
                        it.copy(
                            checkStatus = if (isPlayUnavailable) {
                                UpdateCheckStatus.PLAY_UNAVAILABLE
                            } else {
                                UpdateCheckStatus.ERROR
                            },
                            lastCheckedAt = System.currentTimeMillis(),
                            statusMessage = if (forcePrompt) {
                                if (isPlayUnavailable) {
                                    "Aplikace nebyla nainstalována z Obchodu Play nebo služby Play nejsou dostupné."
                                } else {
                                    "Nepodařilo se ověřit dostupnost nové verze. Zkontrolujte připojení k internetu."
                                }
                            } else null
                        )
                    }
                }
        } catch (t: Throwable) {
            isCheckInFlight = false
            Log.w(TAG, "Update check failed unexpectedly: ${t.message}")
            _uiState.update {
                it.copy(
                    checkStatus = UpdateCheckStatus.ERROR,
                    lastCheckedAt = System.currentTimeMillis()
                )
            }
        }
    }

    /**
     * Při návratu aplikace do popředí ověří rozpracované nebo stažené aktualizace.
     */
    fun onResume(
        activity: Activity,
        updateResultLauncher: ActivityResultLauncher<IntentSenderRequest>
    ) {
        if (_uiState.value.isUpdateDownloaded) return
        val nowElapsed = SystemClock.elapsedRealtime()
        if (isCheckInFlight || (lastCheckElapsedMs > 0L && nowElapsed - lastCheckElapsedMs < RESUME_CHECK_COOLDOWN_MS)) {
            return
        }
        val manager = getUpdateManagerOrNull(requirePlayInstaller = true) ?: return
        isCheckInFlight = true
        lastCheckElapsedMs = nowElapsed
        try {
            manager.appUpdateInfo
                .addOnSuccessListener { info ->
                    isCheckInFlight = false
                    cachedAppUpdateInfo = info
                    if (info.installStatus() == InstallStatus.DOWNLOADED) {
                        _uiState.update {
                            it.copy(
                                isUpdateDownloaded = true,
                                isDownloading = false,
                                isUpdateAvailable = true
                            )
                        }
                    } else if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                        try {
                            registerInstallListenerIfNeeded(manager)
                            manager.startUpdateFlowForResult(
                                info,
                                updateResultLauncher,
                                AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build()
                            )
                        } catch (t: Throwable) {
                            Log.w(TAG, "Unable to resume in-progress update: ${t.message}")
                        }
                    }
                }
                .addOnFailureListener {
                    isCheckInFlight = false
                }
        } catch (t: Throwable) {
            isCheckInFlight = false
            Log.w(TAG, "onResume update check failed: ${t.message}")
        }
    }

    /**
     * Spustí oficiální Google Play In-App Update flow (přednostně flexibilní, příp. okamžitou).
     * Pokud není in-app flow dostupný, otevře stránku aplikace přímo v Obchodě Play.
     */
    fun startUpdate(
        activity: Activity,
        updateResultLauncher: ActivityResultLauncher<IntentSenderRequest>
    ) {
        val manager = getUpdateManagerOrNull(requirePlayInstaller = false)
        val info = cachedAppUpdateInfo
        val updateType = when {
            info?.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) == true -> AppUpdateType.FLEXIBLE
            info?.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) == true -> AppUpdateType.IMMEDIATE
            else -> null
        }

        if (manager != null && info != null && updateType != null) {
            try {
                if (updateType == AppUpdateType.FLEXIBLE) {
                    registerInstallListenerIfNeeded(manager)
                }
                val started = manager.startUpdateFlowForResult(
                    info,
                    updateResultLauncher,
                    AppUpdateOptions.newBuilder(updateType).build()
                )
                if (started) {
                    _uiState.update { it.copy(shouldShowPromptDialog = false) }
                    return
                }
            } catch (t: Throwable) {
                Log.w(TAG, "In-app update flow launch failed, opening Play Store: ${t.message}")
            }
        }

        _uiState.update { it.copy(shouldShowPromptDialog = false) }
        openPlayStore(activity)
    }

    fun completeDownloadedUpdate() {
        try {
            appUpdateManager?.completeUpdate()
        } catch (t: Throwable) {
            Log.w(TAG, "completeUpdate failed: ${t.message}")
        }
    }

    fun dismissPrompt() {
        val available = _uiState.value.availableVersionCode
        if (available != null) {
            versionTracker.dismissUpdatePrompt(available)
        }
        _uiState.update { it.copy(shouldShowPromptDialog = false) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun acknowledgeUpgradeBanner() {
        _uiState.update { it.copy(upgradedFromVersionName = null) }
    }

    fun openPlayStore(activityContext: Context = context) {
        val packageName = activityContext.packageName
        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=$packageName")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        try {
            activityContext.startActivity(marketIntent)
        } catch (_: ActivityNotFoundException) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                activityContext.startActivity(webIntent)
            } catch (t: Throwable) {
                Log.w(TAG, "No browser/store available to open update page: ${t.message}")
            }
        }
    }

    fun dispose() {
        unregisterInstallListener()
    }

    companion object {
        private const val TAG = "AppUpdateManagerHelper"
        private const val PLAY_STORE_PACKAGE = "com.android.vending"
        private const val CHECK_COOLDOWN_MS = 60_000L
        private const val RESUME_CHECK_COOLDOWN_MS = 60_000L
    }
}
