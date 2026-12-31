package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.NotificationHelper
import com.example.core.PreferencesStore
import com.example.core.attemptAutoSignIn
import com.example.core.configureAppCheck
import com.example.core.performSignOut
import com.example.data.BostonRepository
import com.example.data.ChatRoom
import com.example.data.RoomPrivacy
import com.example.ui.components.BassEqualizerBars
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.CreateRoomDialog
import com.example.ui.screens.GeminiChatScreen
import com.example.ui.screens.GoogleAuthScreen
import com.example.ui.screens.LiveChatPane
import com.example.ui.screens.OwnerCommandScreen
import com.example.ui.screens.PrivateRoomJoinDialog
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RoomAdminDashboardDialog
import com.example.ui.screens.RoomsDirectoryPane
import com.example.ui.screens.VaultLockScreen
import com.example.ui.screens.VaultOnboardingScreen
import com.example.ui.theme.BostonPhonkTheme
import com.example.ui.theme.LocalPhonkExtras
import com.example.viewmodel.GeminiViewModel
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(val label: String, val icon: ImageVector) {
    CHATS("Chats", Icons.Rounded.ChatBubble),
    GEMINI("Gemini", Icons.Rounded.AutoAwesome),
    ALERTS("Alerts", Icons.Rounded.Notifications),
    PROFILE("Profile", Icons.Rounded.Person),
    OWNER("Owner", Icons.Rounded.AdminPanelSettings),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)
        NotificationHelper.ensureChannel(this)

        setContent {
            AppRoot()
        }
    }
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
            )
        }
    }

    val user = currentUser
    if (user == null) {
        BostonPhonkTheme(darkTheme = true) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                    GoogleAuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
                }
            }
        }
    } else {
        key(user.uid) {
            AuthenticatedBostonApp(
                currentUserId = user.uid,
                onSignOut = {
                    performSignOut(credentialManager, scope) {
                        currentUser = null
                    }
                },
            )
        }
    }
}

@Composable
private fun AuthenticatedBostonApp(
    currentUserId: String,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val mainViewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                MainViewModel(
                    repository = BostonRepository(db),
                    prefsStore = PreferencesStore(app),
                    currentUserId = currentUserId,
                )
            }
        }
    )
    val geminiViewModel: GeminiViewModel = viewModel(key = "gemini_$currentUserId")

    val localPrefs by mainViewModel.localPrefs.collectAsState()
    val profile by mainViewModel.profile.collectAsState()
    val profileLoaded by mainViewModel.profileLoaded.collectAsState()
    val allProfiles by mainViewModel.allProfiles.collectAsState()
    val rooms by mainViewModel.rooms.collectAsState()
    val invites by mainViewModel.invites.collectAsState()
    val notifications by mainViewModel.notifications.collectAsState()
    val activeRoomId by mainViewModel.activeRoomId.collectAsState()
    val messages by mainViewModel.messages.collectAsState()
    val busy by mainViewModel.busy.collectAsState()
    val bannerMessage by mainViewModel.bannerMessage.collectAsState()
    val isErrorBanner by mainViewModel.isErrorBanner.collectAsState()
    val vaultUnlocked by mainViewModel.vaultUnlocked.collectAsState()
    val liveConnected by mainViewModel.liveConnected.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                mainViewModel.onAppResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(notifications) {
        mainViewModel.triggerLocalNotificationsIfNew(context, notifications)
    }

    BostonPhonkTheme(
        darkTheme = localPrefs.darkMode,
        accentTheme = localPrefs.accentTheme,
    ) {
        val extras = LocalPhonkExtras.current
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            when {
                !profileLoaded -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(color = extras.glowPrimary)
                            Text("Syncing Boston Vault...", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                profile == null -> {
                    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                        VaultOnboardingScreen(
                            isVerifiedOwnerEmail = mainViewModel.isEmailVerifiedOwner,
                            busy = busy,
                            bannerMessage = bannerMessage,
                            isErrorBanner = isErrorBanner,
                            onSubmitMember = { name, code, pw, dob, accent, preset, bio ->
                                mainViewModel.completeMemberOnboarding(name, code, pw, dob, accent, preset, bio)
                            },
                            onSubmitOwner = { ownerName, pw, dob, accent ->
                                mainViewModel.completeOwnerSetup(ownerName, pw, dob, accent)
                            },
                            onSignOut = onSignOut,
                        )
                    }
                }
                profile?.banned == true && !mainViewModel.isOwner -> {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(48.dp))
                            Text("Account Suspended", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.error)
                            Text("Contact the Vault Host to restore access.", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                !vaultUnlocked -> {
                    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                        VaultLockScreen(
                            displayName = profile!!.displayName,
                            accentTheme = profile!!.accentTheme,
                            errorMessage = bannerMessage,
                            onUnlock = { username, pw -> mainViewModel.unlockVault(username, pw) },
                            onSignOut = onSignOut,
                        )
                    }
                }
                else -> {
                    MainAdaptiveShell(
                        mainViewModel = mainViewModel,
                        geminiViewModel = geminiViewModel,
                        profile = profile!!,
                        allProfiles = allProfiles,
                        rooms = rooms,
                        invites = invites,
                        notifications = notifications,
                        activeRoomId = activeRoomId,
                        messages = messages,
                        localPrefs = localPrefs,
                        busy = busy,
                        bannerMessage = bannerMessage,
                        isErrorBanner = isErrorBanner,
                        liveConnected = liveConnected,
                        currentUserId = currentUserId,
                        onSignOut = onSignOut,
                    )
                }
            }
        }
    }
}

@Composable
private fun MainAdaptiveShell(
    mainViewModel: MainViewModel,
    geminiViewModel: GeminiViewModel,
    profile: com.example.data.UserProfile,
    allProfiles: List<com.example.data.UserProfile>,
    rooms: List<ChatRoom>,
    invites: List<com.example.data.InviteCode>,
    notifications: List<com.example.data.NotificationItem>,
    activeRoomId: String?,
    messages: List<com.example.data.DecryptedMessage>,
    localPrefs: com.example.core.LocalPrefs,
    busy: Boolean,
    bannerMessage: String?,
    isErrorBanner: Boolean,
    liveConnected: Boolean,
    currentUserId: String,
    onSignOut: () -> Unit,
) {
    val extras = LocalPhonkExtras.current
    var selectedTab by remember { mutableStateOf(AppTab.CHATS) }
    var showCreateRoom by remember { mutableStateOf(false) }
    var passwordRoom by remember { mutableStateOf<ChatRoom?>(null) }
    var adminRoom by remember { mutableStateOf<ChatRoom?>(null) }

    val activeRoom = remember(rooms, activeRoomId) { rooms.firstOrNull { it.id == activeRoomId } }
    val unreadCount = remember(notifications) { notifications.count { !it.read } }
    val tabs = remember(mainViewModel.isOwner) {
        if (mainViewModel.isOwner) AppTab.entries else AppTab.entries.filter { it != AppTab.OWNER }
    }

    val onRoomTap: (ChatRoom) -> Unit = { room ->
        val isPriv = room.privacy == RoomPrivacy.PRIVATE.name
        val unlocked = mainViewModel.isRoomUnlocked(room)
        if (isPriv && !unlocked) {
            passwordRoom = room
        } else {
            mainViewModel.joinPublicOrOwnerRoom(room)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 720.dp

        if (!isExpanded && activeRoom != null && selectedTab == AppTab.CHATS) {
            BackHandler { mainViewModel.closeActiveRoom() }
        } else if (selectedTab != AppTab.CHATS) {
            BackHandler { selectedTab = AppTab.CHATS }
        }

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!isExpanded && !(activeRoom != null && selectedTab == AppTab.CHATS)) {
                    NavigationBar(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        tabs.forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                icon = {
                                    if (tab == AppTab.ALERTS && unreadCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$unreadCount") } }) {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                AnimatedVisibility(visible = !bannerMessage.isNullOrBlank()) {
                    val c = if (isErrorBanner) MaterialTheme.colorScheme.error else extras.glowCyan
                    Surface(
                        color = c.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, c.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { mainViewModel.clearBanner() },
                    ) {
                        Text(
                            text = bannerMessage.orEmpty(),
                            color = c,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }

                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (isExpanded) {
                        // Laptop / Tablet Navigation Rail
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            header = {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                ) {
                                    Text(
                                        text = "BP",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = extras.glowPrimary,
                                    )
                                    if (localPrefs.bassVisualizerEnabled) {
                                        BassEqualizerBars(
                                            modifier = Modifier.size(width = 34.dp, height = 16.dp),
                                            barCount = 6,
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            tabs.forEach { tab ->
                                NavigationRailItem(
                                    selected = selectedTab == tab,
                                    onClick = { selectedTab = tab },
                                    icon = {
                                        if (tab == AppTab.ALERTS && unreadCount > 0) {
                                            BadgedBox(badge = { Badge { Text("$unreadCount") } }) {
                                                Icon(tab.icon, contentDescription = tab.label)
                                            }
                                        } else {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("rail_${tab.name.lowercase()}"),
                                )
                            }
                        }
                    }

                    // Active Content Area
                    Crossfade(
                        targetState = selectedTab,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        label = "tab_crossfade",
                    ) { tab ->
                        when (tab) {
                            AppTab.CHATS -> {
                                if (isExpanded) {
                                    // Laptop Split-Pane Layout (WhatsApp Desktop Style)
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        RoomsDirectoryPane(
                                            rooms = rooms,
                                            currentUid = currentUserId,
                                            activeRoomId = activeRoom?.id,
                                            isOwner = mainViewModel.isOwner,
                                            bassEnabled = localPrefs.bassVisualizerEnabled,
                                            onRoomClick = onRoomTap,
                                            onCreateRoomClick = { showCreateRoom = true },
                                            modifier = Modifier.width(340.dp),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .fillMaxHeight()
                                                .background(MaterialTheme.colorScheme.outlineVariant)
                                        )
                                        if (activeRoom != null) {
                                            LiveChatPane(
                                                room = activeRoom,
                                                messages = messages,
                                                currentUid = currentUserId,
                                                isOwner = mainViewModel.isOwner,
                                                bassEnabled = localPrefs.bassVisualizerEnabled,
                                                showBackButton = false,
                                                onBack = { mainViewModel.closeActiveRoom() },
                                                onSendText = { mainViewModel.sendTextMessage(activeRoom, it) },
                                                onSendVoice = { b, d, w -> mainViewModel.sendVoiceNote(activeRoom, b, d, w) },
                                                onSendMedia = { b, n, m, k -> mainViewModel.sendFileOrImage(activeRoom, b, n, m, k) },
                                                onDeleteMessage = { mainViewModel.deleteMessage(activeRoom.id, it) },
                                                onOpenAdminPanel = { adminRoom = activeRoom },
                                                onRequestUnlockPassword = { passwordRoom = activeRoom },
                                                liveConnected = liveConnected,
                                                onReconnect = { mainViewModel.forceReconnectLiveSync() },
                                                modifier = Modifier.weight(1f),
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .background(MaterialTheme.colorScheme.background),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                                ) {
                                                    BassEqualizerBars(
                                                        modifier = Modifier.size(width = 140.dp, height = 42.dp),
                                                        barCount = 16,
                                                        active = localPrefs.bassVisualizerEnabled,
                                                    )
                                                    Text(
                                                        text = "SELECT A PHONK CHANNEL",
                                                        style = MaterialTheme.typography.titleLarge,
                                                        color = extras.glowCyan,
                                                    )
                                                    Text(
                                                        text = "Live E2EE chat, voice notes & files synced across devices.",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    if (activeRoom != null) {
                                        LiveChatPane(
                                            room = activeRoom,
                                            messages = messages,
                                            currentUid = currentUserId,
                                            isOwner = mainViewModel.isOwner,
                                            bassEnabled = localPrefs.bassVisualizerEnabled,
                                            showBackButton = true,
                                            onBack = { mainViewModel.closeActiveRoom() },
                                            onSendText = { mainViewModel.sendTextMessage(activeRoom, it) },
                                            onSendVoice = { b, d, w -> mainViewModel.sendVoiceNote(activeRoom, b, d, w) },
                                            onSendMedia = { b, n, m, k -> mainViewModel.sendFileOrImage(activeRoom, b, n, m, k) },
                                            onDeleteMessage = { mainViewModel.deleteMessage(activeRoom.id, it) },
                                            onOpenAdminPanel = { adminRoom = activeRoom },
                                            onRequestUnlockPassword = { passwordRoom = activeRoom },
                                            liveConnected = liveConnected,
                                            onReconnect = { mainViewModel.forceReconnectLiveSync() },
                                        )
                                    } else {
                                        RoomsDirectoryPane(
                                            rooms = rooms,
                                            currentUid = currentUserId,
                                            activeRoomId = null,
                                            isOwner = mainViewModel.isOwner,
                                            bassEnabled = localPrefs.bassVisualizerEnabled,
                                            onRoomClick = onRoomTap,
                                            onCreateRoomClick = { showCreateRoom = true },
                                        )
                                    }
                                }
                            }
                            AppTab.GEMINI -> {
                                GeminiChatScreen(
                                    geminiViewModel = geminiViewModel,
                                    bassEnabled = localPrefs.bassVisualizerEnabled,
                                )
                            }
                            AppTab.ALERTS -> {
                                AlertsScreen(
                                    items = notifications,
                                    onAlertClick = { n ->
                                        mainViewModel.markNotificationRead(n.id)
                                        if (n.roomId.isNotBlank()) {
                                            rooms.firstOrNull { it.id == n.roomId }?.let { r ->
                                                selectedTab = AppTab.CHATS
                                                onRoomTap(r)
                                            }
                                        }
                                    },
                                    onMarkAllRead = { mainViewModel.markAllNotificationsRead() },
                                )
                            }
                            AppTab.PROFILE -> {
                                ProfileScreen(
                                    profile = profile,
                                    localPrefs = localPrefs,
                                    busy = busy,
                                    onSaveProfile = { bio, preset, accent, status, b64 ->
                                        mainViewModel.updateMyProfile(bio, preset, accent, status, b64)
                                    },
                                    onChangePassword = { cur, next -> mainViewModel.changePassword(cur, next) },
                                    onToggleDarkMode = { mainViewModel.setDarkMode(it) },
                                    onToggleNotifications = { mainViewModel.setNotificationsEnabled(it) },
                                    onToggleBass = { mainViewModel.setBassVisualizerEnabled(it) },
                                    onLockVault = { mainViewModel.lockVault() },
                                    onSignOut = onSignOut,
                                )
                            }
                            AppTab.OWNER -> {
                                OwnerCommandScreen(
                                    invites = invites,
                                    allProfiles = allProfiles,
                                    rooms = rooms,
                                    busy = busy,
                                    onGenerateInvites = { p, l, c -> mainViewModel.generateInvites(p, l, c) },
                                    onToggleInvite = { id, act -> mainViewModel.toggleInvite(id, act) },
                                    onDeleteInvite = { id -> mainViewModel.deleteInvite(id) },
                                    onJumpToRoom = { r ->
                                        selectedTab = AppTab.CHATS
                                        mainViewModel.joinPublicOrOwnerRoom(r)
                                    },
                                    onDeleteRoom = { id -> mainViewModel.deleteRoom(id) },
                                    onEditMember = { uid, name, bio, accent, role, banned, status ->
                                        mainViewModel.ownerEditMember(uid, name, bio, accent, role, banned, status)
                                    },
                                    onDeleteMember = { uid -> mainViewModel.ownerDeleteMember(uid) },
                                    liveConnected = liveConnected,
                                    onReconnect = { mainViewModel.forceReconnectLiveSync() },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateRoom) {
        CreateRoomDialog(
            onDismiss = { showCreateRoom = false },
            onCreate = { name, desc, priv, pw, accent ->
                mainViewModel.createRoom(name, desc, priv, pw, accent)
                showCreateRoom = false
            },
        )
    }

    passwordRoom?.let { target ->
        PrivateRoomJoinDialog(
            room = target,
            isOwner = mainViewModel.isOwner,
            onDismiss = { passwordRoom = null },
            onJoinWithPassword = { pw ->
                mainViewModel.verifyAndJoinPrivateRoom(target, pw) {
                    passwordRoom = null
                }
            },
            onOwnerOverrideJoin = {
                mainViewModel.joinPublicOrOwnerRoom(target)
                passwordRoom = null
            },
        )
    }

    adminRoom?.let { target ->
        val freshRoom = rooms.firstOrNull { it.id == target.id } ?: target
        RoomAdminDashboardDialog(
            room = freshRoom,
            isOwner = mainViewModel.isOwner,
            onDismiss = { adminRoom = null },
            onUpdateSettings = { ann, slow, pw ->
                mainViewModel.updateRoomAdmin(freshRoom.id, ann, slow, pw)
            },
            onManageMember = { uid, name, action ->
                mainViewModel.manageRoomMember(freshRoom, uid, name, action)
            },
            onDeleteRoom = {
                mainViewModel.deleteRoom(freshRoom.id)
                adminRoom = null
            },
        )
    }
}
