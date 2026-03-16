package eu.exerlog.app.ui.screen.programme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import dagger.hilt.android.lifecycle.HiltViewModel
import eu.exerlog.app.data.local.entity.ExerciseEntity
import eu.exerlog.app.data.local.entity.ProgrammeEntity
import eu.exerlog.app.data.network.dto.CreateProgrammeRequest
import eu.exerlog.app.data.network.dto.ProgrammeExerciseRequest
import eu.exerlog.app.data.repository.ExerciseRepository
import eu.exerlog.app.data.repository.ProgrammeRepository
import eu.exerlog.app.ui.components.ExercisePicker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProgrammeEditorViewModel @Inject constructor(
    private val programmeRepository: ProgrammeRepository,
    private val exerciseRepository: ExerciseRepository,
    private val moshi: Moshi,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val editingId: String? = savedStateHandle["id"]

    val allExercises: StateFlow<List<ExerciseEntity>> = exerciseRepository.getExercises()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _existingProgramme = MutableStateFlow<ProgrammeEntity?>(null)
    val existingProgramme: StateFlow<ProgrammeEntity?> = _existingProgramme.asStateFlow()

    private val _saved = MutableStateFlow(false)
    val saved: StateFlow<Boolean> = _saved.asStateFlow()

    init {
        if (editingId != null) {
            viewModelScope.launch {
                _existingProgramme.value = programmeRepository.getProgramme(editingId)
            }
        }
    }

    fun save(
        name: String,
        description: String?,
        progressiveOverload: Boolean,
        defaultIncrement: Double?,
        exercises: List<ProgrammeExerciseRequest>
    ) {
        viewModelScope.launch {
            val request = CreateProgrammeRequest(
                name = name,
                description = description,
                progressiveOverloadEnabled = progressiveOverload,
                defaultOverloadIncrementKg = defaultIncrement,
                exercises = exercises
            )
            val result = if (editingId != null) {
                programmeRepository.updateProgramme(editingId, request)
            } else {
                programmeRepository.createProgramme(request)
            }
            result.onSuccess { _saved.value = true }
        }
    }
}

data class EditorExerciseRow(
    val exerciseId: String,
    val exerciseName: String,
    var sets: Int = 3,
    var minReps: Int = 8,
    var maxReps: Int = 12,
    var restSeconds: Int = 90,
    var overloadIncrement: Double? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgrammeEditorScreen(
    programmeId: String?,
    onSaved: () -> Unit,
    onBack: () -> Unit,
    viewModel: ProgrammeEditorViewModel = hiltViewModel()
) {
    val saved by viewModel.saved.collectAsStateWithLifecycle()
    val existing by viewModel.existingProgramme.collectAsStateWithLifecycle()
    val allExercises by viewModel.allExercises.collectAsStateWithLifecycle()

    androidx.compose.runtime.LaunchedEffect(saved) {
        if (saved) onSaved()
    }

    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var description by remember(existing) { mutableStateOf(existing?.description ?: "") }
    var progressiveOverload by remember(existing) { mutableStateOf(existing?.progressiveOverloadEnabled ?: false) }
    var defaultIncrement by remember(existing) {
        mutableStateOf(existing?.defaultOverloadIncrementKg?.toString() ?: "2.5")
    }
    val exercises = remember(existing) { mutableStateListOf<EditorExerciseRow>() }
    var showPicker by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (programmeId != null) "Edit Programme" else "New Programme") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Programme Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
            item {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Progressive overload", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = progressiveOverload, onCheckedChange = { progressiveOverload = it })
                }
                if (progressiveOverload) {
                    OutlinedTextField(
                        value = defaultIncrement,
                        onValueChange = { defaultIncrement = it },
                        label = { Text("Default increment (kg)") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            }
            item {
                HorizontalDivider()
                Text("Exercises", style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(vertical = 8.dp))
            }

            itemsIndexed(exercises, key = { _: Int, ex: EditorExerciseRow -> ex.exerciseId }) { index: Int, ex: EditorExerciseRow ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(ex.exerciseName, style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f))
                            IconButton(onClick = {
                                if (index > 0) {
                                    val tmp = exercises[index - 1]
                                    exercises[index - 1] = exercises[index]
                                    exercises[index] = tmp
                                }
                            }) { Icon(Icons.Default.ArrowUpward, contentDescription = "Move up") }
                            IconButton(onClick = {
                                if (index < exercises.size - 1) {
                                    val tmp = exercises[index + 1]
                                    exercises[index + 1] = exercises[index]
                                    exercises[index] = tmp
                                }
                            }) { Icon(Icons.Default.ArrowDownward, contentDescription = "Move down") }
                            IconButton(onClick = { exercises.removeAt(index) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove",
                                    tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = ex.sets.toString(),
                                onValueChange = { v -> v.toIntOrNull()?.let { exercises[index] = ex.copy(sets = it) } },
                                label = { Text("Sets") },
                                modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = ex.minReps.toString(),
                                onValueChange = { v -> v.toIntOrNull()?.let { exercises[index] = ex.copy(minReps = it) } },
                                label = { Text("Min") },
                                modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = ex.maxReps.toString(),
                                onValueChange = { v -> v.toIntOrNull()?.let { exercises[index] = ex.copy(maxReps = it) } },
                                label = { Text("Max") },
                                modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true
                            )
                        }
                        OutlinedTextField(
                            value = ex.restSeconds.toString(),
                            onValueChange = { v -> v.toIntOrNull()?.let { exercises[index] = ex.copy(restSeconds = it) } },
                            label = { Text("Rest (seconds)") },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                    }
                }
            }

            item {
                TextButton(
                    onClick = { showPicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("Add Exercise")
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        viewModel.save(
                            name = name,
                            description = description.takeIf { it.isNotBlank() },
                            progressiveOverload = progressiveOverload,
                            defaultIncrement = defaultIncrement.toDoubleOrNull(),
                            exercises = exercises.mapIndexed { idx, ex ->
                                ProgrammeExerciseRequest(
                                    exerciseId = ex.exerciseId,
                                    orderIndex = idx,
                                    targetSets = ex.sets,
                                    targetRepsMin = ex.minReps,
                                    targetRepsMax = ex.maxReps,
                                    restSeconds = ex.restSeconds,
                                    overloadIncrementKg = ex.overloadIncrement
                                )
                            }
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = name.isNotBlank()
                ) { Text("Save Programme") }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showPicker) {
        ExercisePicker(
            exercises = allExercises,
            onExerciseSelected = { exercise: ExerciseEntity ->
                if (exercises.none { it.exerciseId == exercise.id }) {
                    exercises.add(EditorExerciseRow(exercise.id, exercise.name))
                }
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
}
