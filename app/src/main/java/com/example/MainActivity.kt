package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppConfigEntity
import com.example.data.model.MatchEntity
import com.example.data.model.SecurityLogEntity
import com.example.ui.components.MatchCard
import com.example.ui.components.ScrollingNoticeBar
import com.example.ui.theme.*
import com.example.ui.viewmodel.SportsViewModel
import com.example.ui.viewmodel.SportsViewModelFactory
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val viewModel: SportsViewModel by viewModels {
        SportsViewModelFactory((application as SportsXApplication).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val context = LocalContext.current
                val appConfigState by viewModel.appConfig.collectAsStateWithLifecycle()

                // Trigger Forced Ad Monetization once config is fetched
                LaunchedEffect(appConfigState) {
                    if (appConfigState != null) {
                        viewModel.triggerMonetizationOpen(context)
                    }
                }

                // Toast Handler
                val toastMessage by viewModel.uiToastMessage.collectAsStateWithLifecycle()
                LaunchedEffect(toastMessage) {
                    toastMessage?.let {
                        Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                        viewModel.clearToast()
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SportsXMainScreen(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun SportsXMainScreen(viewModel: SportsViewModel) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val noticeText by viewModel.notice.collectAsStateWithLifecycle()
    val isAdminMode by viewModel.isAdminModeEnabled.collectAsStateWithLifecycle()

    // Dialog state controllers
    val isStealthDialogShown by viewModel.isStealthDialogShown.collectAsStateWithLifecycle()
    var isAddMatchDialogShown by remember { mutableStateOf(false) }
    var matchToEdit by remember { mutableStateOf<MatchEntity?>(null) }
    var activeStreamingMatch by remember { mutableStateOf<MatchEntity?>(null) }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        containerColor = SportsXBackground,
        topBar = {
            Column {
                // Header Bar with Stealth Long-Press Gateway
                SportsXHeader(
                    isAdmin = isAdminMode,
                    onLogoLongPress = { viewModel.showStealthDialog(true) },
                    onExitAdmin = { viewModel.exitAdminMode() }
                )
                // Real-time scrolling warning notice ticker
                ScrollingNoticeBar(
                    noticeText = noticeText?.noticeText ?: ""
                )
            }
        },
        bottomBar = {
            SportsXBottomNavBar(
                currentTab = currentTab,
                onTabSelect = { viewModel.setTab(it) }
            )
        },
        floatingActionButton = {
            if (isAdminMode && currentTab == "home") {
                FloatingActionButton(
                    onClick = { isAddMatchDialogShown = true },
                    containerColor = SportsXPrimary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_match_fab")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add Match Stream")
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                "home" -> {
                    HomeScreenContent(
                        viewModel = viewModel,
                        isAdminMode = isAdminMode,
                        onPlayClick = { match -> activeStreamingMatch = match },
                        onEditClick = { match -> matchToEdit = match },
                        onDeleteClick = { id -> viewModel.removeMatch(id) }
                    )
                }
                "livetv" -> {
                    LiveTvScreenContent(
                        viewModel = viewModel,
                        onPlayClick = { match -> activeStreamingMatch = match }
                    )
                }
                "security" -> {
                    SecurityAuditScreenContent(viewModel = viewModel)
                }
            }

            // --- DIALOGS & MODERATORS ZONE ---

            // 1. Stealth Area dialog prompt for Master Key Credentials
            if (isStealthDialogShown) {
                StealthAdminDialog(
                    onDismiss = { viewModel.showStealthDialog(false) },
                    onSubmitKey = { key -> viewModel.submitMasterKey(key) }
                )
            }

            // 2. Add Match Dialog (Admin Panel)
            if (isAddMatchDialogShown) {
                AdminAddMatchDialog(
                    onDismiss = { isAddMatchDialogShown = false },
                    onAddSubmit = { teamA, teamB, teamACode, teamBCode, category, league, streamUrl, status, score ->
                        viewModel.addMatch(teamA, teamB, teamACode, teamBCode, category, league, streamUrl, status, score)
                        isAddMatchDialogShown = false
                    },
                    flagEngine = { code -> viewModel.getCountryFlagEmoji(code) }
                )
            }

            // 3. Edit Match Dialog (Admin Panel)
            matchToEdit?.let { match ->
                AdminEditMatchDialog(
                    match = match,
                    onDismiss = { matchToEdit = null },
                    onEditSubmit = { updatedMatch ->
                        viewModel.saveMatchEdits(updatedMatch)
                        matchToEdit = null
                    },
                    flagEngine = { code -> viewModel.getCountryFlagEmoji(code) }
                )
            }

            // 4. Custom Active low-latency Streaming Theater Overlay
            activeStreamingMatch?.let { match ->
                StreamingTheaterOverlay(
                    match = match,
                    flagEngine = { code -> viewModel.getCountryFlagEmoji(code) },
                    onDismiss = { activeStreamingMatch = null },
                    onReportAdClick = { viewModel.recordAdClick() }
                )
            }
        }
    }
}

// -------------------------------------------------------------
// COMPOSE SUB-SCREENS INTERFACES
// -------------------------------------------------------------

@Composable
fun SportsXHeader(
    isAdmin: Boolean,
    onLogoLongPress: () -> Unit,
    onExitAdmin: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SportsXBackground)
            .drawBehind {
                val strokeWidth = 1.dp.toPx()
                drawLine(
                    color = ColorsBorderSecure,
                    start = androidx.compose.ui.geometry.Offset(0f, size.height),
                    end = androidx.compose.ui.geometry.Offset(size.width, size.height),
                    strokeWidth = strokeWidth
                )
            }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Logo with SECURE STEALTH GATEWAY DETECTOR!
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(MaterialTheme.shapes.small)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onLongPress = {
                            onLogoLongPress()
                        }
                    )
                }
                .testTag("stealth_gateway_logo")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .background(SportsXPrimary, shape = RoundedCornerShape(12.dp))
            ) {
                Text(
                    text = "X",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "SportsX",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = SportsXTextPrimary,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "HYBRID STREAM V4.0",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    color = SportsXTextSecondary
                )
            }
        }

        // Action controls / Status Info
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isAdmin) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(Color(0xFFECFDF5), shape = MaterialTheme.shapes.extraSmall)
                        .border(1.dp, Color(0xFF10B981), MaterialTheme.shapes.extraSmall)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(Color(0xFF10B981), shape = CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ADMIN MODE",
                        color = Color(0xFF065F46),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Default.Logout,
                        contentDescription = "Exit Admin Mode",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { onExitAdmin() }
                            .testTag("admin_logout_btn")
                    )
                }
            } else {
                // Outer action circles as specified in the "Sleek Interface" Design HTML
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .background(SportsXTertiary, shape = CircleShape)
                        .clickable { /* decorative */ }
                ) {
                    Text("🔍", fontSize = 16.sp)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .background(SportsXTertiary, shape = CircleShape)
                        .clickable { /* decorative */ }
                ) {
                    Text("🔔", fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
fun HomeScreenContent(
    viewModel: SportsViewModel,
    isAdminMode: Boolean,
    onPlayClick: (MatchEntity) -> Unit,
    onEditClick: (MatchEntity) -> Unit,
    onDeleteClick: (Int) -> Unit
) {
    val matches by viewModel.allMatches.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()

    // Filter matches based on horizontal tab selection
    val filteredMatches = remember(matches, selectedCategory) {
        if (selectedCategory == "All") {
            matches
        } else {
            matches.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Horizontal Sports tab filters bar (All Sports, Cricket, Football)
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, start = 16.dp, end = 16.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val categories = listOf("All", "Cricket", "Football")
            items(categories) { category ->
                val isSelected = category == selectedCategory
                Box(
                    modifier = Modifier
                        .background(
                            color = if (isSelected) SportsXPrimary else Color(0xFFE0E3E1),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { viewModel.setCategory(category) }
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .testTag("tab_filter_$category")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (category == "Cricket") {
                            Icon(
                                imageVector = Icons.Default.SportsCricket,
                                contentDescription = null,
                                tint = if (isSelected) Color.White else SportsXSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        } else if (category == "Football") {
                            Icon(
                                imageVector = Icons.Default.SportsSoccer,
                                contentDescription = null,
                                tint = if (isSelected) Color.White else SportsXSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = category + if (category == "All") " Sports" else "",
                            color = if (isSelected) Color.White else SportsXTextSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // Live Matches grid card listings
        if (filteredMatches.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Inbox,
                        contentDescription = "Empty Matches",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No Live match coordinate available.",
                        color = SportsXTextSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(
                    items = filteredMatches,
                    key = { it.id }
                ) { match ->
                    MatchCard(
                        match = match,
                        flagEngine = { code -> viewModel.getCountryFlagEmoji(code) },
                        isAdminMode = isAdminMode,
                        onPlayClick = { onPlayClick(match) },
                        onEditClick = { onEditClick(match) },
                        onDeleteClick = { onDeleteClick(match.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun LiveTvScreenContent(
    viewModel: SportsViewModel,
    onPlayClick: (MatchEntity) -> Unit
) {
    val matches by viewModel.allMatches.collectAsStateWithLifecycle()
    val liveChannels = matches.filter { it.status.uppercase() == "LIVE" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SportsXPrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(SportsXAccentLive, shape = CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "LOW-LATENCY BROADCAST",
                            color = Color(0xFFFEC2C2),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "SportsX Ultra-HD Stream Center",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Real-time streaming uses .m3u8 HLS decoders with dynamic bypass technology.",
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.sp
                    )
                }
            }
        }

        item {
            Text(
                text = "ACTIVE HIGH-LATENCY CHANNELS (${liveChannels.size})",
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = SportsXTextSecondary,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (liveChannels.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFE2E8F0), MaterialTheme.shapes.medium)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.TvOff,
                            contentDescription = "No channels",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No Live streams broadcasting at this moment.",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = SportsXTextSecondary
                        )
                    }
                }
            }
        } else {
            items(liveChannels, key = { "tv_${it.id}" }) { channel ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayClick(channel) }
                        .border(1.dp, Color(0xFFE2E8F0), MaterialTheme.shapes.medium)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .background(Color(0xFFFEF2F2), shape = CircleShape)
                        ) {
                            Icon(
                                imageVector = if (channel.category.equals("Cricket", ignoreCase = true)) {
                                    Icons.Default.SportsCricket
                                } else {
                                    Icons.Default.SportsSoccer
                                },
                                contentDescription = null,
                                tint = SportsXAccentLive,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = viewModel.getCountryFlagEmoji(channel.teamACountryCode) + " vs " + viewModel.getCountryFlagEmoji(channel.teamBCountryCode),
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(end = 4.dp)
                                )
                                Text(
                                    text = channel.leagueName,
                                    fontSize = 11.sp,
                                    color = SportsXTextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${channel.teamA} vs ${channel.teamB}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = SportsXTextPrimary
                            )
                        }

                        Button(
                            onClick = { onPlayClick(channel) },
                            colors = ButtonDefaults.buttonColors(containerColor = SportsXAccentLive),
                            shape = MaterialTheme.shapes.extraSmall,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text("WATCH", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SecurityAuditScreenContent(viewModel: SportsViewModel) {
    val logs by viewModel.securityLogs.collectAsStateWithLifecycle()
    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()

    var showAppSecretKeyInput by remember { mutableStateOf(false) }
    var inputKeyForUnlock by remember { mutableStateOf("") }

    var localNoticeText by remember { mutableStateOf("") }
    var currentAdRedirectionUrl by remember { mutableStateOf("") }
    var currentAdminSecretKey by remember { mutableStateOf("") }
    var isAdEnabled by remember { mutableStateOf(true) }

    // Synchronize localized administrative states with database once admin logs in
    val isAdminMode by viewModel.isAdminModeEnabled.collectAsStateWithLifecycle()
    val activeNotice by viewModel.notice.collectAsStateWithLifecycle()

    LaunchedEffect(activeNotice, appConfig, isAdminMode) {
        if (isAdminMode) {
            localNoticeText = activeNotice?.noticeText ?: ""
            appConfig?.let {
                currentAdRedirectionUrl = it.adUrl
                currentAdminSecretKey = it.masterKey
                isAdEnabled = it.isAdEnabled
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Upper card: System security state dashboard
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFE2E8F0), MaterialTheme.shapes.medium)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "SECURITY FIREWALL STATUS",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF047857)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(SportsXAccentGreen, shape = CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SHIELDS ENFORCED",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF047857)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Stat box
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .background(Color(0xFFF8FAFC), shape = MaterialTheme.shapes.small)
                                .padding(12.dp)
                        ) {
                            Text("XSS Shields", fontSize = 10.sp, color = SportsXTextSecondary)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("ACTIVE", fontSize = 15.sp, fontWeight = FontWeight.Black, color = SportsXPrimary)
                        }

                        // Stat box
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .background(Color(0xFFF8FAFC), shape = MaterialTheme.shapes.small)
                                .padding(12.dp)
                        ) {
                            Text("Native Obfuscation", fontSize = 10.sp, color = SportsXTextSecondary)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("COMPILED", fontSize = 15.sp, fontWeight = FontWeight.Black, color = SportsXPrimary)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Ad redirection metrics
                    appConfig?.let {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFEFF6FF), shape = MaterialTheme.shapes.small)
                                .padding(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CurrencyExchange,
                                contentDescription = null,
                                tint = Color(0xFF1D4ED8),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Forced Ad Redirects: ${it.forceOpensCount} hits | Banner Clicks: ${it.totalAdClicks}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E40AF)
                            )
                        }
                    }
                }
            }
        }

        // --- ADMINISTRATIVE EXCLUSIVE SECTION ---
        if (isAdminMode) {
            item {
                Text(
                    text = "SYSTEM CONTROLLERS (ADMIN AREA)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = SportsXTextSecondary,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // Live scrolling Notice Controller section
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFE2E8F0), MaterialTheme.shapes.medium)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Live Notice Ticker Text",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = SportsXTextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = localNoticeText,
                            onValueChange = { localNoticeText = it },
                            placeholder = { Text("Enter notice text...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("notice_edit_field"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SportsXPrimary,
                                unfocusedBorderColor = Color(0xFFCBD5E1)
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { viewModel.saveNotice(localNoticeText) },
                            colors = ButtonDefaults.buttonColors(containerColor = SportsXPrimary),
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("save_notice_btn")
                        ) {
                            Text("Update Notice", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Forced Monetization and ad URL configuration and Master Key Modifier
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFE2E8F0), MaterialTheme.shapes.medium)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Monetization & Security Configuration",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = SportsXTextPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        // Redirect URL input
                        OutlinedTextField(
                            value = currentAdRedirectionUrl,
                            onValueChange = { currentAdRedirectionUrl = it },
                            label = { Text("Forced Ad URL Redirect on Launch") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ad_url_field"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SportsXPrimary,
                                unfocusedBorderColor = Color(0xFFCBD5E1)
                            )
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Secret Master key changer
                        OutlinedTextField(
                            value = currentAdminSecretKey,
                            onValueChange = { currentAdminSecretKey = it },
                            label = { Text("Core Master Key Passcode") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("master_key_field"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SportsXPrimary,
                                unfocusedBorderColor = Color(0xFFCBD5E1)
                            )
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Ad switch toggle
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Activate Forced Monetization Redirects",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = SportsXTextSecondary
                            )
                            Switch(
                                checked = isAdEnabled,
                                onCheckedChange = { isAdEnabled = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = SportsXAccentGreen,
                                    checkedTrackColor = Color(0xFFD1FAE5)
                                ),
                                modifier = Modifier.testTag("ad_toggle_switch")
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = {
                                viewModel.saveAdMonetizationSettings(
                                    currentAdRedirectionUrl,
                                    currentAdminSecretKey,
                                    isAdEnabled
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SportsXPrimary),
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("save_config_btn")
                        ) {
                            Text("Apply Parameters", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Log section header
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Text(
                    text = "THREAT LOG TIMELINE (${logs.size})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = SportsXTextSecondary,
                    letterSpacing = 1.sp
                )
                if (isAdminMode && logs.isNotEmpty()) {
                    Text(
                        text = "Wipe Logs",
                        color = SportsXAccentLive,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .clickable { viewModel.wipeAttackLogs() }
                            .testTag("clear_logs_btn")
                    )
                }
            }
        }

        // Live Log entries timeline list
        if (logs.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFE2E8F0), MaterialTheme.shapes.medium)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Threat logs vacant. Perfect operational integrity.",
                            color = Color(0xFF0F766E),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        } else {
            items(logs, key = { "log_${it.id}" }) { log ->
                SecurityLogItem(log = log)
            }
        }
    }
}

@Composable
fun SecurityLogItem(log: SecurityLogEntity) {
    val formatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val formattedTime = remember(log.timestamp) { formatter.format(Date(log.timestamp)) }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFE2E8F0), MaterialTheme.shapes.small)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(
                                color = when (log.status.uppercase()) {
                                    "BLOCKED" -> Color.Red
                                    "ALERT" -> Color(0xFFEA580C)
                                    else -> Color(0xFF10B981)
                                },
                                shape = CircleShape
                            )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = log.actionType,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SportsXTextPrimary
                    )
                }

                Text(
                    text = formattedTime,
                    fontSize = 11.sp,
                    color = SportsXTextSecondary,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = log.details,
                fontSize = 11.sp,
                color = SportsXTextSecondary
            )

            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Trigger System IP: ${log.ipAddress}",
                    fontSize = 9.sp,
                    color = Color.Gray,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "TARGET: ${log.status}",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = when (log.status.uppercase()) {
                        "BLOCKED" -> Color.Red
                        "ALERT" -> Color(0xFFEA580C)
                        else -> Color(0xFF10B981)
                    }
                )
            }
        }
    }
}

// -------------------------------------------------------------
// DESIGN UTILS AND NAVIGATION COMPONENT
// -------------------------------------------------------------

@Composable
fun SportsXBottomNavBar(
    currentTab: String,
    onTabSelect: (String) -> Unit
) {
    NavigationBar(
        containerColor = ColorFooterBg, // Matching footer bg #F2F4F2
        modifier = Modifier.drawBehind {
            val strokeWidth = 1.dp.toPx()
            drawLine(
                color = ColorsBorderSecure, // Matching border #DAE5E3
                start = androidx.compose.ui.geometry.Offset(0f, 0f),
                end = androidx.compose.ui.geometry.Offset(size.width, 0f),
                strokeWidth = strokeWidth
            )
        }
    ) {
        NavigationBarItem(
            selected = currentTab == "home",
            onClick = { onTabSelect("home") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color(0xFF002020),
                unselectedIconColor = SportsXSecondary,
                selectedTextColor = Color(0xFF002020),
                unselectedTextColor = SportsXSecondary,
                indicatorColor = SportsXTertiary // Selected Pill #CCE8E8
            ),
            icon = { Icon(imageVector = Icons.Default.Home, contentDescription = "Home") },
            label = { Text("Home", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
            modifier = Modifier.testTag("nav_home_btn")
        )

        NavigationBarItem(
            selected = currentTab == "livetv",
            onClick = { onTabSelect("livetv") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color(0xFF002020),
                unselectedIconColor = SportsXSecondary,
                selectedTextColor = Color(0xFF002020),
                unselectedTextColor = SportsXSecondary,
                indicatorColor = SportsXTertiary
            ),
            icon = { Icon(imageVector = Icons.Default.LiveTv, contentDescription = "Live TV") },
            label = { Text("Live TV", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
            modifier = Modifier.testTag("nav_livetv_btn")
        )

        NavigationBarItem(
            selected = currentTab == "security",
            onClick = { onTabSelect("security") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color(0xFF002020),
                unselectedIconColor = SportsXSecondary,
                selectedTextColor = Color(0xFF002020),
                unselectedTextColor = SportsXSecondary,
                indicatorColor = SportsXTertiary
            ),
            icon = { Icon(imageVector = Icons.Default.Security, contentDescription = "Security Audit") },
            label = { Text("Security Log", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
            modifier = Modifier.testTag("nav_security_btn")
        )
    }
}

// --- ADMINISTRATIVE SECURITY STEALTH POPUP ---
@Composable
fun StealthAdminDialog(
    onDismiss: () -> Unit,
    onSubmitKey: (String) -> Boolean
) {
    var secretPassText by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, Color.Black, MaterialTheme.shapes.medium)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Terminal,
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier.size(36.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "SPORTSX CORE GATEWAY",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.Black
                )

                Text(
                    text = "Decryption Key Required. Unauthorized intrusion triggers logging sequence.",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = secretPassText,
                    onValueChange = { secretPassText = it },
                    placeholder = { Text("ENTER MASTER KEY...", color = Color.LightGray, fontFamily = FontFamily.Monospace) },
                    visualTransformation = PasswordVisualTransformation(),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, color = Color.Black),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stealth_key_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Black,
                        unfocusedBorderColor = Color.Gray,
                        focusedTextColor = Color.Black
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = "ABORT",
                            color = Color.Gray,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = {
                            val ok = onSubmitKey(secretPassText)
                            if (ok) {
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Black),
                        shape = MaterialTheme.shapes.extraSmall,
                        modifier = Modifier.testTag("submit_stealth_btn")
                    ) {
                        Text(
                            text = "DECRYPT",
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// --- DYNAMIC DIALOG ADD COORDINATES CRADLE ---
@Composable
fun AdminAddMatchDialog(
    onDismiss: () -> Unit,
    onAddSubmit: (String, String, String, String, String, String, String, String, String) -> Unit,
    flagEngine: (String) -> String
) {
    var teamA by remember { mutableStateOf("") }
    var teamB by remember { mutableStateOf("") }
    var teamACode by remember { mutableStateOf("") }
    var teamBCode by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Cricket") }
    var leagueName by remember { mutableStateOf("") }
    var streamUrl by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("LIVE") }
    var scoreState by remember { mutableStateOf("") }

    val categories = listOf("Cricket", "Football")
    val statuses = listOf("LIVE", "UPCOMING", "FINISHED")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .border(1.dp, Color(0xFFCBD5E1), MaterialTheme.shapes.medium)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Add Match Coordinates",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = SportsXPrimary
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = leagueName,
                    onValueChange = { leagueName = it },
                    label = { Text("League / Tournament Name") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_league_field")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = teamA,
                        onValueChange = { teamA = it },
                        label = { Text("Team A Name") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_teama_field")
                    )
                    OutlinedTextField(
                        value = teamACode,
                        onValueChange = { teamACode = it },
                        label = { Text("A Code (BD/IN)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_teamacode_field")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = teamB,
                        onValueChange = { teamB = it },
                        label = { Text("Team B Name") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_teamb_field")
                    )
                    OutlinedTextField(
                        value = teamBCode,
                        onValueChange = { teamBCode = it },
                        label = { Text("B Code (AU/GB)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_teambcode_field")
                    )
                }

                if (teamACode.isNotEmpty() || teamBCode.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Flags Render Sample: ${flagEngine(teamACode)} vs ${flagEngine(teamBCode)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SportsXAccentGreen,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = scoreState,
                    onValueChange = { scoreState = it },
                    label = { Text("Score or Start Time (e.g. 0-0)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_score_field")
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = streamUrl,
                    onValueChange = { streamUrl = it },
                    label = { Text("Live Video Stream Link (.m3u8 / HLS)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_stream_field")
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text("Sport Category:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SportsXTextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    categories.forEach { cat ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = category == cat,
                                onClick = { category = cat },
                                modifier = Modifier.testTag("radio_category_$cat")
                            )
                            Text(cat, fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text("Match Status:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SportsXTextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    statuses.forEach { st ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = status == st,
                                onClick = { status = st },
                                modifier = Modifier.testTag("radio_status_$st")
                            )
                            Text(st, fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("CANCEL", color = Color.Gray, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            if (teamA.isNotEmpty() && teamB.isNotEmpty() && leagueName.isNotEmpty()) {
                                onAddSubmit(teamA, teamB, teamACode, teamBCode, category, leagueName, streamUrl, status, scoreState)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SportsXPrimary)
                    ) {
                        Text("PUBLISH MATCH", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// --- DYNAMIC DIALOG EDIT COORDINATES CRADLE ---
@Composable
fun AdminEditMatchDialog(
    match: MatchEntity,
    onDismiss: () -> Unit,
    onEditSubmit: (MatchEntity) -> Unit,
    flagEngine: (String) -> String
) {
    var teamA by remember { mutableStateOf(match.teamA) }
    var teamB by remember { mutableStateOf(match.teamB) }
    var teamACode by remember { mutableStateOf(match.teamACountryCode) }
    var teamBCode by remember { mutableStateOf(match.teamBCountryCode) }
    var category by remember { mutableStateOf(match.category) }
    var leagueName by remember { mutableStateOf(match.leagueName) }
    var streamUrl by remember { mutableStateOf(match.streamUrl) }
    var status by remember { mutableStateOf(match.status) }
    var scoreState by remember { mutableStateOf(match.scoreState) }

    val categories = listOf("Cricket", "Football")
    val statuses = listOf("LIVE", "UPCOMING", "FINISHED")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .border(1.dp, Color(0xFFCBD5E1), MaterialTheme.shapes.medium)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Edit Match Coordinates",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = SportsXPrimary
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = leagueName,
                    onValueChange = { leagueName = it },
                    label = { Text("League / Tournament Name") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_league_field")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = teamA,
                        onValueChange = { teamA = it },
                        label = { Text("Team A Name") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_teama_field")
                    )
                    OutlinedTextField(
                        value = teamACode,
                        onValueChange = { teamACode = it },
                        label = { Text("A Code (BD/IN)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_teamacode_field")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = teamB,
                        onValueChange = { teamB = it },
                        label = { Text("Team B Name") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_teamb_field")
                    )
                    OutlinedTextField(
                        value = teamBCode,
                        onValueChange = { teamBCode = it },
                        label = { Text("B Code (AU/GB)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_teambcode_field")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = scoreState,
                    onValueChange = { scoreState = it },
                    label = { Text("Match score/state description") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_score_field")
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = streamUrl,
                    onValueChange = { streamUrl = it },
                    label = { Text("Live stream coordinate URL") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_stream_field")
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text("Sport Category:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SportsXTextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    categories.forEach { cat ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = category == cat,
                                onClick = { category = cat },
                                modifier = Modifier.testTag("radio_category_$cat")
                            )
                            Text(cat, fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text("Match Status:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SportsXTextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    statuses.forEach { st ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = status == st,
                                onClick = { status = st },
                                modifier = Modifier.testTag("radio_status_$st")
                            )
                            Text(st, fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("CANCEL", color = Color.Gray, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            if (teamA.isNotEmpty() && teamB.isNotEmpty() && leagueName.isNotEmpty()) {
                                onEditSubmit(
                                    match.copy(
                                        teamA = teamA,
                                        teamB = teamB,
                                        teamACountryCode = teamACode,
                                        teamBCountryCode = teamBCode,
                                        category = category,
                                        leagueName = leagueName,
                                        streamUrl = streamUrl,
                                        status = status,
                                        scoreState = scoreState
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SportsXPrimary)
                    ) {
                        Text("SAVE COORDINATES", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// --- SPORTSX UHD VIRTUAL STREAMING THEATER ---
@Composable
fun StreamingTheaterOverlay(
    match: MatchEntity,
    flagEngine: (String) -> String,
    onDismiss: () -> Unit,
    onReportAdClick: () -> Unit
) {
    var latency by remember { mutableStateOf(0.18f) }
    val formatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    var hlsStatus by remember { mutableStateOf("Initializing Demux engine...") }
    val mockChatUsers = listOf(
        "MessiFan99", "CricketGamer", "BdTigers1", "Ronald10", "StadiumPro", "StreamLover"
    )
    val mockMessages = listOf(
        "Incredible streaming quality, no buffering!",
        "BD Go Tigers! Go for the limit!",
        "OMG what a strike! 6 runs!",
        "Great defense on the field, love the stability",
        "Stream coordinates are extremely fluid on SportsX",
        "Best interface to watch live sports"
    )

    val activeChats = remember { mutableStateListOf<Pair<String, String>>() }

    // Latency fluctuate animation & mock chat feed simulator
    LaunchedEffect(Unit) {
        hlsStatus = "Resolving playlist manifest coordinates..."
        delay(600)
        hlsStatus = "Caching segments | Codec: H264 high-profile"
        delay(600)
        hlsStatus = "Low-latency buffer stabilized. Playback online."

        // Continually push live mock chats to simulate organic crowd excitement
        while (true) {
            delay(1500 + (1000..3000).random().toLong())
            latency = (15..28).random().toFloat() / 100f
            val user = mockChatUsers.random()
            val msg = mockMessages.random()
            if (activeChats.size > 14) {
                activeChats.removeAt(0)
            }
            activeChats.add(user to msg)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = SportsXPrimary),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .height(490.dp)
                .border(1.dp, Color(0xFF475569), MaterialTheme.shapes.medium)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Theater Screen Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1E293B))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(Color.Red, shape = CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "THEATER FEED - HD 1080P",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = Color.White
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close stream",
                        tint = Color.White,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onDismiss() }
                            .testTag("dismiss_stream_theater")
                    )
                }

                // Match Title Card Header Banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF334155))
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${flagEngine(match.teamACountryCode)} ${match.teamA} vs ${match.teamB} ${flagEngine(match.teamBCountryCode)}",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }

                // Simulated Interactive Video Frame
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    // Moving Graphic Equalizer simulated live signal lines inside Canvas
                    val infiniteTransition = rememberInfiniteTransition(label = "SignalLine")
                    val pulseHeight by infiniteTransition.animateFloat(
                        initialValue = 10f,
                        targetValue = 60f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(400, easing = LinearEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "PulsingStreamGraphic"
                    )

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(0.12f)
                    ) {
                        val strokeWidth = 1.dp.toPx()
                        for (i in 0..10) {
                            drawCircle(
                                color = Color.White,
                                radius = (pulseHeight * 2) + (i * 15f),
                                style = Stroke(width = strokeWidth)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.PlayCircle,
                            contentDescription = "Playing stream",
                            tint = SportsXAccentLive,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "LIVE VIDEO PLAYING SUCCESSFULLY",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = hlsStatus,
                            color = Color(0xFF94A3B8),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Tech telemetry metrics overlays
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "LATENCY: ${"%.2f".format(latency)}s (HLS Low)",
                            color = Color(0xFF10B981),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "FPS: 60.00 | AUTO",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Interactive Crowds Live Chat Room Feed Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1E293B))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "LIVE SPECTATORS CHAT (ONLINE)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = Color(0xFF94A3B8)
                    )
                    Text(
                        text = "Real-time Broadcast",
                        fontSize = 9.sp,
                        color = Color(0xFF10B981),
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Chat Messages cradle
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(Color(0xFF0F172A))
                        .padding(10.dp),
                    reverseLayout = true,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(activeChats.reversed()) { chat ->
                        Row(modifier = Modifier.padding(vertical = 2.dp)) {
                            Text(
                                text = "${chat.first}: ",
                                fontWeight = FontWeight.Black,
                                color = Color(0xFFFEB2B2),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = chat.second,
                                color = Color(0xFFE2E8F0),
                                fontSize = 11.sp
                            )
                        }
                    }
                    if (activeChats.isEmpty()) {
                        item {
                            Text(
                                text = "Waiting for spectator connection to cache...",
                                color = Color.Gray,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Interactive Monetization Ad Banner (Earn on every stream click!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFEF08A)) // Yellow dynamic ad banner background
                        .clickable { onReportAdClick() }
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = "Ad",
                        tint = Color(0xFF854D0E),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Match sponsored by SportsX Ads. Tap here to visit partner site!",
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF854D0E),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

// ColorsBorder token definitions
val ColorsBorderSecure = Color(0xFF0F172A)
