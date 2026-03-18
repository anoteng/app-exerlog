package eu.exerlog.app.ui.screen.programme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import dagger.hilt.android.lifecycle.HiltViewModel
import eu.exerlog.app.data.local.entity.ProgrammeEntity
import eu.exerlog.app.data.network.dto.ProgrammeExerciseDto
import eu.exerlog.app.data.repository.ProgrammeRepository
import eu.exerlog.app.data.repository.WorkoutRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProgrammeDetailViewModel @Inject constructor(
    private val programmeRepository: ProgrammeRepository,
    private val workoutRepository: WorkoutRepository,
    private val moshi: Moshi,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val programmeId: String = checkNotNull(savedStateHandle["id"])

    private val _programme = MutableStateFlow<ProgrammeEntity?>(null)
    val programme: StateFlow<ProgrammeEntity?> = _programme.asStateFlow()

    private val _startedWorkoutId = MutableStateFlow<String?>(null)
    val startedWorkoutId: StateFlow<String?> = _startedWorkoutId.asStateFlow()

    init {
        viewModelScope.launch {
            _programme.value = programmeRepository.getProgramme(programmeId)
            programmeRepository.fetchProgramme(programmeId)
            _programme.value = programmeRepository.getProgramme(programmeId)
        }
    }

    fun startWorkout() {
        viewModelScope.launch {
            val result = workoutRepository.startWorkout(programmeId)
            result.onSuccess { dto -> _startedWorkoutId.value = dto.id }
        }
    }

    fun getExercises(programme: ProgrammeEntity): List<ProgrammeExerciseDto> {
        val type = Types.newParameterizedType(List::class.java, ProgrammeExerciseDto::class.java)
        val adapter = moshi.adapter<List<ProgrammeExerciseDto>>(type)
        return try { (adapter.fromJson(programme.exercisesJson) ?: emptyList()).sortedBy { it.orderIndex } }
        catch (_: Exception) { emptyList() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgrammeDetailScreen(
    programmeId: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onStartWorkout: (String) -> Unit,
    viewModel: ProgrammeDetailViewModel = hiltViewModel()
) {
    val programme by viewModel.programme.collectAsStateWithLifecycle()
    val startedWorkoutId by viewModel.startedWorkoutId.collectAsStateWithLifecycle()

    androidx.compose.runtime.LaunchedEffect(startedWorkoutId) {
        startedWorkoutId?.let { id ->
            onStartWorkout(id)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(programme?.name ?: "Programme") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (programme?.canEdit == true) {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        val prog = programme
        if (prog == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            val exercises = viewModel.getExercises(prog)
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    if (!prog.description.isNullOrBlank()) {
                        Text(prog.description!!, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.startWorkout() },
                            modifier = Modifier.weight(1f)
                        ) { Text("Start Workout") }
                        if (prog.canEdit) {
                            OutlinedButton(
                                onClick = onEdit,
                                modifier = Modifier.weight(1f)
                            ) { Text("Edit") }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                }
                items(exercises) { ex: ProgrammeExerciseDto ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(ex.exercise?.name ?: ex.exerciseId, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${ex.targetSets ?: 0} sets  •  ${ex.targetRepsMin ?: "?"}–${ex.targetRepsMax ?: "?"} reps" +
                                        (ex.restSeconds?.let { "  •  ${it}s rest" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
