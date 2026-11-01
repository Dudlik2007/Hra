package com.example.dopravce.data

import android.content.Context
import android.content.SharedPreferences
import com.example.dopravce.model.*
import org.json.JSONArray
import org.json.JSONObject

class GameRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("dopravce_game_prefs", Context.MODE_PRIVATE)

    fun saveGameState(state: GameState) {
        try {
            val existing = prefs.getString("saved_state", null)
            if (!existing.isNullOrBlank()) {
                prefs.edit().putString("saved_state_backup", existing).apply()
            }

            val json = JSONObject()
            json.put("currentRound", state.currentRound)
            json.put("companyName", state.companyName)
            json.put("hasChosenInitialName", state.hasChosenInitialName)
            json.put("money", state.money)
            json.put("dieselLiters", state.dieselLiters.coerceAtLeast(0.0))
            json.put("electricityMWh", state.electricityMWh.coerceAtLeast(0.0))
            json.put("coffeeBags", state.coffeeBags.coerceAtLeast(0))
            json.put("reputation", state.reputation.coerceIn(0, 100))
            json.put("passengerSatisfaction", state.passengerSatisfaction.coerceIn(0, 100))
            json.put("hasSafetyCertificate", state.hasSafetyCertificate)
            json.put("hasTransportLicense", state.hasTransportLicense)
            json.put("currentDialogNodeId", state.currentDialogNodeId)
            json.put("isGameOver", state.isGameOver)
            json.put("gameOverTitle", state.gameOverTitle ?: "")
            json.put("gameOverMessage", state.gameOverMessage ?: "")
            json.put("maxRounds", state.maxRounds)
            json.put("isEndlessMode", state.isEndlessMode)
            json.put("gameModeRounds", state.gameModeRounds)
            json.put("totalPassengersAllTime", state.totalPassengersAllTime.coerceAtLeast(0L))
            json.put("hasSeenTutorial", state.hasSeenTutorial)
            json.put("unlockedAchievementIds", JSONArray(state.unlockedAchievementIds.toList()))
            json.put("hasBought810", state.hasBought810)
            json.put("hasBoughtElectricTrain", state.hasBoughtElectricTrain)
            json.put("lastEventOutcome", state.lastEventOutcome ?: JSONObject.NULL)
            json.put("fuelPrices", JSONObject().apply {
                put("dieselPerLiter", state.fuelPrices.dieselPerLiter)
                put("electricityPerMWh", state.fuelPrices.electricityPerMWh)
                put("szTrackFeePerVlKm", state.fuelPrices.szTrackFeePerVlKm)
            })
            state.currentActiveEvent?.let { event ->
                json.put("currentActiveEvent", JSONObject().apply {
                    put("id", event.id)
                    put("title", event.title)
                    put("situation", event.situation)
                    put("location", event.location)
                    put("affectedRouteId", event.affectedRouteId ?: JSONObject.NULL)
                    put("severity", event.severity.name)
                    put("options", JSONArray().apply {
                        event.options.forEach { option ->
                            put(JSONObject().apply {
                                put("optionTitle", option.optionTitle)
                                put("description", option.description)
                                put("moneyChange", option.moneyChange)
                                put("reputationChange", option.reputationChange)
                                put("satisfactionChange", option.satisfactionChange)
                                put("resultStoryText", option.resultStoryText)
                            })
                        }
                    })
                })
            } ?: json.put("currentActiveEvent", JSONObject.NULL)
            json.put("lastSavedTimestamp", System.currentTimeMillis())

            // Owned trains
            val trainsArray = JSONArray()
            state.ownedTrains.forEach { t ->
                val o = JSONObject()
                o.put("id", t.id)
                o.put("specId", t.specId)
                o.put("customName", t.customName)
                o.put("conditionPercent", t.conditionPercent.coerceIn(0, 100))
                o.put("assignedRouteId", t.assignedRouteId ?: "")
                o.put("totalKilometers", t.totalKilometers.coerceAtLeast(0L))
                o.put("hasEtcs", t.hasEtcs)
                o.put("hasWifi", t.hasWifi)
                val carsArr = JSONArray()
                t.attachedCarIds.forEach { carsArr.put(it) }
                o.put("attachedCarIds", carsArr)
                trainsArray.put(o)
            }
            json.put("ownedTrains", trainsArray)

            // Active contracts (with multiple vehicle support)
            val contractsArray = JSONArray()
            state.activeContracts.forEach { c ->
                val o = JSONObject()
                o.put("routeId", c.routeId)
                val unitsArr = JSONArray()
                c.assignedTrainUnitIds.forEach { unitsArr.put(it) }
                o.put("assignedTrainUnitIds", unitsArr)
                val condArr = JSONArray()
                c.assignedConductorIds.forEach { condArr.put(it) }
                o.put("assignedConductorIds", condArr)
                o.put("contractRoundsLeft", c.contractRoundsLeft)
                o.put("contractedSubsidyPerVlKm", c.contractedSubsidyPerVlKm)
                o.put("qualityBonusPercent", c.qualityBonusPercent)
                o.put("penaltyDeduction", c.penaltyDeduction)
                contractsArray.put(o)
            }
            json.put("activeContracts", contractsArray)

            // Drivers (Lokomotivní čety)
            val driversArray = JSONArray()
            state.drivers.forEach { d ->
                val o = JSONObject()
                o.put("id", d.id)
                o.put("name", d.name)
                o.put("licenseNumber", d.licenseNumber)
                o.put("salaryPerRound", d.salaryPerRound)
                o.put("assignedTrainUnitId", d.assignedTrainUnitId ?: "")
                o.put("experienceRounds", d.experienceRounds)
                driversArray.put(o)
            }
            json.put("drivers", driversArray)

            // Conductors (Vlakové čety)
            val conductorsArray = JSONArray()
            state.conductors.forEach { c ->
                val o = JSONObject()
                o.put("id", c.id)
                o.put("name", c.name)
                o.put("role", c.role.name)
                o.put("salaryPerRound", c.salaryPerRound)
                o.put("assignedRouteId", c.assignedRouteId ?: "")
                conductorsArray.put(o)
            }
            json.put("conductors", conductorsArray)

            // Active services
            val servicesArray = JSONArray()
            state.activeServices.forEach { s ->
                val o = JSONObject()
                o.put("typeName", s.type.name)
                o.put("isPermanent", s.isPermanent)
                o.put("roundsRemaining", s.roundsRemaining)
                servicesArray.put(o)
            }
            json.put("activeServices", servicesArray)

            // Active loans
            val loansArray = JSONArray()
            state.activeLoans.forEach { l ->
                val o = JSONObject()
                o.put("id", l.id)
                o.put("principal", l.principal)
                o.put("roundRepayment", l.roundRepayment)
                o.put("roundsRemaining", l.roundsRemaining)
                o.put("name", l.name)
                o.put("initialRounds", l.initialRounds)
                o.put("remainingPrincipal", l.remainingPrincipal)
                loansArray.put(o)
            }
            json.put("activeLoans", loansArray)

            // Used market listings
            val usedMarketArr = JSONArray()
            state.usedMarketListings.forEach { u ->
                val o = JSONObject()
                o.put("id", u.id)
                o.put("specId", u.specId)
                o.put("customName", u.customName)
                o.put("conditionPercent", u.conditionPercent)
                o.put("purchasePrice", u.purchasePrice)
                o.put("mileageKm", u.mileageKm)
                o.put("hasEtcs", u.hasEtcs)
                o.put("hasWifi", u.hasWifi)
                o.put("sellerNote", u.sellerNote)
                usedMarketArr.put(o)
            }
            json.put("usedMarketListings", usedMarketArr)

            // Last round summary if exists
            state.lastRoundSummary?.let { s ->
                val sum = JSONObject()
                sum.put("roundNumber", s.roundNumber)
                sum.put("ticketRevenue", s.ticketRevenue)
                sum.put("subsidyRevenue", s.subsidyRevenue)
                sum.put("fuelCost", s.fuelCost)
                sum.put("szTrackCost", s.szTrackCost)
                sum.put("maintenanceCost", s.maintenanceCost)
                sum.put("personnelCost", s.personnelCost)
                sum.put("loanRepayments", s.loanRepayments)
                sum.put("penalties", s.penalties)
                sum.put("qualityBonuses", s.qualityBonuses)
                sum.put("netProfit", s.netProfit)
                sum.put("passengersCarried", s.passengersCarried)
                sum.put("punctualityPercent", s.punctualityPercent)
                sum.put("summaryNarrative", s.summaryNarrative)
                sum.put("dieselConsumedLiters", s.dieselConsumedLiters)
                sum.put("electricityConsumedMWh", s.electricityConsumedMWh)
                sum.put("groundedRoutesCount", s.groundedRoutesCount)
                sum.put("breakdownsCount", s.breakdownsCount)
                json.put("lastRoundSummary", sum)
            }

            prefs.edit().putString("saved_state", json.toString()).apply()
        } catch (_: Exception) {
            // Safe fallback to prevent crash on serialization
        }
    }

    fun clearGameState() {
        prefs.edit()
            .remove("saved_state")
            .remove("saved_state_backup")
            .remove("saved_state_corrupted")
            .remove("saved_state_pre_restore")
            .apply()
    }

    fun getShowMainMenuOnStart(): Boolean {
        return prefs.getBoolean("show_main_menu_on_start", true)
    }

    fun setShowMainMenuOnStart(enabled: Boolean) {
        prefs.edit().putBoolean("show_main_menu_on_start", enabled).apply()
    }

    fun hasSavedGame(): Boolean {
        val primary = prefs.getString("saved_state", null)
        if (!primary.isNullOrBlank()) {
            if (parseGameStateJson(primary) != null) return true
        }
        val backup = prefs.getString("saved_state_backup", null)
        if (!backup.isNullOrBlank()) {
            if (parseGameStateJson(backup) != null) return true
        }
        return false
    }

    fun hasPrimarySave(): Boolean {
        val primary = prefs.getString("saved_state", null) ?: return false
        return parseGameStateJson(primary) != null
    }

    fun loadPrimaryGameState(): GameState? {
        val primary = prefs.getString("saved_state", null) ?: return null
        return parseGameStateJson(primary)
    }

    fun hasBackupSave(): Boolean {
        val backup = prefs.getString("saved_state_backup", null) ?: return false
        return parseGameStateJson(backup) != null
    }

    fun loadBackupGameState(): GameState? {
        val backup = prefs.getString("saved_state_backup", null) ?: return null
        return parseGameStateJson(backup)
    }

    /**
     * Bezpečné obnovení ze zálohy:
     * 1. Předem ověří JSON zálohy a schopnost parsování do validního GameState.
     * 2. Nikdy nepřepisuje primární pozici neověřenými daty.
     * 3. Uchová předchozí primární stav v "saved_state_pre_restore" pro možnost záchrany.
     */
    fun restoreBackupSafely(): Boolean {
        val backupStr = prefs.getString("saved_state_backup", null) ?: return false
        val parsedBackup = parseGameStateJson(backupStr) ?: return false

        val currentPrimary = prefs.getString("saved_state", null)
        val editor = prefs.edit()
        if (!currentPrimary.isNullOrBlank()) {
            editor.putString("saved_state_pre_restore", currentPrimary)
        }
        editor.putString("saved_state", backupStr)
        editor.apply()
        return true
    }

    fun loadGameState(): GameState? {
        val primary = prefs.getString("saved_state", null)
        if (primary != null) {
            val parsed = parseGameStateJson(primary)
            if (parsed != null) return parsed
            // Preserve corrupted string in a dedicated key for forensic recovery
            prefs.edit().putString("saved_state_corrupted", primary).apply()
        }

        // Attempt recovery from backup if primary was corrupt or missing
        val backup = prefs.getString("saved_state_backup", null)
        if (backup != null) {
            val parsedBackup = parseGameStateJson(backup)
            if (parsedBackup != null) return parsedBackup
        }

        return null
    }

    private fun parseGameStateJson(str: String): GameState? {
        return try {
            val json = JSONObject(str)

            val trains = mutableListOf<OwnedTrainUnit>()
            val tArr = json.optJSONArray("ownedTrains")
            if (tArr != null) {
                for (i in 0 until tArr.length()) {
                    val o = tArr.optJSONObject(i) ?: continue
                    val carIds = mutableListOf<String>()
                    val carsArr = o.optJSONArray("attachedCarIds")
                    if (carsArr != null) {
                        for (j in 0 until carsArr.length()) {
                            carIds.add(carsArr.optString(j))
                        }
                    }
                    val specId = o.optString("specId", TrainCatalog.SPEC_810.id)
                    val spec = TrainCatalog.getById(specId)
                    trains.add(
                        OwnedTrainUnit(
                            id = o.optString("id", java.util.UUID.randomUUID().toString()),
                            specId = specId,
                            customName = o.optString("customName", spec.modelName),
                            conditionPercent = o.optInt("conditionPercent", 100).coerceIn(0, 100),
                            assignedRouteId = o.optString("assignedRouteId").takeIf { it.isNotEmpty() },
                            totalKilometers = o.optLong("totalKilometers", 0L).coerceAtLeast(0L),
                            attachedCarIds = carIds,
                            hasEtcs = o.optBoolean("hasEtcs", spec.hasEtcsDefault),
                            hasWifi = o.optBoolean("hasWifi", false)
                        )
                    )
                }
            }

            val contracts = mutableListOf<ActiveContract>()
            val cArr = json.optJSONArray("activeContracts")
            if (cArr != null) {
                for (i in 0 until cArr.length()) {
                    val o = cArr.getJSONObject(i)
                    val unitIds = mutableListOf<String>()
                    val uArr = o.optJSONArray("assignedTrainUnitIds")
                    if (uArr != null) {
                        for (j in 0 until uArr.length()) {
                            unitIds.add(uArr.getString(j))
                        }
                    } else {
                        val single = o.optString("assignedTrainUnitId")
                        if (single.isNotEmpty()) unitIds.add(single)
                    }

                    val condIds = mutableListOf<String>()
                    val cdArr = o.optJSONArray("assignedConductorIds")
                    if (cdArr != null) {
                        for (j in 0 until cdArr.length()) {
                            condIds.add(cdArr.getString(j))
                        }
                    }

                    contracts.add(
                        ActiveContract(
                            routeId = o.optString("routeId", RouteCatalog.ROUTE_STARTER.id),
                            assignedTrainUnitIds = unitIds,
                            contractRoundsLeft = o.optInt("contractRoundsLeft", 5),
                            contractedSubsidyPerVlKm = o.optDouble("contractedSubsidyPerVlKm", 85.0),
                            qualityBonusPercent = o.optInt("qualityBonusPercent", 0),
                            penaltyDeduction = o.optLong("penaltyDeduction", 0L),
                            assignedConductorIds = condIds
                        )
                    )
                }
            }

            val drivers = mutableListOf<TrainDriver>()
            val drvArr = json.optJSONArray("drivers")
            if (drvArr != null) {
                for (i in 0 until drvArr.length()) {
                    val o = drvArr.getJSONObject(i)
                    drivers.add(
                        TrainDriver(
                            id = o.optString("id", java.util.UUID.randomUUID().toString()),
                            name = o.optString("name", "Strojvedoucí"),
                            licenseNumber = o.optString("licenseNumber", "CZ-000000"),
                            salaryPerRound = o.optLong("salaryPerRound", 38_000L),
                            assignedTrainUnitId = o.optString("assignedTrainUnitId").takeIf { it.isNotEmpty() },
                            experienceRounds = o.optInt("experienceRounds", 1)
                        )
                    )
                }
            }

            val conductors = mutableListOf<TrainConductor>()
            val condArr = json.optJSONArray("conductors")
            if (condArr != null) {
                for (i in 0 until condArr.length()) {
                    val o = condArr.getJSONObject(i)
                    val role = try { ConductorRole.valueOf(o.optString("role")) } catch (e: Exception) { ConductorRole.PRUVODCI }
                    conductors.add(
                        TrainConductor(
                            id = o.optString("id", java.util.UUID.randomUUID().toString()),
                            name = o.optString("name", "Průvodčí"),
                            role = role,
                            salaryPerRound = o.optLong("salaryPerRound", 28_000L),
                            assignedRouteId = o.optString("assignedRouteId").takeIf { it.isNotEmpty() }
                        )
                    )
                }
            }

            val services = mutableListOf<ActiveService>()
            val sArr = json.optJSONArray("activeServices")
            if (sArr != null) {
                for (i in 0 until sArr.length()) {
                    val o = sArr.getJSONObject(i)
                    val tName = o.optString("typeName")
                    val type = try {
                        ComplementaryServiceType.valueOf(tName)
                    } catch (e: Exception) {
                        null
                    }
                    if (type != null) {
                        services.add(
                            ActiveService(
                                type = type,
                                isPermanent = o.optBoolean("isPermanent", false),
                                roundsRemaining = o.optInt("roundsRemaining", 1)
                            )
                        )
                    }
                }
            }

            val loans = mutableListOf<BankLoan>()
            val lArr = json.optJSONArray("activeLoans")
            if (lArr != null) {
                for (i in 0 until lArr.length()) {
                    val o = lArr.getJSONObject(i)
                    val principal = o.optLong("principal", 0L)
                    val roundRepayment = o.optLong("roundRepayment", 0L)
                    val roundsRemaining = o.optInt("roundsRemaining", 0)
                    val name = o.optString("name", "Bankovní úvěr")
                    val id = o.optString("id", java.util.UUID.randomUUID().toString())

                    // Validace konzistence: neplatné nebo již ukončené úvěry přeskočíme
                    if (principal <= 0L || roundRepayment <= 0L || roundsRemaining <= 0) {
                        continue
                    }

                    val initialRounds = if (o.has("initialRounds")) {
                        o.optInt("initialRounds", roundsRemaining.coerceAtLeast(10))
                    } else {
                        // Deterministické migrační pravidlo pro staré uložené pozice
                        roundsRemaining.coerceAtLeast(10)
                    }

                    val safeInitialRounds = initialRounds.coerceAtLeast(1)

                    val remainingPrincipal = if (o.has("remainingPrincipal")) {
                        o.optLong("remainingPrincipal", principal).coerceIn(0L, principal)
                    } else {
                        // Deterministická migrace pro staré uložené hry
                        val elapsedRounds = (safeInitialRounds - roundsRemaining).coerceAtLeast(0)
                        val nominalAmort = principal / safeInitialRounds
                        val calculatedRemaining = principal - (elapsedRounds.toLong() * nominalAmort)
                        calculatedRemaining.coerceIn(0L, principal)
                    }

                    if (remainingPrincipal > 0L) {
                        loans.add(
                            BankLoan(
                                id = id,
                                principal = principal,
                                roundRepayment = roundRepayment,
                                roundsRemaining = roundsRemaining,
                                name = name,
                                initialRounds = safeInitialRounds,
                                remainingPrincipal = remainingPrincipal
                            )
                        )
                    }
                }
            }

            val usedListings = mutableListOf<UsedTrainListing>()
            val uMArr = json.optJSONArray("usedMarketListings")
            if (uMArr != null) {
                for (i in 0 until uMArr.length()) {
                    val o = uMArr.getJSONObject(i)
                    usedListings.add(
                        UsedTrainListing(
                            id = o.optString("id", java.util.UUID.randomUUID().toString()),
                            specId = o.optString("specId", TrainCatalog.SPEC_810.id),
                            customName = o.optString("customName", "Bazarové vozidlo"),
                            conditionPercent = o.optInt("conditionPercent", 65),
                            purchasePrice = o.optLong("purchasePrice", 200_000L),
                            mileageKm = o.optLong("mileageKm", 400_000L),
                            hasEtcs = o.optBoolean("hasEtcs", false),
                            hasWifi = o.optBoolean("hasWifi", false),
                            sellerNote = o.optString("sellerNote", "")
                        )
                    )
                }
            }

            var summary: RoundSummary? = null
            val sumObj = json.optJSONObject("lastRoundSummary")
            if (sumObj != null) {
                summary = RoundSummary(
                    roundNumber = sumObj.optInt("roundNumber", 0),
                    ticketRevenue = sumObj.optLong("ticketRevenue", 0L),
                    subsidyRevenue = sumObj.optLong("subsidyRevenue", 0L),
                    fuelCost = sumObj.optLong("fuelCost", 0L),
                    szTrackCost = sumObj.optLong("szTrackCost", 0L),
                    maintenanceCost = sumObj.optLong("maintenanceCost", 0L),
                    personnelCost = sumObj.optLong("personnelCost", 0L),
                    loanRepayments = sumObj.optLong("loanRepayments", 0L),
                    penalties = sumObj.optLong("penalties", 0L),
                    qualityBonuses = sumObj.optLong("qualityBonuses", 0L),
                    netProfit = sumObj.optLong("netProfit", 0L),
                    passengersCarried = sumObj.optInt("passengersCarried", 0),
                    punctualityPercent = sumObj.optInt("punctualityPercent", 100),
                    summaryNarrative = sumObj.optString("summaryNarrative", ""),
                    dieselConsumedLiters = sumObj.optDouble("dieselConsumedLiters", 0.0),
                    electricityConsumedMWh = sumObj.optDouble("electricityConsumedMWh", 0.0),
                    groundedRoutesCount = sumObj.optInt("groundedRoutesCount", 0),
                    breakdownsCount = sumObj.optInt("breakdownsCount", 0)
                )
            }

            val unlockedAchievementIds = mutableSetOf<String>()
            json.optJSONArray("unlockedAchievementIds")?.let { arr ->
                for (i in 0 until arr.length()) unlockedAchievementIds.add(arr.getString(i))
            }

            val fuelPricesJson = json.optJSONObject("fuelPrices")
            val fuelPrices = FuelPrices(
                dieselPerLiter = fuelPricesJson?.optDouble("dieselPerLiter", 38.5) ?: 38.5,
                electricityPerMWh = fuelPricesJson?.optDouble("electricityPerMWh", 4200.0) ?: 4200.0,
                szTrackFeePerVlKm = fuelPricesJson?.optDouble("szTrackFeePerVlKm", 22.0) ?: 22.0
            )

            val activeEventJson = json.optJSONObject("currentActiveEvent")
            val activeEvent = if (activeEventJson != null) {
                val options = mutableListOf<EventOption>()
                activeEventJson.optJSONArray("options")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val option = arr.getJSONObject(i)
                        options.add(EventOption(
                            optionTitle = option.optString("optionTitle"),
                            description = option.optString("description"),
                            moneyChange = option.optLong("moneyChange", 0L),
                            reputationChange = option.optInt("reputationChange", 0),
                            satisfactionChange = option.optInt("satisfactionChange", 0),
                            resultStoryText = option.optString("resultStoryText")
                        ))
                    }
                }
                val severity = try {
                    EventSeverity.valueOf(activeEventJson.optString("severity", EventSeverity.WARNING.name))
                } catch (_: IllegalArgumentException) { EventSeverity.WARNING }
                GameEvent(
                    id = activeEventJson.optString("id"),
                    title = activeEventJson.optString("title"),
                    situation = activeEventJson.optString("situation"),
                    location = activeEventJson.optString("location"),
                    affectedRouteId = activeEventJson.optString("affectedRouteId").takeIf { it.isNotEmpty() && it != "null" },
                    severity = severity,
                    options = options
                )
            } else null

            GameState(
                currentRound = json.optInt("currentRound", 0),
                companyName = json.optString("companyName", "RegioBohemia s.r.o."),
                hasChosenInitialName = json.optBoolean("hasChosenInitialName", false),
                money = json.optLong("money", 1_500_000L),
                dieselLiters = json.optDouble("dieselLiters", 0.0),
                electricityMWh = json.optDouble("electricityMWh", 0.0),
                coffeeBags = json.optInt("coffeeBags", 5),
                reputation = json.optInt("reputation", 60),
                passengerSatisfaction = json.optInt("passengerSatisfaction", 75),
                hasSafetyCertificate = json.optBoolean("hasSafetyCertificate", false),
                hasTransportLicense = json.optBoolean("hasTransportLicense", false),
                ownedTrains = trains,
                activeContracts = contracts,
                drivers = drivers,
                conductors = conductors,
                usedMarketListings = usedListings,
                activeServices = services,
                activeLoans = loans,
                currentDialogNodeId = json.optString("currentDialogNodeId", "entry"),
                lastRoundSummary = summary,
                isGameOver = json.optBoolean("isGameOver", false),
                gameOverTitle = json.optString("gameOverTitle").takeIf { it.isNotEmpty() },
                gameOverMessage = json.optString("gameOverMessage").takeIf { it.isNotEmpty() },
                maxRounds = json.optInt("maxRounds", 25),
                isEndlessMode = json.optBoolean("isEndlessMode", false),
                gameModeRounds = json.optInt("gameModeRounds", 25),
                totalPassengersAllTime = json.optLong("totalPassengersAllTime", 0L),
                hasSeenTutorial = json.optBoolean("hasSeenTutorial", false),
                unlockedAchievementIds = unlockedAchievementIds,
                hasBought810 = json.optBoolean("hasBought810", false),
                hasBoughtElectricTrain = json.optBoolean("hasBoughtElectricTrain", false),
                currentActiveEvent = activeEvent,
                lastEventOutcome = json.optString("lastEventOutcome").takeIf { it.isNotEmpty() && it != "null" },
                fuelPrices = fuelPrices,
                lastSavedTimestamp = json.optLong("lastSavedTimestamp", System.currentTimeMillis())
            )
        } catch (e: Exception) {
            null
        }
    }

    fun clearSavedGame() {
        clearGameState()
    }

    fun saveHallOfFameRecord(record: HallOfFameRecord) {
        val existing = getHallOfFameRecords().toMutableList()
        existing.removeAll { it.id == record.id }
        existing.add(0, record)
        val sorted = existing.sortedByDescending { it.totalScore }.take(20)

        val arr = JSONArray()
        sorted.forEach { r ->
            val o = JSONObject()
            o.put("id", r.id)
            o.put("companyName", r.companyName)
            o.put("roundsCompleted", r.roundsCompleted)
            o.put("isEndless", r.isEndless)
            o.put("finalWealth", r.finalWealth)
            o.put("fleetSize", r.fleetSize)
            o.put("routesCount", r.routesCount)
            o.put("totalScore", r.totalScore)
            o.put("achievedAtTimestamp", r.achievedAtTimestamp)
            arr.put(o)
        }
        prefs.edit().putString("hall_of_fame", arr.toString()).apply()
    }

    fun getHallOfFameRecords(): List<HallOfFameRecord> {
        val str = prefs.getString("hall_of_fame", null) ?: return emptyList()
        return try {
            val arr = JSONArray(str)
            val list = mutableListOf<HallOfFameRecord>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                list.add(
                    HallOfFameRecord(
                        id = o.optString("id", java.util.UUID.randomUUID().toString()),
                        companyName = o.optString("companyName", "Neznámý dopravce"),
                        roundsCompleted = o.optInt("roundsCompleted", 0),
                        isEndless = o.optBoolean("isEndless", false),
                        finalWealth = o.optLong("finalWealth", 0L),
                        fleetSize = o.optInt("fleetSize", 0),
                        routesCount = o.optInt("routesCount", 1),
                        totalScore = o.optLong("totalScore", 0L),
                        achievedAtTimestamp = o.optLong("achievedAtTimestamp", System.currentTimeMillis())
                    )
                )
            }
            list.sortedByDescending { it.totalScore }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
