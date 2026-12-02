package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.dopravce.updates.AppUpdateManagerHelper
import com.example.dopravce.updates.UpdateCheckStatus
import com.example.dopravce.updates.VersionTracker
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VersionTrackerTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("dopravce_version_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun recordsInitialInstallAndDetectsUpgradeWithoutDuplicates() {
        val tracker = VersionTracker(context)

        val firstPrev = tracker.recordCurrentVersionIfChanged(
            currentCode = 13,
            currentName = "13.0",
            nowMillis = 1_000L
        )
        assertNull("First launch has no previous version", firstPrev)
        assertEquals(1, tracker.getVersionHistory().size)

        // Repeated launch on same version must not duplicate entry
        val repeatPrev = tracker.recordCurrentVersionIfChanged(
            currentCode = 13,
            currentName = "13.0",
            nowMillis = 2_000L
        )
        assertNull(repeatPrev)
        assertEquals(1, tracker.getVersionHistory().size)

        // Upgrade to version 14
        val upgradePrev = tracker.recordCurrentVersionIfChanged(
            currentCode = 14,
            currentName = "14.0",
            nowMillis = 3_000L
        )
        assertNotNull("Upgrade must return previous installed version", upgradePrev)
        assertEquals(13, upgradePrev?.versionCode)
        assertEquals("13.0", upgradePrev?.versionName)

        val history = tracker.getVersionHistory()
        assertEquals(2, history.size)
        assertEquals(14, history[0].versionCode)
        assertEquals(13, history[0].upgradedFromCode)
        assertEquals(13, history[1].versionCode)
    }

    @Test
    fun updatePromptRespectsVersionComparisonAndDismissal() {
        val tracker = VersionTracker(context)

        // Same or older version should never prompt
        assertFalse(tracker.shouldPromptUpdate(availableCode = 14, currentCode = 14, forcePrompt = false))
        assertFalse(tracker.shouldPromptUpdate(availableCode = 12, currentCode = 14, forcePrompt = true))

        // Newer version prompts initially
        assertTrue(tracker.shouldPromptUpdate(availableCode = 15, currentCode = 14, forcePrompt = false))

        // Dismissing version 15 suppresses automatic prompt for 15, but allows manual force check
        tracker.dismissUpdatePrompt(15)
        assertFalse(tracker.shouldPromptUpdate(availableCode = 15, currentCode = 14, forcePrompt = false))
        assertTrue(tracker.shouldPromptUpdate(availableCode = 15, currentCode = 14, forcePrompt = true))

        // Even newer version 16 should prompt automatically again
        assertTrue(tracker.shouldPromptUpdate(availableCode = 16, currentCode = 14, forcePrompt = false))
    }

    @Test
    fun appUpdateManagerHelperInitializesAndHandlesMissingPlayStoreSafely() {
        val helper = AppUpdateManagerHelper(context)
        val initial = helper.uiState.value

        assertEquals(BuildConfig.VERSION_CODE, initial.currentVersionCode)
        assertEquals(BuildConfig.VERSION_NAME, initial.currentVersionName)
        assertTrue("Current version must be tracked in local history", initial.versionHistory.isNotEmpty())
        assertEquals(BuildConfig.VERSION_CODE, initial.versionHistory.first().versionCode)

        // Must not throw in test/non-Play environment and should immediately mark PLAY_UNAVAILABLE
        helper.checkForUpdates(forcePrompt = true)
        assertEquals(UpdateCheckStatus.PLAY_UNAVAILABLE, helper.uiState.value.checkStatus)
        assertNotNull(helper.uiState.value.statusMessage)
        helper.dispose()
    }
}
