package com.example.dopravce.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dopravce.games.PlayGamesManager
import com.example.dopravce.model.*
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private val TierBronzeColor = Color(0xFFCD7F32)
private val TierSilverColor = Color(0xFFC0C7D1)
private val TierGoldColor = Color(0xFFFFB300)
private val TierPlatinumColor = Color(0xFF38BDF8)

private fun tierColor(tier: AchievementTier): Color = when (tier) {
    AchievementTier.BRONZE -> TierBronzeColor
    AchievementTier.SILVER -> TierSilverColor
    AchievementTier.GOLD -> TierGoldColor
    AchievementTier.PLATINUM -> TierPlatinumColor
}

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
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val isPlayGamesSignedIn by PlayGamesManager.isSignedIn.collectAsStateWithLifecycle()
    val isPlayGamesSdkAvailable by PlayGamesManager.isSdkAvailable.collectAsStateWithLifecycle()
    val isPlayGamesConfigured by PlayGamesManager.isConfigured.collectAsStateWithLifecycle()
    val playGamesPlayerName by PlayGamesManager.playerName.collectAsStateWithLifecycle()

    val achievementsUiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { _ ->
        // Refresh authentication status after returning from Play Games UI
        if (activity != null) {
            PlayGamesManager.checkAuthentication(activity, state.unlockedAchievementIds, force = true)
        }
    }

    var selectedCategory by remember { mutableStateOf<AchievementCategory?>(null) }
    var selectedTier by remember { mutableStateOf<AchievementTier?>(null) }
    var filterOnlyUnlocked by remember { mutableStateOf(false) }

    val allList = AchievementCatalog.allAchievements
    val unlockedCount = remember(state.unlockedAchievementIds) {
        allList.count { state.unlockedAchievementIds.contains(it.id) }
    }
    val progressPercent = remember(unlockedCount, allList.size) {
        if (allList.isNotEmpty()) (unlockedCount * 100) / allList.size else 0
    }
    val earnedPoints = remember(state.unlockedAchievementIds) {
        allList.filter { state.unlockedAchievementIds.contains(it.id) }.sumOf { it.tier.points }
    }
    val totalPoints = remember {
        allList.sumOf { it.tier.points }
    }

    val filteredAchievements = remember(selectedCategory, selectedTier, filterOnlyUnlocked, state.unlockedAchievementIds) {
        allList.filter { ach ->
            val matchCategory = (selectedCategory == null || ach.category == selectedCategory)
            val matchTier = (selectedTier == null || ach.tier == selectedTier)
            val matchUnlocked = (!filterOnlyUnlocked || state.unlockedAchievementIds.contains(ach.id))
            matchCategory && matchTier && matchUnlocked
        }
    }

    fun showFeedback(msg: String) {
        scope.launch {
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Úspěchy a trofeje",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "$unlockedCount z ${allList.size} odemčeno ($progressPercent %) • $earnedPoints / $totalPoints b.",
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
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("achievements_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Zpět"
                        )
                    }
                },
                actions = {
                    if (isPlayGamesConfigured && isPlayGamesSdkAvailable) {
                        Surface(
                            color = if (isPlayGamesSignedIn) SignalGreen.copy(alpha = 0.14f)
                            else ModuleLeaderboardColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isPlayGamesSignedIn) SignalGreen.copy(alpha = 0.45f)
                                else ModuleLeaderboardColor.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .padding(end = 10.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    if (activity != null) {
                                        if (isPlayGamesSignedIn) {
                                            PlayGamesManager.launchAchievementsUi(
                                                activity = activity,
                                                onIntentReady = { intent -> achievementsUiLauncher.launch(intent) },
                                                onFallback = { err -> showFeedback(err) }
                                            )
                                        } else {
                                            PlayGamesManager.requestSignIn(activity, state.unlockedAchievementIds) { success ->
                                                if (success) {
                                                    showFeedback("Přihlášeno ke službě Google Play Hry.")
                                                    PlayGamesManager.launchAchievementsUi(
                                                        activity = activity,
                                                        onIntentReady = { intent -> achievementsUiLauncher.launch(intent) },
                                                        onFallback = { err -> showFeedback(err) }
                                                    )
                                                } else {
                                                    showFeedback("Přihlášení do Google Play Her se nezdařilo.")
                                                }
                                            }
                                        }
                                    }
                                }
                                .testTag("play_games_topbar_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SportsEsports,
                                    contentDescription = "Google Play Hry",
                                    tint = if (isPlayGamesSignedIn) SignalGreen else ModuleLeaderboardColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isPlayGamesSignedIn) "Hry Play" else "Připojit",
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
                            border = BorderStroke(1.dp, ModuleLeaderboardColor.copy(alpha = 0.35f)),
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
                                    color = MaterialTheme.colorScheme.onSurface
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
                    .padding(horizontal = 14.dp)
                    .testTag("achievements_list"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                // 1. Summary Progress Card + Tier Breakdown
                item(key = "header_summary") {
                    AchievementsHeaderCard(
                        unlockedCount = unlockedCount,
                        totalCount = allList.size,
                        earnedPoints = earnedPoints,
                        totalPoints = totalPoints,
                        totalPassengers = state.totalPassengersAllTime,
                        companyWealth = state.totalCompanyWealth,
                        unlockedIds = state.unlockedAchievementIds,
                        selectedTier = selectedTier,
                        onSelectTier = { tier ->
                            selectedTier = if (selectedTier == tier) null else tier
                        },
                        numberFormat = numberFormat
                    )
                }

                // 2. Google Play Games Connection & Sync Banner
                item(key = "play_games_banner") {
                    PlayGamesConnectionCard(
                        isConfigured = isPlayGamesConfigured,
                        isSdkAvailable = isPlayGamesSdkAvailable,
                        isSignedIn = isPlayGamesSignedIn,
                        playerName = playGamesPlayerName,
                        unlockedCount = unlockedCount,
                        onSignInClick = {
                            if (activity != null) {
                                PlayGamesManager.requestSignIn(activity, state.unlockedAchievementIds) { ok ->
                                    showFeedback(
                                        if (ok) "Úspěšně připojeno ke Google Play Hrám."
                                        else "Přihlášení nebylo dokončeno. Hra pokračuje v lokálním režimu."
                                    )
                                }
                            }
                        },
                        onSyncClick = {
                            if (activity != null) {
                                val synced = PlayGamesManager.syncUnlockedAchievements(activity, state.unlockedAchievementIds)
                                showFeedback(
                                    when {
                                        synced > 0 -> "Synchronizováno $synced trofejí do Google Play Her."
                                        state.unlockedAchievementIds.isEmpty() -> "Zatím nemáte žádné odemčené trofeje k synchronizaci."
                                        else -> "Trofeje jsou uloženy lokálně. Pro synchronizaci se přihlaste ke Google Play Hrám."
                                    }
                                )
                            }
                        },
                        onOpenNativeUiClick = {
                            if (activity != null) {
                                PlayGamesManager.launchAchievementsUi(
                                    activity = activity,
                                    onIntentReady = { intent -> achievementsUiLauncher.launch(intent) },
                                    onFallback = { err -> showFeedback(err) }
                                )
                            }
                        }
                    )
                }

                // 3. Category & Status Filter Chips
                item(key = "filter_chips") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null && selectedTier == null && !filterOnlyUnlocked,
                                onClick = {
                                    selectedCategory = null
                                    selectedTier = null
                                    filterOnlyUnlocked = false
                                },
                                label = { Text("Vše (${allList.size})", fontSize = 12.sp) }
                            )
                        }
                        item {
                            FilterChip(
                                selected = filterOnlyUnlocked,
                                onClick = { filterOnlyUnlocked = !filterOnlyUnlocked },
                                label = { Text("Splněné ($unlockedCount)", fontSize = 12.sp) },
                                leadingIcon = if (filterOnlyUnlocked) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null
                            )
                        }
                        items(AchievementCategory.entries) { category ->
                            val catUnlocked = allList.count { it.category == category && state.unlockedAchievementIds.contains(it.id) }
                            val catTotal = allList.count { it.category == category }
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = {
                                    selectedCategory = if (selectedCategory == category) null else category
                                },
                                label = { Text("${category.title} ($catUnlocked/$catTotal)", fontSize = 12.sp) }
                            )
                        }
                    }
                }

                if (filteredAchievements.isEmpty()) {
                    item(key = "empty_filtered") {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FilterAltOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Žádné trofeje neodpovídají zvolenému filtru.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    // 4. Achievement Cards
                    items(filteredAchievements, key = { it.id }) { achievement ->
                        val isUnlocked = state.unlockedAchievementIds.contains(achievement.id)
                        val progressInfo = AchievementCatalog.calculateProgress(achievement, state)

                        AchievementItemCard(
                            achievement = achievement,
                            isUnlocked = isUnlocked,
                            currentProgress = progressInfo.first,
                            maxProgress = progressInfo.second,
                            numberFormat = numberFormat
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun PlayGamesConnectionCard(
    isConfigured: Boolean,
    isSdkAvailable: Boolean,
    isSignedIn: Boolean,
    playerName: String?,
    unlockedCount: Int,
    onSignInClick: () -> Unit,
    onSyncClick: () -> Unit,
    onOpenNativeUiClick: () -> Unit
) {
    val accentColor = when {
        isSignedIn -> SignalGreen
        isConfigured && isSdkAvailable -> ModuleLeaderboardColor
        else -> SignalAmber
    }

    Surface(
        color = accentColor.copy(alpha = 0.08f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("play_games_connection_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            isSignedIn && !playerName.isNullOrBlank() -> "Google Play Hry • $playerName"
                            isSignedIn -> "Google Play Hry připojeny"
                            isConfigured && isSdkAvailable -> "Google Play Hry připraveny k přihlášení"
                            isConfigured -> "Služby Google Play Her nedostupné"
                            else -> "Google Play Hry (čeká na konfiguraci)"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                    )
                    Text(
                        text = when {
                            isSignedIn -> "Odemčené trofeje se automaticky synchronizují s vaším profilem Google Play."
                            isConfigured && isSdkAvailable -> "Přihlaste se pro cloudovou synchronizaci trofejí a zobrazení v Google Play Hrách."
                            isConfigured -> "Na tomto zařízení chybí Google Play Services – trofeje se nadále bezpečně ukládají lokálně."
                            else -> "Trofeje se ukládají lokálně. Pro propojení s Google Play Hrami stačí doplnit ID projektu a kódy úspěchů v Play Console."
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        lineHeight = 15.sp
                    )
                }
            }

            if (isConfigured && isSdkAvailable) {
                if (isSignedIn) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenNativeUiClick,
                            colors = ButtonDefaults.buttonColors(containerColor = SignalGreen),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("play_games_open_ui_button")
                        ) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Žebříček Play", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = onSyncClick,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, SignalGreen.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("play_games_sync_button")
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null, tint = SignalGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Synchronizovat ($unlockedCount)", color = SignalGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                } else {
                    Button(
                        onClick = onSignInClick,
                        colors = ButtonDefaults.buttonColors(containerColor = ModuleLeaderboardColor),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("play_games_signin_button")
                    ) {
                        Icon(Icons.Default.SportsEsports, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Přihlásit se do Google Play Her", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AchievementsHeaderCard(
    unlockedCount: Int,
    totalCount: Int,
    earnedPoints: Int,
    totalPoints: Int,
    totalPassengers: Long,
    companyWealth: Long,
    unlockedIds: Set<String>,
    selectedTier: AchievementTier?,
    onSelectTier: (AchievementTier) -> Unit,
    numberFormat: NumberFormat
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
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
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(ModuleLeaderboardColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = ModuleLeaderboardColor,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Kariérní postup a trofeje",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Odemčeno $unlockedCount z $totalCount • $earnedPoints / $totalPoints b.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val ratio = if (totalCount > 0) unlockedCount.toFloat() / totalCount.toFloat() else 0f
                Surface(
                    color = SignalGreen.copy(alpha = 0.14f),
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

            Spacer(modifier = Modifier.height(12.dp))

            // Interactive tier badges (Bronzová, Stříbrná, Zlatá, Platinová)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AchievementTier.entries.forEach { tier ->
                    val tierList = AchievementCatalog.allAchievements.filter { it.tier == tier }
                    val tierUnlocked = tierList.count { unlockedIds.contains(it.id) }
                    val tColor = tierColor(tier)
                    val isSelected = selectedTier == tier

                    Surface(
                        onClick = { onSelectTier(tier) },
                        color = if (isSelected) tColor.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            if (isSelected) 1.5.dp else 1.dp,
                            if (isSelected) tColor else tColor.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("tier_filter_${tier.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MilitaryTech,
                                contentDescription = tier.label,
                                tint = tColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "$tierUnlocked/${tierList.size}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = tier.label,
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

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
    val tColor = tierColor(achievement.tier)
    val cardBg = if (isUnlocked) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
    }

    val cardBorder = if (isUnlocked) {
        tColor.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    }

    Surface(
        color = cardBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, cardBorder),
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
                // Badge Icon tinted by trophy tier when unlocked
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            if (isUnlocked) tColor.copy(alpha = 0.18f)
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
                        tint = if (isUnlocked) tColor else SteelGray60,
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
                                color = if (isUnlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(
                                color = tColor.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = achievement.tier.label,
                                    color = tColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }

                            Surface(
                                color = if (isUnlocked) SignalGreen.copy(alpha = 0.14f)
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
                    }

                    Spacer(modifier = Modifier.height(3.dp))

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
                    color = if (isUnlocked) SignalGreen else tColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Reward pill & category/points
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (achievement.rewardSatisfactionBonus > 0) SignalGreen.copy(alpha = 0.1f)
                    else tColor.copy(alpha = 0.14f),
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
                            tint = if (achievement.rewardSatisfactionBonus > 0) SignalGreen else tColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (achievement.rewardSatisfactionBonus > 0) {
                                "Odměna: +${achievement.rewardSatisfactionBonus} % spokojenost"
                            } else {
                                "Prestižní trofej (+${achievement.tier.points} b.)"
                            },
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (achievement.rewardSatisfactionBonus > 0) SignalGreen else tColor
                        )
                    }
                }

                Text(
                    text = "${achievement.category.title} • ${achievement.tier.points} b.",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }
        }
    }
}
