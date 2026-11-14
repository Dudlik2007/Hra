package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.dopravce.data.GameRepository
import com.example.dopravce.model.*
import com.example.dopravce.viewmodel.GameViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CrewManagementTest {

    @Test
    fun `czech crew name generator produces unique gender-matched names`() {
        val maleNames = CzechCrewNameGenerator.generateNames(
            count = 15,
            gender = CrewGender.MALE,
            existingNames = setOf("Jan Novák"),
            random = Random(42)
        )
        assertEquals(15, maleNames.size)
        assertEquals(15, maleNames.distinct().size)
        assertFalse(maleNames.contains("Jan Novák"))
        assertTrue(maleNames.all { !it.split(" ").last().endsWith("ová") })

        val femaleNames = CzechCrewNameGenerator.generateNames(
            count = 15,
            gender = CrewGender.FEMALE,
            existingNames = setOf("Jana Nováková"),
            random = Random(99)
        )
        assertEquals(15, femaleNames.size)
        assertEquals(15, femaleNames.distinct().size)
        assertFalse(femaleNames.contains("Jana Nováková"))
        assertTrue(femaleNames.all { name ->
            val surname = name.split(" ").last()
            surname.endsWith("ová") || surname.endsWith("á") || surname == "Krejčí"
        })
    }

    @Test
    fun `career tier progresses monotonically with rounds and provides bonuses`() {
        assertEquals(CareerTier.ZACVIK, CareerTier.fromRounds(1))
        assertEquals(0, CareerTier.ZACVIK.punctualityBonusPercent)

        assertEquals(CareerTier.ZKUSENY, CareerTier.fromRounds(5))
        assertEquals(1, CareerTier.ZKUSENY.punctualityBonusPercent)

        assertEquals(CareerTier.SENIOR, CareerTier.fromRounds(12))
        assertEquals(2, CareerTier.SENIOR.punctualityBonusPercent)
        assertEquals(4, CareerTier.SENIOR.breakdownReductionPercent)

        assertEquals(CareerTier.INSTRUKTOR, CareerTier.fromRounds(24))
        assertEquals(4, CareerTier.INSTRUKTOR.punctualityBonusPercent)
        assertEquals(3, CareerTier.INSTRUKTOR.satisfactionRevenueBonusPercent)
        assertEquals(1f, CareerTier.INSTRUKTOR.progressToNext(30), 0.001f)
    }

    @Test
    fun `auto dispatch pairs qualified ETCS electric driver to corridor and conductors to multi-car route`() {
        val corridorRoute = RouteCatalog.allRoutes.first { it.requiresEtcs && it.traction == TractionType.ELECTRIC }
        val regionalRoute = RouteCatalog.ROUTE_S11 // Diesel route

        val electricUnit = OwnedTrainUnit(
            id = "unit_640",
            specId = TrainCatalog.SPEC_640P.id,
            customName = "RegioPanter 640",
            hasEtcs = true
        )
        val dieselUnit = OwnedTrainUnit(
            id = "unit_810",
            specId = TrainCatalog.SPEC_810.id,
            customName = "810 001"
        )
        val extraCar = OwnedTrainUnit(
            id = "car_btax",
            specId = TrainCatalog.SPEC_BTAX.id,
            customName = "Btax 010"
        )
        val dieselWithCar = dieselUnit.copy(attachedCarIds = listOf(extraCar.id))

        val dieselOnlyDriver = TrainDriver(
            id = "drv_diesel",
            name = "Petr Dvořák",
            licenseNumber = "CZ/DU-01",
            experienceRounds = 15,
            qualifiedTractions = setOf(TractionType.DIESEL),
            hasEtcsQualification = false
        )
        val electricEtcsDriver = TrainDriver(
            id = "drv_elec_etcs",
            name = "Jana Svobodová",
            licenseNumber = "CZ/DU-02",
            experienceRounds = 6,
            qualifiedTractions = setOf(TractionType.ELECTRIC),
            hasEtcsQualification = true
        )
        val vlakvedouci = TrainConductor(
            id = "cond_v1",
            name = "Karel Novotný",
            role = ConductorRole.VLAKVEDOUCI,
            salaryPerRound = 35_000L
        )
        val pruvodci = TrainConductor(
            id = "cond_p1",
            name = "Lucie Králová",
            role = ConductorRole.PRUVODCI,
            salaryPerRound = 28_000L
        )

        val state = GameState(
            currentRound = 3,
            ownedTrains = listOf(electricUnit, dieselWithCar, extraCar),
            drivers = listOf(dieselOnlyDriver, electricEtcsDriver),
            conductors = listOf(vlakvedouci, pruvodci),
            activeContracts = listOf(
                ActiveContract(
                    routeId = corridorRoute.id,
                    assignedTrainUnitIds = listOf(electricUnit.id),
                    contractRoundsLeft = 4,
                    contractedSubsidyPerVlKm = 120.0
                ),
                ActiveContract(
                    routeId = regionalRoute.id,
                    assignedTrainUnitIds = listOf(dieselWithCar.id),
                    contractRoundsLeft = 4,
                    contractedSubsidyPerVlKm = 85.0
                )
            )
        )

        val dispatched = CrewDispatchEngine.autoAssignCrews(state)
        val assignedEtcs = dispatched.drivers.find { it.id == electricEtcsDriver.id }
        val assignedDiesel = dispatched.drivers.find { it.id == dieselOnlyDriver.id }

        assertEquals(electricUnit.id, assignedEtcs?.assignedTrainUnitId)
        assertEquals(dieselWithCar.id, assignedDiesel?.assignedTrainUnitId)
        assertTrue(dispatched.summary.isAllRoutesOperational)
        assertEquals(0, dispatched.summary.missingEtcsQualificationCount)
        assertEquals(0, dispatched.summary.missingElectricQualificationCount)

        // Both active contracts get conductors: 3-car RegioPanter gets Vlakvedoucí + bonus Průvodčí or 2-car 810+Btax gets Vlakvedoucí
        val assignedVlak = dispatched.conductors.find { it.id == vlakvedouci.id }
        assertNotNull(assignedVlak?.assignedRouteId)
    }

    @Test
    fun `viewmodel supports bulk hiring, driver upskilling, firing to zero, and experience growth per round`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as Application)

        // Setup round 1 state with 1 active route & 1 electric ETCS train
        val field = vm.javaClass.getDeclaredField("_gameState")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val flow = field.get(vm) as MutableStateFlow<GameState>

        val corridorRoute = RouteCatalog.allRoutes.first { it.requiresEtcs && it.traction == TractionType.ELECTRIC }
        val carUnit = OwnedTrainUnit(
            id = "car_bmz",
            specId = TrainCatalog.SPEC_BMZ.id,
            customName = "Bmz 232"
        )
        val trainUnit = OwnedTrainUnit(
            id = "u_panter",
            specId = TrainCatalog.SPEC_640P.id,
            customName = "Panter 640",
            hasEtcs = true,
            attachedCarIds = listOf(carUnit.id)
        )
        flow.value = vm.gameState.value.copy(
            currentRound = 1,
            money = 2_000_000L,
            dieselLiters = 5_000.0,
            electricityMWh = 500.0,
            hasSafetyCertificate = true,
            hasTransportLicense = true,
            ownedTrains = listOf(trainUnit, carUnit),
            activeContracts = listOf(
                ActiveContract(
                    routeId = corridorRoute.id,
                    assignedTrainUnitIds = listOf(trainUnit.id),
                    contractRoundsLeft = 5,
                    contractedSubsidyPerVlKm = corridorRoute.subsidyPerVlKm,
                    agreedCompensationPerRound = (corridorRoute.roundVlKm * corridorRoute.subsidyPerVlKm).toLong()
                )
            )
        )

        // Coverage flags missing 1 driver and 1 vlakvedoucí before hiring
        val coverageBefore = vm.gameState.value.getFleetCrewCoverage()
        assertEquals(1, coverageBefore.missingDriversCount)
        assertEquals(1, coverageBefore.missingVlakvedouciCount)

        // Bulk hire 2 Diesel-only drivers without ETCS at 15_000 each = 30_000
        val moneyBeforeBulk = vm.gameState.value.money
        vm.hireDriver(
            DriverLicenseApplication(
                applicantName = "Tomáš Novák",
                ageOver20 = true,
                medicalCheckPassed = true,
                psychologicalExamPassed = true,
                technicalEducation = true,
                answeredQuestions = emptyMap(),
                qualifiedTractions = setOf(TractionType.DIESEL),
                hasEtcsQualification = false,
                extraNames = listOf("Eva Svobodová"),
                trainingFeePerDriver = 15_000L
            )
        )
        assertEquals(2, vm.gameState.value.drivers.size)
        assertEquals(moneyBeforeBulk - 30_000L, vm.gameState.value.money)

        // One driver is auto-assigned to u_panter and triggers electric + ETCS qualification warning
        val activeDriver = vm.gameState.value.drivers.find { it.assignedTrainUnitId == trainUnit.id }
        assertNotNull(activeDriver)
        val coverageAfterHire = vm.gameState.value.getFleetCrewCoverage()
        assertEquals(0, coverageAfterHire.missingDriversCount)
        assertEquals(1, coverageAfterHire.missingElectricQualificationCount)
        assertEquals(1, coverageAfterHire.missingEtcsQualificationCount)

        // Upskill assigned driver to ELECTRIC (+5_000) and ETCS (+8_000)
        vm.upskillDriverTraction(activeDriver!!.id, TractionType.ELECTRIC)
        vm.upskillDriverEtcs(activeDriver.id)

        val coverageAfterUpskill = vm.gameState.value.getFleetCrewCoverage()
        assertEquals(0, coverageAfterUpskill.missingElectricQualificationCount)
        assertEquals(0, coverageAfterUpskill.missingEtcsQualificationCount)

        // Bulk hire 2 Vlakvedoucí conductors
        vm.hireConductors(listOf("Jan Dvořák", "Petra Veselá"), ConductorRole.VLAKVEDOUCI)
        assertEquals(2, vm.gameState.value.conductors.size)
        assertTrue(vm.gameState.value.getFleetCrewCoverage().isAllCrewsComplete)

        // Fire the spare reserve driver (test firing down below 2 works freely)
        val reserveDriver = vm.gameState.value.drivers.first { it.assignedTrainUnitId == null }
        vm.fireDriver(reserveDriver)
        assertEquals(1, vm.gameState.value.drivers.size)

        // Execute round -> active driver and assigned vlakvedoucí gain +1 experienceRound; reserve conductor stays at 1
        vm.executeRound(allowFuelShortage = true)
        val afterRoundState = vm.gameState.value
        assertEquals(2, afterRoundState.drivers.first().experienceRounds)
        val progressedCond = afterRoundState.conductors.find { it.assignedRouteId != null }
        val reserveCond = afterRoundState.conductors.find { it.assignedRouteId == null }
        assertEquals(2, progressedCond?.experienceRounds)
        assertEquals(1, reserveCond?.experienceRounds)
    }

    @Test
    fun `repository persists driver qualifications and conductor experience with legacy defaults`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = GameRepository(context)

        val state = GameState(
            currentRound = 2,
            drivers = listOf(
                TrainDriver(
                    id = "drv_save",
                    name = "Anna Horáková",
                    licenseNumber = "CZ/DU-2026/04555",
                    experienceRounds = 14,
                    qualifiedTractions = setOf(TractionType.ELECTRIC),
                    hasEtcsQualification = false
                )
            ),
            conductors = listOf(
                TrainConductor(
                    id = "cond_save",
                    name = "Martin Pokorný",
                    role = ConductorRole.VLAKVEDOUCI,
                    salaryPerRound = 35_000L,
                    experienceRounds = 9
                )
            )
        )
        repo.saveGameState(state)
        val loaded = repo.loadGameState()
        assertNotNull(loaded)
        val loadedDriver = loaded!!.drivers.first()
        assertEquals(setOf(TractionType.ELECTRIC), loadedDriver.qualifiedTractions)
        assertFalse(loadedDriver.hasEtcsQualification)
        assertEquals(14, loadedDriver.experienceRounds)
        assertEquals(CareerTier.SENIOR, loadedDriver.careerTier)

        val loadedCond = loaded.conductors.first()
        assertEquals(9, loadedCond.experienceRounds)
        assertEquals(CareerTier.ZKUSENY, loadedCond.careerTier)
    }
}
