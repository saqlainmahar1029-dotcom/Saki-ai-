package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.VoiceNarrationController
import com.example.core.signOutUser
import com.example.data.AutomationState
import com.example.data.NexusRepository
import com.example.ui.components.AuthScreen
import com.example.ui.components.NexusGlassCard
import com.example.ui.screens.AgentsScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ResearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.MetallicMuted
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.Obsidian
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.PureIce
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.NexusDestination
import com.example.viewmodel.NexusViewModel
import com.example.viewmodel.StreamState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class NavItem(
    val destination: NexusDestination,
    val label: String,
    val icon: ImageVector,
)

private val COMPACT_BOTTOM_ITEMS = listOf(
    NavItem(NexusDestination.HOME, "Home", Icons.Filled.Home),
    NavItem(NexusDestination.ASSISTANT, "Assistant", Icons.Filled.AutoAwesome),
    NavItem(NexusDestination.STUDIO, "Studio", Icons.Filled.VideoLibrary),
    NavItem(NexusDestination.RESEARCH, "Research", Icons.Filled.TravelExplore),
    NavItem(NexusDestination.AGENTS, "Agents", Icons.Filled.Hub),
)

private val EXPANDED_RAIL_ITEMS = COMPACT_BOTTOM_ITEMS + listOf(
    NavItem(NexusDestination.ANALYTICS, "Analytics", Icons.Filled.Analytics),
    NavItem(NexusDestination.SETTINGS, "Settings", Icons.Filled.Settings),
)

@Composable
fun NexusApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedNexusShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName,
                userEmail = user.email,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedNexusShell(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val voiceController = remember(context) { VoiceNarrationController(context) }
    DisposableEffect(voiceController) {
        onDispose { voiceController.shutdown() }
    }
    val speakingId by voiceController.speakingId.collectAsStateWithLifecycle()

    val viewModel: NexusViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                NexusViewModel(
                    repository = NexusRepository(db),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail,
                )
            }
        }
    )

    val destination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val busyLabel by viewModel.busyLabel.collectAsStateWithLifecycle()
    val commentAnalysis by viewModel.commentAnalysisResult.collectAsStateWithLifecycle()
    val publicVideos by viewModel.publicChannelVideos.collectAsStateWithLifecycle()
    val imageGenState by viewModel.imageGenState.collectAsStateWithLifecycle()

    val profileState by viewModel.channelProfileState.collectAsStateWithLifecycle()
    val agentsState by viewModel.agentsState.collectAsStateWithLifecycle()
    val jobsState by viewModel.jobsState.collectAsStateWithLifecycle()
    val researchState by viewModel.researchState.collectAsStateWithLifecycle()
    val memoriesState by viewModel.memoriesState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val reportsState by viewModel.reportsState.collectAsStateWithLifecycle()
    val errorsState by viewModel.errorsState.collectAsStateWithLifecycle()
    val nichesState by viewModel.nichesState.collectAsStateWithLifecycle()
    val brandingState by viewModel.brandingState.collectAsStateWithLifecycle()

    val profile = (profileState as? StreamState.Success)?.data
    val agents = (agentsState as? StreamState.Success)?.data.orEmpty()
    val jobs = (jobsState as? StreamState.Success)?.data.orEmpty()
    val research = (researchState as? StreamState.Success)?.data.orEmpty()
    val memories = (memoriesState as? StreamState.Success)?.data.orEmpty()
    val messages = (messagesState as? StreamState.Success)?.data.orEmpty()
    val reports = (reportsState as? StreamState.Success)?.data.orEmpty()
    val errors = (errorsState as? StreamState.Success)?.data.orEmpty()
    val niches = (nichesState as? StreamState.Success)?.data.orEmpty()
    val branding = (brandingState as? StreamState.Success)?.data.orEmpty()

    // Native Back navigation from secondary screens to HOME
    BackHandler(enabled = destination != NexusDestination.HOME) {
        viewModel.navigate(NexusDestination.HOME)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        val isExpanded = maxWidth >= 600.dp

        val mainContent: @Composable () -> Unit = {
            Column(modifier = Modifier.fillMaxSize()) {
                // Status/Error Banner
                if (bannerMessage != null) {
                    NexusGlassCard(
                        borderAccent = ElectricCyan,
                        padding = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = bannerMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = PureIce,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { viewModel.dismissBanner() }) {
                                Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = MetallicSilver, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // First-load or stream error surfacing
                val topError = (profileState as? StreamState.Error)?.message
                    ?: (agentsState as? StreamState.Error)?.message
                if (topError != null) {
                    NexusGlassCard(
                        borderAccent = StatusCrimson,
                        padding = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Text(topError, style = MaterialTheme.typography.bodySmall, color = StatusCrimson)
                    }
                }

                if (profileState is StreamState.Loading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = ElectricCyan)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Syncing NEXUS AI Cloud...", style = MaterialTheme.typography.bodySmall, color = MetallicSilver)
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        when (destination) {
                            NexusDestination.HOME -> HomeScreen(
                                profile = profile,
                                agents = agents,
                                jobs = jobs,
                                research = research,
                                isBusy = isBusy,
                                busyLabel = busyLabel,
                                onStart = { viewModel.startAutomation() },
                                onPause = { viewModel.pauseAutomation() },
                                onResume = { viewModel.resumeAutomation() },
                                onStop = { viewModel.stopAutomation() },
                                onNavigate = { viewModel.navigate(it) },
                                onRunBranding = { viewModel.runBrandingGeneration() },
                                onRunNicheDiscovery = { viewModel.runNicheDiscovery() },
                            )
                            NexusDestination.ASSISTANT -> AssistantScreen(
                                messages = messages,
                                isBusy = isBusy,
                                busyLabel = busyLabel,
                                onSendCommand = { viewModel.sendAssistantCommand(it) },
                            )
                            NexusDestination.STUDIO -> StudioScreen(
                                jobs = jobs,
                                defaultLanguage = profile?.contentLanguage ?: "English",
                                isBusy = isBusy,
                                speakingId = speakingId,
                                imageGenState = imageGenState,
                                onGenerateJob = { topic, fmt, lang, style -> viewModel.generateVideoJob(topic, fmt, lang, style) },
                                onRetryJob = { viewModel.retryJob(it) },
                                onDeleteJob = { viewModel.deleteJob(it) },
                                onSpeakNarration = { id, text, lang -> voiceController.speak(id, text, lang) },
                                onGenerateThumbnailImage = { viewModel.attemptThumbnailImageGen(it) },
                                onResetImageGen = { viewModel.resetImageGen() },
                            )
                            NexusDestination.RESEARCH -> ResearchScreen(
                                profile = profile,
                                findings = research,
                                niches = niches,
                                branding = branding,
                                commentAnalysisResult = commentAnalysis,
                                isBusy = isBusy,
                                onRunResearch = { viewModel.runResearchScan(it) },
                                onRunNicheDiscovery = { viewModel.runNicheDiscovery() },
                                onSelectNiche = { viewModel.selectAndLockNiche(it) },
                                onRunBranding = { viewModel.runBrandingGeneration() },
                                onApplyBranding = { viewModel.applyBrandingConcept(it) },
                                onCreateJobFromTopic = { topic, fmt, lang, style ->
                                    viewModel.generateVideoJob(topic, fmt, lang, style)
                                    viewModel.navigate(NexusDestination.STUDIO)
                                },
                                onAnalyzeComments = { viewModel.analyzeComments(it) },
                            )
                            NexusDestination.AGENTS -> AgentsScreen(
                                agents = agents,
                                automationState = profile?.stateEnum() ?: AutomationState.IDLE,
                                isBusy = isBusy,
                                onTriggerAgent = { viewModel.triggerAgent(it) },
                            )
                            NexusDestination.ANALYTICS -> AnalyticsScreen(
                                jobs = jobs,
                                agents = agents,
                                research = research,
                                reports = reports,
                                publicChannelVideos = publicVideos,
                                isBusy = isBusy,
                                onGenerateDailyReport = { viewModel.generateDailyReport() },
                                onBack = { viewModel.navigate(NexusDestination.HOME) },
                            )
                            NexusDestination.SETTINGS -> SettingsScreen(
                                ownerEmail = viewModel.ownerEmailLabel,
                                profile = profile,
                                memories = memories,
                                errors = errors,
                                onUpdateChannel = { n, h, id, d -> viewModel.updateChannelIdentity(n, h, id, d) },
                                onFetchPublicRss = { viewModel.fetchPublicChannelUploads(it) },
                                onUpdatePrefs = { l, t, s, a -> viewModel.updateProductionPreferences(l, t, s, a) },
                                onAddMemory = { c, t, b -> viewModel.addMemory(c, t, b) },
                                onDeleteMemory = { viewModel.deleteMemory(it) },
                                onResolveError = { viewModel.resolveError(it) },
                                onSignOut = {
                                    voiceController.stop()
                                    signOutUser(credentialManager, scope)
                                },
                                onBack = { viewModel.navigate(NexusDestination.HOME) },
                            )
                        }
                    }
                }
            }
        }

        if (isExpanded) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = Obsidian,
                    contentColor = PureIce,
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .border(width = 1.dp, color = GraphiteBorder),
                ) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("NX", style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
                    Spacer(modifier = Modifier.height(18.dp))
                    EXPANDED_RAIL_ITEMS.forEach { item ->
                        NavigationRailItem(
                            selected = destination == item.destination,
                            onClick = { viewModel.navigate(item.destination) },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label, maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = PureIce,
                                selectedTextColor = ElectricCyan,
                                indicatorColor = ElectricBlue.copy(alpha = 0.25f),
                                unselectedIconColor = MetallicMuted,
                                unselectedTextColor = MetallicMuted,
                            ),
                        )
                    }
                }
                Scaffold(
                    containerColor = VoidBlack,
                    contentWindowInsets = WindowInsets.statusBars,
                    topBar = {
                        TopAppBar(
                            title = { Text("NEXUS AI", style = MaterialTheme.typography.titleLarge, color = PureIce) },
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = Obsidian.copy(alpha = 0.9f)),
                        )
                    },
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        mainContent()
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = VoidBlack,
                contentWindowInsets = WindowInsets.statusBars,
                topBar = {
                    TopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { viewModel.navigate(NexusDestination.HOME) },
                            ) {
                                Text(
                                    text = "NEXUS AI",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PureIce,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "STUDIO OS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { viewModel.navigate(NexusDestination.ANALYTICS) },
                                modifier = Modifier.testTag("nav_analytics_button"),
                            ) {
                                Icon(
                                    Icons.Filled.Analytics,
                                    contentDescription = "Analytics & Reports",
                                    tint = if (destination == NexusDestination.ANALYTICS) ElectricCyan else MetallicSilver,
                                )
                            }
                            IconButton(
                                onClick = { viewModel.navigate(NexusDestination.SETTINGS) },
                                modifier = Modifier.testTag("nav_settings_button"),
                            ) {
                                Icon(
                                    Icons.Filled.Settings,
                                    contentDescription = "Settings & Memory",
                                    tint = if (destination == NexusDestination.SETTINGS) ElectricCyan else MetallicSilver,
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Obsidian.copy(alpha = 0.94f),
                        ),
                    )
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = ObsidianElevated,
                        windowInsets = WindowInsets.navigationBars,
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                            .border(1.dp, GraphiteBorder, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
                    ) {
                        COMPACT_BOTTOM_ITEMS.forEach { item ->
                            val selected = destination == item.destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigate(item.destination) },
                                icon = {
                                    Icon(
                                        item.icon,
                                        contentDescription = item.label,
                                        modifier = Modifier.size(22.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = PureIce,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricBlue.copy(alpha = 0.28f),
                                    unselectedIconColor = MetallicMuted,
                                    unselectedTextColor = MetallicMuted,
                                ),
                                modifier = Modifier.testTag("nav_${item.destination.name.lowercase()}"),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    mainContent()
                }
            }
        }
    }
}
