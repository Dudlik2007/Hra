package com.example

import android.content.Context
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import com.example.dopravce.data.GameRepository
import com.example.dopravce.engine.economy.TenderCostEstimateCalculator
import com.example.dopravce.engine.economy.TenderEvaluationEngine
import com.example.dopravce.model.*
import com.example.dopravce.model.route.TenderRequirements
import com.example.dopravce.viewmodel.AppScreen
import com.example.dopravce.viewmodel.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
      unlockedAchievementIds = setOf("ach_buy_810", "ach_pass_1k"),
      hasBought810 = true,
      hasBoughtElectricTrain = true,
      fuelPrices = FuelPrices(dieselPerLiter = 41.25, electricityPerMWh = 4550.0, szTrackFeePerVlKm = 24.5),
      currentActiveEvent = EventCatalog.EVENT_810_BREAKDOWN,
      lastEventOutcome = "Záložní souprava dorazila.",
      activeContracts = listOf(
        ActiveContract(
          routeId = "route_s11",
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
    assertEquals(setOf("ach_buy_810", "ach_pass_1k"), loadedState?.unlockedAchievementIds)
    assertEquals(true, loadedState?.hasBought810)
    assertEquals(true, loadedState?.hasBoughtElectricTrain)
    assertEquals(41.25, loadedState?.fuelPrices?.dieselPerLiter ?: 0.0, 0.001)
    assertEquals(4550.0, loadedState?.fuelPrices?.electricityPerMWh ?: 0.0, 0.001)
    assertEquals(24.5, loadedState?.fuelPrices?.szTrackFeePerVlKm ?: 0.0, 0.001)
    assertEquals(EventCatalog.EVENT_810_BREAKDOWN.id, loadedState?.currentActiveEvent?.id)
    assertEquals(EventCatalog.EVENT_810_BREAKDOWN.options.size, loadedState?.currentActiveEvent?.options?.size)
    assertEquals("Záložní souprava dorazila.", loadedState?.lastEventOutcome)
    assertEquals(2, loadedState?.activeContracts?.firstOrNull()?.assignedTrainUnitIds?.size)
    assertEquals("Karel Procházka", loadedState?.drivers?.firstOrNull()?.name)
    assertEquals(ConductorRole.VLAKVEDOUCI, loadedState?.conductors?.firstOrNull()?.role)
  }

  @Test
  fun `repository returns null safely on completely invalid or corrupted JSON`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = GameRepository(context)
    val prefs = context.getSharedPreferences("dopravce_game_prefs", Context.MODE_PRIVATE)

    prefs.edit().putString("saved_state", "{ broken json: syntax error, unclosed [").apply()
    val loadedState = repository.loadGameState()
    org.junit.Assert.assertNull(loadedState)
  }

  @Test
  fun `repository safely loads legacy partial save with missing fields and unknown enums`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = GameRepository(context)
    val prefs = context.getSharedPreferences("dopravce_game_prefs", Context.MODE_PRIVATE)

    // Legacy save with missing newly introduced fields, partial data, and non-existent enums
    val legacyJson = """
      {
        "currentRound": 5,
        "companyName": "Starý Dopravce a.s.",
        "money": 850000,
        "conductors": [
          {
            "id": "c_legacy",
            "name": "Neznámá Role",
            "role": "NON_EXISTENT_FUTURE_ROLE"
          }
        ],
        "activeServices": [
          {
            "typeName": "MYSTERY_SERVICE",
            "isPermanent": false,
            "roundsRemaining": 2
          }
        ],
        "lastRoundSummary": {
          "roundNumber": 4,
          "ticketRevenue": 150000,
          "summaryNarrative": "Staré hlášení"
        }
      }
    """.trimIndent()

    prefs.edit().putString("saved_state", legacyJson).apply()
    val loadedState = repository.loadGameState()

    assertNotNull(loadedState)
    assertEquals(5, loadedState?.currentRound)
    assertEquals("Starý Dopravce a.s.", loadedState?.companyName)
    assertEquals(850000L, loadedState?.money)
    // Conductor safely fell back to PRUVODCI instead of crashing
    assertEquals(1, loadedState?.conductors?.size)
    assertEquals(ConductorRole.PRUVODCI, loadedState?.conductors?.first()?.role)
    // Unknown service was safely skipped instead of crashing
    assertEquals(0, loadedState?.activeServices?.size)
    // Summary was safely parsed despite missing financial fields
    assertNotNull(loadedState?.lastRoundSummary)
    assertEquals(4, loadedState?.lastRoundSummary?.roundNumber)
    assertEquals(150000L, loadedState?.lastRoundSummary?.ticketRevenue)
    assertEquals(0L, loadedState?.lastRoundSummary?.fuelCost)
    // New fields safely defaulted
    assertTrue(loadedState?.unlockedAchievementIds?.isEmpty() == true)
    assertEquals(38.5, loadedState?.fuelPrices?.dieselPerLiter ?: 0.0, 0.01)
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
  fun `catalog contains series 810 and route S11 without starter route 162`() {
    val spec810 = TrainCatalog.SPEC_810
    assertEquals("810", spec810.modelName)
    assertEquals(55, spec810.seats)
    assertEquals(70, spec810.baseReliability)

    val routeS11 = RouteCatalog.ROUTE_S11
    assertEquals("route_s11", routeS11.id)
    assertEquals(17, routeS11.distanceKm)
    assertEquals(1, routeS11.unlockRound)
    assertTrue("Route 162 must be completely removed from catalog", RouteCatalog.allRoutes.none { it.id == "route_162" })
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
    // 55 (810) + 56 (Btax) = 111 seats
    assertEquals(111, totalSeats)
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
  fun `clean start initializes with zero trains, zero drivers, zero routes, and 1_500_000 Kc`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val vm = com.example.dopravce.viewmodel.GameViewModel(context as android.app.Application)
    val state = vm.gameState.value

    assertEquals(0, state.currentRound)
    assertEquals(1_500_000L, state.money)
    assertEquals(0, state.ownedTrains.size)
    assertEquals(0, state.drivers.size)
    assertEquals(0, state.activeContracts.size)
    assertTrue(state.usedMarketListings.isNotEmpty())
  }

  @Test
  fun `fuel calculation detects shortage and allows quick refuel`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val vm = com.example.dopravce.viewmodel.GameViewModel(context as android.app.Application)

    val route162 = RouteCatalog.ROUTE_S11
    val testTrain = OwnedTrainUnit(
      id = "test_810",
      specId = TrainCatalog.SPEC_810.id,
      customName = "810 141-8"
    )
    val testDriver = TrainDriver(
      id = "driver_1",
      name = "Karel Procházka",
      licenseNumber = "CZ/DU-2026/04111",
      salaryPerRound = 38_000L
    )
    val state = vm.gameState.value.copy(
      dieselLiters = 10.0, // Insufficient for route
      electricityMWh = 0.0,
      ownedTrains = listOf(testTrain),
      drivers = listOf(testDriver),
      activeContracts = listOf(
        ActiveContract(
          routeId = route162.id,
          assignedTrainUnitIds = listOf(testTrain.id),
          contractRoundsLeft = 5,
          contractedSubsidyPerVlKm = route162.subsidyPerVlKm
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

  @Test
  fun `operating a route without a driver grounds the train and incurs contract penalties`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val vm = com.example.dopravce.viewmodel.GameViewModel(context as android.app.Application)

    val route162 = RouteCatalog.ROUTE_S11
    val testTrain = OwnedTrainUnit(
      id = "test_810",
      specId = TrainCatalog.SPEC_810.id,
      customName = "810 141-8"
    )

    // Route is assigned a train, has sufficient fuel, but has ZERO drivers!
    val state = vm.gameState.value.copy(
      currentRound = 1,
      money = 1_000_000L,
      dieselLiters = 2000.0,
      ownedTrains = listOf(testTrain),
      drivers = emptyList(), // No driver!
      activeContracts = listOf(
        ActiveContract(
          routeId = route162.id,
          assignedTrainUnitIds = listOf(testTrain.id),
          contractRoundsLeft = 5,
          contractedSubsidyPerVlKm = route162.subsidyPerVlKm
        )
      )
    )
    val field = vm.javaClass.getDeclaredField("_gameState")
    field.isAccessible = true
    val flow = field.get(vm) as kotlinx.coroutines.flow.MutableStateFlow<GameState>
    flow.value = state

    vm.executeRound()

    val updatedState = vm.gameState.value
    val summary = updatedState.lastRoundSummary
    assertNotNull(summary)
    assertEquals(1, summary?.groundedRoutesCount)
    assertEquals(0, summary?.passengersCarried)
    assertEquals(0L, summary?.ticketRevenue)
    assertEquals(0L, summary?.subsidyRevenue)
    assertTrue(summary!!.penalties >= 60_000L)
  }

  @Test
  fun `purchasing a used train from bazar adds worn unit to fleet and removes listing`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val vm = com.example.dopravce.viewmodel.GameViewModel(context as android.app.Application)

    val initialMoney = vm.gameState.value.money
    val listing = vm.gameState.value.usedMarketListings.minBy { it.purchasePrice }

    vm.buyUsedTrain(listing)

    val updatedState = vm.gameState.value
    assertEquals(1, updatedState.ownedTrains.size)
    val boughtUnit = updatedState.ownedTrains.first()
    assertEquals(listing.conditionPercent, boughtUnit.conditionPercent)
    assertEquals(initialMoney - listing.purchasePrice, updatedState.money)
    assertEquals(false, updatedState.usedMarketListings.any { it.id == listing.id })
  }

  @Test
  fun `achievement unlocks only after buying an 810`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val vm = com.example.dopravce.viewmodel.GameViewModel(context as android.app.Application)

    // Initially starting with zero 810s, ACH_BUY_810 must NOT be unlocked
    val initialState = vm.gameState.value
    assertEquals(false, initialState.unlockedAchievementIds.contains(AchievementCatalog.ACH_BUY_810.id))

    // Set enough money to buy an 810 without triggering ACH_MILLIONAIRES_CLUB (which requires 2M wealth)
    val field = vm.javaClass.getDeclaredField("_gameState")
    field.isAccessible = true
    @Suppress("UNCHECKED_CAST")
    val flow = field.get(vm) as kotlinx.coroutines.flow.MutableStateFlow<GameState>
    flow.value = initialState.copy(
      money = 860_000L,
      ownedTrains = emptyList()
    )

    val baseSatisfaction = flow.value.passengerSatisfaction

    // Actively buy an 810 (costs 350_000L)
    vm.buyTrain(TrainCatalog.SPEC_810)

    val updatedState = vm.gameState.value
    assertTrue(updatedState.hasBought810)
    assertTrue(updatedState.unlockedAchievementIds.contains(AchievementCatalog.ACH_BUY_810.id))
    assertEquals(baseSatisfaction + 3, updatedState.passengerSatisfaction)
  }

  @Test
  fun `passenger milestones and unreachable profit trigger achievements with correct bonuses`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val vm = com.example.dopravce.viewmodel.GameViewModel(context as android.app.Application)

    val baseState = GameState(
      passengerSatisfaction = 70,
      totalPassengersAllTime = 1200L,
      lastRoundSummary = RoundSummary(
        roundNumber = 2,
        ticketRevenue = 250000L,
        subsidyRevenue = 150000L,
        fuelCost = 50000L,
        szTrackCost = 30000L,
        maintenanceCost = 20000L,
        personnelCost = 50000L,
        loanRepayments = 0L,
        penalties = 0L,
        qualityBonuses = 10000L,
        netProfit = 120000L, // >= 100 000 -> ACH_UNREACHABLE_PROFIT
        passengersCarried = 1200,
        punctualityPercent = 99,
        summaryNarrative = "Super"
      )
    )

    val evaluated = vm.checkAchievements(baseState)
    assertTrue(evaluated.unlockedAchievementIds.contains(AchievementCatalog.ACH_PASS_1K.id))
    assertTrue(evaluated.unlockedAchievementIds.contains(AchievementCatalog.ACH_UNREACHABLE_PROFIT.id))
    // 70 + 3 (pass 1k) + 4 (profit 100k) = 77
    assertEquals(77, evaluated.passengerSatisfaction)
  }

  @Test
  fun `custom fuel and electricity purchasing and validation work correctly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val vm = com.example.dopravce.viewmodel.GameViewModel(context as android.app.Application)

    val initialMoney = vm.gameState.value.money
    val initialDiesel = vm.gameState.value.dieselLiters
    val initialElec = vm.gameState.value.electricityMWh

    // Test buying custom diesel
    vm.buyDiesel(350.0)
    assertEquals(initialDiesel + 350.0, vm.gameState.value.dieselLiters, 0.01)
    val expectedDieselCost = (350.0 * vm.gameState.value.fuelPrices.dieselPerLiter).toLong()
    assertEquals(initialMoney - expectedDieselCost, vm.gameState.value.money)

    // Test buying custom electricity
    val moneyAfterDiesel = vm.gameState.value.money
    vm.buyElectricity(7.5)
    assertEquals(initialElec + 7.5, vm.gameState.value.electricityMWh, 0.01)
    val expectedElecCost = (7.5 * vm.gameState.value.fuelPrices.electricityPerMWh).toLong()
    assertEquals(moneyAfterDiesel - expectedElecCost, vm.gameState.value.money)
  }

  @Test
  fun `renameTrain updates customName and persists state`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val vm = com.example.dopravce.viewmodel.GameViewModel(context as android.app.Application)

    val trainSpec = TrainCatalog.SPEC_810
    vm.buyTrain(trainSpec)

    val ownedTrain = vm.gameState.value.ownedTrains.last()
    val newName = "Šukafon S60 Expres"
    vm.renameTrain(ownedTrain.id, newName)

    val renamedTrain = vm.gameState.value.ownedTrains.find { it.id == ownedTrain.id }
    assertNotNull(renamedTrain)
    assertEquals(newName, renamedTrain?.customName)
  }

  @Test
  fun `repository safely handles empty json and incomplete nested objects`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = GameRepository(context)
    val prefs = context.getSharedPreferences("dopravce_game_prefs", Context.MODE_PRIVATE)

    // Completely empty JSON object
    prefs.edit().putString("saved_state", "{}").apply()
    val stateFromEmpty = repository.loadGameState()
    assertNotNull(stateFromEmpty)
    assertEquals(0, stateFromEmpty?.currentRound)
    assertEquals("RegioBohemia s.r.o.", stateFromEmpty?.companyName)
    assertEquals(1_500_000L, stateFromEmpty?.money)

    // Incomplete nested objects in arrays (e.g. empty driver, empty train, empty contract)
    val incompleteJson = """
      {
        "money": 500000,
        "ownedTrains": [{}],
        "activeContracts": [{}],
        "drivers": [{}],
        "conductors": [{}],
        "activeLoans": [{}],
        "usedMarketListings": [{}]
      }
    """.trimIndent()
    prefs.edit().putString("saved_state", incompleteJson).apply()
    val stateWithIncomplete = repository.loadGameState()
    assertNotNull(stateWithIncomplete)
    assertEquals(1, stateWithIncomplete?.ownedTrains?.size)
    assertEquals(TrainCatalog.SPEC_810.id, stateWithIncomplete?.ownedTrains?.first()?.specId)
    assertEquals(1, stateWithIncomplete?.drivers?.size)
    assertEquals("Strojvedoucí", stateWithIncomplete?.drivers?.first()?.name)
    assertEquals(1, stateWithIncomplete?.conductors?.size)
    assertEquals(ConductorRole.PRUVODCI, stateWithIncomplete?.conductors?.first()?.role)
  }

  @Test
  fun `repository handles unexpected field types gracefully`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = GameRepository(context)
    val prefs = context.getSharedPreferences("dopravce_game_prefs", Context.MODE_PRIVATE)

    // Unexpected types: string in place of numbers/booleans, array in place of string
    val weirdTypesJson = """
      {
        "currentRound": "three",
        "money": "one_million",
        "hasSafetyCertificate": 12345,
        "reputation": "SUPER_HIGH",
        "fuelPrices": "invalid_object"
      }
    """.trimIndent()
    prefs.edit().putString("saved_state", weirdTypesJson).apply()
    val state = repository.loadGameState()
    assertNotNull(state)
    // optInt returns default 0 on type mismatch
    assertEquals(0, state?.currentRound)
    // optLong returns default 1_500_000 on type mismatch
    assertEquals(1_500_000L, state?.money)
    // optBoolean returns false
    assertEquals(false, state?.hasSafetyCertificate)
    // fuelPrices safely falls back to standard prices
    assertEquals(38.5, state?.fuelPrices?.dieselPerLiter ?: 0.0, 0.01)
  }

  @Test
  fun `extreme values of finances loans and prices are safely clamped or handled without crash`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = GameRepository(context)
    val prefs = context.getSharedPreferences("dopravce_game_prefs", Context.MODE_PRIVATE)

    val extremeJson = """
      {
        "money": -9999999999,
        "dieselLiters": -500.0,
        "reputation": 999,
        "passengerSatisfaction": -50,
        "coffeeBags": -20,
        "activeLoans": [
          {
            "principal": 50000000000,
            "roundRepayment": 1000000000,
            "roundsRemaining": 50
          }
        ]
      }
    """.trimIndent()
    prefs.edit().putString("saved_state", extremeJson).apply()
    val loaded = repository.loadGameState()
    assertNotNull(loaded)
    // Negative balance is allowed as game mechanic (debt)
    assertEquals(-9999999999L, loaded?.money)
    // Loans withstand massive numbers
    assertEquals(50_000_000_000L, loaded?.activeLoans?.first()?.principal)

    // Clamping works on saving back
    repository.saveGameState(loaded!!)
    val reloaded = repository.loadGameState()
    assertNotNull(reloaded)
    assertTrue(reloaded!!.reputation in 0..100)
    assertTrue(reloaded.passengerSatisfaction in 0..100)
    assertTrue(reloaded.coffeeBags >= 0)
    assertTrue(reloaded.dieselLiters >= 0.0)
  }

  @Test
  fun `repeated save and load cycles preserve state identically without mutation`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = GameRepository(context)

    val original = GameState(
      currentRound = 7,
      companyName = "Czech Rail Express",
      money = 4_321_000L,
      reputation = 82,
      passengerSatisfaction = 88,
      unlockedAchievementIds = setOf("ach_1", "ach_2", "ach_3"),
      hasBought810 = true,
      hasBoughtElectricTrain = true,
      dieselLiters = 1420.5,
      electricityMWh = 12.8,
      ownedTrains = listOf(
        OwnedTrainUnit(
          id = "train_abc",
          specId = TrainCatalog.SPEC_810.id,
          customName = "Kolejový expres",
          conditionPercent = 89,
          totalKilometers = 12500L,
          hasWifi = true,
          hasEtcs = false
        )
      )
    )

    // Cycle 1
    repository.saveGameState(original)
    val state1 = repository.loadGameState()
    assertNotNull(state1)

    // Cycle 2
    repository.saveGameState(state1!!)
    val state2 = repository.loadGameState()
    assertNotNull(state2)

    // Cycle 3
    repository.saveGameState(state2!!)
    val state3 = repository.loadGameState()
    assertNotNull(state3)

    assertEquals(original.companyName, state3?.companyName)
    assertEquals(original.currentRound, state3?.currentRound)
    assertEquals(original.money, state3?.money)
    assertEquals(original.unlockedAchievementIds, state3?.unlockedAchievementIds)
    assertEquals(original.hasBought810, state3?.hasBought810)
    assertEquals(original.hasBoughtElectricTrain, state3?.hasBoughtElectricTrain)
    assertEquals(original.ownedTrains.first().customName, state3?.ownedTrains?.first()?.customName)
    assertEquals(original.ownedTrains.first().conditionPercent, state3?.ownedTrains?.first()?.conditionPercent)
    assertEquals(original.ownedTrains.first().hasWifi, state3?.ownedTrains?.first()?.hasWifi)
  }

  @Test
  fun `protection mechanism recovers valid save from backup when primary save is corrupted`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = GameRepository(context)
    val prefs = context.getSharedPreferences("dopravce_game_prefs", Context.MODE_PRIVATE)

    // 1. Save valid initial career state
    val validState = GameState(
      currentRound = 12,
      companyName = "Zachráněná Kariéra",
      money = 8_900_000L
    )
    repository.saveGameState(validState)

    // 2. Perform another valid save so saved_state_backup is populated
    val updatedState = validState.copy(currentRound = 13, money = 9_100_000L)
    repository.saveGameState(updatedState)

    // 3. Simulate catastrophic corruption of primary saved_state (e.g. half-written file)
    prefs.edit().putString("saved_state", "{\"currentRound\": 14, Corrupted Data!").apply()

    // 4. Loading must safely fall back to saved_state_backup rather than crashing or returning null
    val recovered = repository.loadGameState()
    assertNotNull(recovered)
    assertEquals("Zachráněná Kariéra", recovered?.companyName)
    assertTrue(recovered?.currentRound == 12 || recovered?.currentRound == 13)
    // And corrupt data is archived in saved_state_corrupted
    assertTrue(prefs.contains("saved_state_corrupted"))
  }

  @Test
  fun `repository successfully imports representative v1 legacy save format`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = GameRepository(context)
    val prefs = context.getSharedPreferences("dopravce_game_prefs", Context.MODE_PRIVATE)

    // Representative v1 save from early alpha with old field names and missing lists
    val v1SaveJson = """
      {
        "round": 3,
        "company": "První Slezská Železniční",
        "cash": 1200000,
        "reputation": 72,
        "hasCertificate": true,
        "trains": [
          {
            "id": "t1",
            "model": "810",
            "condition": 80
          }
        ]
      }
    """.trimIndent()

    prefs.edit().putString("saved_state", v1SaveJson).apply()
    val migrated = repository.loadGameState()
    assertNotNull(migrated)
    // Safe defaults ensure game is playable without crash
    assertEquals(1_500_000L, migrated?.money) // Fell back safely to default starting cash
    assertEquals("RegioBohemia s.r.o.", migrated?.companyName) // Default company
    assertEquals(72, migrated?.reputation) // Preserved reputation
    assertTrue(migrated?.fuelPrices?.dieselPerLiter ?: 0.0 > 0.0)
  }

  @Test
  fun `verifyDispatchDesignSystemTokensTypographyAndShapes`() {
    // 1. Verify M3 Shapes conformity
    assertEquals(RoundedCornerShape(4.dp), com.example.ui.theme.Shapes.extraSmall)
    assertEquals(RoundedCornerShape(8.dp), com.example.ui.theme.Shapes.small)
    assertEquals(RoundedCornerShape(12.dp), com.example.ui.theme.Shapes.medium)
    assertEquals(RoundedCornerShape(16.dp), com.example.ui.theme.Shapes.large)
    assertEquals(RoundedCornerShape(24.dp), com.example.ui.theme.Shapes.extraLarge)


    // 2. Verify Spacing and Android accessibility standards (MinTouchTarget = 48.dp)
    assertEquals(48.dp, com.example.ui.theme.DispatchDimensions.MinTouchTarget)
    assertEquals(2.dp, com.example.ui.theme.Spacing.xxs)
    assertEquals(8.dp, com.example.ui.theme.Spacing.sm)
    assertEquals(16.dp, com.example.ui.theme.Spacing.lg)
    assertEquals(24.dp, com.example.ui.theme.Spacing.xl)

    // 3. Verify Typography scale definition
    val typo = com.example.ui.theme.Typography
    assertEquals(40.sp, typo.displayLarge.fontSize)
    assertEquals(24.sp, typo.headlineLarge.fontSize)
    assertEquals(18.sp, typo.titleLarge.fontSize)
    assertEquals(16.sp, typo.bodyLarge.fontSize)
    assertEquals(14.sp, typo.labelLarge.fontSize)

    // 4. Verify Dispatch semantic colors default contrast and variants
    val colors = com.example.ui.theme.DispatchSemanticColors()
    assertNotNull(colors.positive)
    assertNotNull(colors.warning)
    assertNotNull(colors.critical)
    assertNotNull(colors.info)
    assertNotNull(colors.surfaceBase)
    assertEquals(com.example.ui.theme.DispatchDarkBase, colors.surfaceBase)
  }

  @Test
  fun `verifyMainMenuShownOnFirstLaunchWithoutSave`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = GameRepository(context)
    repository.clearGameState()

    val vm = GameViewModel(context as android.app.Application)
    assertEquals(AppScreen.MAIN_MENU, vm.currentScreen.value)
    assertFalse(vm.hasSavedGame())
    assertFalse(vm.hasBackupSave())
  }

  @Test
  fun `verifyContinueGameRestoresProperScreenForNormalAndRound0Game`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = GameRepository(context)

    // Case A: Game in regular round 4 -> continueGame goes to DASHBOARD
    repository.saveGameState(
      GameState(
        currentRound = 4,
        companyName = "Slezská dráha s.r.o.",
        money = 2_000_000L,
        hasSafetyCertificate = true,
        hasTransportLicense = true,
        hasChosenInitialName = true
      )
    )

    val vmRegular = GameViewModel(context as android.app.Application)
    assertEquals(AppScreen.MAIN_MENU, vmRegular.currentScreen.value)
    assertTrue(vmRegular.hasSavedGame())
    vmRegular.continueGame()
    assertEquals(AppScreen.DASHBOARD, vmRegular.currentScreen.value)
    assertEquals("Slezská dráha s.r.o.", vmRegular.gameState.value.companyName)

    // Case B: Game in Round 0 on Drážní úřad -> continueGame goes to STORY_OFFICE with exact dialog node
    repository.saveGameState(
      GameState(
        currentRound = 0,
        companyName = "Nový dopravce",
        currentDialogNodeId = "license_requirements",
        hasSafetyCertificate = false,
        hasTransportLicense = false,
        hasChosenInitialName = true
      )
    )

    val vmRound0 = GameViewModel(context as android.app.Application)
    assertEquals(AppScreen.MAIN_MENU, vmRound0.currentScreen.value)
    assertTrue(vmRound0.hasSavedGame())
    vmRound0.continueGame()
    assertEquals(AppScreen.STORY_OFFICE, vmRound0.currentScreen.value)
    assertEquals(0, vmRound0.gameState.value.currentRound)
    assertEquals("license_requirements", vmRound0.gameState.value.currentDialogNodeId)
  }

  @Test
  fun `verifyNewGameFlowAndSavePreservation`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = GameRepository(context)

    // Initial existing save
    val initialSave = GameState(
      currentRound = 8,
      companyName = "Původní společnost a.s.",
      money = 3_500_000L,
      hasSafetyCertificate = true,
      hasTransportLicense = true,
      hasChosenInitialName = true
    )
    repository.saveGameState(initialSave)

    val vm = GameViewModel(context as android.app.Application)
    assertTrue(vm.hasSavedGame())
    // Save remains completely preserved while player is viewing the menu
    assertEquals("Původní společnost a.s.", vm.getPrimarySaveSummary()?.companyName)

    // Starting new game explicitly wipes old save and sets up quick 12-round (~1 year) campaign
    vm.startNewGame("Expres Bohemia s.r.o.", 12, false)
    assertEquals(AppScreen.STORY_OFFICE, vm.currentScreen.value)
    assertEquals("Expres Bohemia s.r.o.", vm.gameState.value.companyName)
    assertEquals(0, vm.gameState.value.currentRound)
    assertEquals(12, vm.gameState.value.maxRounds)
    assertEquals(12, vm.gameState.value.gameModeRounds)
    assertFalse(vm.gameState.value.isEndlessMode)
    assertEquals("entry", vm.gameState.value.currentDialogNodeId)

    // Standard campaign defaults to 36 rounds (~3 years)
    assertEquals(36, GameState().maxRounds)
    assertEquals(36, GameState().gameModeRounds)
    vm.startNewGame("Standard Dráha a.s.", 36, false)
    assertEquals(36, vm.gameState.value.maxRounds)
    assertEquals(36, vm.gameState.value.gameModeRounds)
  }

  @Test
  fun `verifySafeBackupInspectionAndRestoration`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = GameRepository(context)
    val prefs = context.getSharedPreferences("dopravce_game_prefs", Context.MODE_PRIVATE)

    // Active save
    val activeJson = """
      {
        "currentRound": 6,
        "companyName": "Aktivní Společnost s.r.o.",
        "money": 1000000
      }
    """.trimIndent()

    // Valid backup save
    val backupJson = """
      {
        "currentRound": 5,
        "companyName": "Záložní Společnost s.r.o.",
        "money": 1500000
      }
    """.trimIndent()

    prefs.edit()
      .putString("saved_state", activeJson)
      .putString("saved_state_backup", backupJson)
      .apply()

    val vm = GameViewModel(context as android.app.Application)
    assertTrue(vm.hasSavedGame())
    assertTrue(vm.hasBackupSave())
    assertEquals("Aktivní Společnost s.r.o.", vm.getPrimarySaveSummary()?.companyName)
    assertEquals("Záložní Společnost s.r.o.", vm.getBackupSaveSummary()?.companyName)

    // Safe restore
    val restored = vm.restoreBackupSafely()
    assertTrue(restored)
    assertEquals("Záložní Společnost s.r.o.", vm.gameState.value.companyName)
    assertEquals(5, vm.gameState.value.currentRound)

    // Attempting restore with corrupted backup is rejected and leaves active save safe
    prefs.edit().putString("saved_state_backup", "{ corrupted: json").apply()
    val corruptRestoreSuccess = vm.restoreBackupSafely()
    assertFalse(corruptRestoreSuccess)
    // Primary save is still the valid state
    assertEquals("Záložní Společnost s.r.o.", vm.gameState.value.companyName)
  }

  @Test
  fun `verifyMainMenuStartPreferencePersistence`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = GameRepository(context)

    repository.saveGameState(
      GameState(
        currentRound = 3,
        companyName = "Test Přepínače s.r.o.",
        hasSafetyCertificate = true,
        hasTransportLicense = true,
        hasChosenInitialName = true
      )
    )

    // Default: show menu on start is true
    repository.setShowMainMenuOnStart(true)
    val vm1 = GameViewModel(context as android.app.Application)
    assertEquals(AppScreen.MAIN_MENU, vm1.currentScreen.value)

    // Turn off show menu on start
    vm1.setShowMainMenuOnStart(false)
    assertFalse(repository.getShowMainMenuOnStart())

    // Next launch goes straight to DASHBOARD because saved game exists
    val vm2 = GameViewModel(context as android.app.Application)
    assertEquals(AppScreen.DASHBOARD, vm2.currentScreen.value)

    // Turn back on
    vm2.setShowMainMenuOnStart(true)
    assertTrue(repository.getShowMainMenuOnStart())
    val vm3 = GameViewModel(context as android.app.Application)
    assertEquals(AppScreen.MAIN_MENU, vm3.currentScreen.value)

    // If no save exists even with preference false, it safely falls back to MAIN_MENU
    repository.clearGameState()
    repository.setShowMainMenuOnStart(false)
    val vm4 = GameViewModel(context as android.app.Application)
    assertEquals(AppScreen.MAIN_MENU, vm4.currentScreen.value)
  }

  @Test
  fun `verifyReopeningMainMenuAndRound0NavigationRules`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = GameRepository(context)

    // Round 0 save
    repository.saveGameState(
      GameState(
        currentRound = 0,
        companyName = "Začátečník s.r.o.",
        hasSafetyCertificate = false,
        hasTransportLicense = false,
        hasChosenInitialName = true
      )
    )

    val vm = GameViewModel(context as android.app.Application)
    vm.continueGame()
    assertEquals(AppScreen.STORY_OFFICE, vm.currentScreen.value)

    // In Round 0, opening Main Menu is allowed
    vm.openMainMenu()
    assertEquals(AppScreen.MAIN_MENU, vm.currentScreen.value)

    // Return back to game in Round 0
    vm.continueGame()
    assertEquals(AppScreen.STORY_OFFICE, vm.currentScreen.value)

    // In Round 0, direct navigateTo(MAIN_MENU) is allowed
    vm.navigateTo(AppScreen.MAIN_MENU)
    assertEquals(AppScreen.MAIN_MENU, vm.currentScreen.value)

    // In Round 0, attempting to navigate to DEPOT is blocked
    vm.continueGame()
    assertEquals(AppScreen.STORY_OFFICE, vm.currentScreen.value)
    vm.navigateTo(AppScreen.DEPOT)
    assertEquals(AppScreen.STORY_OFFICE, vm.currentScreen.value)
    assertEquals(
      "V Kole 0 musíte nejprve dokončit licenční rozhovor na Drážním úřadě!",
      vm.userMessage.value
    )
  }

  @Test
  fun `verifyPrivacyPolicyDocumentationAndContactEmail`() {
    val privacyMd = listOf(java.io.File("PRIVACY_POLICY.md"), java.io.File("../PRIVACY_POLICY.md")).firstOrNull { it.exists() }
    assertNotNull("PRIVACY_POLICY.md must exist", privacyMd)
    val content = privacyMd!!.readText()
    assertTrue("Must contain minibrzda@googlegroups.com", content.contains("minibrzda@googlegroups.com"))
    assertFalse("Must NOT contain outdated dopravce-app.cz", content.contains("dopravce-app.cz"))
    assertTrue("Must explain SharedPreferences", content.contains("SharedPreferences"))
    assertTrue("Must explain Android Auto Backup", content.contains("Auto Backup"))
    assertTrue("Must disclose voluntary Google Play Games v2 integration", content.contains("Google Play Games Services v2"))
    assertTrue("Must disclose Google Play In-App Updates", content.contains("Google Play In-App Updates"))
    assertFalse("Must NOT claim Play Games is unintegrated", content.contains("není služba Google Play Games funkčně integrována"))
    assertTrue("Must recommend fictitious company name", content.contains("fiktivní"))
  }

  @Test
  fun `verifyPrivacyPolicyDialogSourceContentAndTag`() {
    val dialogFile = listOf(
      java.io.File("src/main/java/com/example/dopravce/ui/components/PrivacyPolicyDialog.kt"),
      java.io.File("app/src/main/java/com/example/dopravce/ui/components/PrivacyPolicyDialog.kt"),
      java.io.File("../app/src/main/java/com/example/dopravce/ui/components/PrivacyPolicyDialog.kt")
    ).firstOrNull { it.exists() }
    assertNotNull("PrivacyPolicyDialog.kt must exist", dialogFile)
    val code = dialogFile!!.readText()
    assertTrue("Must contain minibrzda@googlegroups.com", code.contains("minibrzda@googlegroups.com"))
    assertFalse("Must NOT contain outdated privacy@dopravce-app.cz", code.contains("privacy@dopravce-app.cz"))
    assertTrue("Must have privacy_policy_dialog testTag", code.contains("\"privacy_policy_dialog\""))
    assertTrue("Must have privacy_policy_close_icon testTag", code.contains("\"privacy_policy_close_icon\""))
    assertTrue("Must have privacy_policy_confirm_button testTag", code.contains("\"privacy_policy_confirm_button\""))
    assertTrue("Must have Rozumím confirmation button", code.contains("\"Rozumím\""))
    assertTrue("Must mention SharedPreferences", code.contains("SharedPreferences"))
    assertTrue("Must disclose Google Play Hry", code.contains("Google Play Hry"))
    assertTrue("Must disclose Google Play In-App Updates", code.contains("Google Play In-App Updates"))
  }

  @Test
  fun `verifyDashboardFinancialMetricsDistinction`() {
    val trainSpec = TrainCatalog.SPEC_810
    val ownedUnit = OwnedTrainUnit(
      id = "unit_810_test",
      specId = trainSpec.id,
      customName = "Test 810",
      conditionPercent = 80
    )
    val loan = BankLoan(
      id = "loan_test",
      principal = 200_000L,
      roundRepayment = 20_000L,
      roundsRemaining = 10,
      name = "Investiční úvěr",
      initialRounds = 10,
      remainingPrincipal = 150_000L
    )

    val state = GameState(
      currentRound = 3,
      money = 500_000L,
      ownedTrains = listOf(ownedUnit),
      activeLoans = listOf(loan)
    )

    // Expected fleet value: 350_000 * 0.80 = 280_000
    val expectedFleetValue = (trainSpec.purchaseCost * 0.80).toLong()
    assertEquals(280_000L, state.totalFleetValue)
    assertEquals(expectedFleetValue, state.totalFleetValue)

    // Expected debt: remainingPrincipal = 150_000
    assertEquals(150_000L, state.totalDebt)

    // Expected cash: 500_000
    assertEquals(500_000L, state.money)

    // Expected net worth: 500_000 + 280_000 - 150_000 = 630_000
    assertEquals(630_000L, state.totalCompanyWealth)

    // Verify values are strictly distinct and not confused
    assertTrue(state.money != state.totalCompanyWealth)
    assertTrue(state.totalDebt != state.totalCompanyWealth)
    assertTrue(state.totalFleetValue != state.money)
  }

  @Test
  fun `verifyDashboardScreenSourceContentAndTags`() {
    val dashboardFile = listOf(
      java.io.File("src/main/java/com/example/dopravce/ui/screens/DashboardScreen.kt"),
      java.io.File("app/src/main/java/com/example/dopravce/ui/screens/DashboardScreen.kt"),
      java.io.File("../app/src/main/java/com/example/dopravce/ui/screens/DashboardScreen.kt")
    ).firstOrNull { it.exists() }
    assertNotNull("DashboardScreen.kt must exist", dashboardFile)
    val code = dashboardFile!!.readText()

    // Test tags required by Fáze 4B
    assertTrue("Must have dashboard_screen testTag", code.contains("\"dashboard_screen\""))
    assertTrue("Must have run_round_button testTag", code.contains("\"run_round_button\""))
    assertTrue("Must have dispatch_readiness_card testTag", code.contains("\"dispatch_readiness_card\""))
    assertTrue("Must have dashboard_tutorial_banner testTag", code.contains("\"dashboard_tutorial_banner\""))
    assertTrue("Must have dashboard_privacy_policy_button testTag", code.contains("\"dashboard_privacy_policy_button\""))

    // Design system integration
    assertTrue("Must use DispatchCard", code.contains("DispatchCard"))
    assertTrue("Must use DispatchBadge", code.contains("DispatchBadge"))
    assertTrue("Must use DispatchButton", code.contains("DispatchButton"))

    // 5 core operational areas
    assertTrue("Must contain company cockpit", code.contains("DISPEČINK SPOLEČNOSTI"))
    assertTrue("Must contain financial balance area", code.contains("FINANČNÍ ROZVAHA SPOLEČNOSTI"))
    assertTrue("Must contain readiness check area", code.contains("PŘEDODJEZDOVÁ PROVOZNÍ KONTROLA"))
    assertTrue("Must contain fleet monitor", code.contains("VOZOVÝ PARK"))
    assertTrue("Must contain routes monitor", code.contains("LINKY A PROVOZ"))

    // Financial distinction
    assertTrue("Must distinguish cash/pokladna", code.contains("Hotovost (Pokladna)") || code.contains("Pokladna"))
    assertTrue("Must distinguish fleet value", code.contains("Hodnota vozového parku") || code.contains("Vozový park"))
    assertTrue("Must distinguish debt", code.contains("Nesplacený dluh"))
    assertTrue("Must distinguish net worth", code.contains("Čisté jmění"))

    // OCC / SCADA Telemetry Console checks (Fáze 4 Revize)
    assertTrue("Must use DispatchConsoleCard", code.contains("DispatchConsoleCard"))
    assertTrue("Must use DispatchConsoleLed", code.contains("DispatchConsoleLed"))
    assertTrue("Must use DispatchConsoleMetricSegment", code.contains("DispatchConsoleMetricSegment"))
    assertTrue("Must use DispatchDarkBase background", code.contains("DispatchDarkBase"))
  }

  @Test
  fun `verifyDashboardRunRoundButtonExecutionFlow`() {
    val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    val repository = GameRepository(context)
    repository.saveGameState(
      GameState(
        currentRound = 1,
        companyName = "Dispečink Express s.r.o.",
        hasSafetyCertificate = true,
        hasTransportLicense = true,
        hasChosenInitialName = true
      )
    )
    val vm = GameViewModel(context as android.app.Application)
    vm.continueGame()
    assertEquals(1, vm.gameState.value.currentRound)

    // Track invocation of onRunRound callback
    var callbackInvoked = false
    val simulatedOnRunRound = {
      callbackInvoked = true
      vm.executeRound()
    }

    simulatedOnRunRound()
    assertTrue("onRunRound callback must be invoked", callbackInvoked)
    assertEquals("Current round should advance to 2", 2, vm.gameState.value.currentRound)
  }

  @Test
  fun `verifyAppScreenDepotRenamedToVozovyPark`() {
    assertEquals("Vozový park", AppScreen.DEPOT.title)
  }

  @Test
  fun `verifyTrainCompositionSummaryBuildsCorrectlyWithoutDuplicatingVehicles`() {
    val unit1 = OwnedTrainUnit(
      id = "lead_754",
      specId = TrainCatalog.SPEC_754.id,
      customName = "754 Brejlovec",
      conditionPercent = 90,
      attachedCarIds = listOf("car_bdmtee_1", "car_bdmtee_2")
    )
    val car1 = OwnedTrainUnit(
      id = "car_bdmtee_1",
      specId = TrainCatalog.SPEC_BDMTEE.id,
      customName = "Bdmtee #1",
      conditionPercent = 85
    )
    val car2 = OwnedTrainUnit(
      id = "car_bdmtee_2",
      specId = TrainCatalog.SPEC_BDMTEE.id,
      customName = "Bdmtee #2",
      conditionPercent = 95
    )
    val freeUnit = OwnedTrainUnit(
      id = "unit_810",
      specId = TrainCatalog.SPEC_810.id,
      customName = "810 Solo",
      conditionPercent = 70
    )

    val ownedList = listOf(unit1, car1, car2, freeUnit)
    val compositions = TrainCompositionHelper.buildCompositions(ownedList)

    // There should be exactly 2 compositions: the 754 consist and the solo 810
    assertEquals(2, compositions.size)

    val consist754 = compositions.find { it.id == "lead_754" }
    assertNotNull(consist754)
    assertEquals(3, consist754?.totalVehicleCount) // 1 locomotive + 2 cars
    assertEquals(2 * TrainCatalog.SPEC_BDMTEE.seats, consist754?.totalSeats) // Bdmtee has 82 seats each, 754 has 0
    assertEquals(2, consist754?.attachedCars?.size)
    assertEquals(0, consist754?.attachedUnits?.size)
    assertEquals(90, consist754?.avgCondition) // (90 + 85 + 95) / 3 = 90

    // Ensure physical inventory is exactly 4 items and wasn't duplicated
    assertEquals(4, ownedList.size)
  }

  @Test
  fun `verifyDisassembleCompositionPreservesAllPhysicalVehicles`() {
    val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    val repository = GameRepository(context)
    val leadUnit = OwnedTrainUnit(
      id = "lead_810",
      specId = TrainCatalog.SPEC_810.id,
      customName = "810 Orchestrion",
      conditionPercent = 80,
      attachedCarIds = listOf("car_btax", "attached_810")
    )
    val carBtax = OwnedTrainUnit(
      id = "car_btax",
      specId = TrainCatalog.SPEC_BTAX.id,
      customName = "Btax Přípojný",
      conditionPercent = 75
    )
    val coupled810 = OwnedTrainUnit(
      id = "attached_810",
      specId = TrainCatalog.SPEC_810.id,
      customName = "810 Druhý motorák",
      conditionPercent = 70
    )

    repository.saveGameState(
      GameState(
        currentRound = 1,
        companyName = "Sestavovací dráha",
        ownedTrains = listOf(leadUnit, carBtax, coupled810)
      )
    )

    val vm = GameViewModel(context as android.app.Application)
    vm.continueGame()

    assertEquals(3, vm.gameState.value.ownedTrains.size)
    val leadBefore = vm.gameState.value.ownedTrains.find { it.id == "lead_810" }
    assertEquals(2, leadBefore?.attachedCarIds?.size)

    // Disassemble the composition
    vm.disassembleComposition("lead_810")

    val stateAfter = vm.gameState.value
    // All 3 physical vehicles MUST remain in the fleet without any duplications or deletions
    assertEquals(3, stateAfter.ownedTrains.size)

    val leadAfter = stateAfter.ownedTrains.find { it.id == "lead_810" }
    assertNotNull(leadAfter)
    assertTrue("Attached cars must be cleared", leadAfter?.attachedCarIds?.isEmpty() == true)

    // Verify all attached vehicles are now free independent vehicles in the depot
    val compsAfter = TrainCompositionHelper.buildCompositions(stateAfter.ownedTrains)
    // Now both 810s are independent compositions (car_btax is unattached passenger car)
    assertEquals(2, compsAfter.size)
  }

  @Test
  fun `verifyUsedMarketListingsContainDiverseCategoriesAndExpandedCount`() {
    val listings = TrainCatalog.generateUsedMarketListings(seed = 1)
    assertEquals("Should generate 6 listings", 6, listings.size)
    assertTrue("Should contain valid catalog specs", listings.all { it.purchasePrice > 0L })

    // Check discount calculations
    listings.forEach { listing ->
      val spec = TrainCatalog.getById(listing.specId)
      assertTrue("Used price must be lower than new price", listing.purchasePrice < spec.purchaseCost)
      assertTrue("Condition must be between 40% and 90%", listing.conditionPercent in 40..90)
    }
  }

  @Test
  fun `used market generates a fresh random offer on every refresh`() {
    val first = TrainCatalog.generateUsedMarketListings(seed = 1)
    val second = TrainCatalog.generateUsedMarketListings(seed = 1)

    assertTrue("Every generated listing must have a fresh ID", first.map { it.id }.toSet().intersect(second.map { it.id }.toSet()).isEmpty())
  }

  @Test
  fun `verifyAvailableVehiclesToAttachIncludesUnitsAndCars`() {
    val lead = OwnedTrainUnit(id = "lead", specId = TrainCatalog.SPEC_810.id, customName = "Lead 810")
    val car = OwnedTrainUnit(id = "car", specId = TrainCatalog.SPEC_BTAX.id, customName = "Car Btax")
    val secondUnit = OwnedTrainUnit(id = "unit2", specId = TrainCatalog.SPEC_810.id, customName = "Second 810")
    val otherLead = OwnedTrainUnit(id = "other_lead", specId = TrainCatalog.SPEC_754.id, customName = "Other Lead", attachedCarIds = listOf("locked_car"))
    val lockedCar = OwnedTrainUnit(id = "locked_car", specId = TrainCatalog.SPEC_BDMTEE.id, customName = "Locked Car")

    val allOwned = listOf(lead, car, secondUnit, otherLead, lockedCar)
    val available = TrainCompositionHelper.getAvailableVehiclesToAttach(lead, allOwned)

    val availableIds = available.map { it.id }.toSet()
    assertTrue("Car should be available to attach", availableIds.contains("car"))
    assertTrue("Second unit should be available to attach", availableIds.contains("unit2"))
    assertFalse("Lead itself cannot be attached to itself", availableIds.contains("lead"))
    assertFalse("Locked car already attached elsewhere cannot be attached", availableIds.contains("locked_car"))
  }

  @Test
  fun `verifySingleSetRouteRejectsAddingMoreThanOneTrainsetAndAllowsMultiSetUpToRequiredCount`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = GameRepository(context)
    val train1 = OwnedTrainUnit(id = "u1", specId = TrainCatalog.SPEC_810.id, customName = "810 #1")
    val train2 = OwnedTrainUnit(id = "u2", specId = TrainCatalog.SPEC_810.id, customName = "810 #2")
    val train3 = OwnedTrainUnit(id = "u3", specId = TrainCatalog.SPEC_810.id, customName = "810 #3")

    // ROUTE_S11 requires 1 trainset; ROUTE_R14 requires multiple trainsets
    val singleSetRoute = RouteCatalog.ROUTE_S11
    val singleReq = TenderRequirements(
      dailyTrainPairs = (singleSetRoute.dailyTrips / 2).coerceAtLeast(1),
      requiredCapacityPerTrain = singleSetRoute.requiredCapacity,
      requiredTraction = singleSetRoute.traction
    )
    val multiRoute = RouteCatalog.ROUTE_R11
    val multiReq = TenderRequirements(
      dailyTrainPairs = (multiRoute.dailyTrips / 2).coerceAtLeast(1),
      requiredCapacityPerTrain = multiRoute.requiredCapacity,
      requiredTraction = multiRoute.traction
    )
    val multiPlanSets = TenderCostEstimateCalculator.calculateTrainPlan(multiRoute, multiReq).neededSetsCount
    assertEquals("ROUTE_R11 must require 2 sets", 2, multiPlanSets)

    repository.saveGameState(
      GameState(
        currentRound = 1,
        companyName = "Limit Test s.r.o.",
        money = 5_000_000L,
        hasSafetyCertificate = true,
        hasTransportLicense = true,
        hasChosenInitialName = true,
        ownedTrains = listOf(train1, train2, train3),
        activeContracts = listOf(
          ActiveContract(routeId = singleSetRoute.id, requirements = singleReq),
          ActiveContract(routeId = multiRoute.id, requirements = multiReq)
        )
      )
    )

    val vm = GameViewModel(context as android.app.Application)
    vm.continueGame()

    // 1. Single-set route: first train allowed, second train rejected
    vm.toggleTrainAssignment(singleSetRoute.id, "u1")
    var singleContract = vm.gameState.value.activeContracts.first { it.routeId == singleSetRoute.id }
    assertEquals(listOf("u1"), singleContract.assignedTrainUnitIds)

    vm.toggleTrainAssignment(singleSetRoute.id, "u2")
    singleContract = vm.gameState.value.activeContracts.first { it.routeId == singleSetRoute.id }
    assertEquals("Cannot add 2nd trainset when route only requires 1", listOf("u1"), singleContract.assignedTrainUnitIds)
    assertTrue(vm.userMessage.value?.contains("pouze 1 soupravu") == true)

    // Removing 1st trainset allows assigning u2 cleanly
    vm.toggleTrainAssignment(singleSetRoute.id, "u1")
    vm.toggleTrainAssignment(singleSetRoute.id, "u2")
    singleContract = vm.gameState.value.activeContracts.first { it.routeId == singleSetRoute.id }
    assertEquals(listOf("u2"), singleContract.assignedTrainUnitIds)

    // 2. Multi-set route: allows up to neededSetsCount and blocks beyond limit
    vm.toggleTrainAssignment(singleSetRoute.id, "u2") // free u2
    vm.toggleTrainAssignment(multiRoute.id, "u1")
    vm.toggleTrainAssignment(multiRoute.id, "u3")
    var multiContract = vm.gameState.value.activeContracts.first { it.routeId == multiRoute.id }
    assertEquals(2, multiContract.assignedTrainUnitIds.size)

    vm.toggleTrainAssignment(multiRoute.id, "u2")
    multiContract = vm.gameState.value.activeContracts.first { it.routeId == multiRoute.id }
    assertEquals("Cannot exceed required trainset limit of 2", 2, multiContract.assignedTrainUnitIds.size)
  }

  @Test
  fun `verifySubmitTenderBidPersistsIndividualConsistsInRepository`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = GameRepository(context)
    val route = RouteCatalog.ROUTE_EX3
    val tender = TenderEvaluationEngine.generateTenderForRoute(route, round = 1)

    repository.saveGameState(
      GameState(
        currentRound = 1,
        companyName = "Konsist Test a.s.",
        money = 2_000_000L,
        hasSafetyCertificate = true,
        hasTransportLicense = true,
        hasChosenInitialName = true,
        availableTenders = listOf(tender)
      )
    )

    val vm = GameViewModel(context as android.app.Application)
    vm.continueGame()

    val customConsists = listOf(
      listOf(TrainCatalog.SPEC_640P.id),
      listOf(TrainCatalog.SPEC_383.id, TrainCatalog.SPEC_BMZ.id, TrainCatalog.SPEC_BMZ.id)
    )
    vm.submitTenderBid(
      tenderId = tender.id,
      requestedCompensation = 2_500_000L,
      ticketPrice = route.ticketPrice,
      proposedVehicleSpecIds = customConsists.first(),
      proposedVehicleNames = listOf("S1: 1× 640", "S2: 1× 383 + 2× Bmz"),
      requestedCompensationPerVlKm = 180.0,
      proposedConsists = customConsists
    )

    val reloaded = repository.loadGameState()
    assertNotNull(reloaded)
    val savedBid = reloaded!!.submittedBids.firstOrNull { it.isPlayerBid && it.tenderId == tender.id }
    assertNotNull(savedBid)
    assertEquals(customConsists, savedBid!!.proposedConsists)
    assertEquals(customConsists, savedBid.resolveConsists())
  }

  @Test
  fun `verifyExecuteRoundEvaluatesSummedCapacityAcrossMultipleTrainsets`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val route = RouteCatalog.ROUTE_R11 // Diesel, distance 310 km, dailyTrips 4 (2 pairs -> 2 sets)
    val req = TenderRequirements(
      dailyTrainPairs = 2,
      requiredCapacityPerTrain = 100, // 2 sets -> 200 total seats required
      requiredTraction = TractionType.DIESEL
    )
    val neededSets = TenderCostEstimateCalculator.calculateTrainPlan(route, req).neededSetsCount
    assertEquals(2, neededSets)

    // Train 1: 810 solo (55 seats < 100 per train), Train 2: 754 + 2x Bdmtee (164 seats) -> sum = 219 >= 200!
    val smallSet = OwnedTrainUnit(id = "u_small", specId = TrainCatalog.SPEC_810.id, customName = "810 Solo")
    val bigLoco = OwnedTrainUnit(
      id = "u_big",
      specId = TrainCatalog.SPEC_754.id,
      customName = "754 + 2× Bdmtee",
      attachedCarIds = listOf("c_1", "c_2")
    )
    val car1 = OwnedTrainUnit(id = "c_1", specId = TrainCatalog.SPEC_BDMTEE.id, customName = "Bdmtee 1")
    val car2 = OwnedTrainUnit(id = "c_2", specId = TrainCatalog.SPEC_BDMTEE.id, customName = "Bdmtee 2")

    val drivers = listOf(
      TrainDriver(id = "d1", name = "Řidič 1", licenseNumber = "CZ-1", salaryPerRound = 35_000L, assignedTrainUnitId = "u_small"),
      TrainDriver(id = "d2", name = "Řidič 2", licenseNumber = "CZ-2", salaryPerRound = 35_000L, assignedTrainUnitId = "u_big")
    )
    val conductors = listOf(
      TrainConductor(id = "v1", name = "Vlakvedoucí", role = ConductorRole.VLAKVEDOUCI, salaryPerRound = 30_000L)
    )

    val vm = GameViewModel(context as android.app.Application)
    val field = vm.javaClass.getDeclaredField("_gameState")
    field.isAccessible = true
    @Suppress("UNCHECKED_CAST")
    val flow = field.get(vm) as kotlinx.coroutines.flow.MutableStateFlow<GameState>

    flow.value = vm.gameState.value.copy(
      currentRound = 1,
      money = 5_000_000L,
      dieselLiters = 50_000.0,
      hasSafetyCertificate = true,
      hasTransportLicense = true,
      ownedTrains = listOf(smallSet, bigLoco, car1, car2),
      drivers = drivers,
      conductors = conductors,
      activeContracts = listOf(
        ActiveContract(
          routeId = route.id,
          assignedTrainUnitIds = listOf("u_small", "u_big"),
          contractRoundsLeft = 10,
          contractedSubsidyPerVlKm = route.subsidyPerVlKm,
          requirements = req
        )
      )
    )

    vm.executeRound()
    val summaryWithMetSum = vm.gameState.value.lastRoundSummary
    assertNotNull(summaryWithMetSum)
    assertEquals(0, summaryWithMetSum!!.groundedRoutesCount)
    // FAST category standards bonus is 15_000L (since 55 + 164 = 219 >= 100 * 2 = 200)
    assertTrue("Summed fleet seats >= required*2 must award quality standard bonus", summaryWithMetSum.qualityBonuses >= 15_000L)
  }

  @Test
  fun `verifyAllAchievementsHaveValidUniquePlayGamesIds`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val projectId = context.getString(R.string.game_services_project_id).trim()
    assertEquals("893684509185", projectId)

    val allAchievements = AchievementCatalog.allAchievements
    assertEquals(28, allAchievements.size)

    val resolvedIds = allAchievements.map { ach ->
      val pgId = AchievementCatalog.getPlayGamesAchievementId(context, ach.id)
      assertTrue("Missing Play Games ID for ${ach.id}", pgId.startsWith("CgkI") && pgId.length >= 16)
      pgId
    }
    assertEquals("All 28 Play Games achievement IDs must be unique", 28, resolvedIds.toSet().size)
    assertEquals("CgkIgdT9nYEaEAIQEQ", AchievementCatalog.getPlayGamesAchievementId(context, AchievementCatalog.ACH_BUY_810.id))
    assertEquals("CgkIgdT9nYEaEAIQCA", AchievementCatalog.getPlayGamesAchievementId(context, AchievementCatalog.ACH_ENDLESS_50.id))
  }
}



