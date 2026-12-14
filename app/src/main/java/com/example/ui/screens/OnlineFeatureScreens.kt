package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.game.AnimationSpeed
import com.example.game.ColorAxis
import com.example.game.PieceStyle
import com.example.game.PlayerAvatar
import com.example.game.StarCorner
import com.example.online.OnlineRoom
import com.example.online.OnlineRoomRepository
import com.example.online.OnlineRoomStatus
import com.example.online.attemptAutoSignIn
import com.example.online.authStateFlow
import com.example.online.onGoogleSignInClicked
import com.example.online.signOutFromGoogle
import com.example.ui.components.ArtisanalPanel
import com.example.ui.components.BoardVisualTheme
import com.example.ui.components.FloatingStatusBanner
import com.example.ui.components.LobbyPlayersCard
import com.example.ui.components.MarbleDot
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.ScreenTopHeader
import com.example.ui.components.SegmentedModeToggle
import com.example.ui.components.StarColorSelectorPanel
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.SageEmerald
import com.example.viewmodel.DamasUiState
import com.example.viewmodel.OnlineFeatureUiState
import com.example.viewmodel.OnlineListUiState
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
    boardTheme: BoardVisualTheme,
    pieceStyle: PieceStyle,
    animationsEnabled: Boolean,
    animationSpeed: AnimationSpeed,
    soundEnabled: Boolean,
    onSelectBoardTheme: (BoardVisualTheme) -> Unit,
    onSelectPieceStyle: (PieceStyle) -> Unit,
    onToggleSound: () -> Unit,
    onPlayMenuSound: () -> Unit,
    onPlayPieceSelectSound: () -> Unit,
    onPlayPieceHopSound: (Int) -> Unit,
    onPlayRoomConnectedSound: () -> Unit,
    onPlayVictorySound: () -> Unit,
    onPlayMatchEndSound: () -> Unit,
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
            OnlineAuthenticatedContent(
                userDisplayName = user.displayName ?: user.email ?: "Cuenta Google",
                preferredPlayerName = preferredPlayerName.ifBlank { user.displayName?.take(18) ?: "Jugador" },
                playerAvatar = playerAvatar,
                boardTheme = boardTheme,
                pieceStyle = pieceStyle,
                animationsEnabled = animationsEnabled,
                animationSpeed = animationSpeed,
                soundEnabled = soundEnabled,
                onSelectBoardTheme = onSelectBoardTheme,
                onSelectPieceStyle = onSelectPieceStyle,
                onToggleSound = onToggleSound,
                onPlayMenuSound = onPlayMenuSound,
                onPlayPieceSelectSound = onPlayPieceSelectSound,
                onPlayPieceHopSound = onPlayPieceHopSound,
                onPlayRoomConnectedSound = onPlayRoomConnectedSound,
                onPlayVictorySound = onPlayVictorySound,
                onPlayMatchEndSound = onPlayMatchEndSound,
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
                    highlighted = true,
                    cornerRadius = 24.dp,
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
                                .background(
                                    Brush.radialGradient(
                                        listOf(BrassGoldBright.copy(alpha = 0.25f), Color(0xFF1A110C))
                                    )
                                )
                                .border(1.5.dp, BrassGold.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                tint = BrassGoldBright,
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
                                containerColor = BrassGold,
                                contentColor = EspressoDark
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
                                    color = EspressoDark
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
    boardTheme: BoardVisualTheme,
    pieceStyle: PieceStyle,
    animationsEnabled: Boolean,
    animationSpeed: AnimationSpeed,
    soundEnabled: Boolean,
    onSelectBoardTheme: (BoardVisualTheme) -> Unit,
    onSelectPieceStyle: (PieceStyle) -> Unit,
    onToggleSound: () -> Unit,
    onPlayMenuSound: () -> Unit,
    onPlayPieceSelectSound: () -> Unit,
    onPlayPieceHopSound: (Int) -> Unit,
    onPlayRoomConnectedSound: () -> Unit,
    onPlayVictorySound: () -> Unit,
    onPlayMatchEndSound: () -> Unit,
    onOpenProfile: () -> Unit,
    viewModel: OnlineRoomViewModel,
    onOpenRules: () -> Unit,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val myRoomsState by viewModel.myRoomsState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val activeRoom = uiState.activeRoom
    val activeGame = activeRoom?.takeIf { it.parsedStatus != OnlineRoomStatus.WAITING }?.toGameState()

    var lastSoundRoomCode by remember { mutableStateOf<String?>(null) }
    var lastSoundStatus by remember { mutableStateOf<OnlineRoomStatus?>(null) }
    var lastSoundMemberCount by remember { mutableStateOf(0) }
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
            if (members > lastSoundMemberCount && status == OnlineRoomStatus.WAITING) {
                onPlayRoomConnectedSound()
            }
            if (lastSoundStatus == OnlineRoomStatus.WAITING && status == OnlineRoomStatus.PLAYING) {
                onPlayRoomConnectedSound()
            }
            if (lastSoundStatus != OnlineRoomStatus.FINISHED && status == OnlineRoomStatus.FINISHED) {
                if (activeRoom.winnerUid == viewModel.currentUserId) {
                    onPlayVictorySound()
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
                boardTheme = boardTheme,
                pieceStyle = pieceStyle,
                animationsEnabled = animationsEnabled,
                animationSpeed = animationSpeed,
                soundEnabled = soundEnabled,
                onSelectBoardTheme = onSelectBoardTheme,
                onSelectPieceStyle = onSelectPieceStyle,
                onToggleSound = onToggleSound,
                onOpenSettings = onOpenProfile,
                onHopLanded = onPlayPieceHopSound,
                onAnimationFinished = viewModel::onBoardAnimationFinished
            )
        } else {
            OnlineLobbyScreen(
                userDisplayName = userDisplayName,
                preferredPlayerName = preferredPlayerName,
                playerAvatar = playerAvatar,
                currentUserId = viewModel.currentUserId,
                state = uiState,
                myRoomsState = myRoomsState,
                onOpenProfile = onOpenProfile,
                onSelectTab = {
                    onPlayMenuSound()
                    viewModel.selectTab(it)
                },
                onSelectMaxPlayers = {
                    onPlayMenuSound()
                    viewModel.selectMaxPlayers(it)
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
                    viewModel.leaveCurrentRoom()
                    signOutFromGoogle(credentialManager, scope)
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
    state: OnlineFeatureUiState,
    myRoomsState: OnlineListUiState,
    onOpenProfile: () -> Unit,
    onSelectTab: (isCreate: Boolean) -> Unit,
    onSelectMaxPlayers: (Int) -> Unit,
    onSelectCreateAxis: (ColorAxis) -> Unit,
    onSelectCreateTriangleFor3: (Boolean) -> Unit,
    onSelectCreateCorner: (StarCorner) -> Unit,
    onSelectWaitingAxis: (ColorAxis) -> Unit,
    onSelectWaitingTriangleFor3: (Boolean) -> Unit,
    onSelectWaitingCorner: (StarCorner) -> Unit,
    onJoinCodeChange: (String) -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
    onOpenExistingRoom: (String) -> Unit,
    onDeleteRoom: (OnlineRoom) -> Unit,
    onStartMatch: () -> Unit,
    onLeaveWaitingRoom: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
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
                subtitle = userDisplayName,
                onBack = onBack,
                trailing = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                ringColor = BrassGoldBright
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF281B14),
                            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.35f)),
                            modifier = Modifier.size(44.dp)
                        ) {
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("online_sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Cerrar sesión de Google",
                                    tint = BrassGold
                                )
                            }
                        }
                    }
                }
            )

            val waitingRoom = state.activeRoom
            if (waitingRoom != null) {
                val isHost = waitingRoom.hostUid == currentUserId
                val players = waitingRoom.parsedPlayers.map { it.toPlayerInfo() }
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
                            Text(
                                text = "CÓDIGO DE SALA",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                color = BrassGold
                            )
                            Text(
                                text = waitingRoom.roomCode,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    letterSpacing = 6.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = BrassGoldBright,
                                modifier = Modifier.testTag("online_room_code_text")
                            )
                            Text(
                                text = "Comparte este código para invitar desde cualquier red.",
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
                                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.5f)),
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
                                        val shareText = "¡Únete a mi partida de Damas Chinas online! Código de sala: ${waitingRoom.roomCode}"
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Compartir código de sala"))
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BrassGold,
                                        contentColor = EspressoDark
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
                        maxSeats = waitingRoom.maxPlayers.toInt()
                    )

                    if (!isHost) {
                        ArtisanalPanel(highlighted = false, contentPadding = 14.dp) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.5.dp,
                                    color = BrassGoldBright
                                )
                                Text(
                                    text = "Esperando a que el anfitrión inicie...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onLeaveWaitingRoom,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.42f)),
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
                    Button(
                        onClick = onStartMatch,
                        enabled = players.size >= 2 && !state.isBusy,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrassGold,
                            contentColor = EspressoDark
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
                            text = if (players.size >= 2)
                                "Iniciar partida (${players.size}/${waitingRoom.maxPlayers})"
                            else "Esperando al menos 1 jugador...",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SegmentedModeToggle(
                        leftLabel = "Crear sala",
                        rightLabel = "Unirse con código",
                        isLeftSelected = state.tabIsCreate,
                        onSelectLeft = { onSelectTab(true) },
                        onSelectRight = { onSelectTab(false) }
                    )

                    if (state.tabIsCreate) {
                        val createConfig = state.createColorConfig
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
                                            .background(
                                                brush = if (selected) {
                                                    Brush.horizontalGradient(listOf(BrassGoldBright, BrassGold))
                                                } else {
                                                    Brush.horizontalGradient(listOf(Color(0xFF1A110C), Color(0xFF1A110C)))
                                                }
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = if (selected) BrassGoldBright else BrassGold.copy(alpha = 0.25f),
                                                shape = shape
                                            )
                                            .clickable { onSelectMaxPlayers(count) }
                                            .testTag("online_max_$count"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$count",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) EspressoDark else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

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
                                containerColor = BrassGold,
                                contentColor = EspressoDark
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
                                    color = EspressoDark
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Creando sala...", style = MaterialTheme.typography.titleMedium)
                            } else {
                                Icon(Icons.Rounded.Public, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Crear sala como ${createConfig.effectivePreferredCorner().labelEs}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    } else {
                        ArtisanalPanel(contentPadding = 18.dp) {
                            Text(
                                text = "Ingresar código",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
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
                                        tint = BrassGold
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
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
                                    containerColor = BrassGold,
                                    contentColor = EspressoDark
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("online_join_room_button")
                            ) {
                                if (state.isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.5.dp,
                                        color = EspressoDark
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

                    MyOnlineRoomsCard(
                        roomsState = myRoomsState,
                        currentUserId = currentUserId,
                        onOpenRoom = onOpenExistingRoom,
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
    onOpenRoom: (String) -> Unit,
    onDeleteRoom: (OnlineRoom) -> Unit
) {
    ArtisanalPanel(contentPadding = 16.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AccountCircle,
                contentDescription = null,
                tint = BrassGoldBright,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Tus partidas online",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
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
                        color = BrassGoldBright
                    )
                    Text(
                        text = "Cargando salas...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                val activeOrRecent = roomsState.rooms.take(8)
                if (activeOrRecent.isEmpty()) {
                    Text(
                        text = "Sin partidas activas. Crea una sala o entra con un código.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        activeOrRecent.forEach { room ->
                            OnlineRoomListItem(
                                room = room,
                                currentUserId = currentUserId,
                                onClick = { onOpenRoom(room.roomCode) },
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
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val myPlayer = room.parsedPlayers.firstOrNull { it.uid == currentUserId }?.toPlayerInfo()
    val statusBadge = when {
        room.parsedStatus == OnlineRoomStatus.WAITING -> "Esperando (${room.memberUids.size}/${room.maxPlayers})"
        room.parsedStatus == OnlineRoomStatus.PLAYING -> if (room.currentTurnUid == currentUserId) "Tu turno" else "En juego"
        room.isResigned -> "Rendición"
        else -> "Finalizada"
    }
    val highlightTurn = room.parsedStatus == OnlineRoomStatus.PLAYING && room.currentTurnUid == currentUserId
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF1A110C))
            .border(
                width = if (highlightTurn) 1.5.dp else 1.dp,
                color = if (highlightTurn) SageEmerald else BrassGold.copy(alpha = 0.24f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .testTag("my_online_room_${room.roomCode}")
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (myPlayer != null) {
            MarbleDot(corner = myPlayer.corner, size = 20.dp)
            Spacer(modifier = Modifier.width(10.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Sala ${room.roomCode}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = room.parsedPlayers.joinToString(" · ") { it.name },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (highlightTurn) SageEmerald.copy(alpha = 0.18f) else Color(0xFF281C15),
            border = BorderStroke(
                1.dp,
                if (highlightTurn) SageEmerald.copy(alpha = 0.5f) else BrassGold.copy(alpha = 0.25f)
            )
        ) {
            Text(
                text = statusBadge,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlightTurn) SageEmerald else BrassGold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        if (onDelete != null) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("delete_online_room_${room.roomCode}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Eliminar sala ${room.roomCode}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}
