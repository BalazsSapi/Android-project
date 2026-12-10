package com.example.lab1

import android.app.Application
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.lab1.network.HabitRepository
import com.example.lab1.network.models.HabitCategory
import com.example.lab1.utils.AppImageLoader
import com.example.lab1.utils.ImageUrls
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// [Add Habit 3] Állapot: mezők, kategóriák, kiválasztott kategória, töltés/mentés jelzők, hiba.
data class AddHabitUiState(
    val name: String = "",
    val description: String = "",
    val goal: String = "",
    val categories: List<HabitCategory> = emptyList(),
    val selectedCategoryId: Long? = null,
    val isLoadingCategories: Boolean = true,
    val isSaving: Boolean = false,
    val error: String? = null,
    val isSaved: Boolean = false
)

// [Add Habit 4] A ViewModel tölti be a kategóriákat és menti a habitet.
class AddHabitViewModel(application: Application) : AndroidViewModel(application) {

    private val habitRepository = HabitRepository()

    private val _uiState = MutableStateFlow(AddHabitUiState())
    val uiState: StateFlow<AddHabitUiState> = _uiState.asStateFlow()

    // [Add Habit 5] A ViewModel létrejöttekor azonnal betöltődnek a kategóriák.
    init {
        loadCategories()
    }

    // [Add Habit 6] A kategóriák betöltése; az első lesz alapból kiválasztva.
    fun loadCategories() {
        _uiState.update { it.copy(isLoadingCategories = true, error = null) }
        viewModelScope.launch {
            // [Add Habit 7] Hívás: HabitRepository.getCategories -> GET /habit/categories.
            habitRepository.getCategories()
                .onSuccess { categories ->
                    _uiState.update { state ->
                        state.copy(
                            categories = categories,
                            selectedCategoryId = state.selectedCategoryId
                                ?: categories.firstOrNull()?.id,
                            isLoadingCategories = false
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoadingCategories = false,
                            error = throwable.message ?: "Failed to load categories"
                        )
                    }
                }
        }
    }

    // [Add Habit 10] Név változás.
    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, error = null) }
    }

    // [Add Habit 11] Leírás változás (opcionális mező).
    fun onDescriptionChange(value: String) {
        _uiState.update { it.copy(description = value, error = null) }
    }

    // [Add Habit 12] Cél változás.
    fun onGoalChange(value: String) {
        _uiState.update { it.copy(goal = value, error = null) }
    }

    // [Add Habit 13] Kategória kiválasztása a chipek közül.
    fun onCategorySelected(id: Long) {
        _uiState.update { it.copy(selectedCategoryId = id, error = null) }
    }

    // [Add Habit 16] Mentés menete: validálás (név, kategória, cél kötelező), hívás, siker vagy hiba.
    fun createHabit() {
        val state = _uiState.value
        if (state.isSaving) return

        val validationError = when {
            state.name.isBlank() -> "Habit name is required"
            state.selectedCategoryId == null -> "Choose a category"
            state.goal.isBlank() -> "Goal is required"
            else -> null
        }
        if (validationError != null) {
            _uiState.update { it.copy(error = validationError) }
            return
        }

        _uiState.update { it.copy(isSaving = true, error = null) }

        viewModelScope.launch {
            // [Add Habit 17] Hívás: HabitRepository.createHabit -> POST /habit.
            habitRepository.createHabit(
                name = state.name.trim(),
                description = state.description.trim(),
                categoryId = state.selectedCategoryId!!,
                goal = state.goal.trim()
            )
                .onSuccess {
                    _uiState.update { it.copy(isSaving = false, isSaved = true) }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            error = throwable.message ?: "Failed to create habit"
                        )
                    }
                }
        }
    }
}

// [Add Habit 2] Habit létrehozó űrlap: név, leírás, cél, kategória.
@Composable
fun AddHabitScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onNavigateToCreateSchedule: () -> Unit,
    viewModel: AddHabitViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // [Add Habit 21] Mentés után toast, majd onSaved: a NavGraph a Home-ra navigál.
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            Toast.makeText(context, "Habit created", Toast.LENGTH_SHORT).show()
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
            Column {
                Text("Add habit", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Create a new habit to start tracking.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        OutlinedTextField(
            value = uiState.name,
            onValueChange = viewModel::onNameChange,
            label = { Text("Name") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = uiState.description,
            onValueChange = viewModel::onDescriptionChange,
            label = { Text("Description (optional)") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = uiState.goal,
            onValueChange = viewModel::onGoalChange,
            label = { Text("Goal") },
            modifier = Modifier.fillMaxWidth()
        )

        Text("Category", style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(uiState.categories, key = { it.id }) { category ->
                // A kategória ikonját a backend iconUrl mezőjéből töltjük be (ha van)
                // [Add Habit 14] Kategória ikon: a backend iconUrl-je (SVG); az ImageUrls az emulátorból elérhető címre
                //     alakítja, az AppImageLoader SVG-támogatással tölti be.
                val iconUrl = ImageUrls.resolve(category.iconUrl)
                FilterChip(
                    selected = uiState.selectedCategoryId == category.id,
                    onClick = { viewModel.onCategorySelected(category.id) },
                    label = { Text(category.name) },
                    leadingIcon = if (iconUrl != null) {
                        {
                            AsyncImage(
                                model = iconUrl,
                                contentDescription = null,
                                imageLoader = AppImageLoader.get(context),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        null
                    }
                )
            }
        }

        // [Add Habit 15] Create habit gomb: mentés közben és a kategóriák betöltése alatt tiltva.
        Button(
            onClick = viewModel::createHabit,
            enabled = !uiState.isSaving && !uiState.isLoadingCategories,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Create habit")
        }

        // [Add Habit 23] Schedule an existing habit: a CreateSchedule képernyőre visz.
        TextButton(
            onClick = onNavigateToCreateSchedule,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Schedule an existing habit")
        }
    }
}
