package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.R
import com.example.game.AnimationSpeed
import com.example.game.AppUiTheme
import com.example.game.ColorAxis
import com.example.game.CpuDifficulty
import com.example.game.GameMode
import com.example.game.MatchReplaySession
import com.example.game.PieceStyle
import com.example.game.PlayerAvatar
import com.example.game.StarCorner
import com.example.online.OnlineRoom
import com.example.online.OnlineRoomRepository
import com.example.online.OnlineRoomStatus
import com.example.online.OnlineTurnWorkScheduler
import com.example.online.RoomNotificationHelper
import com.example.online.TurnNotificationStore
import com.example.online.attemptAutoSignIn
import com.example.online.authStateFlow
import com.example.online.onGoogleSignInClicked
import com.example.online.signOutFromGoogle
import com.example.ui.components.ArtisanalPanel
import com.example.ui.components.BoardVisualTheme
import com.example.ui.components.BrassRuleDivider
import com.example.ui.components.FloatingStatusBanner
import com.example.ui.components.GameModeBadgePill
import com.example.ui.components.GameModeSelectorCard
import com.example.ui.components.LobbyChatPreviewCard
import com.example.ui.components.LobbyPlayersCard
import com.example.ui.components.MarbleDot
import com.example.ui.components.OnlineCpuControlsCard
import com.example.ui.components.OnlineLobbyModeBar
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.PublicRoomsBrowserSection
import com.example.ui.components.RoomChatBottomSheet
import com.example.ui.components.RoomVisibilityToggleCard
import com.example.ui.components.ScreenTopHeader
import com.example.ui.components.StarColorSelectorPanel
import com.example.ui.components.TurnTimerBadgePill
import com.example.ui.components.TurnTimerSelectorCard
import com.example.ui.theme.DamasTheme
import com.example.viewmodel.DamasUiState
import com.example.viewmodel.HostRoomAlert
import com.example.viewmodel.OnlineFeatureUiState
import com.example.viewmodel.OnlineListUiState
import com.example.viewmodel.OnlineLobbyTab
import com.example.viewmodel.OnlineRoomViewModel
import com.example.viewmodel.SessionMode
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Auth-gated host for Online Cloud Multiplayer.
 * No Firestore listeners or ViewModels are instantiated while currentUser == null.
 */
@Composable
fun OnlineFeatureHost(
    preferredPlayerName: String,
    playerAvatar: PlayerAvatar,
    uiTheme: AppUiTheme,
    boardTheme: BoardVisualTheme,
    pieceStyle: PieceStyle,
    defaultCpuDifficulty: CpuDifficulty = CpuDifficulty.MEDIUM,
    animationsEnabled: Boolean,
    animationSpeed: AnimationSpeed,
    soundEnabled: Boolean,
    pendingRoomCodeToOpen: String? = null,
    onConsumedPendingRoomCode: () -> Unit = {},
    onSelectUiTheme: (AppUiTheme) -> Unit,
    onSelectBoardTheme: (BoardVisualTheme) -> Unit,
    onSelectPieceStyle: (PieceStyle) -> Unit,
    onToggleSound: () -> Unit,
    onPlayMenuSound: () -> Unit,
    onPlayPieceSelectSound: () -> Unit,
    onPlayPieceHopSound: (Int) -> Unit,
    onPlayRoomConnectedSound: () -> Unit,
    onPlayVictorySound: () -> Unit,
    onPlayMatchEndSound: () -> Unit,
    onPlayArcaneEventSound: () -> Unit = {},
    onLocalPlayerWonOnline: (String) -> Unit = {},
    onOpenReplay: (MatchReplaySession) -> Unit = {},
    onOpenProfile: () -> Unit,
    onOpenRules: () -> Unit,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        OnlineAuthScreen(
            onBack = onBackHome,
            modifier = modifier
        )
    } else {
        key(user.uid) {
            val onlineViewModel: OnlineRoomViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        OnlineRoomRepository(db).let { repo ->
                            OnlineRoomViewModel(
                                repository = repo,
                                currentUserId = user.uid,
                                defaultDisplayName = user.displayName?.take(18)?.ifBlank { "Jugador" } ?: "Jugador"
                            )
                        }
                    }
                }
            )
            LaunchedEffect(defaultCpuDifficulty) {
                onlineViewModel.syncDefaultCpuDifficulty(defaultCpuDifficulty)
            }
            OnlineAuthenticatedContent(
                userDisplayName = user.displayName ?: user.email ?: "Cuenta Google",
                preferredPlayerName = preferredPlayerName.ifBlank { user.displayName?.take(18) ?: "Jugador" },
                playerAvatar = playerAvatar,
                uiTheme = uiTheme,
                boardTheme = boardTheme,
                pieceStyle = pieceStyle,
                animationsEnabled = animationsEnabled,
                animationSpeed = animationSpeed,
                soundEnabled = soundEnabled,
                pendingRoomCodeToOpen = pendingRoomCodeToOpen,
                onConsumedPendingRoomCode = onConsumedPendingRoomCode,
                onSelectUiTheme = onSelectUiTheme,
                onSelectBoardTheme = onSelectBoardTheme,
                onSelectPieceStyle = onSelectPieceStyle,
                onToggleSound = onToggleSound,
                onPlayMenuSound = onPlayMenuSound,
                onPlayPieceSelectSound = onPlayPieceSelectSound,
                onPlayPieceHopSound = onPlayPieceHopSound,
                onPlayRoomConnectedSound = onPlayRoomConnectedSound,
                onPlayVictorySound = onPlayVictorySound,
                onPlayMatchEndSound = onPlayMatchEndSound,
                onPlayArcaneEventSound = onPlayArcaneEventSound,
                onLocalPlayerWonOnline = onLocalPlayerWonOnline,
                onOpenReplay = onOpenReplay,
                onOpenProfile = onOpenProfile,
                viewModel = onlineViewModel,
                onOpenRules = onOpenRules,
                onBackHome = onBackHome,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun OnlineAuthScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val ui = DamasTheme.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {},
            onUnauthenticated = {}
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            ScreenTopHeader(
                title = "Jugar Online",
                subtitle = "Con amigos en cualquier red",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ArtisanalPanel(
                    highlighted = false,
                    cornerRadius = 22.dp,
                    contentPadding = 24.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(ui.bgCardDeep)
                                .border(1.dp, ui.borderSubtle, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                tint = ui.accent,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            StarCorner.entries.forEach { MarbleDot(corner = it, size = 12.dp) }
                        }

                        Text(
                            text = "Salas Online en Vivo",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Inicia sesión con Google para crear salas con código de 6 letras, guardar tu perfil y jugar desde cualquier red.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        if (authError != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = authError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                authError = null
                                isSigningIn = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = { isSigningIn = false },
                                    onAuthError = { msg ->
                                        isSigningIn = false
                                        authError = msg
                                    },
                                    onAuthCancelled = { isSigningIn = false }
                                )
                            },
                            enabled = !isSigningIn,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ui.accent,
                                contentColor = ui.onAccent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("google_sign_in_button")
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp,
                                    color = ui.onAccent
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Conectando...", style = MaterialTheme.typography.titleMedium)
                            } else {
                                Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Continuar con Google",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineAuthenticatedContent(
    userDisplayName: String,
    preferredPlayerName: String,
    playerAvatar: PlayerAvatar,
    uiTheme: AppUiTheme,
    boardTheme: BoardVisualTheme,
    pieceStyle: PieceStyle,
    animationsEnabled: Boolean,
    animationSpeed: AnimationSpeed,
    soundEnabled: Boolean,
    pendingRoomCodeToOpen: String? = null,
    onConsumedPendingRoomCode: () -> Unit = {},
    onSelectUiTheme: (AppUiTheme) -> Unit,
    onSelectBoardTheme: (BoardVisualTheme) -> Unit,
    onSelectPieceStyle: (PieceStyle) -> Unit,
    onToggleSound: () -> Unit,
    onPlayMenuSound: () -> Unit,
    onPlayPieceSelectSound: () -> Unit,
    onPlayPieceHopSound: (Int) -> Unit,
    onPlayRoomConnectedSound: () -> Unit,
    onPlayVictorySound: () -> Unit,
    onPlayMatchEndSound: () -> Unit,
    onPlayArcaneEventSound: () -> Unit = {},
    onLocalPlayerWonOnline: (String) -> Unit = {},
    onOpenReplay: (MatchReplaySession) -> Unit = {},
    onOpenProfile: () -> Unit,
    viewModel: OnlineRoomViewModel,
    onOpenRules: () -> Unit,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val myRoomsState by viewModel.myRoomsState.collectAsStateWithLifecycle()
    val publicRoomsState by viewModel.publicRoomsState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(Unit) {
        OnlineTurnWorkScheduler.ensurePeriodicTurnSync(context)
        viewModel.runSilentExpiredRoomsCleanup()
    }

    LaunchedEffect(pendingRoomCodeToOpen) {
        if (!pendingRoomCodeToOpen.isNullOrBlank()) {
            viewModel.openExistingRoom(pendingRoomCodeToOpen)
            onConsumedPendingRoomCode()
        }
    }

    var presenceNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(5_000L)
            presenceNowMs = System.currentTimeMillis()
        }
    }

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    presenceNowMs = System.currentTimeMillis()
                    viewModel.setForegroundPresence(true)
                }
                Lifecycle.Event.ON_STOP -> {
                    viewModel.setForegroundPresence(false)
                    val rooms = (viewModel.myRoomsState.value as? OnlineListUiState.Success)?.rooms.orEmpty()
                    val hasOngoingRoom = viewModel.uiState.value.activeRoom != null ||
                        rooms.any { it.parsedStatus != OnlineRoomStatus.FINISHED }
                    if (hasOngoingRoom) {
                        OnlineTurnWorkScheduler.ensurePeriodicTurnSync(context)
                        OnlineTurnWorkScheduler.scheduleQuickBackgroundCheck(context)
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        viewModel.setForegroundPresence(
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        )
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.setForegroundPresence(false)
        }
    }

    val activeRoom = uiState.activeRoom
    val activeGame = activeRoom
        ?.takeIf { it.parsedStatus != OnlineRoomStatus.WAITING }
        ?.toGameState(nowMs = presenceNowMs, selfActiveUid = viewModel.currentUserId)

    // Keep deduplication store in sync with turns and waiting rooms currently visible in foreground.
    LaunchedEffect(
        activeRoom?.roomCode,
        activeRoom?.parsedStatus,
        activeRoom?.moveCount,
        activeRoom?.currentTurnUid,
        activeRoom?.totalPlayerCount,
        activeRoom?.isReadyToStart
    ) {
        if (activeRoom == null) return@LaunchedEffect
        if (activeRoom.parsedStatus == OnlineRoomStatus.PLAYING && activeRoom.currentTurnUid == viewModel.currentUserId) {
            TurnNotificationStore.markTurnNotifiedOrSeen(context, activeRoom.roomCode, activeRoom.moveCount)
        } else if (activeRoom.parsedStatus == OnlineRoomStatus.WAITING && activeRoom.hostUid == viewModel.currentUserId) {
            TurnNotificationStore.setLastSeenWaitingMembers(context, activeRoom.roomCode, activeRoom.totalPlayerCount)
            TurnNotificationStore.setWaitingReadyNotified(context, activeRoom.roomCode, activeRoom.isReadyToStart)
        }
    }

    var hasNotifPermission by remember(context) {
        mutableStateOf(RoomNotificationHelper.hasNotificationPermission(context))
    }
    var hasPromptedNotifPermission by remember { mutableStateOf(false) }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || RoomNotificationHelper.hasNotificationPermission(context)
        if (hasNotifPermission) {
            RoomNotificationHelper.ensureChannel(context)
        }
    }

    LaunchedEffect(activeRoom?.roomCode, activeRoom?.parsedStatus) {
        val inOngoingRoom = activeRoom != null && activeRoom.parsedStatus != OnlineRoomStatus.FINISHED
        if (inOngoingRoom && !hasNotifPermission && !hasPromptedNotifPermission &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            hasPromptedNotifPermission = true
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.hostAlerts.collect { alert ->
            when (alert) {
                is HostRoomAlert.PlayerJoined -> {
                    TurnNotificationStore.setLastSeenWaitingMembers(context, alert.roomCode, alert.playerCount)
                    onPlayRoomConnectedSound()
                    RoomNotificationHelper.notifyPlayerJoined(
                        context = context,
                        roomCode = alert.roomCode,
                        playerName = alert.playerName,
                        playerCount = alert.playerCount,
                        maxPlayers = alert.maxPlayers,
                        isRoomFull = alert.isRoomFull
                    )
                }
                is HostRoomAlert.PlayerReady -> {
                    if (alert.allReady) {
                        TurnNotificationStore.setWaitingReadyNotified(context, alert.roomCode, true)
                    }
                    onPlayRoomConnectedSound()
                    RoomNotificationHelper.notifyRoomReady(
                        context = context,
                        roomCode = alert.roomCode,
                        playerName = alert.playerName,
                        readyGuests = alert.readyGuests,
                        totalGuests = alert.totalGuests,
                        allReady = alert.allReady
                    )
                }
                is HostRoomAlert.NewChatMessage -> {
                    if (alert.inForeground) {
                        onPlayMenuSound()
                    } else {
                        RoomNotificationHelper.notifyChatMessage(
                            context = context,
                            roomCode = alert.roomCode,
                            senderName = alert.senderName,
                            text = alert.text
                        )
                    }
                }
                is HostRoomAlert.YourTurn -> {
                    if (!TurnNotificationStore.hasNotifiedOrSeenTurn(context, alert.roomCode, alert.moveCount)) {
                        TurnNotificationStore.markTurnNotifiedOrSeen(context, alert.roomCode, alert.moveCount)
                        onPlayRoomConnectedSound()
                        RoomNotificationHelper.notifyYourTurn(
                            context = context,
                            roomCode = alert.roomCode,
                            previousPlayerName = alert.previousPlayerName,
                            moveCount = alert.moveCount.toInt()
                        )
                    }
                }
            }
        }
    }

    var lastSoundRoomCode by remember { mutableStateOf<String?>(null) }
    var lastSoundStatus by remember { mutableStateOf<OnlineRoomStatus?>(null) }
    var lastSoundMemberCount by remember { mutableStateOf(0) }
    var lastEndedSoundRoomCode by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(activeRoom?.roomCode, activeRoom?.parsedStatus, activeRoom?.memberUids?.size) {
        if (activeRoom == null) {
            lastSoundRoomCode = null
            lastSoundStatus = null
            lastSoundMemberCount = 0
            return@LaunchedEffect
        }
        val code = activeRoom.roomCode
        val status = activeRoom.parsedStatus
        val members = activeRoom.memberUids.size

        if (lastSoundRoomCode != code) {
            onPlayRoomConnectedSound()
        } else {
            if (members > lastSoundMemberCount && status == OnlineRoomStatus.WAITING && activeRoom.hostUid != viewModel.currentUserId) {
                onPlayRoomConnectedSound()
            }
            if (lastSoundStatus == OnlineRoomStatus.WAITING && status == OnlineRoomStatus.PLAYING) {
                onPlayRoomConnectedSound()
            }
            if (
                lastSoundStatus != OnlineRoomStatus.FINISHED &&
                status == OnlineRoomStatus.FINISHED &&
                lastEndedSoundRoomCode != code
            ) {
                lastEndedSoundRoomCode = code
                if (activeRoom.winnerUid == viewModel.currentUserId) {
                    onPlayVictorySound()
                    onLocalPlayerWonOnline(code)
                } else {
                    onPlayMatchEndSound()
                }
            }
        }
        lastSoundRoomCode = code
        lastSoundStatus = status
        lastSoundMemberCount = members
    }

    LaunchedEffect(uiState.selectedHole) {
        if (uiState.selectedHole != null) {
            onPlayPieceSelectSound()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (activeRoom != null && activeGame != null) {
            val myPlayer = activeRoom.parsedPlayers.firstOrNull { it.uid == viewModel.currentUserId }
            val endSummary = when {
                activeRoom.isTimedOutEnd -> {
                    val timedOut = activeRoom.endedByName?.ifBlank { "Un jugador" } ?: "Un jugador"
                    "$timedOut agotó su reloj · ¡Victoria por tiempo!"
                }
                activeRoom.isResigned -> {
                    val quitter = activeRoom.endedByName?.ifBlank { "Un jugador" } ?: "Un jugador"
                    "$quitter se rindió tras ${activeGame.moveCount} jugadas."
                }
                activeRoom.isTerminated -> {
                    val closer = activeRoom.endedByName?.ifBlank { "El anfitrión" } ?: "El anfitrión"
                    "Partida finalizada y cerrada por $closer tras ${activeGame.moveCount} jugadas."
                }
                else -> null
            }
            val syntheticState = DamasUiState(
                sessionMode = SessionMode.ONLINE_CLOUD,
                playerAvatar = playerAvatar,
                uiTheme = uiTheme,
                boardTheme = boardTheme,
                pieceStyle = pieceStyle,
                animationsEnabled = animationsEnabled,
                animationSpeed = animationSpeed,
                soundEnabled = soundEnabled,
                localSlot = myPlayer?.slot?.toInt() ?: -1,
                isHost = activeRoom.hostUid == viewModel.currentUserId,
                gameState = activeGame,
                selectedHole = uiState.selectedHole,
                validMoves = uiState.validMoves,
                boardRotationDegrees = uiState.boardRotationDegrees,
                animatingMarble = uiState.animatingMarble,
                canUndo = false,
                matchEndedWithoutWinner = activeRoom.isTerminated,
                matchEndSummary = endSummary
            )

            GameScreen(
                state = syntheticState,
                roomCodeBadge = activeRoom.roomCode,
                onHoleTapped = viewModel::onHoleTapped,
                onRotateBoard = {
                    onPlayMenuSound()
                    viewModel.rotateBoardClockwise()
                },
                onUndoMove = {},
                onOpenRules = onOpenRules,
                onRematch = {
                    onPlayMenuSound()
                    viewModel.leaveCurrentRoom()
                    viewModel.createRoom(preferredPlayerName, playerAvatar.id)
                },
                onExitToHome = {
                    onPlayMenuSound()
                    viewModel.leaveCurrentRoom()
                },
                onSurrenderMatch = viewModel::surrenderActiveMatch,
                onTerminateMatch = viewModel::terminateActiveMatch,
                uiTheme = uiTheme,
                boardTheme = boardTheme,
                pieceStyle = pieceStyle,
                animationsEnabled = animationsEnabled,
                animationSpeed = animationSpeed,
                soundEnabled = soundEnabled,
                onSelectUiTheme = onSelectUiTheme,
                onSelectBoardTheme = onSelectBoardTheme,
                onSelectPieceStyle = onSelectPieceStyle,
                onToggleSound = onToggleSound,
                onOpenSettings = onOpenProfile,
                onHopLanded = onPlayPieceHopSound,
                onAnimationFinished = viewModel::onBoardAnimationFinished,
                onCastArcanePower = viewModel::castArcanePower,
                onPlayArcaneEventSound = onPlayArcaneEventSound,
                turnRemainingSeconds = uiState.turnRemainingSeconds,
                blitzClocksBySlot = uiState.blitzClocksBySlot,
                timeoutNotice = uiState.timeoutNotice,
                showChatAction = true,
                unreadChatCount = uiState.unreadChatCount,
                onOpenChat = {
                    onPlayMenuSound()
                    viewModel.setChatOpen(true)
                },
                onOpenReplay = activeRoom.toReplaySession(viewModel.currentUserId)?.let { session ->
                    {
                        onPlayMenuSound()
                        onOpenReplay(session)
                    }
                }
            )
        } else {
            OnlineLobbyScreen(
                userDisplayName = userDisplayName,
                preferredPlayerName = preferredPlayerName,
                playerAvatar = playerAvatar,
                currentUserId = viewModel.currentUserId,
                presenceNowMs = presenceNowMs,
                hasNotifPermission = hasNotifPermission,
                state = uiState,
                myRoomsState = myRoomsState,
                publicRoomsState = publicRoomsState,
                onOpenProfile = onOpenProfile,
                onRequestNotifPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onToggleReady = {
                    onPlayMenuSound()
                    viewModel.toggleMyReadyStatus()
                },
                onOpenChat = {
                    onPlayMenuSound()
                    viewModel.setChatOpen(true)
                },
                onSelectTab = {
                    onPlayMenuSound()
                    viewModel.selectLobbyTab(it)
                },
                onSelectCreateVisibility = {
                    onPlayMenuSound()
                    viewModel.selectCreateVisibility(it)
                },
                onSelectCreateGameMode = {
                    onPlayMenuSound()
                    viewModel.selectCreateGameMode(it)
                },
                onSelectCreateTurnTimerSeconds = {
                    onPlayMenuSound()
                    viewModel.selectCreateTurnTimerSeconds(it)
                },
                onSelectCreateBlitzSeconds = {
                    onPlayMenuSound()
                    viewModel.selectCreateBlitzSeconds(it)
                },
                onSelectPublicFilterPlayers = {
                    onPlayMenuSound()
                    viewModel.selectPublicFilterPlayers(it)
                },
                onSelectPublicFilterGameMode = {
                    onPlayMenuSound()
                    viewModel.selectPublicFilterGameMode(it)
                },
                onSelectWaitingVisibility = {
                    onPlayMenuSound()
                    viewModel.setWaitingRoomVisibility(it)
                },
                onJoinPublicRoom = { room ->
                    onPlayMenuSound()
                    if (viewModel.currentUserId in room.memberUids) {
                        viewModel.openExistingRoom(room.roomCode)
                    } else {
                        viewModel.joinRoomByCode(room.roomCode, preferredPlayerName, playerAvatar.id)
                    }
                },
                onCreatePublicRoomShortcut = {
                    onPlayMenuSound()
                    viewModel.selectCreateVisibility(true)
                    viewModel.selectLobbyTab(OnlineLobbyTab.CREATE)
                },
                onSelectMaxPlayers = {
                    onPlayMenuSound()
                    viewModel.selectMaxPlayers(it)
                },
                onSelectCreateBotCount = {
                    onPlayMenuSound()
                    viewModel.selectCreateBotCount(it)
                },
                onSelectCreateCpuDifficulty = {
                    onPlayMenuSound()
                    viewModel.selectCreateCpuDifficulty(it)
                },
                onSelectCreateAxis = {
                    onPlayMenuSound()
                    viewModel.selectCreateAxis(it)
                },
                onSelectCreateTriangleFor3 = {
                    onPlayMenuSound()
                    viewModel.selectCreateTriangleFor3(it)
                },
                onSelectCreateCorner = {
                    onPlayMenuSound()
                    viewModel.selectCreateCorner(it)
                },
                onSelectWaitingAxis = {
                    onPlayMenuSound()
                    viewModel.selectWaitingRoomAxis(it)
                },
                onSelectWaitingTriangleFor3 = {
                    onPlayMenuSound()
                    viewModel.selectWaitingRoomTriangleFor3(it)
                },
                onSelectWaitingCorner = {
                    onPlayMenuSound()
                    viewModel.selectWaitingRoomCorner(it)
                },
                onSelectWaitingBotCount = {
                    onPlayMenuSound()
                    viewModel.setWaitingRoomBotCount(it)
                },
                onRemoveWaitingBot = { botUid ->
                    onPlayMenuSound()
                    viewModel.removeWaitingRoomBot(botUid)
                },
                onSelectWaitingCpuDifficulty = {
                    onPlayMenuSound()
                    viewModel.setWaitingRoomCpuDifficulty(it)
                },
                onJoinCodeChange = viewModel::updateJoinCode,
                onCreateRoom = {
                    onPlayMenuSound()
                    viewModel.createRoom(preferredPlayerName, playerAvatar.id)
                },
                onJoinRoom = {
                    onPlayMenuSound()
                    viewModel.joinRoomByCode(uiState.joinCodeInput, preferredPlayerName, playerAvatar.id)
                },
                onOpenExistingRoom = {
                    onPlayMenuSound()
                    viewModel.openExistingRoom(it)
                },
                onOpenReplay = { session ->
                    onPlayMenuSound()
                    onOpenReplay(session)
                },
                onRefreshMyRooms = {
                    onPlayMenuSound()
                    viewModel.refreshMyRooms()
                },
                onRefreshPublicRooms = {
                    onPlayMenuSound()
                    viewModel.refreshPublicRooms()
                },
                onDeleteRoom = {
                    onPlayMenuSound()
                    viewModel.deleteRoomFromList(it)
                },
                onStartMatch = {
                    onPlayMenuSound()
                    viewModel.startActiveMatch()
                },
                onLeaveWaitingRoom = {
                    onPlayMenuSound()
                    viewModel.leaveCurrentRoom()
                },
                onSignOut = {
                    onPlayMenuSound()
                    scope.launch {
                        OnlineTurnWorkScheduler.cancelAll(context)
                        TurnNotificationStore.clearAll(context)
                        viewModel.prepareForSignOut()
                        signOutFromGoogle(credentialManager, scope)
                    }
                },
                onBack = {
                    onPlayMenuSound()
                    if (uiState.activeRoomCode != null) {
                        viewModel.leaveCurrentRoom()
                    } else {
                        onBackHome()
                    }
                }
            )
        }

        if (activeRoom != null && uiState.isChatOpen) {
            val onlineCount = activeRoom.memberUids.count { uid ->
                activeRoom.isMemberOnline(uid, presenceNowMs, viewModel.currentUserId)
            }.coerceAtLeast(1)
            RoomChatBottomSheet(
                roomCode = activeRoom.roomCode,
                currentUserId = viewModel.currentUserId,
                messages = uiState.chatMessages,
                isSending = uiState.isSendingChat,
                onlineCount = onlineCount,
                isArcaneMode = activeRoom.parsedGameMode == GameMode.ARCANE,
                onSendMessage = { text ->
                    viewModel.sendChatMessage(text, preferredPlayerName, playerAvatar.id)
                },
                onDismiss = { viewModel.setChatOpen(false) }
            )
        }

        FloatingStatusBanner(
            banner = uiState.banner,
            onDismiss = viewModel::dismissBanner,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

@Composable
private fun OnlineLobbyScreen(
    userDisplayName: String,
    preferredPlayerName: String,
    playerAvatar: PlayerAvatar,
    currentUserId: String,
    presenceNowMs: Long,
    hasNotifPermission: Boolean,
    state: OnlineFeatureUiState,
    myRoomsState: OnlineListUiState,
    publicRoomsState: OnlineListUiState,
    onOpenProfile: () -> Unit,
    onRequestNotifPermission: () -> Unit,
    onToggleReady: () -> Unit,
    onOpenChat: () -> Unit,
    onSelectTab: (OnlineLobbyTab) -> Unit,
    onSelectCreateVisibility: (Boolean) -> Unit,
    onSelectCreateGameMode: (GameMode) -> Unit,
    onSelectCreateTurnTimerSeconds: (Int) -> Unit,
    onSelectCreateBlitzSeconds: (Int) -> Unit,
    onSelectPublicFilterPlayers: (Int?) -> Unit,
    onSelectPublicFilterGameMode: (GameMode?) -> Unit,
    onSelectWaitingVisibility: (Boolean) -> Unit,
    onJoinPublicRoom: (OnlineRoom) -> Unit,
    onCreatePublicRoomShortcut: () -> Unit,
    onSelectMaxPlayers: (Int) -> Unit,
    onSelectCreateBotCount: (Int) -> Unit,
    onSelectCreateCpuDifficulty: (CpuDifficulty) -> Unit,
    onSelectCreateAxis: (ColorAxis) -> Unit,
    onSelectCreateTriangleFor3: (Boolean) -> Unit,
    onSelectCreateCorner: (StarCorner) -> Unit,
    onSelectWaitingAxis: (ColorAxis) -> Unit,
    onSelectWaitingTriangleFor3: (Boolean) -> Unit,
    onSelectWaitingCorner: (StarCorner) -> Unit,
    onSelectWaitingBotCount: (Int) -> Unit,
    onRemoveWaitingBot: (String) -> Unit,
    onSelectWaitingCpuDifficulty: (CpuDifficulty) -> Unit,
    onJoinCodeChange: (String) -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
    onOpenExistingRoom: (String) -> Unit,
    onOpenReplay: (MatchReplaySession) -> Unit,
    onRefreshMyRooms: () -> Unit,
    onRefreshPublicRooms: () -> Unit,
    onDeleteRoom: (OnlineRoom) -> Unit,
    onStartMatch: () -> Unit,
    onLeaveWaitingRoom: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val ui = DamasTheme.palette
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            ScreenTopHeader(
                title = "Jugar Online",
                subtitle = preferredPlayerName,
                onBack = onBack,
                trailing = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onOpenProfile)
                                .testTag("online_profile_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            PlayerAvatarBadge(
                                avatar = playerAvatar,
                                size = 38.dp,
                                ringColor = ui.accent
                            )
                        }
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("online_sign_out_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ui.bgCardBottom)
                                    .border(1.dp, ui.borderSubtle, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Cerrar sesión de Google",
                                    tint = ui.textSecondary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            )

            val waitingRoom = state.activeRoom
            if (waitingRoom != null) {
                val isHost = waitingRoom.hostUid == currentUserId
                val players = waitingRoom.parsedPlayers.map { rec ->
                    rec.toPlayerInfo(
                        isOnline = waitingRoom.isMemberOnline(
                            uid = rec.uid,
                            nowMs = presenceNowMs,
                            selfActiveUid = currentUserId
                        ),
                        isReady = waitingRoom.isMemberReady(rec.uid)
                    )
                }
                val amReady = waitingRoom.parsedReadyMap[currentUserId] == true
                val localRecord = waitingRoom.parsedPlayers.firstOrNull { it.uid == currentUserId }
                val localSlot = localRecord?.slot?.toInt() ?: 0
                val myCorner = StarCorner.fromId(localRecord?.cornerId?.toInt() ?: 0)
                val activeCorners = waitingRoom.parsedActiveCorners
                val seatLabels = players.associate { it.corner to it.name }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ArtisanalPanel(
                        highlighted = true,
                        cornerRadius = 22.dp,
                        contentPadding = 20.dp
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "CÓDIGO DE SALA",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                    color = ui.accent
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (waitingRoom.isPublic) ui.statusSuccess.copy(alpha = 0.20f) else ui.accent.copy(alpha = 0.16f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (waitingRoom.isPublic) ui.statusSuccess.copy(alpha = 0.65f) else ui.accent.copy(alpha = 0.45f)
                                    )
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (waitingRoom.isPublic) Icons.Rounded.Public else Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = if (waitingRoom.isPublic) ui.statusSuccess else ui.accentBright,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = if (waitingRoom.isPublic) "PÚBLICA" else "PRIVADA",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.8.sp
                                            ),
                                            color = if (waitingRoom.isPublic) ui.statusSuccess else ui.accentBright
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GameModeBadgePill(
                                    gameMode = waitingRoom.parsedGameMode,
                                    compact = false,
                                    blitzSeconds = if (waitingRoom.parsedGameMode == GameMode.BLITZ) waitingRoom.parsedBlitzSeconds else null
                                )
                                if (waitingRoom.parsedGameMode != GameMode.BLITZ) {
                                    TurnTimerBadgePill(
                                        turnTimerSeconds = waitingRoom.turnTimer.toInt(),
                                        compact = false
                                    )
                                }
                            }
                            Text(
                                text = waitingRoom.roomCode,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    letterSpacing = 6.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ui.accentBright,
                                modifier = Modifier.testTag("online_room_code_text")
                            )
                            Text(
                                text = if (waitingRoom.isPublic) {
                                    "Visible en Salas Públicas y también accesible con este código."
                                } else {
                                    "Comparte este código para invitar desde cualquier red."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(waitingRoom.roomCode))
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("online_copy_code_button")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copiar", style = MaterialTheme.typography.labelLarge)
                                }
                                Button(
                                    onClick = {
                                        val kind = if (waitingRoom.isPublic) "sala pública" else "sala privada"
                                        val shareText = "¡Únete a mi $kind de Damas Arcanas online! Código: ${waitingRoom.roomCode}"
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Compartir código de sala"))
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ui.accent,
                                        contentColor = ui.onAccent
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("online_share_code_button")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "Compartir",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }

                    RoomVisibilityToggleCard(
                        isPublic = waitingRoom.isPublic,
                        canToggle = isHost,
                        enabled = !state.isBusy,
                        onSelectPublic = onSelectWaitingVisibility
                    )

                    StarColorSelectorPanel(
                        playerCount = waitingRoom.maxPlayers.toInt(),
                        activeCorners = activeCorners,
                        myCorner = myCorner,
                        seatLabels = seatLabels,
                        canChangeLines = isHost,
                        onSelectAxis = onSelectWaitingAxis,
                        onSelectTriangleFor3 = onSelectWaitingTriangleFor3,
                        onSelectCorner = onSelectWaitingCorner
                    )

                    LobbyPlayersCard(
                        players = players,
                        localSlot = localSlot,
                        maxSeats = waitingRoom.maxPlayers.toInt(),
                        onRemoveBotSlot = if (isHost) { slot ->
                            waitingRoom.parsedPlayers
                                .firstOrNull { it.bot && it.slot.toInt() == slot }
                                ?.let { onRemoveWaitingBot(it.uid) }
                        } else null
                    )

                    if (isHost) {
                        OnlineCpuControlsCard(
                            botCount = waitingRoom.botCount,
                            maxBotsAllowed = waitingRoom.maxBotsAllowedNow,
                            maxPlayers = waitingRoom.maxPlayers.toInt(),
                            humanCount = waitingRoom.memberUids.size,
                            cpuDifficulty = waitingRoom.parsedCpuDifficulty,
                            isInWaitingRoom = true,
                            enabled = !state.isBusy,
                            onSelectBotCount = onSelectWaitingBotCount,
                            onSelectCpuDifficulty = onSelectWaitingCpuDifficulty
                        )
                    } else if (waitingRoom.botCount > 0) {
                        ArtisanalPanel(highlighted = false, contentPadding = 12.dp) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SmartToy,
                                    contentDescription = null,
                                    tint = ui.accentBright,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "El anfitrión agregó ${waitingRoom.botCount} CPU · Nivel ${waitingRoom.parsedCpuDifficulty.labelEs}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    LobbyChatPreviewCard(
                        messages = state.chatMessages,
                        unreadCount = state.unreadChatCount,
                        onOpenChat = onOpenChat
                    )

                    if (isHost) {
                        val readyGuests = waitingRoom.readyGuestCount
                        val totalGuests = waitingRoom.guestUids.size
                        val botCount = waitingRoom.botCount
                        val isReadyToStart = waitingRoom.isReadyToStart
                        ArtisanalPanel(
                            highlighted = isReadyToStart,
                            contentPadding = 14.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isReadyToStart) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = if (isReadyToStart) ui.statusSuccess else ui.accentBright,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when {
                                            isReadyToStart && totalGuests == 0 && botCount > 0 -> "¡Sala lista con $botCount CPU!"
                                            isReadyToStart -> "¡Sala lista para jugar!"
                                            totalGuests == 0 -> "Alertas de anfitrión activas"
                                            else -> "Invitados listos: $readyGuests / $totalGuests"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isReadyToStart) ui.statusSuccess else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = when {
                                            isReadyToStart && totalGuests == 0 && botCount > 0 -> "Puedes iniciar ahora o esperar a que se unan amigos con el código."
                                            isReadyToStart -> "Todos los jugadores confirmaron estar listos. Ya puedes iniciar."
                                            totalGuests == 0 -> "Te avisaremos en cuanto alguien se una o marque estar listo."
                                            else -> "Te notificaremos cuando los demás marquen Listo, o puedes iniciar ahora."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = onRequestNotifPermission,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .testTag("online_enable_notifications_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = ui.accentBright,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Activar notificaciones del sistema",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ui.accentBright
                                    )
                                }
                            }
                        }
                    } else {
                        Button(
                            onClick = onToggleReady,
                            enabled = !state.isBusy,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (amReady) ui.statusSuccess else ui.accent,
                                contentColor = ui.onAccent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("online_ready_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (amReady) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (amReady) "¡Listo para jugar! (toca para cambiar)" else "Marcarme como listo",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        ArtisanalPanel(highlighted = false, contentPadding = 14.dp) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.5.dp,
                                    color = ui.accentBright
                                )
                                Text(
                                    text = if (amReady)
                                        "Avisamos al anfitrión que estás listo. Esperando inicio..."
                                    else
                                        "Elige tu color y toca «Marcarme como listo» para avisar al anfitrión.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = onRequestNotifPermission,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("online_guest_enable_notifications_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = ui.accentBright,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Activar avisos cuando sea tu turno",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ui.accentBright
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onLeaveWaitingRoom,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.42f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("online_leave_room_button")
                    ) {
                        Text(
                            text = if (isHost) "Cancelar y cerrar sala" else "Salir de la sala",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }

                if (isHost) {
                    val readyToGo = waitingRoom.isReadyToStart
                    Button(
                        onClick = onStartMatch,
                        enabled = players.size >= 2 && !state.isBusy,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (readyToGo) ui.statusSuccess else ui.accent,
                            contentColor = ui.onAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                            .height(54.dp)
                            .testTag("online_start_match_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                readyToGo -> "¡Sala lista! Iniciar partida (${players.size}/${waitingRoom.maxPlayers})"
                                players.size >= 2 -> "Iniciar partida (${players.size}/${waitingRoom.maxPlayers})"
                                else -> "Esperando al menos 1 jugador..."
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            } else {
                val openPublicCount = (publicRoomsState as? OnlineListUiState.Success)
                    ?.rooms
                    ?.count { !it.isExpired(presenceNowMs) && (it.openSeatCount > 0 || currentUserId in it.memberUids) }
                    ?: 0
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OnlineLobbyModeBar(
                        selectedTab = state.lobbyTab,
                        openPublicCount = openPublicCount,
                        onSelectTab = onSelectTab
                    )

                    when (state.lobbyTab) {
                        OnlineLobbyTab.PUBLIC_ROOMS -> {
                            PublicRoomsBrowserSection(
                                publicRoomsState = publicRoomsState,
                                currentUserId = currentUserId,
                                presenceNowMs = presenceNowMs,
                                selectedFilterPlayers = state.publicFilterPlayers,
                                selectedFilterGameMode = state.publicFilterGameMode,
                                isBusy = state.isBusy,
                                isRefreshing = state.isRefreshingPublicRooms,
                                onRefresh = onRefreshPublicRooms,
                                onSelectFilterPlayers = onSelectPublicFilterPlayers,
                                onSelectFilterGameMode = onSelectPublicFilterGameMode,
                                onJoinPublicRoom = onJoinPublicRoom,
                                onCreatePublicRoomShortcut = onCreatePublicRoomShortcut
                            )
                        }

                        OnlineLobbyTab.CREATE -> {
                            val createConfig = state.createColorConfig

                            GameModeSelectorCard(
                                selectedMode = state.createGameMode,
                                onSelectMode = { mode -> if (!state.isBusy) onSelectCreateGameMode(mode) }
                            )

                            TurnTimerSelectorCard(
                                selectedSeconds = state.createTurnTimerSeconds,
                                onSelectSeconds = { sec -> if (!state.isBusy) onSelectCreateTurnTimerSeconds(sec) },
                                isBlitzMode = state.createGameMode == GameMode.BLITZ,
                                blitzSeconds = state.createBlitzSeconds,
                                onSelectBlitzSeconds = { sec -> if (!state.isBusy) onSelectCreateBlitzSeconds(sec) },
                                enabled = !state.isBusy
                            )

                            RoomVisibilityToggleCard(
                                isPublic = state.createIsPublic,
                                canToggle = true,
                                enabled = !state.isBusy,
                                onSelectPublic = onSelectCreateVisibility
                            )

                            ArtisanalPanel(contentPadding = 16.dp) {
                                Text(
                                    text = "Cupo de la sala",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Jugarás como \"$preferredPlayerName\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(2, 3, 4, 6).forEach { count ->
                                        val selected = createConfig.playerCount == count
                                        val shape = RoundedCornerShape(14.dp)
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clip(shape)
                                                .background(if (selected) ui.accent else ui.bgCardDeep)
                                                .border(
                                                    width = 1.dp,
                                                    color = if (selected) ui.accent else ui.borderSubtle,
                                                    shape = shape
                                                )
                                                .clickable { onSelectMaxPlayers(count) }
                                                .testTag("online_max_$count"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$count",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (selected) ui.onAccent else ui.textPrimary
                                            )
                                        }
                                    }
                                }
                            }

                            OnlineCpuControlsCard(
                                botCount = state.createBotCount,
                                maxBotsAllowed = (createConfig.playerCount - 1).coerceAtLeast(0),
                                maxPlayers = createConfig.playerCount,
                                humanCount = 1,
                                cpuDifficulty = state.createCpuDifficulty,
                                isInWaitingRoom = false,
                                enabled = !state.isBusy,
                                onSelectBotCount = onSelectCreateBotCount,
                                onSelectCpuDifficulty = onSelectCreateCpuDifficulty
                            )

                            StarColorSelectorPanel(
                                playerCount = createConfig.playerCount,
                                activeCorners = createConfig.activeCornersClockwise(),
                                myCorner = createConfig.effectivePreferredCorner(),
                                seatLabels = mapOf(createConfig.effectivePreferredCorner() to preferredPlayerName),
                                canChangeLines = true,
                                onSelectAxis = onSelectCreateAxis,
                                onSelectTriangleFor3 = onSelectCreateTriangleFor3,
                                onSelectCorner = onSelectCreateCorner
                            )

                            Button(
                                onClick = onCreateRoom,
                                enabled = !state.isBusy,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (state.createIsPublic) ui.statusSuccess else ui.accent,
                                    contentColor = ui.onAccent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("online_create_room_button")
                            ) {
                                if (state.isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.5.dp,
                                        color = ui.onAccent
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Creando sala...", style = MaterialTheme.typography.titleMedium)
                                } else {
                                    Icon(
                                        imageVector = if (state.createIsPublic) Icons.Rounded.Public else Icons.Rounded.Lock,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (state.createIsPublic) {
                                            "Crear sala pública · ${createConfig.effectivePreferredCorner().labelEs}"
                                        } else {
                                            "Crear sala privada · ${createConfig.effectivePreferredCorner().labelEs}"
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }

                        OnlineLobbyTab.JOIN_CODE -> {
                            ArtisanalPanel(contentPadding = 18.dp) {
                                Text(
                                    text = "Ingresar código",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Funciona para salas privadas y también para salas públicas.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = state.joinCodeInput,
                                    onValueChange = onJoinCodeChange,
                                    label = { Text("Código de 6 caracteres") },
                                    placeholder = { Text("Ej. K7M9P2") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.VpnKey,
                                            contentDescription = null,
                                            tint = ui.accent
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = ui.accent,
                                        unfocusedBorderColor = ui.borderSubtle,
                                        focusedContainerColor = ui.bgCardDeep,
                                        unfocusedContainerColor = ui.bgCardDeep,
                                        focusedTextColor = ui.textPrimary,
                                        unfocusedTextColor = ui.textPrimary,
                                        focusedLabelColor = ui.accent,
                                        unfocusedLabelColor = ui.textSecondary,
                                        cursorColor = ui.accent
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("online_join_code_input")
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = onJoinRoom,
                                    enabled = !state.isBusy && state.joinCodeInput.length == 6,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ui.accent,
                                        contentColor = ui.onAccent
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("online_join_room_button")
                                ) {
                                    if (state.isBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.5.dp,
                                            color = ui.onAccent
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text("Entrando...", style = MaterialTheme.typography.titleMedium)
                                    } else {
                                        Text(
                                            text = "Unirse a la sala",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        ArtisanalPanel(highlighted = false, contentPadding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = ui.accentBright,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Avisos de turno en segundo plano",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Recibe una notificación cuando te toque mover aunque cierres la app.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = onRequestNotifPermission,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("online_lobby_enable_notifications_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = ui.accentBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Activar avisos de turno",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ui.accentBright
                                )
                            }
                        }
                    }

                    MyOnlineRoomsCard(
                        roomsState = myRoomsState,
                        currentUserId = currentUserId,
                        presenceNowMs = presenceNowMs,
                        isRefreshing = state.isRefreshingMyRooms,
                        onRefresh = onRefreshMyRooms,
                        onOpenRoom = onOpenExistingRoom,
                        onOpenReplay = onOpenReplay,
                        onDeleteRoom = onDeleteRoom
                    )
                }
            }
        }
    }
}

@Composable
private fun MyOnlineRoomsCard(
    roomsState: OnlineListUiState,
    currentUserId: String,
    presenceNowMs: Long,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenRoom: (String) -> Unit,
    onOpenReplay: (MatchReplaySession) -> Unit,
    onDeleteRoom: (OnlineRoom) -> Unit
) {
    val ui = DamasTheme.palette
    ArtisanalPanel(contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountCircle,
                    contentDescription = null,
                    tint = ui.accent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Tus partidas online",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = ui.textPrimary
                )
            }
            IconButton(
                onClick = onRefresh,
                enabled = !isRefreshing,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("refresh_my_rooms_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(ui.bgCardDeep)
                        .border(1.dp, ui.borderSubtle, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = ui.accent
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Actualizar tus partidas online",
                            tint = ui.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (roomsState) {
            is OnlineListUiState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = ui.accent
                    )
                    Text(
                        text = "Cargando salas...",
                        style = MaterialTheme.typography.bodySmall,
                        color = ui.textSecondary
                    )
                }
            }
            is OnlineListUiState.Error -> {
                Text(
                    text = roomsState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            is OnlineListUiState.Success -> {
                val activeOrRecent = roomsState.rooms
                    .filterNot { it.isExpired(presenceNowMs) }
                    .take(10)
                if (activeOrRecent.isEmpty()) {
                    Text(
                        text = "Sin partidas activas. Crea una sala o entra con un código.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ui.textSecondary
                    )
                } else {
                    Column {
                        activeOrRecent.forEachIndexed { index, room ->
                            if (index > 0) {
                                BrassRuleDivider()
                            }
                            OnlineRoomListItem(
                                room = room,
                                currentUserId = currentUserId,
                                presenceNowMs = presenceNowMs,
                                onClick = {
                                    if (room.parsedStatus == OnlineRoomStatus.FINISHED && room.hasReplayData) {
                                        val replaySession = room.toReplaySession(currentUserId)
                                        if (replaySession != null) {
                                            onOpenReplay(replaySession)
                                        } else {
                                            onOpenRoom(room.roomCode)
                                        }
                                    } else {
                                        onOpenRoom(room.roomCode)
                                    }
                                },
                                onDelete = if (room.hostUid == currentUserId && room.parsedStatus != OnlineRoomStatus.PLAYING) {
                                    { onDeleteRoom(room) }
                                } else null
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineRoomListItem(
    room: OnlineRoom,
    currentUserId: String,
    presenceNowMs: Long,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val ui = DamasTheme.palette
    val myPlayer = room.parsedPlayers.firstOrNull { it.uid == currentUserId }?.toPlayerInfo()
    val hostRoomReady = room.hostUid == currentUserId && room.isReadyToStart
    val statusBadge = when {
        hostRoomReady -> "¡Lista! (${room.totalPlayerCount}/${room.maxPlayers})"
        room.parsedStatus == OnlineRoomStatus.WAITING -> "Esperando (${room.totalPlayerCount}/${room.maxPlayers})"
        room.parsedStatus == OnlineRoomStatus.PLAYING -> if (room.currentTurnUid == currentUserId) "Tu turno" else "En juego"
        room.isTimedOutEnd -> "Por tiempo"
        room.isResigned -> "Rendición"
        else -> "Finalizada"
    }
    val onlineOthers = room.onlineOtherCount(currentUserId, presenceNowMs)
    val showPresenceMeta = room.parsedStatus != OnlineRoomStatus.FINISHED && room.memberUids.size > 1
    val highlightTurn = hostRoomReady || (room.parsedStatus == OnlineRoomStatus.PLAYING && room.currentTurnUid == currentUserId)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("my_online_room_${room.roomCode}")
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (myPlayer != null) {
            MarbleDot(corner = myPlayer.corner, size = 20.dp)
            Spacer(modifier = Modifier.width(10.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Sala ${room.roomCode}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = ui.textPrimary,
                    maxLines = 1
                )
                GameModeBadgePill(
                    gameMode = room.parsedGameMode,
                    compact = true,
                    blitzSeconds = if (room.parsedGameMode == GameMode.BLITZ) room.parsedBlitzSeconds else null
                )
                if (room.parsedGameMode != GameMode.BLITZ) {
                    TurnTimerBadgePill(turnTimerSeconds = room.turnTimer.toInt(), compact = true)
                }
                if (room.parsedStatus == OnlineRoomStatus.WAITING) {
                    Icon(
                        imageVector = if (room.isPublic) Icons.Rounded.Public else Icons.Rounded.Lock,
                        contentDescription = if (room.isPublic) "Sala pública" else "Sala privada",
                        tint = if (room.isPublic) ui.statusSuccess else ui.accent,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = room.parsedPlayers.joinToString(" · ") { it.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = ui.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (showPresenceMeta) {
                    val hasOnline = onlineOthers > 0
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (hasOnline) ui.statusSuccess else ui.textMuted)
                    )
                    Text(
                        text = if (hasOnline) "$onlineOthers en línea" else "Sin conexión",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = if (hasOnline) ui.statusSuccess else ui.textMuted,
                        maxLines = 1
                    )
                }
            }
        }
        val canReplay = room.parsedStatus == OnlineRoomStatus.FINISHED && room.hasReplayData
        Spacer(modifier = Modifier.width(6.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = when {
                highlightTurn -> ui.statusSuccess
                canReplay -> ui.accent
                else -> ui.bgCardDeep
            },
            border = BorderStroke(
                1.dp,
                when {
                    highlightTurn -> ui.statusSuccess
                    canReplay -> ui.accent
                    else -> ui.borderSubtle
                }
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                if (canReplay) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = ui.onAccent,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = if (canReplay) "Repetición" else statusBadge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = when {
                        highlightTurn -> Color(0xFF041C11)
                        canReplay -> ui.onAccent
                        else -> ui.textSecondary
                    }
                )
            }
        }
        if (onDelete != null) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("delete_online_room_${room.roomCode}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Eliminar sala ${room.roomCode}",
                    tint = ui.textSecondary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}
