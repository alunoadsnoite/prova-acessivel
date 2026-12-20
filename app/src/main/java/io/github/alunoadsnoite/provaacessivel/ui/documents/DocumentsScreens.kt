package io.github.alunoadsnoite.provaacessivel.ui.documents

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.alunoadsnoite.provaacessivel.AppContainer
import io.github.alunoadsnoite.provaacessivel.R
import io.github.alunoadsnoite.provaacessivel.data.local.entity.DocumentEntity
import io.github.alunoadsnoite.provaacessivel.data.repository.DocumentDraft
import io.github.alunoadsnoite.provaacessivel.data.repository.PdfSession
import io.github.alunoadsnoite.provaacessivel.data.vault.VaultCrypto
import io.github.alunoadsnoite.provaacessivel.data.vault.VaultException
import io.github.alunoadsnoite.provaacessivel.domain.model.DocumentCategory
import io.github.alunoadsnoite.provaacessivel.ui.components.BigButton
import io.github.alunoadsnoite.provaacessivel.ui.components.BigOutlinedButton
import io.github.alunoadsnoite.provaacessivel.ui.components.DateField
import io.github.alunoadsnoite.provaacessivel.ui.components.LabeledField
import io.github.alunoadsnoite.provaacessivel.ui.components.ScreenColumn
import io.github.alunoadsnoite.provaacessivel.ui.components.SectionTitle
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val dateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.forLanguageTag("pt-BR"))

/** UI mapeia o tipo do erro para texto literal; nunca mostra exception.message. */
private fun vaultErrorRes(error: Throwable, importing: Boolean): Int = when (error) {
    is VaultException.UnsupportedType -> R.string.vault_error_unsupported
    is VaultException.FileTooLarge -> R.string.vault_error_too_large
    else -> if (importing) R.string.vault_error_import else R.string.vault_error_open
}

@Composable
private fun categoryLabel(category: DocumentCategory): String = stringResource(
    when (category) {
        DocumentCategory.LAUDO -> R.string.document_category_laudo
        DocumentCategory.IDENTITY -> R.string.document_category_identity
        DocumentCategory.CIPTEA -> R.string.document_category_ciptea
        DocumentCategory.REGISTRATION -> R.string.document_category_registration
        DocumentCategory.ACCOMMODATION_REQUEST ->
            R.string.document_category_accommodation_request
        DocumentCategory.DECISION -> R.string.document_category_decision
        DocumentCategory.EXAM_LOCATION_CARD ->
            R.string.document_category_exam_location_card
        DocumentCategory.OTHER -> R.string.document_category_other
    }
)

@Composable
private fun sizeLabel(sizeBytes: Long): String {
    return if (sizeBytes < 1024 * 1024) {
        stringResource(R.string.document_size_kb, (sizeBytes / 1024).coerceAtLeast(1))
    } else {
        stringResource(
            R.string.document_size_mb,
            String.format(Locale.forLanguageTag("pt-BR"), "%.1f", sizeBytes / 1048576.0)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentsScreen(
    container: AppContainer,
    onOpenDocument: (String) -> Unit
) {
    val documents by container.documentRepository.observeAll()
        .collectAsState(initial = emptyList())
    val exams by container.examRepository.observeAll()
        .collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf<DocumentCategory?>(null) }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var suggestedName by remember { mutableStateOf("") }
    var statusRes by remember { mutableIntStateOf(0) }
    var errorRes by remember { mutableIntStateOf(0) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                suggestedName = container.documentRepository.suggestedName(uri)
                pickedUri = uri
            }
        }
    }

    val visible = documents.filter { doc ->
        (filter == null || DocumentCategory.fromStored(doc.category) == filter) &&
            (search.isBlank() || doc.displayName.contains(search, ignoreCase = true))
    }

    ScreenColumn {
        SectionTitle(stringResource(R.string.title_documents))
        Text(stringResource(R.string.documents_intro))
        Text(
            stringResource(R.string.documents_original_warning),
            style = MaterialTheme.typography.bodyMedium
        )

        if (errorRes != 0) {
            Text(
                stringResource(errorRes),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        if (statusRes != 0) {
            Text(
                stringResource(statusRes),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }

        val uri = pickedUri
        if (uri != null) {
            // Aviso de perda ao importar o primeiro documento (D8).
            if (documents.isEmpty()) {
                Text(stringResource(R.string.documents_loss_warning))
            }
            DocumentForm(
                initialName = suggestedName,
                initialCategory = DocumentCategory.LAUDO,
                initialExamId = null,
                initialIssued = null,
                initialExpires = null,
                initialNotes = "",
                exams = exams.map { it.id to it.title },
                submitLabelRes = R.string.document_save_import,
                busyLabelRes = R.string.document_importing,
                onSubmit = { draft ->
                    container.documentRepository.importDocument(uri, draft)
                    pickedUri = null
                    errorRes = 0
                    statusRes = R.string.document_imported
                },
                onError = { errorRes = vaultErrorRes(it, importing = true) },
                onCancel = { pickedUri = null }
            )
        } else {
            BigButton(stringResource(R.string.documents_add)) {
                statusRes = 0
                errorRes = 0
                picker.launch(
                    arrayOf(VaultCrypto.MIME_PDF, VaultCrypto.MIME_JPEG, VaultCrypto.MIME_PNG)
                )
            }
            Text(
                stringResource(R.string.documents_pick_hint),
                style = MaterialTheme.typography.bodyMedium
            )

            if (documents.isEmpty()) {
                SectionTitle(stringResource(R.string.documents_empty_title))
                Text(stringResource(R.string.documents_empty_text))
            } else {
                LabeledField(
                    label = stringResource(R.string.documents_search),
                    value = search,
                    onChange = { search = it }
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filter == null,
                        onClick = { filter = null },
                        label = { Text(stringResource(R.string.documents_filter_all)) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    DocumentCategory.entries.forEach { category ->
                        FilterChip(
                            selected = filter == category,
                            onClick = { filter = category },
                            label = { Text(categoryLabel(category)) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                if (visible.isEmpty()) {
                    Text(stringResource(R.string.documents_search_empty))
                }
                visible.forEach { doc ->
                    DocumentCard(doc, exams.firstOrNull { it.id == doc.examId }?.title) {
                        onOpenDocument(doc.id)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DocumentCard(doc: DocumentEntity, examTitle: String?, onClick: () -> Unit) {
    val category = DocumentCategory.fromStored(doc.category)
    val expired = doc.expiresDate?.isBefore(LocalDate.now()) == true
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
    ) {
        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(doc.displayName, style = MaterialTheme.typography.titleMedium)
            Text(
                categoryLabel(category) + " • " +
                    stringResource(
                        if (doc.mimeType == VaultCrypto.MIME_PDF) {
                            R.string.document_type_pdf
                        } else {
                            R.string.document_type_image
                        }
                    ) + " • " + sizeLabel(doc.sizeBytes)
            )
            if (examTitle != null) {
                Text(stringResource(R.string.document_linked_exam, examTitle))
            }
            if (expired) {
                // Status nunca só por cor: texto literal de validade vencida.
                Text(
                    stringResource(
                        R.string.document_expired,
                        doc.expiresDate?.format(dateFormatter) ?: ""
                    ),
                    color = MaterialTheme.colorScheme.error
                )
            } else if (doc.expiresDate != null) {
                Text(
                    stringResource(
                        R.string.document_expires_at,
                        doc.expiresDate.format(dateFormatter)
                    )
                )
            }
        }
    }
}

@Composable
fun DocumentDetailScreen(
    container: AppContainer,
    documentId: String,
    onBack: () -> Unit
) {
    val documents by container.documentRepository.observeAll()
        .collectAsState(initial = emptyList())
    val exams by container.examRepository.observeAll()
        .collectAsState(initial = emptyList())
    val doc = documents.firstOrNull { it.id == documentId }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var editing by remember { mutableStateOf(false) }
    var showPreview by remember { mutableStateOf(false) }
    var confirmShare by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var statusRes by remember { mutableIntStateOf(0) }
    var errorRes by remember { mutableIntStateOf(0) }
    val shareChooserTitle = stringResource(R.string.document_share_chooser)

    ScreenColumn {
        BigOutlinedButton(stringResource(R.string.back), onBack)
        if (doc == null) {
            Text(stringResource(R.string.loading))
            return@ScreenColumn
        }
        SectionTitle(doc.displayName)
        Text(categoryLabel(DocumentCategory.fromStored(doc.category)))
        Text(
            stringResource(
                if (doc.mimeType == VaultCrypto.MIME_PDF) {
                    R.string.document_type_pdf
                } else {
                    R.string.document_type_image
                }
            ) + " • " + sizeLabel(doc.sizeBytes)
        )
        Text(
            stringResource(
                R.string.document_imported_at,
                doc.importedAt.atZone(ZoneId.systemDefault()).toLocalDate()
                    .format(dateFormatter)
            )
        )
        doc.issuedDate?.let {
            Text(stringResource(R.string.document_issued_at, it.format(dateFormatter)))
        }
        doc.expiresDate?.let { expires ->
            if (expires.isBefore(LocalDate.now())) {
                Text(
                    stringResource(R.string.document_expired, expires.format(dateFormatter)),
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Text(
                    stringResource(R.string.document_expires_at, expires.format(dateFormatter))
                )
            }
        }
        exams.firstOrNull { it.id == doc.examId }?.let { exam ->
            Text(stringResource(R.string.document_linked_exam, exam.title))
        }
        doc.notes?.let { Text(it) }
        Text(
            stringResource(R.string.documents_original_warning),
            style = MaterialTheme.typography.bodyMedium
        )

        if (errorRes != 0) {
            Text(
                stringResource(errorRes),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        if (statusRes != 0) {
            Text(
                stringResource(statusRes),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }

        if (editing) {
            DocumentForm(
                initialName = doc.displayName,
                initialCategory = DocumentCategory.fromStored(doc.category),
                initialExamId = doc.examId,
                initialIssued = doc.issuedDate,
                initialExpires = doc.expiresDate,
                initialNotes = doc.notes ?: "",
                exams = exams.map { it.id to it.title },
                submitLabelRes = R.string.document_save_edit,
                busyLabelRes = R.string.loading,
                onSubmit = { draft ->
                    container.documentRepository.updateDocument(doc.id, draft)
                    editing = false
                    errorRes = 0
                    statusRes = R.string.document_saved
                },
                onError = { errorRes = vaultErrorRes(it, importing = false) },
                onCancel = { editing = false }
            )
        } else {
            BigButton(stringResource(R.string.document_open)) {
                errorRes = 0
                showPreview = true
            }
            if (showPreview) {
                DocumentPreview(
                    container = container,
                    doc = doc,
                    onError = {
                        showPreview = false
                        errorRes = vaultErrorRes(it, importing = false)
                    }
                )
                BigOutlinedButton(stringResource(R.string.close)) { showPreview = false }
            }
            BigOutlinedButton(stringResource(R.string.document_edit_data)) {
                editing = true
            }
            BigOutlinedButton(stringResource(R.string.document_share)) {
                confirmShare = true
            }
            BigOutlinedButton(stringResource(R.string.document_delete)) {
                confirmDelete = true
            }
        }
    }

    if (confirmShare && doc != null) {
        AlertDialog(
            onDismissRequest = { confirmShare = false },
            title = { Text(stringResource(R.string.document_share_title)) },
            text = { Text(stringResource(R.string.document_share_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmShare = false
                        scope.launch {
                            try {
                                val payload = container.documentRepository
                                    .prepareShare(doc.id)
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = payload.mimeType
                                    putExtra(Intent.EXTRA_STREAM, payload.uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(
                                    Intent.createChooser(intent, shareChooserTitle)
                                )
                            } catch (e: Exception) {
                                errorRes = vaultErrorRes(e, importing = false)
                            }
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.document_share_confirm)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmShare = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (confirmDelete && doc != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.document_delete_title)) },
            text = { Text(stringResource(R.string.document_delete_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        scope.launch {
                            container.documentRepository.deleteDocument(doc.id)
                            onBack()
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.document_delete_confirm)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmDelete = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun DocumentPreview(
    container: AppContainer,
    doc: DocumentEntity,
    onError: (Throwable) -> Unit
) {
    if (doc.mimeType == VaultCrypto.MIME_PDF) {
        PdfPreview(container, doc, onError)
    } else {
        ImagePreview(container, doc, onError)
    }
}

@Composable
private fun ImagePreview(
    container: AppContainer,
    doc: DocumentEntity,
    onError: (Throwable) -> Unit
) {
    var bitmap by remember(doc.id) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(doc.id) {
        try {
            // Decifra em memória (IO), sem arquivo temporário; decodifica
            // amostrado fora da main thread.
            val bytes = container.documentRepository.decryptToBytes(doc.id)
            bitmap = withContext(Dispatchers.Default) { decodeSampled(bytes) }
                ?: throw VaultException.InvalidFormat()
        } catch (e: Exception) {
            onError(e)
        }
    }
    val image = bitmap
    if (image == null) {
        CircularProgressIndicator()
        Text(stringResource(R.string.document_loading_preview))
    } else {
        Image(
            bitmap = image.asImageBitmap(),
            contentDescription = stringResource(
                R.string.document_preview_image, doc.displayName
            ),
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun decodeSampled(bytes: ByteArray): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= 1024 &&
        bounds.outHeight / (sample * 2) >= 1024
    ) {
        sample *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
}

@Composable
private fun PdfPreview(
    container: AppContainer,
    doc: DocumentEntity,
    onError: (Throwable) -> Unit
) {
    var session by remember(doc.id) { mutableStateOf<PdfSession?>(null) }
    var renderer by remember(doc.id) { mutableStateOf<PdfRenderer?>(null) }
    var descriptor by remember(doc.id) { mutableStateOf<ParcelFileDescriptor?>(null) }
    var pageCount by remember(doc.id) { mutableIntStateOf(0) }
    var page by remember(doc.id) { mutableIntStateOf(0) }
    var bitmap by remember(doc.id) { mutableStateOf<Bitmap?>(null) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val screenWidthPx = with(density) {
        LocalConfiguration.current.screenWidthDp.dp.roundToPx()
    }.coerceIn(320, 2048)

    LaunchedEffect(doc.id) {
        try {
            val opened = container.documentRepository.openPdf(doc.id)
            session = opened
            val (fd, pdfRenderer) = withContext(Dispatchers.IO) {
                val parcel = ParcelFileDescriptor.open(
                    opened.file, ParcelFileDescriptor.MODE_READ_ONLY
                )
                parcel to PdfRenderer(parcel)
            }
            descriptor = fd
            renderer = pdfRenderer
            pageCount = pdfRenderer.pageCount
        } catch (e: Exception) {
            onError(e)
        }
    }

    // Render fora da main thread, bitmap limitado à largura da tela.
    LaunchedEffect(renderer, page) {
        val pdfRenderer = renderer ?: return@LaunchedEffect
        if (pageCount == 0) return@LaunchedEffect
        try {
            bitmap = withContext(Dispatchers.Default) {
                pdfRenderer.openPage(page).use { pdfPage ->
                    val width = screenWidthPx
                    val height = (width.toLong() * pdfPage.height / pdfPage.width)
                        .toInt().coerceIn(1, 4096)
                    Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
                        it.eraseColor(android.graphics.Color.WHITE)
                        pdfPage.render(
                            it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                        )
                    }
                }
            }
        } catch (e: Exception) {
            onError(e)
        }
    }

    DisposableEffect(doc.id) {
        onDispose {
            // Fechar apaga o temporário de visualização (D2).
            val toClose = session
            val toCloseRenderer = renderer
            val toCloseDescriptor = descriptor
            scope.launch(Dispatchers.IO) {
                try {
                    toCloseRenderer?.close()
                } catch (e: Exception) {
                    // fechar de novo não pode derrubar a tela
                }
                try {
                    toCloseDescriptor?.close()
                } catch (e: Exception) {
                    // idem
                }
                toClose?.close()
            }
        }
    }

    val image = bitmap
    if (image == null) {
        CircularProgressIndicator()
        Text(stringResource(R.string.document_loading_preview))
    } else {
        Text(stringResource(R.string.document_pdf_page, page + 1, pageCount))
        Image(
            bitmap = image.asImageBitmap(),
            contentDescription = stringResource(
                R.string.document_pdf_page, page + 1, pageCount
            ),
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxWidth()
        )
        BigOutlinedButton(stringResource(R.string.document_pdf_prev)) {
            if (page > 0) page--
        }
        BigOutlinedButton(stringResource(R.string.document_pdf_next)) {
            if (page < pageCount - 1) page++
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DocumentForm(
    initialName: String,
    initialCategory: DocumentCategory,
    initialExamId: Long?,
    initialIssued: LocalDate?,
    initialExpires: LocalDate?,
    initialNotes: String,
    exams: List<Pair<Long, String>>,
    submitLabelRes: Int,
    busyLabelRes: Int,
    onSubmit: suspend (DocumentDraft) -> Unit,
    onError: (Throwable) -> Unit,
    onCancel: () -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var category by remember { mutableStateOf(initialCategory) }
    var examId by remember { mutableStateOf(initialExamId) }
    var issued by remember { mutableStateOf(initialIssued) }
    var expires by remember { mutableStateOf(initialExpires) }
    var notes by remember { mutableStateOf(initialNotes) }
    var nameError by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val nameRequired = stringResource(R.string.document_name_required)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LabeledField(
            label = stringResource(R.string.document_name),
            value = name,
            onChange = {
                name = it
                nameError = false
            },
            supporting = if (nameError) nameRequired else null,
            isError = nameError
        )

        Text(
            stringResource(R.string.document_category),
            style = MaterialTheme.typography.titleMedium
        )
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DocumentCategory.entries.forEach { option ->
                FilterChip(
                    selected = category == option,
                    onClick = { category = option },
                    label = { Text(categoryLabel(option)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        Text(
            stringResource(R.string.document_exam),
            style = MaterialTheme.typography.titleMedium
        )
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = examId == null,
                onClick = { examId = null },
                label = { Text(stringResource(R.string.document_exam_none)) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
            exams.forEach { (id, title) ->
                FilterChip(
                    selected = examId == id,
                    onClick = { examId = id },
                    label = { Text(title) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        DateField(
            value = issued,
            onValueChange = { issued = it },
            label = stringResource(R.string.document_issued)
        )
        DateField(
            value = expires,
            onValueChange = { expires = it },
            label = stringResource(R.string.document_expires)
        )
        LabeledField(
            label = stringResource(R.string.document_notes),
            value = notes,
            onChange = { notes = it },
            singleLine = false,
            supporting = stringResource(R.string.document_notes_support)
        )

        if (busy) {
            CircularProgressIndicator()
            Text(
                stringResource(busyLabelRes),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        } else {
            BigButton(stringResource(submitLabelRes)) {
                if (name.isBlank()) {
                    nameError = true
                } else {
                    busy = true
                    scope.launch {
                        try {
                            onSubmit(
                                DocumentDraft(
                                    displayName = name,
                                    category = category,
                                    examId = examId,
                                    issuedDate = issued,
                                    expiresDate = expires,
                                    notes = notes
                                )
                            )
                        } catch (e: Exception) {
                            onError(e)
                        } finally {
                            busy = false
                        }
                    }
                }
            }
            BigOutlinedButton(stringResource(R.string.cancel), onCancel)
        }
    }
}
