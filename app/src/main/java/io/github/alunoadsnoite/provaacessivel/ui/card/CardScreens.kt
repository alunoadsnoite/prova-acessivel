package io.github.alunoadsnoite.provaacessivel.ui.card

import android.app.Activity
import android.content.Intent
import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.alunoadsnoite.provaacessivel.AppContainer
import io.github.alunoadsnoite.provaacessivel.R
import io.github.alunoadsnoite.provaacessivel.domain.deadline.cardSections
import io.github.alunoadsnoite.provaacessivel.ui.components.BigOutlinedButton
import io.github.alunoadsnoite.provaacessivel.ui.components.ScreenColumn
import kotlinx.coroutines.launch

@Composable
fun CardPickerScreen(container: AppContainer, onOpenCard: (Long) -> Unit) {
    val exams by container.examRepository.observeActive().collectAsState(initial = emptyList())
    ScreenColumn {
        if (exams.isEmpty()) {
            Text(stringResource(R.string.card_picker_empty))
        } else {
            Text(stringResource(R.string.card_picker_intro))
            exams.forEach { exam ->
                BigOutlinedButton(exam.title) { onOpenCard(exam.id) }
            }
        }
    }
}

@Composable
fun AccommodationCardScreen(
    container: AppContainer,
    examId: Long,
    onClose: () -> Unit
) {
    val exam by container.examRepository.observeById(examId).collectAsState(initial = null)
    val rows by container.accommodationRepository.observeForExam(examId)
        .collectAsState(initial = emptyList())
    val profile by container.profileRepository.observe().collectAsState(initial = null)
    val preferences by container.preferences.preferences.collectAsState(initial = null)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var brightnessBoosted by remember { mutableStateOf(false) }

    val activity = context as? Activity
    DisposableEffect(activity) {
        val window = activity?.window
        val originalBrightness = window?.attributes?.screenBrightness
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (window != null && originalBrightness != null) {
                window.attributes = window.attributes.apply {
                    screenBrightness = originalBrightness
                }
            }
        }
    }

    val current = exam
    val textScale = preferences?.cardTextScale ?: 1.0f
    val sections = cardSections(rows)
    val phrase = profile?.defaultCardPhrase?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.default_card_phrase)
    val name = profile?.displayName.orEmpty()
    val emergency = listOfNotNull(
        profile?.emergencyContactName,
        profile?.emergencyContactPhone
    ).filter { it.isNotBlank() }.joinToString(" · ")

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (current == null) {
                Text(stringResource(R.string.loading))
                return@Column
            }
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        stringResource(R.string.card_heading),
                        fontSize = (28 * textScale).sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (name.isNotBlank()) {
                        Text(
                            stringResource(R.string.card_name, name),
                            fontSize = (20 * textScale).sp
                        )
                    }
                    Text(
                        stringResource(R.string.card_exam, current.title),
                        fontSize = (20 * textScale).sp
                    )
                    val place = listOfNotNull(current.venue, current.room, current.city)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                    if (place.isNotBlank()) {
                        Text(
                            stringResource(R.string.card_place, place),
                            fontSize = (20 * textScale).sp
                        )
                    }
                    if (sections.approved.isNotEmpty()) {
                        Text(
                            stringResource(R.string.card_approved_title),
                            fontSize = (22 * textScale).sp,
                            fontWeight = FontWeight.Bold
                        )
                        sections.approved.forEach {
                            Text(
                                stringResource(R.string.card_bullet, it.label),
                                fontSize = (20 * textScale).sp
                            )
                        }
                    }
                    if (sections.requested.isNotEmpty()) {
                        Text(
                            stringResource(R.string.card_requested_title),
                            fontSize = (22 * textScale).sp,
                            fontWeight = FontWeight.Bold
                        )
                        sections.requested.forEach {
                            Text(
                                stringResource(R.string.card_bullet, it.label),
                                fontSize = (20 * textScale).sp
                            )
                        }
                    }
                    if (sections.approved.isEmpty() && sections.requested.isEmpty()) {
                        Text(
                            stringResource(R.string.card_empty),
                            fontSize = (20 * textScale).sp
                        )
                    }
                    Text(phrase, fontSize = (20 * textScale).sp)
                    if (emergency.isNotBlank()) {
                        Text(
                            stringResource(R.string.card_emergency_contact, emergency),
                            fontSize = (20 * textScale).sp
                        )
                    }
                    Text(
                        stringResource(R.string.card_thanks),
                        fontSize = (20 * textScale).sp
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            container.preferences.setCardTextScale(textScale - 0.15f)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                ) { Text(stringResource(R.string.card_text_smaller)) }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            container.preferences.setCardTextScale(textScale + 0.15f)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                ) { Text(stringResource(R.string.card_text_bigger)) }
            }
            OutlinedButton(
                onClick = {
                    val window = activity?.window
                    if (window != null) {
                        brightnessBoosted = !brightnessBoosted
                        window.attributes = window.attributes.apply {
                            screenBrightness = if (brightnessBoosted) 1.0f else -1.0f
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
            ) { Text(stringResource(R.string.card_brightness)) }

            val shareHeader = stringResource(R.string.card_share_header)
            val shareExam = stringResource(R.string.card_exam, current.title)
            val shareApproved = stringResource(
                R.string.card_share_approved,
                sections.approved.joinToString("; ") { it.label }
                    .ifBlank { stringResource(R.string.card_share_none) }
            )
            val shareRequested = stringResource(
                R.string.card_share_requested,
                sections.requested.joinToString("; ") { it.label }
                    .ifBlank { stringResource(R.string.card_share_none) }
            )
            val shareFooter = stringResource(R.string.card_share_footer)
            val chooserTitle = stringResource(R.string.card_share_chooser)
            BigOutlinedButton(stringResource(R.string.card_share_text)) {
                val text = listOf(
                    shareHeader, shareExam, shareApproved, shareRequested, shareFooter
                ).joinToString("\n")
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                context.startActivity(Intent.createChooser(intent, chooserTitle))
            }
        }
        Button(
            onClick = onClose,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .heightIn(min = 56.dp)
        ) { Text(stringResource(R.string.close)) }
    }
}
