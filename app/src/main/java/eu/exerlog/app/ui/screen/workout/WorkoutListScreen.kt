package eu.exerlog.app.ui.screen.workout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.exerlog.app.data.local.entity.WorkoutEntity
import eu.exerlog.app.data.repository.WorkoutRepository
import eu.exerlog.app.util.DateUtils
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

// Lightweight local ViewModel for the list screen
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import eu.exerlog.app.data.local.entity.ProgrammeEntity
import eu.exerlog.app.data.repository.ProgrammeRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class WorkoutListViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val programmeRepository: ProgrammeRepository
) : ViewModel() {
    val workouts: StateFlow<List<WorkoutEntity>> = workoutRepository.getWorkouts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val programmes: StateFlow<List<ProgrammeEntity>> = programmeRepository.getProgrammes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            workoutRepository.refreshWorkouts()
            programmeRepository.refreshProgrammes()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            workoutRepository.refreshWorkouts()
            programmeRepository.refreshProgrammes()
        }
    }

    fun startFreeWorkout(onStarted: (String) -> Unit) {
        viewModelScope.launch {
            workoutRepository.startWorkout(null)
                .onSuccess { dto -> onStarted(dto.id) }
        }
    }

    fun startProgrammeWorkout(programmeId: String, onStarted: (String) -> Unit) {
        viewModelScope.launch {
            workoutRepository.startWorkout(programmeId)
                .onSuccess { dto -> onStarted(dto.id) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutListScreen(
    onWorkoutClick: (String) -> Unit,
    onStartActiveWorkout: (String) -> Unit,
    viewModel: WorkoutListViewModel = hiltViewModel()
) {
    val workouts by viewModel.workouts.collectAsStateWithLifecycle()
    val programmes by viewModel.programmes.collectAsStateWithLifecycle()
    var isRefreshing by remember { mutableStateOf(false) }
    var showStartDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Workouts") })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showStartDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Start workout")
            }
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                isRefreshing = true
                scope.launch {
                    viewModel.refresh()
                    isRefreshing = false
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (workouts.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "No workouts yet. Tap + to start!",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(workouts, key = { it.id }) { workout ->
                        WorkoutCard(
                            workout = workout,
                            onClick = {
                                if (workout.completedAt != null) {
                                    onWorkoutClick(workout.id)
                                } else {
                                    onStartActiveWorkout(workout.id)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showStartDialog) {
        AlertDialog(
            onDismissRequest = { showStartDialog = false },
            title = { Text("Start Workout") },
            text = {
                Column {
                    TextButton(
                        onClick = {
                            showStartDialog = false
                            viewModel.startFreeWorkout(onStartActiveWorkout)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Free Workout", style = MaterialTheme.typography.bodyLarge) }
                    if (programmes.isNotEmpty()) {
                        HorizontalDivider()
                        Text(
                            "Choose Programme",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = androidx.compose.ui.Modifier.padding(
                                start = 16.dp, top = 8.dp, bottom = 4.dp
                            )
                        )
                        programmes.forEach { programme ->
                            TextButton(
                                onClick = {
                                    showStartDialog = false
                                    viewModel.startProgrammeWorkout(programme.id, onStartActiveWorkout)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(programme.name, style = MaterialTheme.typography.bodyLarge) }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showStartDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun WorkoutCard(workout: WorkoutEntity, onClick: () -> Unit) {
    val formatter = DateTimeFormatter.ofPattern("MMM d, yyyy").withZone(ZoneId.systemDefault())
    val date = try {
        formatter.format(DateUtils.parseUtc(workout.startedAt))
    } catch (_: Exception) { workout.startedAt }

    val duration = if (workout.completedAt != null) {
        try { DateUtils.formatDuration(workout.startedAt, workout.completedAt) } catch (_: Exception) { "" }
    } else "In progress"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = workout.programmeName ?: "Free Workout",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "$date  •  $duration",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
