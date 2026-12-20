package io.github.alunoadsnoite.provaacessivel.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.alunoadsnoite.provaacessivel.AppContainer
import io.github.alunoadsnoite.provaacessivel.R
import io.github.alunoadsnoite.provaacessivel.data.repository.DeadlineSnapshot
import io.github.alunoadsnoite.provaacessivel.ui.card.AccommodationCardScreen
import io.github.alunoadsnoite.provaacessivel.ui.card.CardPickerScreen
import io.github.alunoadsnoite.provaacessivel.ui.dayplan.DayPlanScreen
import io.github.alunoadsnoite.provaacessivel.ui.deadlines.DeadlineFormScreen
import io.github.alunoadsnoite.provaacessivel.ui.documents.DocumentDetailScreen
import io.github.alunoadsnoite.provaacessivel.ui.documents.DocumentsScreen
import io.github.alunoadsnoite.provaacessivel.ui.exams.ExamDetailScreen
import io.github.alunoadsnoite.provaacessivel.ui.exams.ExamFormScreen
import io.github.alunoadsnoite.provaacessivel.ui.exams.ExamsScreen
import io.github.alunoadsnoite.provaacessivel.ui.exams.TemplatePickerScreen
import io.github.alunoadsnoite.provaacessivel.ui.home.HomeScreen
import io.github.alunoadsnoite.provaacessivel.ui.navigation.Screen
import io.github.alunoadsnoite.provaacessivel.ui.navigation.isTopLevel
import io.github.alunoadsnoite.provaacessivel.ui.components.RainbowStrip
import io.github.alunoadsnoite.provaacessivel.ui.profile.ProfileScreen
import io.github.alunoadsnoite.provaacessivel.ui.theme.TeaFamilyBrand
import kotlinx.coroutines.launch

data class DeepLink(val examId: Long, val deadlineId: Long? = null)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProvaAcessivelApp(container: AppContainer, deepLink: DeepLink? = null) {
    val stack = remember { mutableStateListOf<Screen>(Screen.Home) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deletedMessage = stringResource(R.string.deadline_deleted)
    val undoLabel = stringResource(R.string.undo)

    fun navigate(screen: Screen) {
        stack.add(screen)
    }

    fun replaceTop(screen: Screen) {
        if (stack.isNotEmpty()) stack[stack.lastIndex] = screen else stack.add(screen)
    }

    fun goTopLevel(screen: Screen) {
        stack.clear()
        stack.add(screen)
    }

    fun back() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    fun onDeadlineDeleted(snapshot: DeadlineSnapshot) {
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = deletedMessage,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                container.deadlineRepository.restore(snapshot)
            }
        }
    }

    LaunchedEffect(deepLink) {
        val link = deepLink ?: return@LaunchedEffect
        val exam = container.examRepository.byId(link.examId)
        stack.clear()
        stack.add(Screen.Home)
        if (exam != null) {
            // Pilha D6: Início -> Detalhe da prova (prazos) com voltar funcional.
            stack.add(Screen.ExamDetail(link.examId))
        }
    }

    val screen = stack.lastOrNull() ?: Screen.Home
    BackHandler(enabled = stack.size > 1 && screen !is Screen.ExamForm &&
        screen !is Screen.DeadlineForm) {
        back()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (screen !is Screen.AccommodationCard) {
                Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = TeaFamilyBrand.Navy,
                        titleContentColor = TeaFamilyBrand.OnNavy
                    ),
                    title = {
                    Text(
                        stringResource(
                            when (screen) {
                                Screen.Home -> R.string.title_home
                                Screen.Exams -> R.string.title_exams
                                Screen.Documents -> R.string.title_documents
                                Screen.CardTab -> R.string.title_card
                                Screen.Profile -> R.string.title_profile
                                is Screen.ExamForm ->
                                    if (screen.examId == null) R.string.title_new_exam
                                    else R.string.title_edit_exam
                                is Screen.TemplatePicker -> R.string.title_template_picker
                                is Screen.ExamDetail -> R.string.title_exam_detail
                                is Screen.DeadlineForm ->
                                    if (screen.deadlineId == null) R.string.title_new_deadline
                                    else R.string.title_edit_deadline
                                is Screen.AccommodationCard -> R.string.title_card
                                is Screen.DayPlan -> R.string.title_day_plan
                                is Screen.DocumentDetail -> R.string.title_document_detail
                            }
                        )
                    )
                    })
                RainbowStrip()
                }
            }
        },
        bottomBar = {
            if (screen.isTopLevel) {
                NavigationBar(
                    containerColor = TeaFamilyBrand.Navy,
                    contentColor = TeaFamilyBrand.OnNavy
                ) {
                    NavigationBarItem(
                        selected = screen == Screen.Home,
                        onClick = { goTopLevel(Screen.Home) },
                        icon = { Text("⌂", fontSize = 20.sp, modifier = Modifier.clearAndSetSemantics {}) },
                        label = { Text(stringResource(R.string.nav_home)) },
                        modifier = Modifier.heightIn(min = 64.dp),
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = TeaFamilyBrand.OnNavy,
                            selectedTextColor = TeaFamilyBrand.OnNavy,
                            unselectedIconColor = TeaFamilyBrand.OnNavyMuted,
                            unselectedTextColor = TeaFamilyBrand.OnNavyMuted,
                            indicatorColor = TeaFamilyBrand.NavIndicator
                        )
                    )
                    NavigationBarItem(
                        selected = screen == Screen.Exams,
                        onClick = { goTopLevel(Screen.Exams) },
                        icon = { Text("☰", fontSize = 20.sp, modifier = Modifier.clearAndSetSemantics {}) },
                        label = { Text(stringResource(R.string.nav_exams)) },
                        modifier = Modifier.heightIn(min = 64.dp),
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = TeaFamilyBrand.OnNavy,
                            selectedTextColor = TeaFamilyBrand.OnNavy,
                            unselectedIconColor = TeaFamilyBrand.OnNavyMuted,
                            unselectedTextColor = TeaFamilyBrand.OnNavyMuted,
                            indicatorColor = TeaFamilyBrand.NavIndicator
                        )
                    )
                    NavigationBarItem(
                        selected = screen == Screen.Documents,
                        onClick = { goTopLevel(Screen.Documents) },
                        icon = { Text("▤", fontSize = 20.sp, modifier = Modifier.clearAndSetSemantics {}) },
                        label = { Text(stringResource(R.string.nav_documents)) },
                        modifier = Modifier.heightIn(min = 64.dp),
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = TeaFamilyBrand.OnNavy,
                            selectedTextColor = TeaFamilyBrand.OnNavy,
                            unselectedIconColor = TeaFamilyBrand.OnNavyMuted,
                            unselectedTextColor = TeaFamilyBrand.OnNavyMuted,
                            indicatorColor = TeaFamilyBrand.NavIndicator
                        )
                    )
                    NavigationBarItem(
                        selected = screen == Screen.CardTab,
                        onClick = { goTopLevel(Screen.CardTab) },
                        icon = { Text("▭", fontSize = 20.sp, modifier = Modifier.clearAndSetSemantics {}) },
                        label = { Text(stringResource(R.string.nav_card)) },
                        modifier = Modifier.heightIn(min = 64.dp),
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = TeaFamilyBrand.OnNavy,
                            selectedTextColor = TeaFamilyBrand.OnNavy,
                            unselectedIconColor = TeaFamilyBrand.OnNavyMuted,
                            unselectedTextColor = TeaFamilyBrand.OnNavyMuted,
                            indicatorColor = TeaFamilyBrand.NavIndicator
                        )
                    )
                    NavigationBarItem(
                        selected = screen == Screen.Profile,
                        onClick = { goTopLevel(Screen.Profile) },
                        icon = { Text("☺", fontSize = 20.sp, modifier = Modifier.clearAndSetSemantics {}) },
                        label = { Text(stringResource(R.string.nav_profile)) },
                        modifier = Modifier.heightIn(min = 64.dp),
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = TeaFamilyBrand.OnNavy,
                            selectedTextColor = TeaFamilyBrand.OnNavy,
                            unselectedIconColor = TeaFamilyBrand.OnNavyMuted,
                            unselectedTextColor = TeaFamilyBrand.OnNavyMuted,
                            indicatorColor = TeaFamilyBrand.NavIndicator
                        )
                    )
                }
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (val s = screen) {
                Screen.Home -> HomeScreen(
                    container = container,
                    onNewExam = { navigate(Screen.ExamForm(null)) },
                    onOpenExam = { navigate(Screen.ExamDetail(it)) },
                    onOpenCard = { goTopLevel(Screen.CardTab) },
                    onOpenProfile = { goTopLevel(Screen.Profile) }
                )
                Screen.Exams -> ExamsScreen(
                    container = container,
                    onNewExam = { navigate(Screen.ExamForm(null)) },
                    onOpenExam = { navigate(Screen.ExamDetail(it)) }
                )
                Screen.Documents -> DocumentsScreen(
                    container = container,
                    onOpenDocument = { navigate(Screen.DocumentDetail(it)) }
                )
                is Screen.DocumentDetail -> DocumentDetailScreen(
                    container = container,
                    documentId = s.documentId,
                    onBack = { back() }
                )
                Screen.CardTab -> CardPickerScreen(container) {
                    navigate(Screen.AccommodationCard(it))
                }
                Screen.Profile -> ProfileScreen(container)
                is Screen.ExamForm -> ExamFormScreen(
                    container = container,
                    examId = s.examId,
                    onSavedNew = { draft -> replaceTop(Screen.TemplatePicker(draft)) },
                    onSavedEdit = { back() },
                    onCancel = { back() }
                )
                is Screen.TemplatePicker -> TemplatePickerScreen(
                    container = container,
                    draft = s.draft,
                    onDone = { examId -> replaceTop(Screen.ExamDetail(examId)) }
                )
                is Screen.ExamDetail -> ExamDetailScreen(
                    container = container,
                    examId = s.examId,
                    onBack = { back() },
                    onEdit = { navigate(Screen.ExamForm(s.examId)) },
                    onNewDeadline = { navigate(Screen.DeadlineForm(s.examId, null)) },
                    onEditDeadline = { navigate(Screen.DeadlineForm(s.examId, it)) },
                    onOpenCard = { navigate(Screen.AccommodationCard(s.examId)) },
                    onOpenDayPlan = { navigate(Screen.DayPlan(s.examId)) },
                    onOpenDocument = { navigate(Screen.DocumentDetail(it)) },
                    onDeadlineDeleted = { onDeadlineDeleted(it) }
                )
                is Screen.DeadlineForm -> DeadlineFormScreen(
                    container = container,
                    examId = s.examId,
                    deadlineId = s.deadlineId,
                    onDone = { back() },
                    onDeleted = { snapshot ->
                        back()
                        onDeadlineDeleted(snapshot)
                    }
                )
                is Screen.DayPlan -> DayPlanScreen(
                    container = container,
                    examId = s.examId,
                    onBack = { back() }
                )
                is Screen.AccommodationCard -> AccommodationCardScreen(
                    container = container,
                    examId = s.examId,
                    onClose = { back() }
                )
            }
        }
    }
}
