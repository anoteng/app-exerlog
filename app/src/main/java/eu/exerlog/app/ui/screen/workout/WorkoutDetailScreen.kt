package eu.exerlog.app.ui.screen.workout

import android.app.DatePickerDialog
import android.app.TimePickerDialog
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import eu.exerlog.app.data.local.dao.WorkoutSetDao
import eu.exerlog.app.data.local.entity.WorkoutEntity
import eu.exerlog.app.data.local.entity.WorkoutSetEntity
import eu.exerlog.app.data.repository.WorkoutRepository
import eu.exerlog.app.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class WorkoutDetailViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val workoutSetDao: WorkoutSetDao,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val workoutId: String = checkNotNull(savedStateHandle["id"])

    private val _workout = MutableStateFlow<WorkoutEntity?>(null)
    val workout: StateFlow<WorkoutEntity?> = _workout.asStateFlow()

    private val _deleted = MutableStateFlow(false)
    val deleted: StateFlow<Boolean> = _deleted.asStateFlow()

    private val _sets = MutableStateFlow<List<WorkoutSetEntity>>(emptyList())
    val sets: StateFlow<List<WorkoutSetEntity>> = _sets.asStateFlow()

    private val _timeSaved = MutableStateFlow(false)
    val timeSaved: StateFlow<Boolean> = _timeSaved.asStateFlow()

    fun deleteWorkout() {
        viewModelScope.launch {
            workoutRepository.deleteWorkout(workoutId)
            _deleted.value = true
        }
    }

    fun updateTimes(startedAt: String, completedAt: String?) {
        viewModelScope.launch {
            workoutRepository.updateWorkout(workoutId, null, completedAt, startedAt).onSuccess {
                _workout.value = workoutRepository.getWorkout(workoutId)
                _timeSaved.value = true
            }
        }
    }

    fun clearTimeSaved() { _timeSaved.value = false }

    init {
        workoutSetDao.getByWorkoutId(workoutId)
            .onEach { _sets.value = it }
            .launchIn(viewModelScope)
        viewModelScope.launch {
            _workout.value = workoutRepository.getWorkout(workoutId)
            workoutRepository.fetchWorkoutWithSets(workoutId)
            _workout.value = workoutRepository.getWorkout(workoutId)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutDetailScreen(
    workoutId: String,
    onBack: () -> Unit,
    viewModel: WorkoutDetailViewModel = hiltViewModel()
) {
    val workout by viewModel.workout.collectAsStateWithLifecycle()
    val sets by viewModel.sets.collectAsStateWithLifecycle()
    val deleted by viewModel.deleted.collectAsStateWithLifecycle()
    val timeSaved by viewModel.timeSaved.collectAsStateWithLifecycle()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showEditTimeDialog by remember { mutableStateOf(false) }

    LaunchedEffect(deleted) {
        if (deleted) onBack()
    }

    val grouped = remember(sets) {
        sets.groupBy { it.exerciseId to it.exerciseName }
    }

    val formatter = DateTimeFormatter.ofPattern("MMM d, yyyy 'at' HH:mm").withZone(ZoneId.systemDefault())

    val wo = workout
    val dateStr = wo?.startedAt?.let {
        try { formatter.format(DateUtils.parseUtc(it)) } catch (_: Exception) { it }
    } ?: ""

    val duration = if (wo?.completedAt != null) {
        try { DateUtils.formatDuration(wo.startedAt, wo.completedAt!!) }
        catch (_: Exception) { "" }
    } else ""

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(wo?.programmeName ?: "Workout") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = { showEditTimeDialog = true }) {
                        Text("Edit time")
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete workout")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (showDeleteDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text("Delete workout?") },
                text = { Text("This will permanently delete this workout and all its sets.") },
                confirmButton = {
                    TextButton(onClick = {
                        showDeleteDialog = false
                        viewModel.deleteWorkout()
                    }) { Text("Delete") }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
                }
            )
        }
        if (wo == null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(dateStr, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (duration.isNotEmpty()) {
                        Text("Duration: $duration", style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (timeSaved) {
                        Text("Time saved.", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary)
                        LaunchedEffect(Unit) {
                            kotlinx.coroutines.delay(2000)
                            viewModel.clearTimeSaved()
                        }
                    }
                }

                items(grouped.entries.toList()) { (key, exerciseSets) ->
                    val (_, exerciseName) = key
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(exerciseName, style = MaterialTheme.typography.titleMedium)
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            exerciseSets.sortedBy { it.setNumber }.forEach { set ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Set ${set.setNumber}", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "${set.weightKg ?: 0.0} kg × ${set.repsCompleted ?: 0} reps",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        if (set.completedAt != null) "Done" else "—",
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
    }

    if (showEditTimeDialog && wo != null) {
        EditTimeDialog(
            startedAt = wo.startedAt,
            completedAt = wo.completedAt,
            onDismiss = { showEditTimeDialog = false },
            onSave = { newStarted, newCompleted ->
                viewModel.updateTimes(newStarted, newCompleted)
                showEditTimeDialog = false
            }
        )
    }
}

@Composable
private fun EditTimeDialog(
    startedAt: String,
    completedAt: String?,
    onDismiss: () -> Unit,
    onSave: (startedAt: String, completedAt: String?) -> Unit
) {
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()
    val isoFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss").withZone(ZoneOffset.UTC)
    val displayFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    var startLdt by remember {
        mutableStateOf(LocalDateTime.ofInstant(DateUtils.parseUtc(startedAt), zone))
    }
    var endLdt by remember {
        mutableStateOf(completedAt?.let { LocalDateTime.ofInstant(DateUtils.parseUtc(it), zone) })
    }

    fun pickDateTime(initial: LocalDateTime, onResult: (LocalDateTime) -> Unit) {
        DatePickerDialog(context, { _, y, m, d ->
            TimePickerDialog(context, { _, h, min ->
                onResult(LocalDateTime.of(y, m + 1, d, h, min))
            }, initial.hour, initial.minute, true).show()
        }, initial.year, initial.monthValue - 1, initial.dayOfMonth).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit workout time") },
        text = {
            Column {
                Text(
                    "Use this if you forgot your phone and logged the workout later.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                Text("Start", style = MaterialTheme.typography.labelMedium)
                OutlinedButton(
                    onClick = { pickDateTime(startLdt) { startLdt = it } },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(startLdt.format(displayFmt))
                }
                if (endLdt != null) {
                    Spacer(Modifier.height(8.dp))
                    Text("End", style = MaterialTheme.typography.labelMedium)
                    OutlinedButton(
                        onClick = { pickDateTime(endLdt!!) { endLdt = it } },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(endLdt!!.format(displayFmt))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val newStarted = isoFmt.format(startLdt.atZone(zone).toInstant())
                val newCompleted = endLdt?.let { isoFmt.format(it.atZone(zone).toInstant()) }
                onSave(newStarted, newCompleted)
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
