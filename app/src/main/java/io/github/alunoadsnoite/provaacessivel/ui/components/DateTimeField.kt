package io.github.alunoadsnoite.provaacessivel.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.alunoadsnoite.provaacessivel.R
import io.github.alunoadsnoite.provaacessivel.domain.deadline.formatDate
import io.github.alunoadsnoite.provaacessivel.domain.deadline.parseDate
import io.github.alunoadsnoite.provaacessivel.domain.deadline.parseTime
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Componente único de data/hora (G6): seletor Material 3 e digitação manual.
 * "Sem data"/"sem hora" é estado válido, não erro. Erro é texto literal.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    value: LocalDate?,
    onValueChange: (LocalDate?) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    allowClear: Boolean = true,
    errorText: String? = null
) {
    var text by remember { mutableStateOf(value?.let { formatDate(it) } ?: "") }
    var lastValue by remember { mutableStateOf(value) }
    if (value != lastValue) {
        lastValue = value
        if (parseDate(text) != value) {
            text = value?.let { formatDate(it) } ?: ""
        }
    }
    var showPicker by remember { mutableStateOf(false) }
    val invalid = text.isNotBlank() && parseDate(text) == null
    val shownError = errorText ?: if (invalid) stringResource(R.string.error_date) else null

    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = text,
            onValueChange = { newText ->
                text = newText
                onValueChange(parseDate(newText))
            },
            label = { Text(label) },
            placeholder = { Text(stringResource(R.string.date_format_hint)) },
            singleLine = true,
            isError = shownError != null,
            supportingText = shownError?.let { { Text(it) } },
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(
                onClick = { showPicker = true },
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(stringResource(R.string.date_pick)) }
            if (allowClear && text.isNotBlank()) {
                TextButton(
                    onClick = {
                        text = ""
                        onValueChange(null)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.date_clear)) }
            }
        }
    }

    if (showPicker) {
        val initialMillis = (value ?: LocalDate.now())
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) {
                        val picked = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC).toLocalDate()
                        text = formatDate(picked)
                        onValueChange(picked)
                    }
                    showPicker = false
                }) { Text(stringResource(R.string.date_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OptionalTimeField(
    value: LocalTime?,
    onValueChange: (LocalTime?) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    errorText: String? = null
) {
    val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
    var text by remember { mutableStateOf(value?.format(timeFmt) ?: "") }
    var lastValue by remember { mutableStateOf(value) }
    if (value != lastValue) {
        lastValue = value
        if (parseTime(text) != value) {
            text = value?.format(timeFmt) ?: ""
        }
    }
    var showPicker by remember { mutableStateOf(false) }
    val invalid = text.isNotBlank() && parseTime(text) == null
    val shownError = errorText ?: if (invalid) stringResource(R.string.error_time) else null

    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = text,
            onValueChange = { newText ->
                text = newText
                onValueChange(parseTime(newText))
            },
            label = { Text(label) },
            placeholder = { Text(stringResource(R.string.time_format_hint)) },
            singleLine = true,
            isError = shownError != null,
            supportingText = shownError?.let { { Text(it) } },
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(
                onClick = { showPicker = true },
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(stringResource(R.string.time_pick)) }
            if (text.isNotBlank()) {
                TextButton(
                    onClick = {
                        text = ""
                        onValueChange(null)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.time_clear)) }
            }
        }
    }

    if (showPicker) {
        val state = rememberTimePickerState(
            initialHour = value?.hour ?: 9,
            initialMinute = value?.minute ?: 0,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text(label) },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    val picked = LocalTime.of(state.hour, state.minute)
                    text = picked.format(timeFmt)
                    onValueChange(picked)
                    showPicker = false
                }) { Text(stringResource(R.string.date_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
