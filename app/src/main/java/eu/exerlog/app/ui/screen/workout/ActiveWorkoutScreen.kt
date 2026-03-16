package eu.exerlog.app.ui.screen.workout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import android.media.ToneGenerator
import android.media.AudioManager
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.exerlog.app.ui.components.ExercisePicker
import eu.exerlog.app.ui.components.RestTimerBar
import eu.exerlog.app.ui.components.SetRow
import eu.exerlog.app.ui.theme.Danger
import eu.exerlog.app.ui.viewmodel.ActiveWorkoutViewModel
import eu.exerlog.app.ui.viewmodel.ExerciseBlock

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveWorkoutScreen(
    workoutId: String,
    onFinish: () -> Unit,
    onBack: () -> Unit,
    viewModel: ActiveWorkoutViewModel = hiltViewModel()
) {
    val workoutState by viewModel.workoutState.collectAsStateWithLifecycle()
    val restTimerState by viewModel.restTimerState.collectAsStateWithLifecycle()
    val allExercises by viewModel.exercises.collectAsStateWithLifecycle()
    val timerFinished by viewModel.timerFinished.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val error = workoutState.error
    androidx.compose.runtime.LaunchedEffect(error) {
        if (error != null) {
            snackbarHostState.showSnackbar(error)
            viewModel.clearError()
        }
    }

    androidx.compose.runtime.LaunchedEffect(timerFinished) {
        if (timerFinished) {
            val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 800)
            kotlinx.coroutines.delay(900)
            toneGen.release()
        }
    }

    var showExercisePicker by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(workoutState.workoutName.ifBlank { "Workout" }) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (!workoutState.isCompleted) {
                FloatingActionButton(onClick = { showExercisePicker = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add exercise")
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = if (!workoutState.isCompleted) 140.dp else 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(workoutState.exerciseBlocks, key = { it.exerciseId }) { block ->
                    ExerciseBlockCard(
                        block = block,
                        suggestedWeightKg = block.suggestedWeightKg,
                        isCompleted = workoutState.isCompleted,
                        onAddSet = { viewModel.addSet(block.exerciseId) },
                        onRemoveExercise = { viewModel.removeExercise(block.exerciseId) },
                        onCheckSet = { setId -> viewModel.checkSet(setId) },
                        onUncheckSet = { setId -> viewModel.uncheckSet(setId) },
                        onWeightChange = { setId, kg -> viewModel.updateSetWeight(setId, kg) },
                        onRepsChange = { setId, reps -> viewModel.updateSetReps(setId, reps) },
                        onDeleteSet = { setId -> viewModel.deleteSet(setId) }
                    )
                }

                if (workoutState.exerciseBlocks.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "No exercises yet",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Tap + to add an exercise",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Bottom controls
            if (!workoutState.isCompleted) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedVisibility(
                        visible = restTimerState.running,
                        enter = slideInVertically(initialOffsetY = { it }),
                        exit = slideOutVertically(targetOffsetY = { it })
                    ) {
                        RestTimerBar(
                            remainingSeconds = restTimerState.remainingSeconds,
                            onDismiss = { viewModel.dismissRestTimer() },
                            onAdjust = { delta -> viewModel.adjustRestTimer(delta) },
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.finishWorkout()
                            onFinish()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(52.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text("Finish Workout", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }

    if (showExercisePicker) {
        ExercisePicker(
            exercises = allExercises,
            onExerciseSelected = { exercise ->
                viewModel.addExercise(exercise.id, exercise.name)
                showExercisePicker = false
            },
            onDismiss = { showExercisePicker = false }
        )
    }
}

@Composable
private fun ExerciseBlockCard(
    block: ExerciseBlock,
    suggestedWeightKg: Double?,
    isCompleted: Boolean,
    onAddSet: () -> Unit,
    onRemoveExercise: () -> Unit,
    onCheckSet: (String) -> Unit,
    onUncheckSet: (String) -> Unit,
    onWeightChange: (String, Double) -> Unit,
    onRepsChange: (String, Int) -> Unit,
    onDeleteSet: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            // Exercise header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                    Text(block.exerciseName, style = MaterialTheme.typography.titleMedium)
                    if (suggestedWeightKg != null) {
                        Text(
                            "Suggested: ${suggestedWeightKg} kg",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (!isCompleted) {
                    IconButton(onClick = onRemoveExercise) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Remove exercise",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // Column headers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Set", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Weight", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Reps", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("", style = MaterialTheme.typography.labelSmall)
            }

            // Set rows — key by set.id so WeightStepper/RepsStepper state resets
            // cleanly when a pending set's tempId is replaced by the real server id.
            block.sets.forEach { set ->
                androidx.compose.runtime.key(set.id) {
                    SetRow(
                        set = set,
                        onWeightChange = { kg -> onWeightChange(set.id, kg) },
                        onRepsChange = { reps -> onRepsChange(set.id, reps) },
                        onCheck = { onCheckSet(set.id) },
                        onUncheck = { onUncheckSet(set.id) },
                        onDelete = { onDeleteSet(set.id) }
                    )
                }
            }

            if (!isCompleted) {
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = onAddSet,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("Add set")
                }
            }
        }
    }
}
