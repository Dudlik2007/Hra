package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.dopravce.data.GameRepository
import com.example.dopravce.model.GameState
import com.example.dopravce.model.TrainCatalog
import com.example.dopravce.model.RouteCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context verifies app_name`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Dopravce", appName)
  }

  @Test
  fun `repository correctly saves and loads game state`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = GameRepository(context)

    val initialState = GameState(
      currentRound = 1,
      companyName = "Test Railway s.r.o.",
      money = 1_250_000L,
      hasSafetyCertificate = true,
      hasTransportLicense = true
    )

    repository.saveGameState(initialState)
    val loadedState = repository.loadGameState()

    assertNotNull(loadedState)
    assertEquals(1, loadedState?.currentRound)
    assertEquals("Test Railway s.r.o.", loadedState?.companyName)
    assertEquals(1_250_000L, loadedState?.money)
    assertEquals(true, loadedState?.hasSafetyCertificate)
    assertEquals(true, loadedState?.hasTransportLicense)
  }

  @Test
  fun `catalog contains series 810 and starter route 162`() {
    val spec810 = TrainCatalog.SPEC_810
    assertEquals("Řada 810", spec810.modelName)
    assertEquals(48, spec810.seats)
    assertEquals(70, spec810.baseReliability)

    val starterRoute = RouteCatalog.ROUTE_STARTER
    assertEquals("route_162", starterRoute.id)
    assertEquals(27, starterRoute.distanceKm)
    assertTrue(starterRoute.isStarterRoute)
  }
}
