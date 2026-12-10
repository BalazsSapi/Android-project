package com.example.lab1

import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lab1.network.HabitRepository
import com.example.lab1.network.ScheduleRepository
import com.example.lab1.network.models.HabitResponse
import com.example.lab1.network.models.ScheduleResponse
import com.example.lab1.utils.DateTimeUtils
import com.example.lab1.utils.SessionManager
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// [Home Screen 3] Állapot: mai nap, töltés, schedule-ok, habitek, hiba.
data class HomeUiState(
    val today: String = DateTimeUtils.todayDate(),
    val isLoading: Boolean = true,
    val schedules: List<ScheduleResponse> = emptyList(),
    val habits: List<HabitResponse> = emptyList(),
    val error: String? = null
)

// [Home Screen 4] A ViewModel tölti be párhuzamosan a mai schedule-okat és a habiteket.
class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val habitRepository = HabitRepository()
    private val scheduleRepository = ScheduleRepository()
    private val sessionManager = SessionManager.getInstance(application)

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    // [Home Screen 6] A mai nap betöltése: dátum, töltés jelzése, két párhuzamos hívás, eredmények összefésülése.
    fun loadToday() {
        val today = DateTimeUtils.todayDate()
        _uiState.update { it.copy(today = today, isLoading = true, error = null) }

        viewModelScope.launch {
            // [Home Screen 7] Két hívás párhuzamosan (async): a habitek és a mai schedule-ok. A két await után frissül az
            //     állapot.
            val habitsDeferred = async { habitRepository.getHabits() }
            val schedulesDeferred = async { scheduleRepository.getScheduleByDay(today) }

            val habitsResult = habitsDeferred.await()
            val schedulesResult = schedulesDeferred.await()

            val error = schedulesResult.exceptionOrNull()?.message
                ?: habitsResult.exceptionOrNull()?.message

            _uiState.update {
                it.copy(
                    isLoading = false,
                    habits = habitsResult.getOrDefault(it.habits),
                    schedules = schedulesResult.getOrDefault(it.schedules)
                        // [Home Screen 13] Napszak szerinti rendezés: az ISO időbélyeg szövegként is időrendben van.
                        .sortedBy { schedule -> schedule.startTime.orEmpty() },
                    error = error
                )
            }
        }
    }

    // [Home Screen 17] Kijelentkezés a Home-ról: csak a helyi session törlődik (a Profile menüben van a szerveres
    //     kijelentkezés).
    fun logout() = sessionManager.clear()
}

// [Home Screen 2] A Home képernyő: mai schedule-ok és habitek egy görgethető listában.
@Composable
fun HomeScreen(
    onAddHabit: () -> Unit,
    onCreateSchedule: () -> Unit,
    onScheduleClick: (Long) -> Unit,
    onLogout: () -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // [Home Screen 5] Minden megjelenéskor újratölt (visszalépés, mentés utáni újraépítés), így mindig friss az
    //     adat.
    LaunchedEffect(Unit) {
        viewModel.loadToday()
    }

    // [Home Screen 14] Görgethető lista; csak a látható elemeket komponálja (hatékony).
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Today", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        DateTimeUtils.formatDisplayDate(uiState.today),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Row {
                    // [Home Screen 15] Kézi frissítés: újra lefuttatja a betöltést.
                    TextButton(onClick = viewModel::loadToday) { Text("Refresh") }
                    // [Home Screen 16] Home Log out gomb: a session törlése, majd az onLogout navigál a Login képernyőre.
                    TextButton(onClick = {
                        viewModel.logout()
                        onLogout()
                    }) { Text("Log out") }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // [Home Screen 18] Add habit: az AddHabit képernyőre visz.
                Button(onClick = onAddHabit, modifier = Modifier.weight(1f)) {
                    Text("Add habit")
                }
                // [Home Screen 19] New schedule: a CreateSchedule képernyőre visz.
                Button(onClick = onCreateSchedule, modifier = Modifier.weight(1f)) {
                    Text("New schedule")
                }
            }
        }

        if (uiState.isLoading) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        uiState.error?.let { message ->
            item {
                Text(
                    "Couldn't load your data: $message",
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        item {
            Text(
                "Today's schedule (${uiState.schedules.size})",
                style = MaterialTheme.typography.titleMedium
            )
        }
        if (uiState.schedules.isEmpty()) {
            item { Text("Nothing scheduled today") }
        } else {
            // A kulcsoknak az egész listában egyedieknek kell lenniük: a schedule és a habit id-ja
            // ütközhet (mindkettő lehet 1), ezért előtagot kapnak
            // [Home Screen 20] A kulcs egyedi az egész listában (schedule- előtag), különben a schedule és a habit azonos
            //     id-ja összeomlást okozna.
            items(uiState.schedules, key = { "schedule-${it.id}" }) { schedule ->
                ScheduleCard(schedule, onClick = { onScheduleClick(schedule.id) })
            }
        }

        item {
            Text("Habits", style = MaterialTheme.typography.titleMedium)
        }
        if (uiState.habits.isEmpty()) {
            item { Text("No habits yet") }
        } else {
            items(uiState.habits, key = { "habit-${it.id}" }) { habit ->
                HabitCard(habit)
            }
        }
    }
}

// [Home Screen 21] Egy mai schedule kártyája: idő, időtartam, habit neve, kategória, jegyzet és státusz.
//     Koppintásra megnyílik a részletek képernyő.
@Composable
private fun ScheduleCard(schedule: ScheduleResponse, onClick: () -> Unit) {
    val categoryName = schedule.habit?.category?.name ?: "Other"
    val startTime = DateTimeUtils.formatTime(schedule.startTime).ifBlank { "--:--" }

    // A kártyára koppintva megnyílnak a schedule részletei
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(modifier = Modifier.padding(12.dp)) {
            Column(Modifier.width(64.dp)) {
                Text(startTime, style = MaterialTheme.typography.titleSmall)
                Text("${schedule.durationMinutes ?: 0} min", style = MaterialTheme.typography.bodySmall)
            }
            Column(Modifier.weight(1f)) {
                Text(schedule.habit?.name ?: "Unknown habit", style = MaterialTheme.typography.titleSmall)
                Text(categoryName, style = MaterialTheme.typography.bodySmall)
                schedule.habit?.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall)
                }
                schedule.notes?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall)
                }
            }
            // Státusz: teljesítve (✓) vagy még nem teljesített (○)
            schedule.status?.let { status ->
                // [Home Screen 22] Státusz jelzés: teljesítve (jelölőnégyzet), egyébként még nem teljesített (üres kör).
                val done = status.equals("Completed", ignoreCase = true)
                Text(
                    text = if (done) "✓ $status" else "○ $status",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

// [Home Screen 23] Egy habit kártyája: név, kategória, cél.
@Composable
private fun HabitCard(habit: HabitResponse) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(habit.name, style = MaterialTheme.typography.titleSmall)
            Text(habit.category.name, style = MaterialTheme.typography.bodySmall)
            habit.goal.takeIf { it.isNotBlank() }?.let {
                Text("Goal: $it", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
