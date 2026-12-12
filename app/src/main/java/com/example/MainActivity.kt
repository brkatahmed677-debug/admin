package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.model.CefrLevel
import com.example.data.model.EnglishSkill
import com.example.data.model.ResearchStrand
import com.example.data.model.StudyResource
import com.example.data.repository.StudyRepository
import android.content.Intent
import android.net.Uri
import com.example.ui.components.AddFlashcardDialog
import com.example.ui.components.AddResourceDialog
import com.example.ui.components.AudiobookPlayerDialog
import com.example.ui.components.EditProfileDialog
import com.example.ui.components.EditResourceUnitProgressDialog
import com.example.ui.components.EditSkillTargetDialog
import com.example.ui.components.FocusTimerDialog
import com.example.ui.components.LogSessionDialog
import com.example.ui.components.PdfReaderDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FlashcardsScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.ResearchLabScreen
import com.example.ui.screens.SkillsResourcesScreen
import com.example.ui.theme.LinguaLabTheme
import com.example.ui.viewmodel.StudyViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(
    val titleResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    TODAY(R.string.nav_today, Icons.Filled.Home, Icons.Outlined.Home, "nav_today"),
    RESOURCES(R.string.nav_resources, Icons.AutoMirrored.Filled.LibraryBooks, Icons.AutoMirrored.Outlined.LibraryBooks, "nav_resources"),
    REVIEW(R.string.nav_review, Icons.Filled.Style, Icons.Outlined.Style, "nav_review"),
    RESEARCH(R.string.nav_research, Icons.Filled.Science, Icons.Outlined.Science, "nav_research")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LinguaLabTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AppRoot()
                }
            }
        }
    }
}

@Composable
fun AppRoot() {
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
        val uid = user.uid
        val displayName = user.displayName ?: "متعلم الإنجليزية"
        key(uid) {
            AuthenticatedStudyApp(
                currentUserId = uid,
                initialDisplayName = displayName
            )
        }
    }
}

@Composable
private fun AuthenticatedStudyApp(
    currentUserId: String,
    initialDisplayName: String
) {
    val viewModel: StudyViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StudyViewModel(
                    repository = StudyRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val skillSummaries by viewModel.skillSummaries.collectAsStateWithLifecycle()
    val strandBalance by viewModel.strandBalance.collectAsStateWithLifecycle()
    val resourcesState by viewModel.resourcesState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val flashcardsState by viewModel.flashcardsState.collectAsStateWithLifecycle()
    val todayMinutes by viewModel.todayMinutes.collectAsStateWithLifecycle()
    val weeklyChartBuckets by viewModel.weeklyChartBuckets.collectAsStateWithLifecycle()
    val monthlyChartBuckets by viewModel.monthlyChartBuckets.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    var currentTab by rememberSaveable { mutableStateOf(AppTab.TODAY) }
    var selectedSkillFilter by rememberSaveable { mutableStateOf<EnglishSkill?>(null) }

    // Modal Dialog States
    var logSessionTarget by remember { mutableStateOf<Pair<EnglishSkill, StudyResource?>?>(null) }
    var addResourceSkill by remember { mutableStateOf<EnglishSkill?>(null) }
    var showAddFlashcard by remember { mutableStateOf(false) }
    var editSkillTarget by remember { mutableStateOf<Pair<EnglishSkill, Long>?>(null) }
    var showEditProfile by remember { mutableStateOf(false) }
    var activePdfResource by remember { mutableStateOf<StudyResource?>(null) }
    var activeAudiobookResource by remember { mutableStateOf<StudyResource?>(null) }
    var editProgressResource by remember { mutableStateOf<StudyResource?>(null) }

    // BackHandler returns secondary tabs to HomeDashboard
    BackHandler(enabled = currentTab != AppTab.TODAY) {
        currentTab = AppTab.TODAY
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(id = tab.titleResId)
                                    )
                                },
                                label = { Text(stringResource(id = tab.titleResId)) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(id = tab.titleResId)
                                    )
                                },
                                label = { Text(stringResource(id = tab.titleResId)) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentTab) {
                        AppTab.TODAY -> {
                            HomeDashboardScreen(
                                profileState = profileState,
                                skillSummaries = skillSummaries,
                                strandBalance = strandBalance,
                                weeklyChartBuckets = weeklyChartBuckets,
                                monthlyChartBuckets = monthlyChartBuckets,
                                sessionsState = sessionsState,
                                flashcardsState = flashcardsState,
                                todayMinutes = todayMinutes,
                                onOpenSkillResources = { skill ->
                                    selectedSkillFilter = skill
                                    currentTab = AppTab.RESOURCES
                                },
                                onEditSkillTarget = { skill, currentTarget ->
                                    editSkillTarget = skill to currentTarget
                                },
                                onOpenLogSession = { skill ->
                                    logSessionTarget = skill to null
                                },
                                onStartFluency432 = {
                                    viewModel.openFocusTimer(
                                        skill = EnglishSkill.SPEAKING,
                                        strand = ResearchStrand.FLUENCY,
                                        fluency432 = true
                                    )
                                },
                                onStartSkillTimer = { skill ->
                                    val strand = when (skill) {
                                        EnglishSkill.READING, EnglishSkill.LISTENING -> ResearchStrand.MEANING_INPUT
                                        EnglishSkill.SPEAKING, EnglishSkill.WRITING -> ResearchStrand.MEANING_OUTPUT
                                    }
                                    viewModel.openFocusTimer(skill = skill, strand = strand)
                                },
                                onOpenFlashcards = { currentTab = AppTab.REVIEW },
                                onEditProfile = { showEditProfile = true }
                            )
                        }

                        AppTab.RESOURCES -> {
                            SkillsResourcesScreen(
                                selectedSkill = selectedSkillFilter,
                                onSelectSkill = { selectedSkillFilter = it },
                                skillSummaries = skillSummaries,
                                resourcesState = resourcesState,
                                onUpdateStatus = viewModel::updateResourceStatus,
                                onUpdateProgress = { res, currentUnit, totalUnits ->
                                    viewModel.updateResourceProgress(res.id, currentUnit, totalUnits)
                                },
                                onEditUnitProgress = { res -> editProgressResource = res },
                                onOpenPdfReader = { res -> activePdfResource = res },
                                onOpenAudiobookPlayer = { res -> activeAudiobookResource = res },
                                onShowMessage = viewModel::showMessage,
                                onDeleteResource = viewModel::deleteResource,
                                onOpenAddResource = { skill -> addResourceSkill = skill },
                                onLogSessionForResource = { res ->
                                    logSessionTarget = EnglishSkill.fromRaw(res.skillType) to res
                                },
                                onStartTimerForResource = { res ->
                                    val skill = EnglishSkill.fromRaw(res.skillType)
                                    val strand = when (skill) {
                                        EnglishSkill.READING, EnglishSkill.LISTENING -> ResearchStrand.MEANING_INPUT
                                        EnglishSkill.SPEAKING, EnglishSkill.WRITING -> ResearchStrand.MEANING_OUTPUT
                                    }
                                    viewModel.openFocusTimer(
                                        skill = skill,
                                        strand = strand,
                                        resourceId = res.id,
                                        resourceTitle = res.title
                                    )
                                },
                                onEditSkillTarget = { skill, currentTarget ->
                                    editSkillTarget = skill to currentTarget
                                }
                            )
                        }

                        AppTab.REVIEW -> {
                            FlashcardsScreen(
                                flashcardsState = flashcardsState,
                                onReviewCard = viewModel::reviewFlashcard,
                                onDeleteCard = viewModel::deleteFlashcard,
                                onOpenAddFlashcard = { showAddFlashcard = true }
                            )
                        }

                        AppTab.RESEARCH -> {
                            ResearchLabScreen(
                                profileState = profileState,
                                onOpenSkillResources = { skill ->
                                    selectedSkillFilter = skill
                                    currentTab = AppTab.RESOURCES
                                },
                                onStartFluency432 = {
                                    viewModel.openFocusTimer(
                                        skill = EnglishSkill.SPEAKING,
                                        strand = ResearchStrand.FLUENCY,
                                        fluency432 = true
                                    )
                                },
                                onEditProfile = { showEditProfile = true },
                                onSignOut = {
                                    signOutUser(
                                        credentialManager = credentialManager,
                                        scope = scope
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Dialogs & Full-Screen Timer
    logSessionTarget?.let { (skill, res) ->
        LogSessionDialog(
            initialSkill = skill,
            initialResourceId = res?.id,
            initialResourceTitle = res?.title.orEmpty(),
            onDismiss = { logSessionTarget = null },
            onSave = { chosenSkill, strand, mins, resId, resTitle, takeaway ->
                viewModel.logStudySession(chosenSkill, strand, mins, resId, resTitle, takeaway)
                logSessionTarget = null
            }
        )
    }

    addResourceSkill?.let { defaultSkill ->
        AddResourceDialog(
            defaultSkill = defaultSkill,
            onDismiss = { addResourceSkill = null },
            onAdd = { title, url, skill, method, cefr, notes, mediaType, localUri, totalUnits ->
                viewModel.addCustomResource(
                    title = title,
                    url = url,
                    skill = skill,
                    method = method,
                    cefrLevel = cefr,
                    notes = notes,
                    mediaType = mediaType,
                    localUri = localUri,
                    totalUnits = totalUnits
                )
                addResourceSkill = null
            }
        )
    }

    editProgressResource?.let { res ->
        EditResourceUnitProgressDialog(
            resource = res,
            onDismiss = { editProgressResource = null },
            onSave = { currentUnit, totalUnits ->
                viewModel.updateResourceProgress(
                    resourceId = res.id,
                    currentUnit = currentUnit,
                    totalUnits = totalUnits,
                    showToast = true
                )
                editProgressResource = null
            }
        )
    }

    activePdfResource?.let { res ->
        PdfReaderDialog(
            resource = res,
            onSaveProgress = { currentPage, totalPages ->
                viewModel.updateResourceProgress(res.id, currentPage, totalPages)
            },
            onSaveAndLogSession = { currentPage, totalPages, mins ->
                viewModel.updateResourceProgress(res.id, currentPage, totalPages)
                viewModel.logStudySession(
                    skill = EnglishSkill.fromRaw(res.skillType),
                    strand = ResearchStrand.MEANING_INPUT,
                    durationMinutes = mins,
                    resourceId = res.id,
                    resourceTitle = res.title,
                    takeaway = "قراءة حتى صفحة $currentPage"
                )
                activePdfResource = null
            },
            onOpenExternal = {
                runCatching {
                    val uri = Uri.parse(res.localUri)
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "application/pdf")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(intent)
                }.onFailure {
                    viewModel.showMessage("لا يوجد عارض PDF خارجي متاح")
                }
            },
            onDismiss = { activePdfResource = null }
        )
    }

    activeAudiobookResource?.let { res ->
        AudiobookPlayerDialog(
            resource = res,
            onSaveProgress = { currentMin, totalMin ->
                viewModel.updateResourceProgress(res.id, currentMin, totalMin)
            },
            onSaveAndLogSession = { currentMin, totalMin, listenedMins ->
                viewModel.updateResourceProgress(res.id, currentMin, totalMin)
                viewModel.logStudySession(
                    skill = EnglishSkill.fromRaw(res.skillType),
                    strand = ResearchStrand.MEANING_INPUT,
                    durationMinutes = listenedMins,
                    resourceId = res.id,
                    resourceTitle = res.title,
                    takeaway = "استماع حتى الدقيقة $currentMin"
                )
                activeAudiobookResource = null
            },
            onOpenExternal = {
                runCatching {
                    val uri = Uri.parse(res.localUri)
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "audio/*")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(intent)
                }.onFailure {
                    viewModel.showMessage("لا يوجد مشغّل صوتيات خارجي متاح")
                }
            },
            onDismiss = { activeAudiobookResource = null }
        )
    }

    if (showAddFlashcard) {
        AddFlashcardDialog(
            onDismiss = { showAddFlashcard = false },
            onAdd = { front, back, example, skill ->
                viewModel.addFlashcard(front, back, example, skill)
                showAddFlashcard = false
            }
        )
    }

    editSkillTarget?.let { (skill, currentTarget) ->
        EditSkillTargetDialog(
            skill = skill,
            currentWeeklyTarget = currentTarget,
            onDismiss = { editSkillTarget = null },
            onSave = { newTarget ->
                viewModel.updateSkillWeeklyTarget(skill, newTarget)
                editSkillTarget = null
            }
        )
    }

    if (showEditProfile) {
        val profile = (profileState as? UiState.Success)?.data
        EditProfileDialog(
            currentName = profile?.displayName ?: initialDisplayName,
            currentLevel = CefrLevel.fromRaw(profile?.cefrLevel),
            currentDailyGoal = profile?.dailyGoalMinutes ?: 45L,
            onDismiss = { showEditProfile = false },
            onSave = { name, level, dailyGoal ->
                viewModel.updateProfile(name, level, dailyGoal)
                showEditProfile = false
            }
        )
    }

    if (timerState.isVisible) {
        FocusTimerDialog(
            state = timerState,
            onToggleRun = viewModel::toggleTimerRunning,
            onAdvancePhase = viewModel::advanceFluencyPhase,
            onSaveAndFinish = viewModel::finishAndSaveTimer,
            onDismiss = viewModel::dismissTimer
        )
    }
}
