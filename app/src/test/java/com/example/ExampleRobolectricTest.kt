package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.dopravce.data.GameRepository
import com.example.dopravce.model.*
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
  fun `repository correctly saves and loads game state with personnel and multiple trains`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = GameRepository(context)

    val initialState = GameState(
      currentRound = 1,
      companyName = "Test Railway s.r.o.",
      money = 1_250_000L,
      hasSafetyCertificate = true,
      hasTransportLicense = true,
      activeContracts = listOf(
        ActiveContract(
          routeId = "route_162",
          assignedTrainUnitIds = listOf("unit_810_1", "unit_810_2"),
          contractRoundsLeft = 5,
          contractedSubsidyPerVlKm = 88.0
        )
      ),
      drivers = listOf(
        TrainDriver(
          id = "driver_1",
          name = "Karel Procházka",
          licenseNumber = "CZ/DU-2026/04111",
          salaryPerRound = 38_000L
        )
      ),
      conductors = listOf(
        TrainConductor(
          id = "cond_1",
          name = "Jan Novák",
          role = ConductorRole.VLAKVEDOUCI,
          salaryPerRound = 35_000L
        )
      )
    )

    repository.saveGameState(initialState)
    val loadedState = repository.loadGameState()

    assertNotNull(loadedState)
    assertEquals(1, loadedState?.currentRound)
    assertEquals("Test Railway s.r.o.", loadedState?.companyName)
    assertEquals(1_250_000L, loadedState?.money)
    assertEquals(true, loadedState?.hasSafetyCertificate)
    assertEquals(true, loadedState?.hasTransportLicense)
    assertEquals(2, loadedState?.activeContracts?.firstOrNull()?.assignedTrainUnitIds?.size)
    assertEquals("Karel Procházka", loadedState?.drivers?.firstOrNull()?.name)
    assertEquals(ConductorRole.VLAKVEDOUCI, loadedState?.conductors?.firstOrNull()?.role)
  }

  @Test
  fun `crew rules correctly evaluate staffing requirements`() {
    // Single motor car: no train crew needed
    val soloCarStatus = CrewRules.evaluateCrew(
      carCount = 1,
      driversCount = 1,
      vlakvedouciCount = 0,
      pruvodciCount = 0
    )
    assertTrue(soloCarStatus.isCrewComplete)
    assertEquals(0, soloCarStatus.vlakvedouciNeeded)
    assertEquals(0, soloCarStatus.pruvodciNeeded)

    // 3 cars: Vlakvedoucí required
    val threeCarsMissingConductor = CrewRules.evaluateCrew(
      carCount = 3,
      driversCount = 3,
      vlakvedouciCount = 0,
      pruvodciCount = 0
    )
    assertEquals(false, threeCarsMissingConductor.isCrewComplete)
    assertEquals(1, threeCarsMissingConductor.vlakvedouciNeeded)

    // 3 cars with Vlakvedoucí: complete
    val threeCarsWithConductor = CrewRules.evaluateCrew(
      carCount = 3,
      driversCount = 3,
      vlakvedouciCount = 1,
      pruvodciCount = 0
    )
    assertTrue(threeCarsWithConductor.isCrewComplete)

    // 6 cars: Vlakvedoucí AND Průvodčí required
    val sixCarsStatus = CrewRules.evaluateCrew(
      carCount = 6,
      driversCount = 6,
      vlakvedouciCount = 1,
      pruvodciCount = 1
    )
    assertTrue(sixCarsStatus.isCrewComplete)
    assertEquals(1, sixCarsStatus.vlakvedouciNeeded)
    assertEquals(1, sixCarsStatus.pruvodciNeeded)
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

  @Test
  fun `D1 question bank provides multiple questions with accurate answers`() {
    val questions = D1QuestionBank.getRandomQuestions(3)
    assertEquals(3, questions.size)
    assertTrue(D1QuestionBank.allQuestions.size >= 10)

    val volno = D1QuestionBank.allQuestions.find { it.id == "q_volno" }
    assertNotNull(volno)
    assertTrue(volno!!.options[volno.correctIndex].contains("nejvyšší dovolenou"))

    val oznacovac = D1QuestionBank.allQuestions.find { it.id == "q_oznacovac" }
    assertNotNull(oznacovac)
    assertTrue(oznacovac!!.questionText.contains("červenobílým pruhem"))
  }

  @Test
  fun `train composition correctly computes total seats with attached cars`() {
    val lead810 = OwnedTrainUnit(
      id = "lead_810",
      specId = TrainCatalog.SPEC_810.id,
      customName = "810 141-8",
      attachedCarIds = listOf("car_btax_1")
    )

    val carBtax = OwnedTrainUnit(
      id = "car_btax_1",
      specId = TrainCatalog.SPEC_BTAX.id,
      customName = "Btax 010"
    )

    val fleet = listOf(lead810, carBtax)
    val totalSeats = lead810.getCompositionSeats(fleet)
    // 48 (810) + 56 (Btax) = 104 seats
    assertEquals(104, totalSeats)
    assertEquals(2, lead810.getTotalVehicleCount())

    // Locomotive 754 (0 seats) + 2x Bdmtee (82 seats each) = 164 seats
    val brejlovec = OwnedTrainUnit(
      id = "loco_754",
      specId = TrainCatalog.SPEC_754.id,
      customName = "754 028-9",
      attachedCarIds = listOf("car_bdmtee_1", "car_bdmtee_2")
    )
    val car1 = OwnedTrainUnit(id = "car_bdmtee_1", specId = TrainCatalog.SPEC_BDMTEE.id, customName = "Bdmtee #1")
    val car2 = OwnedTrainUnit(id = "car_bdmtee_2", specId = TrainCatalog.SPEC_BDMTEE.id, customName = "Bdmtee #2")
    val heavyFleet = listOf(brejlovec, car1, car2)

    assertEquals(164, brejlovec.getCompositionSeats(heavyFleet))
    assertEquals(3, brejlovec.getTotalVehicleCount())
  }

  @Test
  fun `fuel calculation detects shortage and allows quick refuel`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val vm = com.example.dopravce.viewmodel.GameViewModel(context as android.app.Application)

    // Complete round 0 or set active contract
    val starter = RouteCatalog.ROUTE_STARTER
    val state = vm.gameState.value.copy(
      dieselLiters = 10.0, // Insufficient for route
      electricityMWh = 0.0,
      activeContracts = listOf(
        ActiveContract(
          routeId = starter.id,
          assignedTrainUnitIds = listOf(vm.gameState.value.ownedTrains.first().id),
          contractRoundsLeft = 5,
          contractedSubsidyPerVlKm = starter.subsidyPerVlKm
        )
      )
    )
    val field = vm.javaClass.getDeclaredField("_gameState")
    field.isAccessible = true
    val flow = field.get(vm) as kotlinx.coroutines.flow.MutableStateFlow<GameState>
    flow.value = state

    val req = vm.calculateFuelRequirement()
    assertEquals(false, req.isSufficient)
    assertTrue(req.missingDieselLiters > 0.0)
    assertTrue(req.costToRefuelMissing > 0L)

    val refuelSuccess = vm.quickRefuelMissingFuel(req)
    assertTrue(refuelSuccess)

    val afterReq = vm.calculateFuelRequirement()
    assertTrue(afterReq.isSufficient)
  }
}

