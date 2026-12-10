package com.example.lab1

import android.app.Application
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lab1.network.ScheduleRepository
import com.example.lab1.network.models.UpdateScheduleRequest
import com.example.lab1.utils.DateTimeUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

// [Edit Schedule 4] Állapot: szerkeszthető mezők (HH:mm idők, időtartam, státusz, jegyzet) és jelzők.
data class EditScheduleUiState(
    val isLoading: Boolean = true,
    val habitName: String = "",
    val date: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val durationMinutes: String = "",
    val status: String = STATUS_PLANNED,
    val notes: String = "",
    val isSaving: Boolean = false,
    val error: String? = null,
    val isSaved: Boolean = false
) {
    companion object {
        const val STATUS_PLANNED = "Planned"
        const val STATUS_SKIPPED = "Skipped"
        const val STATUS_COMPLETED = "Completed"
    }
}

// [Edit Schedule 5] A ViewModel: betöltés, az idő-mezők szinkronja, mentés.
class EditScheduleViewModel(application: Application) : AndroidViewModel(application) {

    private val scheduleRepository = ScheduleRepository()

    private val _uiState = MutableStateFlow(EditScheduleUiState())
    val uiState: StateFlow<EditScheduleUiState> = _uiState.asStateFlow()

    private var scheduleId: Long = -1L
    private var loaded = false

    // Az adatok csak egyszer töltődnek be, hogy pl. képernyőforgatás ne írja felül a szerkesztést
    // [Edit Schedule 7] A schedule betöltése: GET /schedule/{id}, majd az űrlap mezőinek kitöltése.
    fun load(id: Long) {
        // [Edit Schedule 8] Csak egyszer tölt: pl. képernyőforgatás ne írja felül a szerkesztés alatt álló értékeket.
        if (loaded) return
        scheduleId = id
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            scheduleRepository.getScheduleById(id)
                .onSuccess { schedule ->
                    loaded = true

                    val startIso = schedule.startTime
                    val duration = schedule.durationMinutes
                    // Ha nincs end_time, a kezdésből és az időtartamból számoljuk
                    // [Edit Schedule 9] Ha nincs end_time, a kezdésből és az időtartamból számoljuk.
                    val endText = when {
                        !schedule.endTime.isNullOrBlank() -> DateTimeUtils.formatTime(schedule.endTime)
                        startIso != null && duration != null ->
                            DateTimeUtils.addMinutesToIso(startIso, duration)
                                ?.let { DateTimeUtils.formatTime(it) }
                                .orEmpty()
                        else -> ""
                    }

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            habitName = schedule.habit?.name.orEmpty(),
                            date = DateTimeUtils.formatDate(startIso) ?: DateTimeUtils.todayDate(),
                            startTime = DateTimeUtils.formatTime(startIso),
                            endTime = endText,
                            durationMinutes = duration?.toString().orEmpty(),
                            status = schedule.status ?: EditScheduleUiState.STATUS_PLANNED,
                            notes = schedule.notes.orEmpty()
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = throwable.message ?: "Failed to load schedule"
                        )
                    }
                }
        }
    }

    // "HH:mm" -> percek
    // [Edit Schedule 10] HH:mm szöveg -> percek éjfél óta (összehasonlításhoz és számoláshoz).
    private fun minutesOf(time: String): Int? {
        val parts = time.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: return null
        return hour * 60 + minute
    }

    // Ha a kezdés és a vég is érvényes, az időtartam automatikusan követi őket
    // [Edit Schedule 11] Kezdés vagy vég változásakor: időtartam = vég - kezdés (ha érvényes).
    private fun syncDuration(state: EditScheduleUiState): EditScheduleUiState {
        val start = minutesOf(state.startTime)
        val end = minutesOf(state.endTime)
        return if (start != null && end != null && end > start) {
            state.copy(durationMinutes = (end - start).toString())
        } else {
            state
        }
    }

    // Fordított irány: az end time = start time + duration (éjfélen átnyúlva 24 órával körbefordul)
    // [Edit Schedule 12] Időtartam változásakor: vég = kezdés + időtartam (24 órán belül körbefordul).
    private fun syncEndTime(state: EditScheduleUiState): EditScheduleUiState {
        val start = minutesOf(state.startTime)
        val duration = state.durationMinutes.toIntOrNull()
        if (start == null || duration == null || duration <= 0) return state

        val end = (start + duration) % (24 * 60)
        return state.copy(endTime = String.format(Locale.US, "%02d:%02d", end / 60, end % 60))
    }

    // [Edit Schedule 14] Új kezdés: ha a régi vég utánra esik, az időtartam marad és a vég tolódik; egyébként az
    //     időtartam számolódik újra.
    fun onStartTimeChange(value: String) {
        _uiState.update { current ->
            val updated = current.copy(startTime = value, error = null)
            val start = minutesOf(updated.startTime)
            val end = minutesOf(updated.endTime)
            if (start != null && end != null && end <= start) {
                // Az új kezdés a régi vég után van: az időtartam marad, a vég tolódik utána
                syncEndTime(updated)
            } else {
                syncDuration(updated)
            }
        }
    }

    // [Edit Schedule 16] Új vég: az időtartam = vég - kezdés.
    fun onEndTimeChange(value: String) {
        _uiState.update { syncDuration(it.copy(endTime = value, error = null)) }
    }

    // [Edit Schedule 18] Új időtartam (csak számjegy): a vég = kezdés + időtartam.
    fun onDurationChange(value: String) {
        if (value.all { it.isDigit() }) {
            // Az időtartam változásakor az end time is követi: start + duration
            _uiState.update { syncEndTime(it.copy(durationMinutes = value, error = null)) }
        }
    }

    // [Edit Schedule 21] A választott státusz mentése az állapotba.
    fun onStatusChange(value: String) {
        _uiState.update { it.copy(status = value, error = null) }
    }

    // [Edit Schedule 22] Jegyzet változás.
    fun onNotesChange(value: String) {
        _uiState.update { it.copy(notes = value, error = null) }
    }

    // [Edit Schedule 24] A mentés menete: validálás, ISO időbélyegek, PATCH hívás.
    fun save() {
        val state = _uiState.value
        if (state.isSaving) return

        val duration = state.durationMinutes.toIntOrNull()
        val start = minutesOf(state.startTime)
        val end = minutesOf(state.endTime)
        // Éjfélen átnyúló szakasz: a vég "kisebb", mint a kezdés, de pontosan start + duration (24 órán belül)
        // [Edit Schedule 25] Éjfélen átnyúló szakasz: a vég számilag kisebb a kezdésnél, de pontosan kezdés +
        //     időtartam.
        val wrapsMidnight = start != null && end != null && duration != null &&
            end <= start && end == (start + duration) % (24 * 60)
        val validationError = when {
            state.startTime.isBlank() -> "Choose a start time"
            duration == null || duration <= 0 -> "Duration must be at least 1 minute"
            state.endTime.isNotBlank() && start != null && end != null && end <= start && !wrapsMidnight ->
                "End time must be after the start time"
            else -> null
        }
        if (validationError != null) {
            _uiState.update { it.copy(error = validationError) }
            return
        }

        // [Edit Schedule 26] A helyi idők UTC ISO szöveggé alakítása; éjfél utáni végnél a kezdéshez adjuk az
        //     időtartamot.
        val startIso = DateTimeUtils.buildIsoDateTime(state.date, state.startTime)
        val endIso = when {
            state.endTime.isBlank() -> null
            // Éjfél után ér véget: a kezdéshez adjuk hozzá az időtartamot
            wrapsMidnight -> DateTimeUtils.addMinutesToIso(startIso, duration ?: 0)
            else -> DateTimeUtils.buildIsoDateTime(state.date, state.endTime)
        }
        _uiState.update { it.copy(isSaving = true, error = null) }

        viewModelScope.launch {
            // [Edit Schedule 27] Hívás: ScheduleRepository.updateSchedule -> PATCH /schedule/{id} (idők, időtartam,
            //     státusz, jegyzet).
            scheduleRepository.updateSchedule(
                scheduleId,
                UpdateScheduleRequest(
                    startTime = startIso,
                    endTime = endIso,
                    durationMinutes = duration,
                    status = state.status,
                    notes = state.notes.trim()
                )
            )
                .onSuccess {
                    _uiState.update { it.copy(isSaving = false, isSaved = true) }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            error = throwable.message ?: "Failed to update schedule"
                        )
                    }
                }
        }
    }
}

// [Edit Schedule 19] A választható státuszok: Planned, Skipped, Completed.
private val statusOptions = listOf(
    EditScheduleUiState.STATUS_PLANNED,
    EditScheduleUiState.STATUS_SKIPPED,
    EditScheduleUiState.STATUS_COMPLETED
)

// [Edit Schedule 3] Schedule szerkesztő: kezdés, vég, időtartam, státusz, jegyzet.
@Composable
fun EditScheduleScreen(
    scheduleId: Long,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: EditScheduleViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // [Edit Schedule 6] Megnyitáskor betölti a schedule-t.
    LaunchedEffect(scheduleId) { viewModel.load(scheduleId) }

    // [Edit Schedule 28] Mentés után toast, majd onSaved: vissza a részletekhez, ami újratölt.
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            Toast.makeText(context, "Schedule updated", Toast.LENGTH_SHORT).show()
            onSaved()
        }
    }

    LaunchedEffect(uiState.error) {
        uiState.error?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("Back") }
            Text("Edit Schedule", style = MaterialTheme.typography.headlineSmall)
        }

        if (uiState.isLoading) {
            CircularProgressIndicator()
        }

        if (uiState.habitName.isNotBlank()) {
            Text(uiState.habitName, style = MaterialTheme.typography.titleMedium)
        }

        Text("Time range", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // [Edit Schedule 13] Start gomb: időválasztó.
            OutlinedButton(
                onClick = { showTimePicker(context, uiState.startTime, viewModel::onStartTimeChange) },
                modifier = Modifier.weight(1f)
            ) {
                Text("Start: ${uiState.startTime.ifBlank { "--:--" }}")
            }
            // [Edit Schedule 15] End gomb: időválasztó.
            OutlinedButton(
                onClick = { showTimePicker(context, uiState.endTime, viewModel::onEndTimeChange) },
                modifier = Modifier.weight(1f)
            ) {
                Text("End: ${uiState.endTime.ifBlank { "--:--" }}")
            }
        }

        // [Edit Schedule 17] Időtartam mező: gépelés közben a vég automatikusan követi.
        OutlinedTextField(
            value = uiState.durationMinutes,
            onValueChange = viewModel::onDurationChange,
            label = { Text("Duration (minutes)") },
            modifier = Modifier.fillMaxWidth()
        )

        Text("Status", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // [Edit Schedule 20] Státusz chipek: egyszerre egy választható.
            statusOptions.forEach { status ->
                FilterChip(
                    selected = uiState.status == status,
                    onClick = { viewModel.onStatusChange(status) },
                    label = { Text(status) }
                )
            }
        }

        OutlinedTextField(
            value = uiState.notes,
            onValueChange = viewModel::onNotesChange,
            label = { Text("Notes") },
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onBack,
                enabled = !uiState.isSaving,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            // [Edit Schedule 23] Save gomb: a mentés indítása.
            Button(
                onClick = viewModel::save,
                enabled = !uiState.isSaving && !uiState.isLoading,
                modifier = Modifier.weight(1f)
            ) {
                Text("Save")
            }
        }
    }
}
