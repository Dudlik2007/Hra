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
                    put("category", event.category.name)
                    put("minRound", event.minRound)
                    put("cooldownRounds", event.cooldownRounds)
                    put("probabilityWeight", event.probabilityWeight)
                    put("requiredTraction", event.requiredTraction?.name ?: JSONObject.NULL)
                    put("options", JSONArray().apply {
                        event.options.forEach { option ->
                            put(JSONObject().apply {
                                put("optionTitle", option.optionTitle)
                                put("description", option.description)
                                put("moneyChange", option.moneyChange)
                                put("reputationChange", option.reputationChange)
                                put("satisfactionChange", option.satisfactionChange)
                                put("resultStoryText", option.resultStoryText)
                                put("minigameType", option.minigameType?.name ?: JSONObject.NULL)
                                option.failureOutcome?.let { fail ->
                                    put("failureOutcome", JSONObject().apply {
                                        put("moneyChange", fail.moneyChange)
                                        put("reputationChange", fail.reputationChange)
                                        put("satisfactionChange", fail.satisfactionChange)
                                        put("resultStoryText", fail.resultStoryText)
                                    })
                                } ?: put("failureOutcome", JSONObject.NULL)
                            })
                        }
                    })
                })
            } ?: json.put("currentActiveEvent", JSONObject.NULL)

            // Event cooldowns & adaptive cadence counter
            val cooldownsJson = JSONObject()
            state.eventCooldowns.forEach { (k, v) ->
                cooldownsJson.put(k, v)
            }
            json.put("eventCooldowns", cooldownsJson)
            json.put("roundsSinceLastEvent", state.roundsSinceLastEvent.coerceAtLeast(0))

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

            // Active contracts (with multiple vehicle support and tender details)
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
                o.put("contractId", c.contractId)
                o.put("tenderId", c.tenderId ?: "")
                o.put("winningCarrierId", c.winningCarrierId)
                o.put("contractRoundsTotal", c.contractRoundsTotal)
                o.put("agreedCompensationPerRound", c.agreedCompensationPerRound)
                o.put("agreedTicketPrice", c.agreedTicketPrice)
                o.put("isCommercial", c.isCommercial)
                o.put("commercialNodeIds", JSONArray(c.commercialNodeIds))
                o.put("proposedVehicleNames", JSONArray(c.proposedVehicleNames))
                c.requirements?.let { r ->
                    o.put("requirements", JSONObject().apply {
                        put("dailyTrainPairs", r.dailyTrainPairs)
                        put("requiredCapacityPerTrain", r.requiredCapacityPerTrain)
                        put("contractRounds", r.contractRounds)
                        put("requiresNewVehicles", r.requiresNewVehicles)
                        put("requiredTraction", r.requiredTraction.name)
                        put("requiresEtcs", r.requiresEtcs)
                        put("requiresLowFloor", r.requiresLowFloor)
                        put("minRequiredPunctualityPercent", r.minRequiredPunctualityPercent)
                    })
                }
                c.marketConditions?.let { mc ->
                    o.put("marketConditions", JSONObject().apply {
                        put("minOccupancyPercent", mc.minOccupancyPercent)
                        put("maxOccupancyPercent", mc.maxOccupancyPercent)
                        put("basePunctualityPercent", mc.basePunctualityPercent)
                        put("randomSeed", mc.randomSeed)
                    })
                }
                contractsArray.put(o)
            }
            json.put("activeContracts", contractsArray)

            // Custom commercial routes
            val commercialRoutesArray = JSONArray()
            state.customCommercialRoutes.forEach { r ->
                val o = JSONObject()
                o.put("id", r.id)
                o.put("code", r.code)
                o.put("category", r.category.name)
                o.put("name", r.name)
                o.put("fromStation", r.fromStation)
                o.put("toStation", r.toStation)
                o.put("distanceKm", r.distanceKm)
                o.put("dailyTrips", r.dailyTrips)
                o.put("traction", r.traction.name)
                o.put("avgPassengerDemand", r.avgPassengerDemand)
                o.put("requiredCapacity", r.requiredCapacity)
                o.put("requiresLowFloor", r.requiresLowFloor)
                o.put("requiresEtcs", r.requiresEtcs)
                o.put("trackRentalCost", r.trackRentalCost)
                o.put("subsidyPerVlKm", r.subsidyPerVlKm)
                o.put("ticketPrice", r.ticketPrice)
                o.put("description", r.description)
                o.put("difficulty", r.difficulty)
                o.put("availableFromRound", r.availableFromRound)
                commercialRoutesArray.put(o)
            }
            json.put("customCommercialRoutes", commercialRoutesArray)

            // Available tenders
            val tendersArray = JSONArray()
            state.availableTenders.forEach { t ->
                val o = JSONObject()
                o.put("id", t.id)
                o.put("routeId", t.routeId)
                o.put("authorityName", t.authorityName)
                o.put("tariffYear", t.tariffYear)
                o.put("status", t.status.name)
                o.put("roundAnnounced", t.roundAnnounced)
                o.put("roundDeadline", t.roundDeadline)
                o.put("winningBidId", t.winningBidId ?: "")
                // requirements
                val req = JSONObject()
                req.put("dailyTrainPairs", t.requirements.dailyTrainPairs)
                req.put("requiredCapacityPerTrain", t.requirements.requiredCapacityPerTrain)
                req.put("contractRounds", t.requirements.contractRounds)
                req.put("requiresNewVehicles", t.requirements.requiresNewVehicles)
                req.put("requiredTraction", t.requirements.requiredTraction.name)
                req.put("requiresEtcs", t.requirements.requiresEtcs)
                req.put("requiresLowFloor", t.requirements.requiresLowFloor)
                req.put("minRequiredPunctualityPercent", t.requirements.minRequiredPunctualityPercent)
                o.put("requirements", req)
                // market conditions
                val mc = JSONObject()
                mc.put("minOccupancyPercent", t.marketConditions.minOccupancyPercent)
                mc.put("maxOccupancyPercent", t.marketConditions.maxOccupancyPercent)
                mc.put("basePunctualityPercent", t.marketConditions.basePunctualityPercent)
                mc.put("randomSeed", t.marketConditions.randomSeed)
                o.put("marketConditions", mc)
                tendersArray.put(o)
            }
            json.put("availableTenders", tendersArray)

            // Submitted bids
            val bidsArray = JSONArray()
            state.submittedBids.forEach { b ->
                val o = JSONObject()
                o.put("id", b.id)
                o.put("tenderId", b.tenderId)
                o.put("carrierId", b.carrierId)
                o.put("carrierName", b.carrierName)
                o.put("requestedCompensationPerRound", b.requestedCompensationPerRound)
                o.put("requestedCompensationPerVlKm", b.requestedCompensationPerVlKm)
                o.put("ticketPrice", b.ticketPrice)
                o.put("plannedTrainSetsCount", b.plannedTrainSetsCount)
                o.put("carsPerSet", b.carsPerSet)
                o.put("roundSubmitted", b.roundSubmitted)
                o.put("isPlayerBid", b.isPlayerBid)
                o.put("proposedVehicleSpecIds", JSONArray(b.proposedVehicleSpecIds))
                o.put("proposedVehicleNames", JSONArray(b.proposedVehicleNames))
                val consistsArr = JSONArray()
                b.proposedConsists.forEach { setIds ->
                    consistsArr.put(JSONArray(setIds))
                }
                o.put("proposedConsists", consistsArr)
                bidsArray.put(o)
            }
            json.put("submittedBids", bidsArray)

            // Competitor contracts
            val competitorContractsArray = JSONArray()
            state.competitorContracts.forEach { cc ->
                val o = JSONObject()
                o.put("id", cc.id)
                o.put("routeId", cc.routeId)
                o.put("carrierId", cc.carrierId)
                o.put("carrierName", cc.carrierName)
                o.put("contractRoundsLeft", cc.contractRoundsLeft)
                o.put("contractRoundsTotal", cc.contractRoundsTotal)
                o.put("agreedCompensationPerRound", cc.agreedCompensationPerRound)
                o.put("roundAwarded", cc.roundAwarded)
                competitorContractsArray.put(o)
            }
            json.put("competitorContracts", competitorContractsArray)

            // AI Carrier States
            val aiStatesArray = JSONArray()
            state.aiCarrierStates.values.forEach { ai ->
                val o = JSONObject()
                o.put("carrierId", ai.carrierId)
                o.put("cash", ai.cash)
                o.put("fleetBookValue", ai.fleetBookValue)
                o.put("debt", ai.debt)
                o.put("fleetSize", ai.fleetSize)
                o.put("committedBaseSets", ai.committedBaseSets)
                o.put("reputation", ai.reputation)
                o.put("totalPassengersCarried", ai.totalPassengersCarried)
                o.put("totalRevenue", ai.totalRevenue)
                o.put("totalCosts", ai.totalCosts)
                o.put("netProfitAllTime", ai.netProfitAllTime)
                o.put("tendersParticipated", ai.tendersParticipated)
                o.put("tendersWon", ai.tendersWon)
                o.put("tendersRejected", ai.tendersRejected)
                o.put("lossMakingContracts", ai.lossMakingContracts)
                o.put("consecutiveLossRounds", ai.consecutiveLossRounds)
                o.put("isBankrupt", ai.isBankrupt)
                aiStatesArray.put(o)
            }
            json.put("aiCarrierStates", aiStatesArray)

            // Round results history
            val resultsArray = JSONArray()
            state.roundResultsHistory.takeLast(50).forEach { r ->
                val o = JSONObject()
                o.put("contractId", r.contractId)
                o.put("routeId", r.routeId)
                o.put("roundNumber", r.roundNumber)
                o.put("plannedRuns", r.plannedRuns)
                o.put("actualRuns", r.actualRuns)
                o.put("trainKm", r.trainKm)
                o.put("actualOccupancyPercent", r.actualOccupancyPercent)
                o.put("passengersCarried", r.passengersCarried)
                o.put("punctualityPercent", r.punctualityPercent)
                o.put("actualPunctualityPercent", r.actualPunctualityPercent)
                o.put("scheduledRunsCount", r.scheduledRunsCount)
                o.put("cancelledRunsCount", r.cancelledRunsCount)
                o.put("ticketRevenue", r.ticketRevenue)
                o.put("compensationRevenue", r.compensationRevenue)
                o.put("trackInfrastructureFee", r.trackInfrastructureFee)
                o.put("szTrackCost", r.szTrackCost)
                o.put("dieselLitersConsumed", r.dieselLitersConsumed)
                o.put("electricityMWhConsumed", r.electricityMWhConsumed)
                o.put("fuelCost", r.fuelCost)
                o.put("electricityCost", r.electricityCost)
                o.put("personnelCost", r.personnelCost)
                o.put("maintenanceCost", r.maintenanceCost)
                o.put("penalties", r.penalties)
                o.put("qualityBonuses", r.qualityBonuses)
                o.put("totalOperatingCosts", r.totalOperatingCosts)
                o.put("operatingProfitLoss", r.operatingProfitLoss)
                o.put("operatingResult", r.operatingResult)
                o.put("passengerSatisfaction", r.passengerSatisfaction)
                o.put("groundedReason", r.groundedReason ?: JSONObject.NULL)
                resultsArray.put(o)
            }
            json.put("roundResultsHistory", resultsArray)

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
                val tractionsArr = JSONArray()
                d.qualifiedTractions.forEach { tractionsArr.put(it.name) }
                o.put("qualifiedTractions", tractionsArr)
                o.put("hasEtcsQualification", d.hasEtcsQualification)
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
                o.put("experienceRounds", c.experienceRounds)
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

            prefs.edit().apply {
                if (!existing.isNullOrBlank()) {
                    putString("saved_state_backup", existing)
                }
                putString("saved_state", json.toString())
            }.apply()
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

            val customCommercialRoutes = mutableListOf<RailwayRoute>()
            val commArr = json.optJSONArray("customCommercialRoutes")
            if (commArr != null) {
                for (i in 0 until commArr.length()) {
                    val o = commArr.optJSONObject(i) ?: continue
                    val cat = try {
                        RouteCategory.valueOf(o.optString("category", RouteCategory.FAST.name))
                    } catch (_: Exception) {
                        RouteCategory.FAST
                    }
                    val traction = try {
                        TractionType.valueOf(o.optString("traction", TractionType.ELECTRIC.name))
                    } catch (_: Exception) {
                        TractionType.ELECTRIC
                    }
                    customCommercialRoutes.add(
                        RailwayRoute(
                            id = o.optString("id", "comm_${i}"),
                            code = o.optString("code", "KM${i + 1}"),
                            category = cat,
                            name = o.optString("name", "Komerční linka"),
                            fromStation = o.optString("fromStation", "Praha hl.n."),
                            toStation = o.optString("toStation", "Brno hl.n."),
                            distanceKm = o.optInt("distanceKm", 80).coerceAtLeast(10),
                            dailyTrips = o.optInt("dailyTrips", 6).coerceIn(2, 20),
                            traction = traction,
                            avgPassengerDemand = o.optInt("avgPassengerDemand", 160).coerceAtLeast(40),
                            requiredCapacity = o.optInt("requiredCapacity", 120).coerceAtLeast(40),
                            requiresLowFloor = o.optBoolean("requiresLowFloor", false),
                            requiresEtcs = o.optBoolean("requiresEtcs", false),
                            trackRentalCost = o.optDouble("trackRentalCost", 0.0),
                            subsidyPerVlKm = 0.0,
                            ticketPrice = o.optDouble("ticketPrice", 100.0).coerceAtLeast(0.0),
                            description = o.optString("description", "Komerční linka bez dotací"),
                            difficulty = o.optString("difficulty", "Komerční"),
                            availableFromRound = o.optInt("availableFromRound", 1)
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

                    val routeId = o.optString("routeId", RouteCatalog.ROUTE_S11.id)
                    val route = RouteCatalog.getById(routeId, customCommercialRoutes)
                    val isCommercial = o.optBoolean("isCommercial", false) || routeId.startsWith("comm_")
                    val commercialNodeIds = mutableListOf<String>()
                    o.optJSONArray("commercialNodeIds")?.let { arr ->
                        for (j in 0 until arr.length()) {
                            val nid = arr.optString(j)
                            if (nid.isNotEmpty()) commercialNodeIds.add(nid)
                        }
                    }
                    val contractedSubsidy = if (isCommercial) 0.0 else o.optDouble("contractedSubsidyPerVlKm", 85.0)
                    val agreedComp = if (isCommercial) {
                        0L
                    } else if (o.has("agreedCompensationPerRound")) {
                        o.optLong("agreedCompensationPerRound", 120_000L)
                    } else {
                        // Deterministická migrace pro stará uložení
                        (contractedSubsidy * route.roundVlKm).toLong().coerceAtLeast(60_000L)
                    }
                    val agreedPrice = o.optDouble("agreedTicketPrice", route.ticketPrice)
                    val proposedNames = mutableListOf<String>()
                    o.optJSONArray("proposedVehicleNames")?.let { arr ->
                        for (j in 0 until arr.length()) proposedNames.add(arr.optString(j))
                    }
                    val reqObj = o.optJSONObject("requirements")
                    val contractReq = reqObj?.let {
                        com.example.dopravce.model.route.TenderRequirements(
                            dailyTrainPairs = it.optInt("dailyTrainPairs", (route.dailyTrips / 2).coerceAtLeast(1)),
                            requiredCapacityPerTrain = it.optInt("requiredCapacityPerTrain", route.requiredCapacity),
                            contractRounds = it.optInt("contractRounds", 5),
                            requiresNewVehicles = it.optBoolean("requiresNewVehicles", false),
                            requiredTraction = try { TractionType.valueOf(it.optString("requiredTraction", route.traction.name)) } catch (_: Exception) { route.traction },
                            requiresEtcs = it.optBoolean("requiresEtcs", route.requiresEtcs),
                            requiresLowFloor = it.optBoolean("requiresLowFloor", route.requiresLowFloor),
                            minRequiredPunctualityPercent = it.optInt("minRequiredPunctualityPercent", 85)
                        )
                    }
                    val mcObj = o.optJSONObject("marketConditions")
                    val contractMc = mcObj?.let {
                        com.example.dopravce.model.route.TenderMarketConditions(
                            minOccupancyPercent = it.optInt("minOccupancyPercent", 30),
                            maxOccupancyPercent = it.optInt("maxOccupancyPercent", 46),
                            basePunctualityPercent = it.optInt("basePunctualityPercent", 90),
                            randomSeed = it.optInt("randomSeed", 12345)
                        )
                    }

                    contracts.add(
                        ActiveContract(
                            routeId = routeId,
                            assignedTrainUnitIds = unitIds,
                            contractRoundsLeft = o.optInt("contractRoundsLeft", 5),
                            contractedSubsidyPerVlKm = contractedSubsidy,
                            qualityBonusPercent = o.optInt("qualityBonusPercent", 0),
                            penaltyDeduction = o.optLong("penaltyDeduction", 0L),
                            assignedConductorIds = condIds,
                            contractId = o.optString("contractId", "contract_" + routeId),
                            tenderId = o.optString("tenderId").takeIf { it.isNotEmpty() },
                            winningCarrierId = o.optString("winningCarrierId", "player"),
                            contractRoundsTotal = o.optInt("contractRoundsTotal", 5),
                            agreedCompensationPerRound = agreedComp,
                            agreedTicketPrice = agreedPrice,
                            requirements = contractReq,
                            marketConditions = contractMc,
                            proposedVehicleNames = proposedNames,
                            isCommercial = isCommercial,
                            commercialNodeIds = commercialNodeIds
                        )
                    )
                }
            }

            val drivers = mutableListOf<TrainDriver>()
            val drvArr = json.optJSONArray("drivers")
            if (drvArr != null) {
                for (i in 0 until drvArr.length()) {
                    val o = drvArr.getJSONObject(i)
                    val parsedTractions = mutableSetOf<TractionType>()
                    val trArr = o.optJSONArray("qualifiedTractions")
                    if (trArr != null && trArr.length() > 0) {
                        for (j in 0 until trArr.length()) {
                            try {
                                val t = TractionType.valueOf(trArr.optString(j))
                                if (t != TractionType.NONE) parsedTractions.add(t)
                            } catch (_: Exception) {
                            }
                        }
                    }
                    if (parsedTractions.isEmpty()) {
                        parsedTractions.add(TractionType.DIESEL)
                        parsedTractions.add(TractionType.ELECTRIC)
                    }
                    drivers.add(
                        TrainDriver(
                            id = o.optString("id", java.util.UUID.randomUUID().toString()),
                            name = o.optString("name", "Strojvedoucí"),
                            licenseNumber = o.optString("licenseNumber", "CZ-000000"),
                            salaryPerRound = o.optLong("salaryPerRound", 38_000L),
                            assignedTrainUnitId = o.optString("assignedTrainUnitId").takeIf { it.isNotEmpty() },
                            experienceRounds = o.optInt("experienceRounds", 1).coerceAtLeast(1),
                            qualifiedTractions = parsedTractions,
                            hasEtcsQualification = o.optBoolean("hasEtcsQualification", true)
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
                            assignedRouteId = o.optString("assignedRouteId").takeIf { it.isNotEmpty() },
                            experienceRounds = o.optInt("experienceRounds", 1).coerceAtLeast(1)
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

            val tenders = mutableListOf<com.example.dopravce.model.route.RouteTender>()
            val tdArr = json.optJSONArray("availableTenders")
            if (tdArr != null) {
                for (i in 0 until tdArr.length()) {
                    val o = tdArr.getJSONObject(i)
                    val reqObj = o.getJSONObject("requirements")
                    val mcObj = o.getJSONObject("marketConditions")
                    val req = com.example.dopravce.model.route.TenderRequirements(
                        dailyTrainPairs = reqObj.optInt("dailyTrainPairs", 4),
                        requiredCapacityPerTrain = reqObj.optInt("requiredCapacityPerTrain", 80),
                        contractRounds = reqObj.optInt("contractRounds", 5),
                        requiresNewVehicles = reqObj.optBoolean("requiresNewVehicles", false),
                        requiredTraction = try { TractionType.valueOf(reqObj.optString("requiredTraction", "DIESEL")) } catch (_: Exception) { TractionType.DIESEL },
                        requiresEtcs = reqObj.optBoolean("requiresEtcs", false),
                        requiresLowFloor = reqObj.optBoolean("requiresLowFloor", false),
                        minRequiredPunctualityPercent = reqObj.optInt("minRequiredPunctualityPercent", 85)
                    )
                    val mc = com.example.dopravce.model.route.TenderMarketConditions(
                        minOccupancyPercent = mcObj.optInt("minOccupancyPercent", 30),
                        maxOccupancyPercent = mcObj.optInt("maxOccupancyPercent", 46),
                        basePunctualityPercent = mcObj.optInt("basePunctualityPercent", 90),
                        randomSeed = mcObj.optInt("randomSeed", 12345)
                    )
                    val status = try {
                        com.example.dopravce.model.route.TenderStatus.valueOf(o.optString("status", "OPEN"))
                    } catch (_: Exception) { com.example.dopravce.model.route.TenderStatus.OPEN }

                    tenders.add(
                        com.example.dopravce.model.route.RouteTender(
                            id = o.optString("id", java.util.UUID.randomUUID().toString()),
                            routeId = o.optString("routeId", RouteCatalog.ROUTE_S11.id),
                            authorityName = o.optString("authorityName", "Krajský úřad"),
                            requirements = req,
                            marketConditions = mc,
                            tariffYear = o.optInt("tariffYear", 2027),
                            status = status,
                            roundAnnounced = o.optInt("roundAnnounced", 1),
                            roundDeadline = o.optInt("roundDeadline", 2),
                            winningBidId = o.optString("winningBidId").takeIf { it.isNotEmpty() }
                        )
                    )
                }
            }

            val bids = mutableListOf<com.example.dopravce.model.route.TenderBid>()
            val bdArr = json.optJSONArray("submittedBids")
            if (bdArr != null) {
                for (i in 0 until bdArr.length()) {
                    val o = bdArr.getJSONObject(i)
                    val specIds = mutableListOf<String>()
                    o.optJSONArray("proposedVehicleSpecIds")?.let { arr ->
                        for (j in 0 until arr.length()) specIds.add(arr.optString(j))
                    }
                    val specNames = mutableListOf<String>()
                    o.optJSONArray("proposedVehicleNames")?.let { arr ->
                        for (j in 0 until arr.length()) specNames.add(arr.optString(j))
                    }
                    val consists = mutableListOf<List<String>>()
                    o.optJSONArray("proposedConsists")?.let { cArr ->
                        for (j in 0 until cArr.length()) {
                            val inner = cArr.optJSONArray(j) ?: continue
                            val setList = mutableListOf<String>()
                            for (k in 0 until inner.length()) {
                                val idStr = inner.optString(k)
                                if (idStr.isNotEmpty()) setList.add(idStr)
                            }
                            if (setList.isNotEmpty()) consists.add(setList)
                        }
                    }
                    bids.add(
                        com.example.dopravce.model.route.TenderBid(
                            id = o.optString("id", java.util.UUID.randomUUID().toString()),
                            tenderId = o.optString("tenderId"),
                            carrierId = o.optString("carrierId", "player"),
                            carrierName = o.optString("carrierName", "Dopravce"),
                            requestedCompensationPerRound = o.optLong("requestedCompensationPerRound", 100_000L),
                            ticketPrice = o.optDouble("ticketPrice", 50.0),
                            plannedTrainSetsCount = o.optInt("plannedTrainSetsCount", 2),
                            carsPerSet = o.optInt("carsPerSet", 2),
                            roundSubmitted = o.optInt("roundSubmitted", 1),
                            isPlayerBid = o.optBoolean("isPlayerBid", true),
                            proposedVehicleSpecIds = specIds,
                            proposedVehicleNames = specNames,
                            requestedCompensationPerVlKm = o.optDouble("requestedCompensationPerVlKm", 0.0),
                            proposedConsists = consists
                        )
                    )
                }
            }

            val compContracts = mutableListOf<com.example.dopravce.model.route.CompetitorContract>()
            val ccArr = json.optJSONArray("competitorContracts")
            if (ccArr != null) {
                for (i in 0 until ccArr.length()) {
                    val o = ccArr.getJSONObject(i)
                    compContracts.add(
                        com.example.dopravce.model.route.CompetitorContract(
                            id = o.optString("id", java.util.UUID.randomUUID().toString()),
                            routeId = o.optString("routeId"),
                            carrierId = o.optString("carrierId", "competitor"),
                            carrierName = o.optString("carrierName", "Konkurenční dopravce"),
                            contractRoundsLeft = o.optInt("contractRoundsLeft", 1),
                            contractRoundsTotal = o.optInt("contractRoundsTotal", 5),
                            agreedCompensationPerRound = o.optLong("agreedCompensationPerRound", 100_000L),
                            roundAwarded = o.optInt("roundAwarded", 1)
                        )
                    )
                }
            }

            val aiCarrierStates = mutableMapOf<String, com.example.dopravce.model.route.AiCarrierState>()
            val aiArr = json.optJSONArray("aiCarrierStates")
            if (aiArr != null) {
                for (i in 0 until aiArr.length()) {
                    val o = aiArr.optJSONObject(i) ?: continue
                    val id = o.optString("carrierId")
                    if (id.isNotEmpty()) {
                        aiCarrierStates[id] = com.example.dopravce.model.route.AiCarrierState(
                            carrierId = id,
                            cash = o.optLong("cash", 10_000_000L),
                            fleetBookValue = o.optLong("fleetBookValue", 20_000_000L),
                            debt = o.optLong("debt", 0L),
                            fleetSize = o.optInt("fleetSize", 10),
                            committedBaseSets = o.optInt("committedBaseSets", 5),
                            reputation = o.optInt("reputation", 75),
                            totalPassengersCarried = o.optLong("totalPassengersCarried", 0L),
                            totalRevenue = o.optLong("totalRevenue", 0L),
                            totalCosts = o.optLong("totalCosts", 0L),
                            netProfitAllTime = o.optLong("netProfitAllTime", 0L),
                            tendersParticipated = o.optInt("tendersParticipated", 0),
                            tendersWon = o.optInt("tendersWon", 0),
                            tendersRejected = o.optInt("tendersRejected", 0),
                            lossMakingContracts = o.optInt("lossMakingContracts", 0),
                            consecutiveLossRounds = o.optInt("consecutiveLossRounds", 0),
                            isBankrupt = o.optBoolean("isBankrupt", false)
                        )
                    }
                }
            }

            val roundResults = mutableListOf<com.example.dopravce.model.route.RouteRoundResult>()
            val rrArr = json.optJSONArray("roundResultsHistory")
            if (rrArr != null) {
                for (i in 0 until rrArr.length()) {
                    val o = rrArr.getJSONObject(i)
                    val planned = o.optInt("plannedRuns", o.optInt("scheduledRunsCount", 64))
                    val actual = o.optInt("actualRuns", (planned - o.optInt("cancelledRunsCount", 0)).coerceAtLeast(0))
                    val punct = o.optInt("punctualityPercent", o.optInt("actualPunctualityPercent", 90))
                    val trackFee = o.optLong("trackInfrastructureFee", o.optLong("szTrackCost", 0L))
                    val profitLoss = o.optLong("operatingProfitLoss", o.optLong("operatingResult", 0L))
                    roundResults.add(
                        com.example.dopravce.model.route.RouteRoundResult(
                            contractId = o.optString("contractId"),
                            routeId = o.optString("routeId"),
                            roundNumber = o.optInt("roundNumber", 1),
                            plannedRuns = planned,
                            actualRuns = actual,
                            trainKm = o.optInt("trainKm", 0),
                            actualOccupancyPercent = o.optInt("actualOccupancyPercent", 38),
                            passengersCarried = o.optInt("passengersCarried", 100),
                            punctualityPercent = punct,
                            actualPunctualityPercent = o.optInt("actualPunctualityPercent", punct),
                            scheduledRunsCount = o.optInt("scheduledRunsCount", planned),
                            cancelledRunsCount = o.optInt("cancelledRunsCount", (planned - actual).coerceAtLeast(0)),
                            ticketRevenue = o.optLong("ticketRevenue", 0L),
                            compensationRevenue = o.optLong("compensationRevenue", 0L),
                            trackInfrastructureFee = trackFee,
                            szTrackCost = o.optLong("szTrackCost", trackFee),
                            dieselLitersConsumed = o.optDouble("dieselLitersConsumed", 0.0),
                            electricityMWhConsumed = o.optDouble("electricityMWhConsumed", 0.0),
                            fuelCost = o.optLong("fuelCost", 0L),
                            electricityCost = o.optLong("electricityCost", 0L),
                            personnelCost = o.optLong("personnelCost", 0L),
                            maintenanceCost = o.optLong("maintenanceCost", 0L),
                            penalties = o.optLong("penalties", 0L),
                            qualityBonuses = o.optLong("qualityBonuses", 0L),
                            totalOperatingCosts = o.optLong("totalOperatingCosts", 0L),
                            operatingProfitLoss = profitLoss,
                            operatingResult = o.optLong("operatingResult", profitLoss),
                            passengerSatisfaction = o.optInt("passengerSatisfaction", 75),
                            groundedReason = o.optString("groundedReason").takeIf { it.isNotEmpty() && it != "null" }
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
                        val minigameType = try {
                            val mStr = option.optString("minigameType")
                            if (mStr.isNotEmpty() && mStr != "null") MinigameType.valueOf(mStr) else null
                        } catch (_: Exception) { null }
                        val failureJson = option.optJSONObject("failureOutcome")
                        val failureOutcome = if (failureJson != null) {
                            EventOutcome(
                                moneyChange = failureJson.optLong("moneyChange", 0L),
                                reputationChange = failureJson.optInt("reputationChange", 0),
                                satisfactionChange = failureJson.optInt("satisfactionChange", 0),
                                resultStoryText = failureJson.optString("resultStoryText")
                            )
                        } else null
                        options.add(EventOption(
                            optionTitle = option.optString("optionTitle"),
                            description = option.optString("description"),
                            moneyChange = option.optLong("moneyChange", 0L),
                            reputationChange = option.optInt("reputationChange", 0),
                            satisfactionChange = option.optInt("satisfactionChange", 0),
                            resultStoryText = option.optString("resultStoryText"),
                            minigameType = minigameType,
                            failureOutcome = failureOutcome
                        ))
                    }
                }
                val severity = try {
                    EventSeverity.valueOf(activeEventJson.optString("severity", EventSeverity.WARNING.name))
                } catch (_: IllegalArgumentException) { EventSeverity.WARNING }
                val category = try {
                    EventCategory.valueOf(activeEventJson.optString("category", EventCategory.TECHNICAL.name))
                } catch (_: Exception) { EventCategory.TECHNICAL }
                val minRound = activeEventJson.optInt("minRound", 1)
                val cooldownRounds = activeEventJson.optInt("cooldownRounds", 4)
                val probabilityWeight = activeEventJson.optInt("probabilityWeight", 10)
                val requiredTraction = try {
                    val tStr = activeEventJson.optString("requiredTraction")
                    if (tStr.isNotEmpty() && tStr != "null") TractionType.valueOf(tStr) else null
                } catch (_: Exception) { null }

                GameEvent(
                    id = activeEventJson.optString("id"),
                    title = activeEventJson.optString("title"),
                    situation = activeEventJson.optString("situation"),
                    location = activeEventJson.optString("location"),
                    affectedRouteId = activeEventJson.optString("affectedRouteId").takeIf { it.isNotEmpty() && it != "null" },
                    severity = severity,
                    category = category,
                    minRound = minRound,
                    cooldownRounds = cooldownRounds,
                    probabilityWeight = probabilityWeight,
                    requiredTraction = requiredTraction,
                    options = options
                )
            } else null

            // Event cooldowns
            val eventCooldowns = mutableMapOf<String, Int>()
            val cooldownsJson = json.optJSONObject("eventCooldowns")
            if (cooldownsJson != null) {
                val keys = cooldownsJson.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    eventCooldowns[k] = cooldownsJson.optInt(k, 0)
                }
            }

            val activeContractRouteIds = contracts.map { it.routeId }.toSet()
            val sanitizedTrains = trains.map { t ->
                if (t.assignedRouteId != null && !activeContractRouteIds.contains(t.assignedRouteId)) {
                    t.copy(assignedRouteId = null)
                } else {
                    t
                }
            }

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
                ownedTrains = sanitizedTrains,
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
                maxRounds = json.optInt("maxRounds", 36),
                isEndlessMode = json.optBoolean("isEndlessMode", false),
                gameModeRounds = json.optInt("gameModeRounds", 36),
                totalPassengersAllTime = json.optLong("totalPassengersAllTime", 0L),
                hasSeenTutorial = json.optBoolean("hasSeenTutorial", false),
                unlockedAchievementIds = unlockedAchievementIds,
                hasBought810 = json.optBoolean("hasBought810", false),
                hasBoughtElectricTrain = json.optBoolean("hasBoughtElectricTrain", false),
                availableTenders = tenders,
                submittedBids = bids,
                competitorContracts = compContracts,
                aiCarrierStates = aiCarrierStates,
                roundResultsHistory = roundResults,
                customCommercialRoutes = customCommercialRoutes,
                currentActiveEvent = activeEvent,
                lastEventOutcome = json.optString("lastEventOutcome").takeIf { it.isNotEmpty() && it != "null" },
                eventCooldowns = eventCooldowns,
                roundsSinceLastEvent = json.optInt("roundsSinceLastEvent", 0).coerceAtLeast(0),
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
