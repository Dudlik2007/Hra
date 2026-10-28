package com.example.dopravce.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.games.PlayGamesManager
import com.example.dopravce.model.*
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AchievementsScreen(
    state: GameState,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val activity = context as? Activity
    val numberFormat = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("cs-CZ")) }

    val isPlayGamesSignedIn by PlayGamesManager.isSignedIn.collectAsState()
    val isPlayGamesSdkAvailable by PlayGamesManager.isSdkAvailable.collectAsState()

    var selectedCategory by remember { mutableStateOf<AchievementCategory?>(null) }
    var filterOnlyUnlocked by remember { mutableStateOf(false) }

    val allList = AchievementCatalog.allAchievements
    val unlockedCount = remember(state.unlockedAchievementIds) {
        allList.count { state.unlockedAchievementIds.contains(it.id) }
    }
    val progressPercent = remember(unlockedCount, allList.size) {
        if (allList.isNotEmpty()) (unlockedCount * 100) / allList.size else 0
    }

    val filteredAchievements = remember(selectedCategory, filterOnlyUnlocked, state.unlockedAchievementIds) {
        allList.filter { ach ->
            val matchCategory = (selectedCategory == null || ach.category == selectedCategory)
            val matchUnlocked = (!filterOnlyUnlocked || state.unlockedAchievementIds.contains(ach.id))
            matchCategory && matchUnlocked
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Úspěchy a trofeje",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "$unlockedCount z ${allList.size} odemčeno ($progressPercent %)",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("achievements_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Zpět"
                        )
                    }
                },
                actions = {
                    if (isPlayGamesSdkAvailable) {
                        Surface(
                            color = if (isPlayGamesSignedIn) SignalGreen.copy(alpha = 0.12f)
                            else ModuleLeaderboardColor.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(20.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isPlayGamesSignedIn) SignalGreen.copy(alpha = 0.4f)
                                else ModuleLeaderboardColor.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .padding(end = 10.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    if (activity != null) {
                                        if (isPlayGamesSignedIn) {
                                            PlayGamesManager.showAchievementsUi(activity)
                                        } else {
                                            PlayGamesManager.requestSignIn(activity) { success ->
                                                if (success) {
                                                    PlayGamesManager.showAchievementsUi(activity)
                                                }
                                            }
                                        }
                                    }
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SportsEsports,
                                    contentDescription = "Google Play Games",
                                    tint = if (isPlayGamesSignedIn) SignalGreen else ModuleLeaderboardColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isPlayGamesSignedIn) "Hry Play" else "Připojit Hry Play",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPlayGamesSignedIn) SignalGreen else ModuleLeaderboardColor
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = ModuleLeaderboardColor.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(20.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                ModuleLeaderboardColor.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.padding(end = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = "Úspěchy",
                                    tint = SignalAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Lokální trofeje",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                // Summary Progress Card
                item {
                    AchievementsHeaderCard(
                        unlockedCount = unlockedCount,
                        totalCount = allList.size,
                        totalPassengers = state.totalPassengersAllTime,
                        companyWealth = state.totalCompanyWealth,
                        numberFormat = numberFormat
                    )
                }

                // Filter chips row
                item {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedCategory == null && !filterOnlyUnlocked,
                                    onClick = {
                                        selectedCategory = null
                                        filterOnlyUnlocked = false
                                    },
                                    label = { Text("Vše (${allList.size})", fontSize = 12.sp) }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = filterOnlyUnlocked,
                                    onClick = { filterOnlyUnlocked = !filterOnlyUnlocked },
                                    label = { Text("Jen splněné ($unlockedCount)", fontSize = 12.sp) },
                                    leadingIcon = if (filterOnlyUnlocked) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                    } else null
                                )
                            }
                            items(AchievementCategory.values()) { category ->
                                val catCount = allList.count { it.category == category }
                                FilterChip(
                                    selected = selectedCategory == category,
                                    onClick = {
                                        selectedCategory = if (selectedCategory == category) null else category
                                    },
                                    label = { Text("${category.title} ($catCount)", fontSize = 12.sp) }
                                )
                            }
                        }
                    }
                }

                // Achievement Cards
                items(filteredAchievements, key = { it.id }) { achievement ->
                    val isUnlocked = state.unlockedAchievementIds.contains(achievement.id)
                    val progressInfo = calculateAchievementProgress(achievement, state)

                    AchievementItemCard(
                        achievement = achievement,
                        isUnlocked = isUnlocked,
                        currentProgress = progressInfo.first,
                        maxProgress = progressInfo.second,
                        numberFormat = numberFormat
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun AchievementsHeaderCard(
    unlockedCount: Int,
    totalCount: Int,
    totalPassengers: Long,
    companyWealth: Long,
    numberFormat: NumberFormat
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(ModuleLeaderboardColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = ModuleLeaderboardColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Kariérní postup dopravce",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Odemčeno $unlockedCount z $totalCount trofejí",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val ratio = if (totalCount > 0) unlockedCount.toFloat() / totalCount.toFloat() else 0f
                Surface(
                    color = SignalGreen.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "${(ratio * 100).toInt()} %",
                        color = SignalGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Progress bar
            val progressFraction = if (totalCount > 0) unlockedCount.toFloat() / totalCount.toFloat() else 0f
            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = ModuleLeaderboardColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Stats row (Passengers & Wealth)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Groups,
                            contentDescription = null,
                            tint = ModuleRoutesColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Přepraveno celkem", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "${numberFormat.format(totalPassengers)} osob",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.AccountBalance,
                            contentDescription = null,
                            tint = ModuleFinanceColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Celkové jmění", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "${numberFormat.format(companyWealth)} Kč",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AchievementItemCard(
    achievement: Achievement,
    isUnlocked: Boolean,
    currentProgress: Long,
    maxProgress: Long,
    numberFormat: NumberFormat
) {
    val cardBg = if (isUnlocked) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
    }

    val cardBorder = if (isUnlocked) {
        SignalGreen.copy(alpha = 0.4f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    }

    Surface(
        color = cardBg,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder),
        tonalElevation = if (isUnlocked) 2.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("achievement_card_${achievement.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Badge Icon
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            if (isUnlocked) SignalGreen.copy(alpha = 0.15f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isUnlocked) {
                            AchievementCatalog.getIconForAchievement(achievement.id)
                        } else {
                            Icons.Default.Lock
                        },
                        contentDescription = null,
                        tint = if (isUnlocked) SignalGreen else SteelGray60,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = achievement.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (isUnlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        // Status badge
                        Surface(
                            color = if (isUnlocked) SignalGreen.copy(alpha = 0.12f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (isUnlocked) "SPLNĚNO" else "ZAMČENO",
                                color = if (isUnlocked) SignalGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = achievement.description,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 15.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Progress bar if maxProgress > 1
            if (maxProgress > 1L) {
                val clampedCurrent = currentProgress.coerceIn(0L, maxProgress)
                val progressFraction = (clampedCurrent.toDouble() / maxProgress.toDouble()).toFloat()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Postup: ${numberFormat.format(clampedCurrent)} / ${numberFormat.format(maxProgress)}",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${(progressFraction * 100).toInt()} %",
                        fontSize = 10.5.sp,
                        color = if (isUnlocked) SignalGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (isUnlocked) SignalGreen else ModuleLeaderboardColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Reward pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (achievement.rewardSatisfactionBonus > 0) SignalGreen.copy(alpha = 0.09f)
                    else ModuleLeaderboardColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (achievement.rewardSatisfactionBonus > 0) Icons.Default.SentimentSatisfiedAlt
                            else Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = if (achievement.rewardSatisfactionBonus > 0) SignalGreen else ModuleLeaderboardColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (achievement.rewardSatisfactionBonus > 0) {
                                "Odměna: +${achievement.rewardSatisfactionBonus} % spokojenost"
                            } else {
                                "Prestižní trofej (bez bonusu)"
                            },
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (achievement.rewardSatisfactionBonus > 0) SignalGreen else ModuleLeaderboardColor
                        )
                    }
                }

                Text(
                    text = achievement.category.title,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
    }
}

private fun calculateAchievementProgress(achievement: Achievement, state: GameState): Pair<Long, Long> {
    return when (achievement.id) {
        AchievementCatalog.ACH_PASS_1K.id -> Pair(state.totalPassengersAllTime, 1000L)
        AchievementCatalog.ACH_PASS_10K.id -> Pair(state.totalPassengersAllTime, 10000L)
        AchievementCatalog.ACH_PASS_100K.id -> Pair(state.totalPassengersAllTime, 100000L)
        AchievementCatalog.ACH_UNREACHABLE_PROFIT.id -> Pair(
            (state.lastRoundSummary?.netProfit ?: 0L).coerceAtLeast(0L),
            100000L
        )
        AchievementCatalog.ACH_MILLIONAIRES_CLUB.id -> Pair(state.totalCompanyWealth, 2000000L)
        AchievementCatalog.ACH_VETERAN.id -> Pair(state.currentRound.toLong(), 25L)
        AchievementCatalog.ACH_BUY_810.id -> Pair(if (state.hasBought810) 1L else 0L, 1L)
        AchievementCatalog.ACH_ELECTRIC.id -> Pair(if (state.hasBoughtElectricTrain) 1L else 0L, 1L)
        AchievementCatalog.ACH_ETCS.id -> Pair(state.etcsUnitsCount.toLong(), 1L)
        AchievementCatalog.ACH_WIFI.id -> Pair(state.wifiUnitsCount.toLong(), 1L)
        AchievementCatalog.ACH_ROUTE_TENDER.id -> Pair(state.activeContracts.size.toLong(), 1L)
        AchievementCatalog.ACH_TRAIN_CREW.id -> Pair(
            if (state.drivers.isNotEmpty() && state.conductors.isNotEmpty()) 1L else 0L,
            1L
        )
        else -> Pair(0L, 1L)
    }
}
