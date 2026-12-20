package io.github.alunoadsnoite.provaacessivel.ui.profile

import android.app.Activity
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.alunoadsnoite.provaacessivel.AppContainer
import io.github.alunoadsnoite.provaacessivel.AppLanguage
import io.github.alunoadsnoite.provaacessivel.R
import io.github.alunoadsnoite.provaacessivel.data.local.entity.AccommodationEntity
import io.github.alunoadsnoite.provaacessivel.ui.components.BigButton
import io.github.alunoadsnoite.provaacessivel.ui.components.BigOutlinedButton
import io.github.alunoadsnoite.provaacessivel.ui.components.LabeledField
import io.github.alunoadsnoite.provaacessivel.ui.components.ScreenColumn
import io.github.alunoadsnoite.provaacessivel.ui.components.SectionTitle
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(container: AppContainer) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profile by container.profileRepository.observe().collectAsState(initial = null)
    val preferences by container.preferences.preferences.collectAsState(initial = null)
    val catalog by container.accommodationRepository.observeCatalog()
        .collectAsState(initial = emptyList())

    var name by remember { mutableStateOf("") }
    var phrase by remember { mutableStateOf("") }
    var emergencyName by remember { mutableStateOf("") }
    var emergencyPhone by remember { mutableStateOf("") }
    var loaded by remember { mutableStateOf(false) }
    var newAccommodation by remember { mutableStateOf("") }
    var savedMessage by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<AccommodationEntity?>(null) }
    var renameText by remember { mutableStateOf("") }
    var renameUsage by remember { mutableStateOf(0) }
    var catalogError by remember { mutableStateOf<String?>(null) }
    val deleteInUseMessage = stringResource(R.string.accommodation_delete_in_use)

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* negado: prazos continuam visíveis no app */ }

    LaunchedEffect(profile) {
        val current = profile
        if (current != null && !loaded) {
            name = current.displayName.orEmpty()
            phrase = current.defaultCardPhrase
            emergencyName = current.emergencyContactName.orEmpty()
            emergencyPhone = current.emergencyContactPhone.orEmpty()
            loaded = true
        }
    }

    val notificationsGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED

    ScreenColumn {
        Text(stringResource(R.string.profile_intro))
        LabeledField(stringResource(R.string.field_display_name), name, { name = it })
        LabeledField(
            stringResource(R.string.field_card_phrase), phrase, { phrase = it },
            singleLine = false,
            supporting = stringResource(R.string.field_card_phrase_support)
        )
        LabeledField(
            stringResource(R.string.field_emergency_name),
            emergencyName, { emergencyName = it }
        )
        LabeledField(
            stringResource(R.string.field_emergency_phone),
            emergencyPhone, { emergencyPhone = it }
        )
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.reminders_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(stringResource(R.string.reminders_text))
            }
            Switch(
                checked = preferences?.remindersEnabled ?: true,
                onCheckedChange = { on ->
                    scope.launch {
                        container.preferences.setRemindersEnabled(on)
                        container.reminderScheduler.reconcileAll()
                    }
                    if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !notificationsGranted
                    ) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                modifier = Modifier.semantics {
                    contentDescription = "reminders_toggle"
                }
            )
        }
        if (!notificationsGranted) {
            Text(stringResource(R.string.notifications_denied))
            BigOutlinedButton(stringResource(R.string.notifications_open_settings)) {
                val intent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                )
                context.startActivity(intent)
            }
        }
        BigButton(stringResource(R.string.profile_save)) {
            scope.launch {
                container.profileRepository.save(
                    displayName = name.trim().ifBlank { null },
                    cardPhrase = phrase.trim(),
                    emergencyContactName = emergencyName.trim().ifBlank { null },
                    emergencyContactPhone = emergencyPhone.trim().ifBlank { null }
                )
                savedMessage = "saved"
            }
        }
        if (savedMessage != null) {
            Text(stringResource(R.string.profile_saved))
        }


        Spacer(Modifier.height(8.dp))
        SectionTitle(stringResource(R.string.section_language))
        Text(stringResource(R.string.language_text))
        Column(Modifier.selectableGroup()) {
            val currentLanguage = preferences?.language ?: AppLanguage.SYSTEM
            listOf(
                AppLanguage.SYSTEM to R.string.language_system,
                AppLanguage.PORTUGUESE to R.string.language_portuguese,
                AppLanguage.ENGLISH to R.string.language_english,
                AppLanguage.SPANISH to R.string.language_spanish,
                AppLanguage.FRENCH to R.string.language_french
            ).forEach { (language, labelRes) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .selectable(
                            selected = currentLanguage == language,
                            role = Role.RadioButton
                        ) {
                            if (currentLanguage != language) {
                                scope.launch {
                                    container.preferences.setLanguage(language)
                                    (context as? Activity)?.recreate()
                                }
                            }
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = currentLanguage == language,
                        onClick = null,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(stringResource(labelRes), Modifier.weight(1f))
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        SectionTitle(stringResource(R.string.section_usual_accommodations))
        Text(stringResource(R.string.usual_accommodations_text))
        catalogError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        catalog.forEach { item ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = item.isDefault,
                    onCheckedChange = { on ->
                        scope.launch {
                            container.accommodationRepository.setDefault(item.id, on)
                        }
                    },
                    modifier = Modifier.size(48.dp)
                )
                Text(item.label, Modifier.weight(1f))
                TextButton(
                    onClick = {
                        scope.launch {
                            renameUsage =
                                container.accommodationRepository.usageCount(item.id)
                            renameTarget = item
                            renameText = item.label
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.accommodation_rename)) }
                if (item.isCustom) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                catalogError = try {
                                    container.accommodationRepository.deleteCatalog(item.id)
                                    null
                                } catch (e: Exception) {
                                    deleteInUseMessage
                                }
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(stringResource(R.string.remove)) }
                }
            }
        }
        LabeledField(
            stringResource(R.string.accommodation_other),
            newAccommodation, { newAccommodation = it }
        )
        BigOutlinedButton(stringResource(R.string.accommodation_add)) {
            if (newAccommodation.isNotBlank()) {
                scope.launch {
                    val id = container.accommodationRepository
                        .createCustom(newAccommodation)
                    container.accommodationRepository.setDefault(id, true)
                    newAccommodation = ""
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        SectionTitle(stringResource(R.string.section_about))
        Text(stringResource(R.string.about_text))
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(stringResource(R.string.accommodation_rename_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (renameUsage > 0) {
                        Text(
                            pluralStringResource(
                                R.plurals.accommodation_rename_warning,
                                renameUsage,
                                renameUsage
                            )
                        )
                    }
                    LabeledField(
                        stringResource(R.string.accommodation_rename_title),
                        renameText, { renameText = it }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        if (renameText.isNotBlank()) {
                            container.accommodationRepository.rename(target.id, renameText)
                        }
                        renameTarget = null
                    }
                }) { Text(stringResource(R.string.date_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
