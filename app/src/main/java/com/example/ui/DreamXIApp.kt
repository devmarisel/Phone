package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.engine.MatchModeType
import com.example.engine.MatchWeather
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOutUser
import com.example.ui.screens.ClubManagementScreen
import com.example.ui.screens.CompetitionsHubScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.MatchScreen
import com.example.ui.screens.MultiplayerScreen
import com.example.ui.screens.OnlineMatchScreen
import com.example.ui.screens.SquadHubScreen
import com.example.ui.theme.CardElevated
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.PitchSlate
import com.example.ui.theme.StadiumVoid
import com.example.ui.theme.TurfEmerald
import com.example.viewmodel.ClubUiState
import com.example.viewmodel.ClubViewModel
import com.example.viewmodel.MatchViewModel
import com.example.viewmodel.MultiplayerViewModel
import kotlinx.coroutines.launch

enum class HubDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    CLUB("club", R.string.nav_club, Icons.Filled.Home, Icons.Outlined.Home),
    MATCHES("matches", R.string.nav_matches, Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
    SQUAD("squad", R.string.nav_squad, Icons.Filled.Groups, Icons.Outlined.Groups),
    CLUB_HQ("club_hq", R.string.nav_club_hq, Icons.Filled.Apartment, Icons.Outlined.Apartment),
    ONLINE("online", R.string.nav_online, Icons.Filled.Public, Icons.Outlined.Public),
}

@Composable
fun DreamXIApp(
    currentUserId: String,
    userDisplayName: String?,
    isGuest: Boolean = false,
    onExitGuest: () -> Unit = {},
    clubViewModel: ClubViewModel,
    matchViewModel: MatchViewModel,
    multiplayerViewModel: MultiplayerViewModel,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val clubState by clubViewModel.uiState.collectAsStateWithLifecycle()
    val feedback by clubViewModel.feedbackMessage.collectAsStateWithLifecycle()
    val lastPackPull by clubViewModel.lastPackPull.collectAsStateWithLifecycle()
    val activeMatch by matchViewModel.matchState.collectAsStateWithLifecycle()
    val completionSummary by matchViewModel.completionSummary.collectAsStateWithLifecycle()

    val openRoomsState by multiplayerViewModel.openRooms.collectAsStateWithLifecycle()
    val myMatchesState by multiplayerViewModel.myMatches.collectAsStateWithLifecycle()
    val rankingsState by multiplayerViewModel.rankings.collectAsStateWithLifecycle()
    val activeOnlineRoom by multiplayerViewModel.activeRoom.collectAsStateWithLifecycle()
    val hostSimState by multiplayerViewModel.hostSimState.collectAsStateWithLifecycle()
    val onlineMsg by multiplayerViewModel.onlineMessage.collectAsStateWithLifecycle()
    val isOnlineBusy by multiplayerViewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(HubDestination.CLUB) }
    var requestedCompTab by remember { mutableStateOf<Int?>(null) }

    val linkGoogleAccount: () -> Unit = {
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                // Auth listener in MainActivity switches away from Guest Mode and syncs Room club to Firestore
            },
            onAuthError = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            },
            scope = scope,
            onAuthCancelled = {
                scope.launch { snackbarHostState.showSnackbar("Google Sign-In cancelled.") }
            },
        )
    }

    LaunchedEffect(feedback) {
        val msg = feedback
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            clubViewModel.clearFeedback()
        }
    }

    LaunchedEffect(onlineMsg) {
        val msg = onlineMsg
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            multiplayerViewModel.clearMessage()
        }
    }

    LaunchedEffect(completionSummary) {
        if (completionSummary != null) {
            clubViewModel.syncCurrentClubToCloud()
        }
    }

    val readyState = clubState as? ClubUiState.Ready
    LaunchedEffect(activeOnlineRoom?.id, activeOnlineRoom?.status, readyState != null) {
        val room = activeOnlineRoom
        if (room != null && room.status == "PLAYING" && readyState != null) {
            multiplayerViewModel.startOnlineEngineIfNeeded(
                room = room,
                club = readyState.club,
                starters = readyState.starters,
                bench = readyState.bench,
                onOnlineMatchFinished = { userWon ->
                    clubViewModel.syncCurrentClubToCloud(addMpWin = if (userWon) 1 else 0)
                },
            )
        }
    }

    // Full-screen Online 1v1 Match
    val onlineRoom = activeOnlineRoom
    if (onlineRoom != null && (onlineRoom.status == "PLAYING" || onlineRoom.status == "FINISHED")) {
        OnlineMatchScreen(
            room = onlineRoom,
            hostSimState = hostSimState,
            isHost = onlineRoom.hostUid == currentUserId,
            onJoystickMove = multiplayerViewModel::setJoystick,
            onPassOrSwitch = multiplayerViewModel::onPassOrSwitch,
            onThroughOrTackle = multiplayerViewModel::onThroughOrTackle,
            onShootDown = multiplayerViewModel::onShootDown,
            onShootUp = multiplayerViewModel::onShootUp,
            onForfeitExit = multiplayerViewModel::cancelOrForfeitRoom,
            onLeaveFinished = {
                if (onlineRoom.winnerUid == currentUserId && onlineRoom.hostUid != currentUserId) {
                    clubViewModel.syncCurrentClubToCloud(addMpWin = 1)
                }
                multiplayerViewModel.leaveFinishedRoom()
            },
        )
        return
    }

    // Full-screen Match (Career / Quick Match / Cup / Event)
    val matchState = activeMatch
    if (matchState != null && readyState != null) {
        MatchScreen(
            state = matchState,
            club = readyState.club,
            completionSummary = completionSummary,
            onJoystickMove = matchViewModel::setJoystick,
            onSprintChanged = matchViewModel::setSprintPressed,
            onPassOrSwitch = matchViewModel::onPassOrSwitch,
            onThroughOrTackle = matchViewModel::onThroughOrTackle,
            onSkillMove = matchViewModel::onSkillMove,
            onShootOrSprintDown = matchViewModel::onShootOrSprintDown,
            onShootOrSprintUp = matchViewModel::onShootOrSprintUp,
            onTogglePause = matchViewModel::togglePause,
            onSkipIntro = matchViewModel::skipIntro,
            onSetTactics = matchViewModel::setTactics,
            onTakePenalty = matchViewModel::takePenaltyKick,
            onMakeHalftimeSub = matchViewModel::makeHalftimeSub,
            onStartSecondHalf = matchViewModel::startSecondHalf,
            onForfeitExit = { matchViewModel.forfeitAndExit {} },
            onFullTimeContinue = matchViewModel::exitAfterFullTime,
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumVoid),
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = StadiumVoid,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = PitchSlate) {
                        HubDestination.entries.forEach { dest ->
                            val selected = currentTab == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = dest },
                                modifier = Modifier.testTag("nav_${dest.route}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = TurfEmerald,
                                    selectedTextColor = TurfEmerald,
                                    indicatorColor = CardElevated,
                                    unselectedIconColor = MutedSteel,
                                    unselectedTextColor = MutedSteel,
                                ),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = PitchSlate,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        HubDestination.entries.forEach { dest ->
                            val selected = currentTab == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = dest },
                                modifier = Modifier.testTag("nav_${dest.route}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = TurfEmerald,
                                    selectedTextColor = TurfEmerald,
                                    indicatorColor = CardElevated,
                                    unselectedIconColor = MutedSteel,
                                    unselectedTextColor = MutedSteel,
                                ),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp),
                    ) {
                        when (val ready = clubState) {
                            is ClubUiState.Loading -> {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = TurfEmerald)
                                }
                            }
                            is ClubUiState.Ready -> {
                                when (currentTab) {
                                    HubDestination.CLUB -> HubScreen(
                                        state = ready,
                                        currentUserId = currentUserId,
                                        isGuest = isGuest,
                                        onLinkGoogleAccount = linkGoogleAccount,
                                        onKickOff = { opp ->
                                            matchViewModel.startMatch(
                                                club = ready.club,
                                                starters = ready.starters,
                                                bench = ready.bench,
                                                opponent = opp,
                                                modeType = MatchModeType.CAREER,
                                            )
                                        },
                                        onEditClubIdentity = clubViewModel::updateClubIdentity,
                                        onUpdateMatchSettings = clubViewModel::updateMatchSettings,
                                        onClaimDailyReward = clubViewModel::claimDailyReward,
                                        onClaimMission = clubViewModel::claimMission,
                                        onOpenQuickMatch = {
                                            requestedCompTab = 1
                                            currentTab = HubDestination.MATCHES
                                        },
                                        onOpenCupTournament = {
                                            requestedCompTab = 1
                                            currentTab = HubDestination.MATCHES
                                        },
                                        onOpenTraining = {
                                            requestedCompTab = 2
                                            currentTab = HubDestination.MATCHES
                                        },
                                        onOpenOnline = { currentTab = HubDestination.ONLINE },
                                        onOpenSquad = { currentTab = HubDestination.SQUAD },
                                        onOpenClubHq = { currentTab = HubDestination.CLUB_HQ },
                                    )

                                    HubDestination.MATCHES -> CompetitionsHubScreen(
                                        state = ready,
                                        requestedTab = requestedCompTab,
                                        onRequestedTabHandled = { requestedCompTab = null },
                                        onStartTournament = clubViewModel::startCupTournament,
                                        onPlayCupMatch = { opp, cupName, matchId ->
                                            matchViewModel.startMatch(
                                                club = ready.club,
                                                starters = ready.starters,
                                                bench = ready.bench,
                                                opponent = opp,
                                                modeType = MatchModeType.TOURNAMENT,
                                                knockoutEnabled = true,
                                                competitionName = cupName,
                                                tournamentMatchId = matchId,
                                            )
                                        },
                                        onPlayQuickMatch = { opp, weather, knockout ->
                                            matchViewModel.startMatch(
                                                club = ready.club,
                                                starters = ready.starters,
                                                bench = ready.bench,
                                                opponent = opp,
                                                modeType = MatchModeType.QUICK_MATCH,
                                                weather = weather,
                                                knockoutEnabled = knockout,
                                                competitionName = "Quick Match",
                                            )
                                        },
                                        onLaunchTrainingDrill = { drillType ->
                                            matchViewModel.startTrainingDrill(
                                                club = ready.club,
                                                starters = ready.starters,
                                                bench = ready.bench,
                                                drillType = drillType,
                                            )
                                        },
                                        onPlayEventChallenge = { opp, eventTitle ->
                                            matchViewModel.startMatch(
                                                club = ready.club,
                                                starters = ready.starters,
                                                bench = ready.bench,
                                                opponent = opp,
                                                modeType = MatchModeType.EVENT_CHALLENGE,
                                                weather = MatchWeather.NIGHT_FLOODLIGHT,
                                                knockoutEnabled = true,
                                                competitionName = eventTitle,
                                            )
                                        },
                                    )

                                    HubDestination.SQUAD -> SquadHubScreen(
                                        state = ready,
                                        lastPackPull = lastPackPull,
                                        onClearPackPull = clubViewModel::clearPackPull,
                                        onSelectFormation = clubViewModel::setFormation,
                                        onSetTacticalMentality = clubViewModel::setTacticalMentality,
                                        onSwapPlayers = clubViewModel::swapPlayers,
                                        onTrainPlayer = clubViewModel::trainPlayer,
                                        onRenewContract = clubViewModel::renewContract,
                                        onSetRole = clubViewModel::assignRole,
                                        onSignPlayer = clubViewModel::signPlayer,
                                        onSellPlayer = clubViewModel::sellPlayer,
                                        onOpenPack = clubViewModel::openPlayerPack,
                                        onRecoverFitness = clubViewModel::recoverSquadFitness,
                                    )

                                    HubDestination.CLUB_HQ -> ClubManagementScreen(
                                        state = ready,
                                        currentUserId = currentUserId,
                                        userDisplayName = userDisplayName,
                                        isGuest = isGuest,
                                        onLinkGoogleAccount = linkGoogleAccount,
                                        onEditClubIdentity = clubViewModel::updateClubIdentity,
                                        onUpdateClubKits = clubViewModel::updateClubKits,
                                        onUpgradeFacility = clubViewModel::upgradeFacility,
                                        onRecruitYouthProspect = clubViewModel::recruitYouthProspect,
                                        onRecoverFitness = clubViewModel::recoverSquadFitness,
                                        onUpdateAudioGraphicsSettings = clubViewModel::updateAudioGraphicsSettings,
                                        onSignOut = {
                                            if (isGuest) onExitGuest() else signOutUser(credentialManager, scope)
                                        },
                                    )

                                    HubDestination.ONLINE -> MultiplayerScreen(
                                        clubState = ready,
                                        currentUserId = currentUserId,
                                        userDisplayName = userDisplayName,
                                        isGuest = isGuest,
                                        onLinkGoogleAccount = linkGoogleAccount,
                                        openRoomsState = openRoomsState,
                                        myMatchesState = myMatchesState,
                                        rankingsState = rankingsState,
                                        activeRoom = activeOnlineRoom,
                                        isBusy = isOnlineBusy,
                                        onHostMatch = { multiplayerViewModel.hostNewMatch(ready.club, ready.teamRating) },
                                        onJoinRoom = { room -> multiplayerViewModel.joinRoom(room, ready.club, ready.teamRating) },
                                        onJoinByCode = { code -> multiplayerViewModel.joinByCode(code, ready.club, ready.teamRating) },
                                        onCancelWaitingRoom = multiplayerViewModel::cancelOrForfeitRoom,
                                        onSignOut = {
                                            if (isGuest) onExitGuest() else signOutUser(credentialManager, scope)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
