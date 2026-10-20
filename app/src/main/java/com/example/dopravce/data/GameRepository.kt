package com.example.dopravce.data

import android.content.Context
import android.content.SharedPreferences
import com.example.dopravce.model.GameState
import com.example.dopravce.model.OwnedTrainUnit
import com.example.dopravce.model.ActiveContract
import com.example.dopravce.model.ActiveService
import com.example.dopravce.model.BankLoan
import com.example.dopravce.model.ComplementaryServiceType
import com.example.dopravce.model.RoundSummary
import org.json.JSONArray
import org.json.JSONObject

class GameRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("dopravce_game_prefs", Context.MODE_PRIVATE)

    fun saveGameState(state: GameState) {
        val json = JSONObject()
        json.put("currentRound", state.currentRound)
        json.put("companyName", state.companyName)
        json.put("money", state.money)
        json.put("dieselLiters", state.dieselLiters)
        json.put("electricityMWh", state.electricityMWh)
        json.put("coffeeBags", state.coffeeBags)
        json.put("reputation", state.reputation)
        json.put("passengerSatisfaction", state.passengerSatisfaction)
        json.put("hasSafetyCertificate", state.hasSafetyCertificate)
        json.put("hasTransportLicense", state.hasTransportLicense)
        json.put("currentDialogNodeId", state.currentDialogNodeId)
        json.put("isGameOver", state.isGameOver)
        json.put("gameOverTitle", state.gameOverTitle ?: "")
        json.put("gameOverMessage", state.gameOverMessage ?: "")

        // Owned trains
        val trainsArray = JSONArray()
        state.ownedTrains.forEach { t ->
            val o = JSONObject()
            o.put("id", t.id)
            o.put("specId", t.specId)
            o.put("customName", t.customName)
            o.put("conditionPercent", t.conditionPercent)
            o.put("assignedRouteId", t.assignedRouteId ?: "")
            o.put("totalKilometers", t.totalKilometers)
            trainsArray.put(o)
        }
        json.put("ownedTrains", trainsArray)

        // Active contracts
        val contractsArray = JSONArray()
        state.activeContracts.forEach { c ->
            val o = JSONObject()
            o.put("routeId", c.routeId)
            o.put("assignedTrainUnitId", c.assignedTrainUnitId ?: "")
            o.put("contractRoundsLeft", c.contractRoundsLeft)
            o.put("contractedSubsidyPerVlKm", c.contractedSubsidyPerVlKm)
            o.put("qualityBonusPercent", c.qualityBonusPercent)
            o.put("penaltyDeduction", c.penaltyDeduction)
            contractsArray.put(o)
        }
        json.put("activeContracts", contractsArray)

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
            loansArray.put(o)
        }
        json.put("activeLoans", loansArray)

        // Last round summary if exists
        state.lastRoundSummary?.let { s ->
            val sum = JSONObject()
            sum.put("roundNumber", s.roundNumber)
            sum.put("ticketRevenue", s.ticketRevenue)
            sum.put("subsidyRevenue", s.subsidyRevenue)
            sum.put("fuelCost", s.fuelCost)
            sum.put("szTrackCost", s.szTrackCost)
            sum.put("maintenanceCost", s.maintenanceCost)
            sum.put("loanRepayments", s.loanRepayments)
            sum.put("penalties", s.penalties)
            sum.put("qualityBonuses", s.qualityBonuses)
            sum.put("netProfit", s.netProfit)
            sum.put("passengersCarried", s.passengersCarried)
            sum.put("punctualityPercent", s.punctualityPercent)
            sum.put("summaryNarrative", s.summaryNarrative)
            json.put("lastRoundSummary", sum)
        }

        prefs.edit().putString("saved_state", json.toString()).apply()
    }

    fun loadGameState(): GameState? {
        val str = prefs.getString("saved_state", null) ?: return null
        return try {
            val json = JSONObject(str)

            val trains = mutableListOf<OwnedTrainUnit>()
            val tArr = json.optJSONArray("ownedTrains")
            if (tArr != null) {
                for (i in 0 until tArr.length()) {
                    val o = tArr.getJSONObject(i)
                    trains.add(
                        OwnedTrainUnit(
                            id = o.getString("id"),
                            specId = o.getString("specId"),
                            customName = o.getString("customName"),
                            conditionPercent = o.optInt("conditionPercent", 100),
                            assignedRouteId = o.optString("assignedRouteId").takeIf { it.isNotEmpty() },
                            totalKilometers = o.optLong("totalKilometers", 0L)
                        )
                    )
                }
            }

            val contracts = mutableListOf<ActiveContract>()
            val cArr = json.optJSONArray("activeContracts")
            if (cArr != null) {
                for (i in 0 until cArr.length()) {
                    val o = cArr.getJSONObject(i)
                    contracts.add(
                        ActiveContract(
                            routeId = o.getString("routeId"),
                            assignedTrainUnitId = o.optString("assignedTrainUnitId").takeIf { it.isNotEmpty() },
                            contractRoundsLeft = o.optInt("contractRoundsLeft", 5),
                            contractedSubsidyPerVlKm = o.optDouble("contractedSubsidyPerVlKm", 85.0),
                            qualityBonusPercent = o.optInt("qualityBonusPercent", 0),
                            penaltyDeduction = o.optLong("penaltyDeduction", 0L)
                        )
                    )
                }
            }

            val services = mutableListOf<ActiveService>()
            val sArr = json.optJSONArray("activeServices")
            if (sArr != null) {
                for (i in 0 until sArr.length()) {
                    val o = sArr.getJSONObject(i)
                    val tName = o.getString("typeName")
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
                    loans.add(
                        BankLoan(
                            id = o.getString("id"),
                            principal = o.getLong("principal"),
                            roundRepayment = o.getLong("roundRepayment"),
                            roundsRemaining = o.getInt("roundsRemaining"),
                            name = o.getString("name")
                        )
                    )
                }
            }

            var summary: RoundSummary? = null
            val sumObj = json.optJSONObject("lastRoundSummary")
            if (sumObj != null) {
                summary = RoundSummary(
                    roundNumber = sumObj.getInt("roundNumber"),
                    ticketRevenue = sumObj.getLong("ticketRevenue"),
                    subsidyRevenue = sumObj.getLong("subsidyRevenue"),
                    fuelCost = sumObj.getLong("fuelCost"),
                    szTrackCost = sumObj.getLong("szTrackCost"),
                    maintenanceCost = sumObj.getLong("maintenanceCost"),
                    loanRepayments = sumObj.getLong("loanRepayments"),
                    penalties = sumObj.getLong("penalties"),
                    qualityBonuses = sumObj.getLong("qualityBonuses"),
                    netProfit = sumObj.getLong("netProfit"),
                    passengersCarried = sumObj.getInt("passengersCarried"),
                    punctualityPercent = sumObj.getInt("punctualityPercent"),
                    summaryNarrative = sumObj.getString("summaryNarrative")
                )
            }

            GameState(
                currentRound = json.optInt("currentRound", 0),
                companyName = json.optString("companyName", "Česká železniční spol."),
                money = json.optLong("money", 1_000_000L),
                dieselLiters = json.optDouble("dieselLiters", 1500.0),
                electricityMWh = json.optDouble("electricityMWh", 0.0),
                coffeeBags = json.optInt("coffeeBags", 5),
                reputation = json.optInt("reputation", 60),
                passengerSatisfaction = json.optInt("passengerSatisfaction", 75),
                hasSafetyCertificate = json.optBoolean("hasSafetyCertificate", false),
                hasTransportLicense = json.optBoolean("hasTransportLicense", false),
                ownedTrains = if (trains.isNotEmpty()) trains else GameState().ownedTrains,
                activeContracts = contracts,
                activeServices = services,
                activeLoans = loans,
                currentDialogNodeId = json.optString("currentDialogNodeId", "entry"),
                lastRoundSummary = summary,
                isGameOver = json.optBoolean("isGameOver", false),
                gameOverTitle = json.optString("gameOverTitle").takeIf { it.isNotEmpty() },
                gameOverMessage = json.optString("gameOverMessage").takeIf { it.isNotEmpty() }
            )
        } catch (e: Exception) {
            null
        }
    }

    fun clearSavedGame() {
        prefs.edit().clear().apply()
    }
}
