package io.github.alunoadsnoite.provaacessivel.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import io.github.alunoadsnoite.provaacessivel.data.AccommodationEntity
import io.github.alunoadsnoite.provaacessivel.data.AppDatabase
import io.github.alunoadsnoite.provaacessivel.data.DeadlineEntity
import io.github.alunoadsnoite.provaacessivel.data.ExamEntity
import io.github.alunoadsnoite.provaacessivel.data.ProfileEntity
import io.github.alunoadsnoite.provaacessivel.domain.DEADLINE_TEMPLATES
import io.github.alunoadsnoite.provaacessivel.domain.DEFAULT_ACCOMMODATIONS
import io.github.alunoadsnoite.provaacessivel.domain.DeadlineLogic
import io.github.alunoadsnoite.provaacessivel.domain.DeadlineStatus
import io.github.alunoadsnoite.provaacessivel.domain.DerivedStatus
import io.github.alunoadsnoite.provaacessivel.notifications.ReminderScheduler
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

sealed interface Screen {
    data object Home : Screen
    data object Exams : Screen
    data object Documents : Screen
    data object CardTab : Screen
    data object Profile : Screen
    data class ExamForm(val examId: Long?) : Screen
    data class TemplatePicker(val examId: Long) : Screen
    data class ExamDetail(val examId: Long) : Screen
    data class DeadlineForm(val examId: Long, val deadlineId: Long?) : Screen
    data class AccommodationCard(val examId: Long) : Screen
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProvaAcessivelApp(db: AppDatabase) {
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    val profile by db.profileDao().observe().collectAsState(initial = null)

    // Primeira abertura: garante o perfil padrão.
    LaunchedEffect(Unit) {
        if (db.profileDao().get() == null) {
            db.profileDao().save(ProfileEntity())
        }
    }

    val showBottomBar = screen is Screen.Home || screen is Screen.Exams ||
        screen is Screen.Documents || screen is Screen.CardTab || screen is Screen.Profile

    Scaffold(
        topBar = {
            TopAppBar(title = {
                Text(
                    when (screen) {
                        Screen.Home -> "Prova Acessível"
                        Screen.Exams -> "Minhas provas"
                        Screen.Documents -> "Documentos"
                        Screen.CardTab -> "Cartão de acomodações"
                        Screen.Profile -> "Perfil e acomodações"
                        is Screen.ExamForm ->
                            if ((screen as Screen.ExamForm).examId == null) "Nova prova"
                            else "Editar prova"
                        is Screen.TemplatePicker -> "Prazos para acompanhar"
                        is Screen.ExamDetail -> "Detalhe da prova"
                        is Screen.DeadlineForm ->
                            if ((screen as Screen.DeadlineForm).deadlineId == null) "Novo prazo"
                            else "Editar prazo"
                        is Screen.AccommodationCard -> "Cartão de acomodações"
                    }
                )
            })
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    NavigationBarItem(
                        selected = screen == Screen.Home,
                        onClick = { screen = Screen.Home },
                        icon = { Text("⌂", fontSize = 20.sp) },
                        label = { Text("Início") },
                        modifier = Modifier.heightIn(min = 56.dp)
                    )
                    NavigationBarItem(
                        selected = screen == Screen.Exams,
                        onClick = { screen = Screen.Exams },
                        icon = { Text("☰", fontSize = 20.sp) },
                        label = { Text("Provas") },
                        modifier = Modifier.heightIn(min = 56.dp)
                    )
                    NavigationBarItem(
                        selected = screen == Screen.Documents,
                        onClick = { screen = Screen.Documents },
                        icon = { Text("▤", fontSize = 20.sp) },
                        label = { Text("Documentos") },
                        modifier = Modifier.heightIn(min = 56.dp)
                    )
                    NavigationBarItem(
                        selected = screen == Screen.CardTab,
                        onClick = { screen = Screen.CardTab },
                        icon = { Text("▭", fontSize = 20.sp) },
                        label = { Text("Cartão") },
                        modifier = Modifier.heightIn(min = 56.dp)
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
                    db = db,
                    profileName = profile?.displayName.orEmpty(),
                    onNewExam = { screen = Screen.ExamForm(null) },
                    onOpenExam = { screen = Screen.ExamDetail(it) },
                    onOpenCard = { screen = Screen.CardTab },
                    onOpenProfile = { screen = Screen.Profile }
                )
                Screen.Exams -> ExamsScreen(
                    db = db,
                    onNewExam = { screen = Screen.ExamForm(null) },
                    onOpenExam = { screen = Screen.ExamDetail(it) }
                )
                Screen.Documents -> DocumentsPlaceholder()
                Screen.CardTab -> CardPickerScreen(db) { screen = Screen.AccommodationCard(it) }
                Screen.Profile -> ProfileScreen(db)
                is Screen.ExamForm -> ExamFormScreen(
                    db = db,
                    examId = s.examId,
                    onSavedNew = { screen = Screen.TemplatePicker(it) },
                    onSavedEdit = { screen = Screen.ExamDetail(it) },
                    onCancel = {
                        screen = if (s.examId == null) Screen.Exams
                        else Screen.ExamDetail(s.examId)
                    }
                )
                is Screen.TemplatePicker -> TemplatePickerScreen(
                    db = db,
                    examId = s.examId,
                    onDone = { screen = Screen.ExamDetail(s.examId) }
                )
                is Screen.ExamDetail -> ExamDetailScreen(
                    db = db,
                    examId = s.examId,
                    onBack = { screen = Screen.Exams },
                    onEdit = { screen = Screen.ExamForm(s.examId) },
                    onNewDeadline = { screen = Screen.DeadlineForm(s.examId, null) },
                    onEditDeadline = { screen = Screen.DeadlineForm(s.examId, it) },
                    onOpenCard = { screen = Screen.AccommodationCard(s.examId) }
                )
                is Screen.DeadlineForm -> DeadlineFormScreen(
                    db = db,
                    examId = s.examId,
                    deadlineId = s.deadlineId,
                    onDone = { screen = Screen.ExamDetail(s.examId) }
                )
                is Screen.AccommodationCard -> AccommodationCardScreen(
                    db = db,
                    examId = s.examId,
                    onClose = { screen = Screen.ExamDetail(s.examId) }
                )
            }
        }
    }
}

@Composable
private fun ScreenColumn(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) { content() }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.semantics { heading() }
    )
}

@Composable
private fun BigButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
    ) { Text(text) }
}

@Composable
private fun BigOutlinedButton(text: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
    ) { Text(text) }
}

private fun statusIcon(status: DerivedStatus): String = when (status) {
    DerivedStatus.OVERDUE -> "⚠"
    DerivedStatus.TODAY -> "◉"
    DerivedStatus.UPCOMING -> "○"
    DerivedStatus.NO_DATE -> "?"
    DerivedStatus.DONE -> "✓"
    DerivedStatus.WAITING -> "…"
    DerivedStatus.REJECTED -> "✕"
}

@Composable
private fun DeadlineRow(
    deadline: DeadlineEntity,
    examLabel: String?,
    onMarkDone: (() -> Unit)?,
    onClick: (() -> Unit)?
) {
    val now = System.currentTimeMillis()
    val derived = DeadlineLogic.derivedStatus(
        DeadlineStatus.fromName(deadline.status), deadline.dueMillis, now
    )
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "${statusIcon(derived)} ${deadline.title}",
                style = MaterialTheme.typography.titleMedium
            )
            if (examLabel != null) Text(examLabel)
            Text(
                when {
                    deadline.dueMillis == null -> "Data não informada — ${derived.label}"
                    else -> "${DeadlineLogic.formatDateTime(deadline.dueMillis, deadline.hasTime)}" +
                        " · ${DeadlineLogic.daysLabel(deadline.dueMillis, now)} · ${derived.label}"
                }
            )
            if (deadline.sourceNote.isNotBlank()) Text("Fonte: ${deadline.sourceNote}")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onMarkDone != null &&
                    DeadlineStatus.fromName(deadline.status) == DeadlineStatus.TODO
                ) {
                    OutlinedButton(
                        onClick = onMarkDone,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Marcar como feito") }
                }
                if (onClick != null) {
                    TextButton(
                        onClick = onClick,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Editar") }
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    db: AppDatabase,
    profileName: String,
    onNewExam: () -> Unit,
    onOpenExam: (Long) -> Unit,
    onOpenCard: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val exams by db.examDao().observeAll().collectAsState(initial = emptyList())
    val deadlines by db.deadlineDao().observeAllEnabled().collectAsState(initial = emptyList())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val activeExams = exams.filter { !it.archived }
    val activeIds = activeExams.map { it.id }.toSet()
    val now = System.currentTimeMillis()
    val pending = deadlines
        .filter { it.examId in activeIds }
        .filter { DeadlineStatus.fromName(it.status) == DeadlineStatus.TODO }
        .filter { it.dueMillis != null }
        .sortedBy { it.dueMillis }
    val next = pending.firstOrNull()
    val in7Days = pending.filter { it.dueMillis!! <= now + 7L * 24 * 60 * 60 * 1000 }

    ScreenColumn {
        SectionTitle(if (profileName.isBlank()) "Início" else "Olá, $profileName")
        Text(
            "Organize prazos, laudo, atendimento especializado e o dia da prova em um só lugar. " +
                "O app funciona sem internet e não envia seus documentos para nenhum servidor. " +
                "Ele não lê o edital por você: confira as datas no edital e registre aqui."
        )
        if (activeExams.isEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Nenhuma prova cadastrada ainda",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "Cadastre sua primeira prova e registre os prazos do edital. " +
                            "O app lembra você neste aparelho, sem internet."
                    )
                }
            }
            BigButton("Cadastrar primeira prova", onNewExam)
        } else {
            if (next == null) {
                Text(
                    "Nenhum prazo nos próximos 7 dias. Suas provas continuam guardadas. " +
                        "Confira o edital se alguma data mudou."
                )
            } else {
                SectionTitle("Próximo prazo")
                val exam = activeExams.firstOrNull { it.id == next.examId }
                DeadlineRow(
                    deadline = next,
                    examLabel = exam?.let { "${it.organization} / ${it.role}" },
                    onMarkDone = {
                        scope.launch {
                            db.deadlineDao().update(
                                next.copy(status = "DONE", completedAt = System.currentTimeMillis())
                            )
                            ReminderScheduler.cancel(context, next.id)
                        }
                    },
                    onClick = { onOpenExam(next.examId) }
                )
            }
            if (in7Days.size > 1) {
                SectionTitle("Próximos 7 dias")
                in7Days.drop(1).take(5).forEach { deadline ->
                    val exam = activeExams.firstOrNull { it.id == deadline.examId }
                    DeadlineRow(
                        deadline = deadline,
                        examLabel = exam?.let { "${it.organization} / ${it.role}" },
                        onMarkDone = null,
                        onClick = { onOpenExam(deadline.examId) }
                    )
                }
            }
            SectionTitle("Minhas provas ativas")
            activeExams.forEach { exam ->
                val examDeadlines = deadlines.filter { it.examId == exam.id }
                val done = examDeadlines.count {
                    DeadlineStatus.fromName(it.status) == DeadlineStatus.DONE
                }
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "${exam.organization} — ${exam.role}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            exam.examDateMillis?.let {
                                "Prova: ${DeadlineLogic.formatDateTime(it, exam.examHasTime)}"
                            } ?: "Data da prova não informada"
                        )
                        Text("$done de ${examDeadlines.size} itens feitos")
                        OutlinedButton(
                            onClick = { onOpenExam(exam.id) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Abrir prova") }
                    }
                }
            }
            BigButton("Nova prova", onNewExam)
            BigOutlinedButton("Abrir cartão de acomodações", onOpenCard)
        }
        BigOutlinedButton("Perfil e acomodações", onOpenProfile)
    }
}

@Composable
private fun ExamsScreen(db: AppDatabase, onNewExam: () -> Unit, onOpenExam: (Long) -> Unit) {
    val exams by db.examDao().observeAll().collectAsState(initial = emptyList())
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("Ativas") }
    val filtered = exams.filter { exam ->
        when (filter) {
            "Ativas" -> !exam.archived
            "Arquivadas" -> exam.archived
            else -> true
        }
    }.filter { exam ->
        query.isBlank() ||
            exam.organization.contains(query, ignoreCase = true) ||
            exam.role.contains(query, ignoreCase = true) ||
            exam.board.contains(query, ignoreCase = true)
    }

    ScreenColumn {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Buscar por órgão, cargo ou banca") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Ativas", "Arquivadas", "Todas").forEach { option ->
                FilterChip(
                    selected = filter == option,
                    onClick = { filter = option },
                    label = { Text(option) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
        if (filtered.isEmpty()) {
            Text(
                when {
                    exams.isEmpty() -> "Nenhuma prova cadastrada ainda."
                    query.isNotBlank() ->
                        "Nenhuma prova encontrada para “$query”. Confira a escrita ou limpe a busca."
                    filter == "Arquivadas" -> "Nenhuma prova arquivada."
                    else -> "Nenhuma prova aqui."
                }
            )
            if (query.isNotBlank()) {
                BigOutlinedButton("Limpar busca") { query = "" }
            }
        }
        filtered.forEach { exam ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "${exam.organization} — ${exam.role}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (exam.board.isNotBlank()) Text("Banca: ${exam.board}")
                    Text(
                        exam.examDateMillis?.let {
                            "Prova: ${DeadlineLogic.formatDateTime(it, exam.examHasTime)}"
                        } ?: "Data da prova não informada"
                    )
                    if (exam.archived) Text("Arquivada")
                    OutlinedButton(
                        onClick = { onOpenExam(exam.id) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Abrir prova") }
                }
            }
        }
        BigButton("Nova prova", onNewExam)
    }
}

@Composable
private fun DocumentsPlaceholder() {
    ScreenColumn {
        SectionTitle("Documentos")
        Text(
            "O cofre de documentos criptografado entra na próxima fatia do MVP. " +
                "Por enquanto, guarde laudo e comprovantes onde já estão — " +
                "e leve o documento original exigido pela banca no dia da prova."
        )
    }
}

@Composable
private fun LabeledField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    singleLine: Boolean = true,
    supporting: String? = null,
    isError: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = modifier,
        singleLine = singleLine,
        isError = isError,
        supportingText = supporting?.let { { Text(it) } }
    )
}

@Composable
private fun ExamFormScreen(
    db: AppDatabase,
    examId: Long?,
    onSavedNew: (Long) -> Unit,
    onSavedEdit: (Long) -> Unit,
    onCancel: () -> Unit
) {
    val existing by if (examId != null) {
        db.examDao().observeById(examId).collectAsState(initial = null)
    } else {
        remember { mutableStateOf<ExamEntity?>(null) }
    }
    var loaded by remember { mutableStateOf(examId == null) }
    var organization by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var board by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    var timeText by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var venue by remember { mutableStateOf("") }
    var room by remember { mutableStateOf("") }
    var editalRef by remember { mutableStateOf("") }
    var regNumber by remember { mutableStateOf("") }
    var pcd by remember { mutableStateOf("unspecified") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(existing) {
        val exam = existing
        if (exam != null && !loaded) {
            organization = exam.organization
            role = exam.role
            board = exam.board
            dateText = DeadlineLogic.dateTextOf(exam.examDateMillis)
            timeText = DeadlineLogic.timeTextOf(exam.examDateMillis, exam.examHasTime)
            city = exam.city
            venue = exam.venue
            room = exam.room
            editalRef = exam.editalReference
            regNumber = exam.registrationNumber
            pcd = exam.competesAsPcd
            notes = exam.notes
            loaded = true
        }
    }

    ScreenColumn {
        Text("Confira datas e exigências no edital. O app organiza o que você registrar.")
        LabeledField("Órgão ou concurso *", organization, { organization = it })
        LabeledField("Cargo *", role, { role = it })
        LabeledField("Banca organizadora", board, { board = it })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LabeledField(
                "Data da prova (dd/mm/aaaa)", dateText, { dateText = it },
                modifier = Modifier.weight(1.4f)
            )
            LabeledField(
                "Hora (hh:mm)", timeText, { timeText = it },
                modifier = Modifier.weight(1f)
            )
        }
        LabeledField("Cidade", city, { city = it })
        LabeledField("Local da prova", venue, { venue = it })
        LabeledField("Sala/bloco", room, { room = it })
        LabeledField(
            "Referência do edital (texto ou link colado)", editalRef, { editalRef = it },
            supporting = "Só fica guardado aqui. O app não baixa nem lê o edital."
        )
        LabeledField(
            "Número de inscrição", regNumber, { regNumber = it },
            supporting = "Guarde só o número de inscrição, se quiser. Não guarde senha neste app."
        )
        Text("Concorre como PcD?", style = MaterialTheme.typography.titleMedium)
        listOf(
            "yes" to "Sim",
            "no" to "Não",
            "unspecified" to "Prefiro não informar"
        ).forEach { (value, label) ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .selectable(selected = pcd == value) { pcd = value },
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = pcd == value, onClick = { pcd = value })
                Text(label)
            }
        }
        LabeledField("Notas", notes, { notes = it }, singleLine = false)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        BigButton("Salvar prova") {
            when {
                organization.trim().length < 2 ->
                    error = "Informe o órgão ou concurso."
                role.trim().length < 2 ->
                    error = "Informe o cargo."
                dateText.isNotBlank() && DeadlineLogic.parseDate(dateText) == null ->
                    error = "Confira a data. Use dia, mês e ano válidos (dd/mm/aaaa)."
                timeText.isNotBlank() && DeadlineLogic.parseTime(timeText) == null ->
                    error = "Confira a hora. Use hh:mm, por exemplo 08:00."
                else -> {
                    error = null
                    val parsed = DeadlineLogic.parseDateTime(dateText, timeText)
                    scope.launch {
                        if (examId == null) {
                            val id = db.examDao().insert(
                                ExamEntity(
                                    organization = organization.trim(),
                                    role = role.trim(),
                                    board = board.trim(),
                                    examDateMillis = parsed?.first,
                                    examHasTime = parsed?.second ?: false,
                                    city = city.trim(),
                                    venue = venue.trim(),
                                    room = room.trim(),
                                    editalReference = editalRef.trim(),
                                    registrationNumber = regNumber.trim(),
                                    competesAsPcd = pcd,
                                    notes = notes.trim()
                                )
                            )
                            // Herda as acomodações padrão do perfil como "solicitadas".
                            val defaults = db.accommodationDao().profileDefaults()
                            if (defaults.isNotEmpty()) {
                                db.accommodationDao().insertAll(
                                    defaults.mapIndexed { index, acc ->
                                        AccommodationEntity(
                                            examId = id,
                                            label = acc.label,
                                            state = "requested",
                                            sortOrder = index
                                        )
                                    }
                                )
                            }
                            onSavedNew(id)
                        } else {
                            val current = db.examDao().byId(examId)
                            if (current != null) {
                                db.examDao().update(
                                    current.copy(
                                        organization = organization.trim(),
                                        role = role.trim(),
                                        board = board.trim(),
                                        examDateMillis = parsed?.first,
                                        examHasTime = parsed?.second ?: false,
                                        city = city.trim(),
                                        venue = venue.trim(),
                                        room = room.trim(),
                                        editalReference = editalRef.trim(),
                                        registrationNumber = regNumber.trim(),
                                        competesAsPcd = pcd,
                                        notes = notes.trim()
                                    )
                                )
                            }
                            onSavedEdit(examId)
                        }
                    }
                }
            }
        }
        BigOutlinedButton("Cancelar", onCancel)
    }
}

@Composable
private fun TemplatePickerScreen(db: AppDatabase, examId: Long, onDone: () -> Unit) {
    val exam by db.examDao().observeById(examId).collectAsState(initial = null)
    var selected by remember { mutableStateOf<Set<String>?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(exam) {
        val current = exam
        if (current != null && selected == null) {
            selected = DEADLINE_TEMPLATES
                .filter { !it.pcdOnly || current.competesAsPcd == "yes" }
                .map { it.key }
                .toSet()
        }
    }

    ScreenColumn {
        Text(
            "Estes são lembretes comuns. Confira o edital da sua prova, desligue o que " +
                "não se aplica e preencha as datas depois. O app não lê o edital automaticamente."
        )
        DEADLINE_TEMPLATES.forEach { template ->
            val checked = selected?.contains(template.key) == true
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { on ->
                        selected = if (on) (selected ?: emptySet()) + template.key
                        else (selected ?: emptySet()) - template.key
                    },
                    modifier = Modifier.size(48.dp)
                )
                Text(template.title, Modifier.weight(1f))
            }
        }
        BigButton("Usar estes prazos") {
            scope.launch {
                val chosen = DEADLINE_TEMPLATES.filter { selected?.contains(it.key) == true }
                db.deadlineDao().insertAll(
                    chosen.mapIndexed { index, template ->
                        DeadlineEntity(
                            examId = examId,
                            templateKey = template.key,
                            title = template.title,
                            reminderOffsets = DeadlineLogic.DEFAULT_REMINDERS.joinToString(","),
                            sortOrder = index
                        )
                    }
                )
                onDone()
            }
        }
        BigOutlinedButton("Começar sem prazos", onDone)
    }
}

@Composable
private fun ExamDetailScreen(
    db: AppDatabase,
    examId: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onNewDeadline: () -> Unit,
    onEditDeadline: (Long) -> Unit,
    onOpenCard: () -> Unit
) {
    val exam by db.examDao().observeById(examId).collectAsState(initial = null)
    val deadlines by db.deadlineDao().observeForExam(examId).collectAsState(initial = emptyList())
    val accommodations by db.accommodationDao().observeForExam(examId)
        .collectAsState(initial = emptyList())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmDelete by remember { mutableStateOf(false) }
    var newAccommodation by remember { mutableStateOf("") }

    val current = exam
    if (current == null) {
        ScreenColumn { Text("Carregando…") }
        return
    }

    val now = System.currentTimeMillis()
    val enabled = deadlines.filter { it.enabled }
    val groups = listOf(
        DerivedStatus.OVERDUE, DerivedStatus.TODAY, DerivedStatus.UPCOMING,
        DerivedStatus.WAITING, DerivedStatus.REJECTED, DerivedStatus.NO_DATE,
        DerivedStatus.DONE
    )

    ScreenColumn {
        SectionTitle("${current.organization} — ${current.role}")
        if (current.board.isNotBlank()) Text("Banca: ${current.board}")
        Text(
            current.examDateMillis?.let {
                "Prova: ${DeadlineLogic.formatDateTime(it, current.examHasTime)}"
            } ?: "Data da prova não informada"
        )
        if (current.venue.isNotBlank() || current.city.isNotBlank()) {
            Text("Local: ${listOf(current.venue, current.city).filter { it.isNotBlank() }.joinToString(" — ")}")
        }
        if (current.room.isNotBlank()) Text("Sala/bloco: ${current.room}")
        if (current.archived) Text("Esta prova está arquivada. Lembretes suspensos.")

        SectionTitle("Prazos")
        if (enabled.isEmpty()) {
            Text(
                "Nenhum prazo cadastrado. Adicione as datas do edital para receber " +
                    "lembretes locais."
            )
        }
        groups.forEach { group ->
            val items = enabled.filter {
                DeadlineLogic.derivedStatus(
                    DeadlineStatus.fromName(it.status), it.dueMillis, now
                ) == group
            }.sortedBy { it.dueMillis ?: Long.MAX_VALUE }
            if (items.isNotEmpty()) {
                Text(group.label, style = MaterialTheme.typography.titleMedium)
                items.forEach { deadline ->
                    DeadlineRow(
                        deadline = deadline,
                        examLabel = null,
                        onMarkDone = {
                            scope.launch {
                                db.deadlineDao().update(
                                    deadline.copy(
                                        status = "DONE",
                                        completedAt = System.currentTimeMillis()
                                    )
                                )
                                ReminderScheduler.cancel(context, deadline.id)
                            }
                        },
                        onClick = { onEditDeadline(deadline.id) }
                    )
                }
            }
        }
        BigButton("Adicionar prazo", onNewDeadline)

        SectionTitle("Acomodações nesta prova")
        Text(
            "Toque em “Solicitada/Deferida” para alternar. Solicitado não é o mesmo " +
                "que deferido: só marque deferida quando a banca confirmar."
        )
        if (accommodations.isEmpty()) {
            Text("Nenhuma acomodação marcada ainda.")
        }
        accommodations.forEach { acc ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(acc.label, style = MaterialTheme.typography.titleMedium)
                    Text(if (acc.state == "approved") "✓ Deferida" else "○ Solicitada, aguardando confirmação")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    db.accommodationDao().update(
                                        acc.copy(
                                            state = if (acc.state == "approved") "requested"
                                            else "approved"
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                if (acc.state == "approved") "Voltar para solicitada"
                                else "Marcar como deferida"
                            )
                        }
                        TextButton(
                            onClick = { scope.launch { db.accommodationDao().delete(acc) } },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Remover") }
                    }
                }
            }
        }
        LabeledField("Outra acomodação", newAccommodation, { newAccommodation = it })
        BigOutlinedButton("Adicionar acomodação") {
            if (newAccommodation.isNotBlank()) {
                scope.launch {
                    db.accommodationDao().insert(
                        AccommodationEntity(
                            examId = examId,
                            label = newAccommodation.trim(),
                            state = "requested",
                            sortOrder = accommodations.size
                        )
                    )
                    newAccommodation = ""
                }
            }
        }
        BigButton("Abrir cartão de acomodações", onOpenCard)

        if (current.notes.isNotBlank()) {
            SectionTitle("Notas da prova")
            Text(current.notes)
        }

        BigOutlinedButton("Editar prova", onEdit)
        BigOutlinedButton(if (current.archived) "Restaurar prova" else "Arquivar prova") {
            scope.launch {
                val updated = current.copy(archived = !current.archived)
                db.examDao().update(updated)
                deadlines.forEach { deadline ->
                    if (updated.archived) ReminderScheduler.cancel(context, deadline.id)
                    else ReminderScheduler.schedule(context, updated, deadline)
                }
            }
        }
        TextButton(
            onClick = { confirmDelete = true },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
        ) { Text("Apagar prova", color = MaterialTheme.colorScheme.error) }
        BigOutlinedButton("Voltar", onBack)
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Apagar esta prova?") },
            text = {
                Text(
                    "A prova, os prazos e as acomodações dela serão apagados deste " +
                        "aparelho. Isso não desfaz inscrição nem pedido na banca."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    scope.launch {
                        deadlines.forEach { ReminderScheduler.cancel(context, it.id) }
                        db.accommodationDao().deleteForExam(examId)
                        db.examDao().delete(current)
                        onBack()
                    }
                }) { Text("Apagar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun DeadlineFormScreen(
    db: AppDatabase,
    examId: Long,
    deadlineId: Long?,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loaded by remember { mutableStateOf(deadlineId == null) }
    var title by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    var timeText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(DeadlineStatus.TODO) }
    var offsets by remember { mutableStateOf(DeadlineLogic.DEFAULT_REMINDERS.toSet()) }
    var sourceNote by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var enabled by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var existing by remember { mutableStateOf<DeadlineEntity?>(null) }

    LaunchedEffect(deadlineId) {
        if (deadlineId != null && !loaded) {
            val deadline = db.deadlineDao().byId(deadlineId)
            existing = deadline
            if (deadline != null) {
                title = deadline.title
                dateText = DeadlineLogic.dateTextOf(deadline.dueMillis)
                timeText = DeadlineLogic.timeTextOf(deadline.dueMillis, deadline.hasTime)
                status = DeadlineStatus.fromName(deadline.status)
                offsets = deadline.offsets().toSet()
                sourceNote = deadline.sourceNote
                notes = deadline.notes
                enabled = deadline.enabled
            }
            loaded = true
        }
    }

    ScreenColumn {
        LabeledField("O que precisa ser feito? *", title, { title = it })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LabeledField(
                "Data limite (dd/mm/aaaa)", dateText, { dateText = it },
                modifier = Modifier.weight(1.4f),
                supporting = "Sem data, não gera lembrete."
            )
            LabeledField(
                "Hora limite (hh:mm)", timeText, { timeText = it },
                modifier = Modifier.weight(1f)
            )
        }
        Text("Status", style = MaterialTheme.typography.titleMedium)
        DeadlineStatus.entries.forEach { option ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .selectable(selected = status == option) { status = option },
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = status == option, onClick = { status = option })
                Text(option.label)
            }
        }
        if (status == DeadlineStatus.REJECTED) {
            Text(
                "Registrado como indeferido. Confira no edital se cabe recurso e qual é o prazo."
            )
        }
        Text("Lembretes locais (aproximados)", style = MaterialTheme.typography.titleMedium)
        DeadlineLogic.REMINDER_OPTIONS.forEach { (offset, label) ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = offsets.contains(offset),
                    onCheckedChange = { on ->
                        offsets = if (on) offsets + offset else offsets - offset
                    },
                    modifier = Modifier.size(48.dp)
                )
                Text(label, Modifier.weight(1f))
            }
        }
        LabeledField(
            "Fonte conferida", sourceNote, { sourceNote = it },
            supporting = "Ex.: Edital, item 6.2 — conferido hoje."
        )
        LabeledField("Notas", notes, { notes = it }, singleLine = false)
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Prazo ativo", Modifier.weight(1f))
            Switch(checked = enabled, onCheckedChange = { enabled = it })
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        BigButton("Salvar prazo") {
            when {
                title.isBlank() -> error = "Descreva o prazo em poucas palavras."
                dateText.isNotBlank() && DeadlineLogic.parseDate(dateText) == null ->
                    error = "Confira a data. Use dia, mês e ano válidos (dd/mm/aaaa)."
                timeText.isNotBlank() && DeadlineLogic.parseTime(timeText) == null ->
                    error = "Confira a hora. Use hh:mm, por exemplo 23:59."
                else -> {
                    error = null
                    val parsed = DeadlineLogic.parseDateTime(dateText, timeText)
                    scope.launch {
                        val exam = db.examDao().byId(examId)
                        val toSave = (existing ?: DeadlineEntity(examId = examId, title = title))
                            .copy(
                                title = title.trim(),
                                dueMillis = parsed?.first,
                                hasTime = parsed?.second ?: false,
                                status = status.name,
                                completedAt = if (status == DeadlineStatus.DONE)
                                    existing?.completedAt ?: System.currentTimeMillis()
                                else null,
                                reminderOffsets = offsets.sortedDescending().joinToString(","),
                                sourceNote = sourceNote.trim(),
                                notes = notes.trim(),
                                enabled = enabled
                            )
                        val savedId = if (existing == null) {
                            db.deadlineDao().insert(toSave)
                        } else {
                            db.deadlineDao().update(toSave)
                            toSave.id
                        }
                        if (exam != null) {
                            ReminderScheduler.schedule(
                                context, exam, toSave.copy(id = savedId)
                            )
                        }
                        onDone()
                    }
                }
            }
        }
        if (existing != null) {
            TextButton(
                onClick = { confirmDelete = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
            ) { Text("Excluir prazo", color = MaterialTheme.colorScheme.error) }
        }
        BigOutlinedButton("Cancelar", onDone)
    }

    if (confirmDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir este prazo?") },
            text = { Text("O prazo e os lembretes dele serão apagados deste aparelho.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    scope.launch {
                        ReminderScheduler.cancel(context, existing!!.id)
                        db.deadlineDao().delete(existing!!)
                        onDone()
                    }
                }) { Text("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun CardPickerScreen(db: AppDatabase, onOpenCard: (Long) -> Unit) {
    val exams by db.examDao().observeAll().collectAsState(initial = emptyList())
    val active = exams.filter { !it.archived }
    ScreenColumn {
        if (active.isEmpty()) {
            Text(
                "Cadastre uma prova primeiro. O cartão mostra as acomodações " +
                    "solicitadas e deferidas daquela prova."
            )
        } else {
            Text("Escolha a prova do cartão:")
            active.forEach { exam ->
                BigOutlinedButton("${exam.organization} — ${exam.role}") {
                    onOpenCard(exam.id)
                }
            }
        }
    }
}

@Composable
private fun AccommodationCardScreen(db: AppDatabase, examId: Long, onClose: () -> Unit) {
    val exam by db.examDao().observeById(examId).collectAsState(initial = null)
    val accommodations by db.accommodationDao().observeForExam(examId)
        .collectAsState(initial = emptyList())
    val profile by db.profileDao().observe().collectAsState(initial = null)
    val context = LocalContext.current
    var textScale by remember { mutableStateOf(1f) }

    // Tela acesa enquanto o cartão está aberto.
    val activity = context as? android.app.Activity
    DisposableEffect(Unit) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val current = exam
    ScreenColumn {
        if (current == null) {
            Text("Carregando…")
            return@ScreenColumn
        }
        val approved = accommodations.filter { it.state == "approved" }
        val requested = accommodations.filter { it.state != "approved" }
        val phrase = profile?.cardPhrase?.takeIf { it.isNotBlank() }
            ?: "Olá, eu solicitei atendimento especializado neste concurso. " +
            "Pode me orientar sobre a sala e as acomodações deferidas, por favor?"
        val name = profile?.displayName.orEmpty()

        Card(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Pedido de atendimento",
                    fontSize = (28 * textScale).sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                if (name.isNotBlank()) {
                    Text("Nome: $name", fontSize = (20 * textScale).sp)
                }
                Text(
                    "Concurso: ${current.organization} — ${current.role}",
                    fontSize = (20 * textScale).sp
                )
                val place = listOf(current.venue, current.room, current.city)
                    .filter { it.isNotBlank() }.joinToString(" · ")
                if (place.isNotBlank()) {
                    Text("Local/sala: $place", fontSize = (20 * textScale).sp)
                }
                if (approved.isNotEmpty()) {
                    Text(
                        "Acomodações deferidas",
                        fontSize = (22 * textScale).sp,
                        fontWeight = FontWeight.Bold
                    )
                    approved.forEach {
                        Text("• ${it.label}", fontSize = (20 * textScale).sp)
                    }
                }
                if (requested.isNotEmpty()) {
                    Text(
                        "Acomodações solicitadas, aguardando confirmação",
                        fontSize = (22 * textScale).sp,
                        fontWeight = FontWeight.Bold
                    )
                    requested.forEach {
                        Text("• ${it.label}", fontSize = (20 * textScale).sp)
                    }
                }
                if (approved.isEmpty() && requested.isEmpty()) {
                    Text(
                        "Nenhuma acomodação marcada. Volte à prova e escolha o que " +
                            "você solicitou ou o que foi deferido.",
                        fontSize = (20 * textScale).sp
                    )
                }
                Text(phrase, fontSize = (20 * textScale).sp)
                Text("Obrigado(a).", fontSize = (20 * textScale).sp)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { textScale = (textScale - 0.15f).coerceAtLeast(0.8f) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
            ) { Text("Texto menor") }
            OutlinedButton(
                onClick = { textScale = (textScale + 0.15f).coerceAtMost(1.8f) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
            ) { Text("Texto maior") }
        }
        BigOutlinedButton("Compartilhar como texto") {
            val text = buildString {
                appendLine("Prova Acessível — pedido de atendimento")
                appendLine("Concurso: ${current.organization} — ${current.role}")
                appendLine(
                    "Acomodações deferidas: " +
                        if (approved.isEmpty()) "nenhuma registrada"
                        else approved.joinToString("; ") { it.label }
                )
                appendLine(
                    "Acomodações solicitadas: " +
                        if (requested.isEmpty()) "nenhuma registrada"
                        else requested.joinToString("; ") { it.label }
                )
                append("Confira sempre o deferimento oficial da banca.")
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(intent, "Compartilhar cartão"))
        }
        BigOutlinedButton("Compartilhar PDF do cartão") {
            shareCardPdf(context, current, name, approved, requested, phrase)
        }
        BigButton("Fechar", onClose)
    }
}

private fun shareCardPdf(
    context: Context,
    exam: ExamEntity,
    name: String,
    approved: List<AccommodationEntity>,
    requested: List<AccommodationEntity>,
    phrase: String
) {
    val lines = mutableListOf<String>()
    lines += "Pedido de atendimento"
    lines += ""
    if (name.isNotBlank()) lines += "Nome: $name"
    lines += "Concurso: ${exam.organization} — ${exam.role}"
    val place = listOf(exam.venue, exam.room, exam.city)
        .filter { it.isNotBlank() }.joinToString(" · ")
    if (place.isNotBlank()) lines += "Local/sala: $place"
    if (approved.isNotEmpty()) {
        lines += ""
        lines += "Acomodações deferidas"
        approved.forEach { lines += "• ${it.label}" }
    }
    if (requested.isNotEmpty()) {
        lines += ""
        lines += "Acomodações solicitadas, aguardando confirmação"
        requested.forEach { lines += "• ${it.label}" }
    }
    lines += ""
    lines += phrase
    lines += "Obrigado(a)."

    val document = PdfDocument()
    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
    val page = document.startPage(pageInfo)
    val canvas = page.canvas
    val titlePaint = Paint().apply { textSize = 26f; isFakeBoldText = true }
    val bodyPaint = Paint().apply { textSize = 16f }
    var y = 64f
    lines.forEachIndexed { index, line ->
        val paint = if (index == 0) titlePaint else bodyPaint
        // Quebra simples em ~58 caracteres para caber na página A4.
        val chunks = if (line.length <= 58) listOf(line)
        else line.chunked(58)
        chunks.forEach { chunk ->
            canvas.drawText(chunk, 48f, y, paint)
            y += if (index == 0) 40f else 26f
        }
    }
    document.finishPage(page)

    val dir = File(context.cacheDir, "shared").apply { mkdirs() }
    val file = File(dir, "cartao-acomodacoes.pdf")
    FileOutputStream(file).use { document.writeTo(it) }
    document.close()

    val uri = FileProvider.getUriForFile(
        context, "${context.packageName}.fileprovider", file
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Compartilhar PDF do cartão"))
}

@Composable
private fun ProfileScreen(db: AppDatabase) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profile by db.profileDao().observe().collectAsState(initial = null)
    val defaults by db.accommodationDao().observeProfileDefaults()
        .collectAsState(initial = emptyList())
    var name by remember { mutableStateOf("") }
    var phrase by remember { mutableStateOf("") }
    var reminders by remember { mutableStateOf(true) }
    var loaded by remember { mutableStateOf(false) }
    var newAccommodation by remember { mutableStateOf("") }
    var savedMessage by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* negado: prazos continuam visíveis no app */ }

    LaunchedEffect(profile) {
        val current = profile
        if (current != null && !loaded) {
            name = current.displayName
            phrase = current.cardPhrase
            reminders = current.remindersEnabled
            loaded = true
        }
    }

    ScreenColumn {
        Text("Você pode preencher só o que quiser mostrar no cartão. Nada sai do aparelho.")
        LabeledField("Como quer aparecer no cartão?", name, { name = it })
        LabeledField(
            "Frase para a equipe da prova", phrase, { phrase = it },
            singleLine = false,
            supporting = "Vazio usa a frase padrão do cartão."
        )
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Lembretes locais", style = MaterialTheme.typography.titleMedium)
                Text("Funcionam sem internet. Sem lembrete, os prazos aparecem no início.")
            }
            Switch(
                checked = reminders,
                onCheckedChange = { on ->
                    reminders = on
                    if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                modifier = Modifier.semantics {
                    contentDescription = "Ativar lembretes locais"
                }
            )
        }
        BigButton("Salvar perfil") {
            scope.launch {
                db.profileDao().save(
                    ProfileEntity(
                        displayName = name.trim(),
                        cardPhrase = phrase.trim(),
                        remindersEnabled = reminders,
                        onboardingDone = true
                    )
                )
                savedMessage = "Perfil salvo neste aparelho."
            }
        }
        savedMessage?.let { Text(it) }

        Spacer(Modifier.height(8.dp))
        SectionTitle("Acomodações que costuma pedir")
        Text("Provas novas herdam esta lista como “solicitadas”.")
        DEFAULT_ACCOMMODATIONS.forEach { label ->
            val existing = defaults.firstOrNull { it.label == label }
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = existing != null,
                    onCheckedChange = { on ->
                        scope.launch {
                            if (on && existing == null) {
                                db.accommodationDao().insert(
                                    AccommodationEntity(
                                        examId = null,
                                        label = label,
                                        sortOrder = defaults.size
                                    )
                                )
                            } else if (!on && existing != null) {
                                db.accommodationDao().delete(existing)
                            }
                        }
                    },
                    modifier = Modifier.size(48.dp)
                )
                Text(label, Modifier.weight(1f))
            }
        }
        defaults.filter { it.label !in DEFAULT_ACCOMMODATIONS }.forEach { acc ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("• ${acc.label}", Modifier.weight(1f))
                TextButton(
                    onClick = { scope.launch { db.accommodationDao().delete(acc) } },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Remover") }
            }
        }
        LabeledField("Outra acomodação", newAccommodation, { newAccommodation = it })
        BigOutlinedButton("Adicionar acomodação") {
            if (newAccommodation.isNotBlank()) {
                scope.launch {
                    db.accommodationDao().insert(
                        AccommodationEntity(
                            examId = null,
                            label = newAccommodation.trim(),
                            sortOrder = defaults.size
                        )
                    )
                    newAccommodation = ""
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        SectionTitle("Sobre e privacidade")
        Text(
            "Prova Acessível 0.1.0 — software livre (GPL-3.0-or-later). " +
                "Sem conta, sem nuvem, sem anúncios e sem permissão de internet. " +
                "O app não lê o edital, não envia documentos à banca, não garante " +
                "atendimento ou tempo adicional e não substitui as regras do edital."
        )
    }
}
