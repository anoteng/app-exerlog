package eu.exerlog.app.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import eu.exerlog.app.data.local.dao.WorkoutSetDao
import eu.exerlog.app.data.local.entity.ExerciseEntity
import eu.exerlog.app.data.local.entity.WorkoutSetEntity
import eu.exerlog.app.data.network.dto.ProgrammeExerciseDto
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import eu.exerlog.app.data.network.dto.AddSetRequest
import eu.exerlog.app.data.network.dto.UpdateSetRequest
import eu.exerlog.app.data.repository.ExerciseRepository
import eu.exerlog.app.data.repository.ProgrammeRepository
import eu.exerlog.app.data.repository.WorkoutRepository
import kotlinx.coroutines.flow.first
import eu.exerlog.app.util.DateUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WorkoutUiState(
    val workoutId: String = "",
    val workoutName: String = "",
    val isCompleted: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    // Sets grouped by exerciseId
    val exerciseBlocks: List<ExerciseBlock> = emptyList()
)

data class ExerciseBlock(
    val exerciseId: String,
    val exerciseName: String,
    val sets: List<SetUiModel>,
    val suggestedWeightKg: Double? = null,
    val suggestedWeightsKg: List<Double> = emptyList(),
    val weightIncrementKg: Double = 2.5
)

data class SetUiModel(
    val id: String,
    val setNumber: Int,
    val weightKg: Double?,
    val repsCompleted: Int?,
    val isWarmup: Boolean,
    val isCompleted: Boolean,  // completedAt != null
    val isPending: Boolean = false  // optimistically added, not yet synced
)

data class RestTimerState(
    val running: Boolean = false,
    val endTimeMs: Long = 0L,
    val remainingSeconds: Int = 0
)

@HiltViewModel
class ActiveWorkoutViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val workoutSetDao: WorkoutSetDao,
    private val exerciseRepository: ExerciseRepository,
    private val programmeRepository: ProgrammeRepository,
    private val moshi: Moshi,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val workoutId: String = checkNotNull(savedStateHandle["id"])

    val exercises: StateFlow<List<ExerciseEntity>> = exerciseRepository.getExercises()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _workoutState = MutableStateFlow(WorkoutUiState(workoutId = workoutId))
    val workoutState: StateFlow<WorkoutUiState> = _workoutState.asStateFlow()

    private val _restTimerState = MutableStateFlow(RestTimerState())
    val restTimerState: StateFlow<RestTimerState> = _restTimerState.asStateFlow()

    private val _timerFinished = MutableStateFlow(false)
    val timerFinished: StateFlow<Boolean> = _timerFinished.asStateFlow()

    private var timerJob: Job? = null

    init {
        loadWorkout()
    }

    private fun loadWorkout() {
        viewModelScope.launch {
            _workoutState.update { it.copy(isLoading = true) }
            val entity = workoutRepository.getWorkout(workoutId)
            if (entity != null) {
                val existingSets = workoutSetDao.getByWorkoutId(workoutId).first()
                val unsortedBlocks = existingSets
                    .groupBy { it.exerciseId to it.exerciseName }
                    .map { (key, sets) ->
                        ExerciseBlock(
                            exerciseId = key.first,
                            exerciseName = key.second,
                            sets = sets.sortedBy { it.setNumber }.map { it.toUiModel() }
                        )
                    }
                val blocks = if (entity.programmeId != null) {
                    val programme = programmeRepository.getProgramme(entity.programmeId)
                    if (programme != null) {
                        val exercisesType = Types.newParameterizedType(List::class.java, ProgrammeExerciseDto::class.java)
                        val adapter = moshi.adapter<List<ProgrammeExerciseDto>>(exercisesType)
                        val programmeExercises = try { adapter.fromJson(programme.exercisesJson) ?: emptyList() } catch (_: Exception) { emptyList() }
                        val orderMap = programmeExercises.associate { it.exerciseId to it.orderIndex }
                        unsortedBlocks.sortedBy { orderMap[it.exerciseId] ?: Int.MAX_VALUE }
                    } else unsortedBlocks
                } else unsortedBlocks
                _workoutState.update { state ->
                    state.copy(
                        workoutId = entity.id,
                        workoutName = entity.programmeName ?: "Workout",
                        isCompleted = entity.completedAt != null,
                        isLoading = false,
                        exerciseBlocks = blocks
                    )
                }
                blocks.forEach { fetchSuggestion(it.exerciseId) }
            } else {
                _workoutState.update { it.copy(isLoading = false, error = "Workout not found") }
            }
        }
    }

    fun clearError() {
        _workoutState.update { it.copy(error = null) }
    }

    private fun fetchSuggestion(exerciseId: String) {
        viewModelScope.launch {
            exerciseRepository.getSuggestion(exerciseId).onSuccess { suggestion ->
                // Per-set weights (shifted pyramid). Fall back to single suggestion or last weight.
                val perSetWeights = if (suggestion.progressiveOverloadEnabled) {
                    suggestion.suggestedWeightsKg.filterNotNull().ifEmpty {
                        listOfNotNull(suggestion.suggestedWeightKg ?: suggestion.lastWeightKg)
                    }
                } else {
                    listOfNotNull(suggestion.lastWeightKg)
                }
                // Overall label weight = first set's suggestion
                val labelWeight = perSetWeights.firstOrNull()

                _workoutState.update { state ->
                    state.copy(
                        exerciseBlocks = state.exerciseBlocks.map { block ->
                            if (block.exerciseId == exerciseId) {
                                block.copy(
                                    suggestedWeightKg = labelWeight,
                                    suggestedWeightsKg = perSetWeights,
                                    weightIncrementKg = suggestion.weightIncrementKg,
                                    // Backfill non-pending null-weight sets with per-set suggestion
                                    sets = if (perSetWeights.isEmpty()) block.sets else {
                                        block.sets.mapIndexed { index, s ->
                                            if (s.weightKg == null && !s.isPending) {
                                                val w = perSetWeights.getOrNull(index) ?: perSetWeights.last()
                                                s.copy(weightKg = w)
                                            } else s
                                        }
                                    }
                                )
                            } else block
                        }
                    )
                }
            }
        }
    }

    fun checkSet(setId: String) {
        viewModelScope.launch {
            val now = DateUtils.nowUtcIso()
            updateSetLocally(setId) { it.copy(isCompleted = true) }
            val workoutId = _workoutState.value.workoutId
            workoutRepository.updateSet(
                workoutId, setId,
                UpdateSetRequest(
                    repsCompleted = findSet(setId)?.repsCompleted,
                    weightKg = findSet(setId)?.weightKg,
                    isWarmup = findSet(setId)?.isWarmup,
                    notes = null,
                    completedAt = now
                )
            )
            startRestTimer(DEFAULT_REST_SECONDS)
        }
    }

    fun uncheckSet(setId: String) {
        viewModelScope.launch {
            updateSetLocally(setId) { it.copy(isCompleted = false) }
            val workoutId = _workoutState.value.workoutId
            workoutRepository.updateSet(
                workoutId, setId,
                UpdateSetRequest(
                    repsCompleted = findSet(setId)?.repsCompleted,
                    weightKg = findSet(setId)?.weightKg,
                    isWarmup = findSet(setId)?.isWarmup,
                    notes = null,
                    completedAt = null
                )
            )
        }
    }

    fun updateSetWeight(setId: String, kg: Double) {
        viewModelScope.launch {
            updateSetLocally(setId) { it.copy(weightKg = kg) }
            val set = findSet(setId) ?: return@launch
            workoutRepository.updateSet(
                workoutId, setId,
                UpdateSetRequest(
                    repsCompleted = set.repsCompleted,
                    weightKg = kg,
                    isWarmup = set.isWarmup,
                    notes = null,
                    completedAt = if (set.isCompleted) DateUtils.nowUtcIso() else null
                )
            )
        }
    }

    fun updateSetReps(setId: String, reps: Int) {
        viewModelScope.launch {
            updateSetLocally(setId) { it.copy(repsCompleted = reps) }
            val set = findSet(setId) ?: return@launch
            workoutRepository.updateSet(
                workoutId, setId,
                UpdateSetRequest(
                    repsCompleted = reps,
                    weightKg = set.weightKg,
                    isWarmup = set.isWarmup,
                    notes = null,
                    completedAt = if (set.isCompleted) DateUtils.nowUtcIso() else null
                )
            )
        }
    }

    fun deleteSet(setId: String) {
        viewModelScope.launch {
            removeSetLocally(setId)
            workoutRepository.deleteSet(workoutId, setId)
        }
    }

    fun addSet(exerciseId: String) {
        viewModelScope.launch {
            val block = _workoutState.value.exerciseBlocks.find { it.exerciseId == exerciseId }
            val nextSetNumber = (block?.sets?.maxOfOrNull { it.setNumber } ?: 0) + 1
            // Pre-fill from last set's weight (user may have edited it),
            // then per-set suggestion for that position, then overall suggestion.
            val setIndex = nextSetNumber - 1
            val perSetSuggestion = block?.suggestedWeightsKg
                ?.let { it.getOrNull(setIndex) ?: it.lastOrNull() }
            val prefillWeight = block?.sets?.lastOrNull()?.weightKg
                ?: perSetSuggestion
                ?: block?.suggestedWeightKg
            val tempId = "pending_${System.currentTimeMillis()}"
            addSetLocally(
                exerciseId,
                SetUiModel(
                    id = tempId,
                    setNumber = nextSetNumber,
                    weightKg = prefillWeight,
                    repsCompleted = null,
                    isWarmup = false,
                    isCompleted = false,
                    isPending = true
                )
            )
            val result = workoutRepository.addSet(
                workoutId,
                AddSetRequest(
                    exerciseId = exerciseId,
                    setNumber = nextSetNumber,
                    weightKg = prefillWeight,
                    isWarmup = false,
                    notes = null
                )
            )
            result.onSuccess { dto ->
                // Replace temp set with real set; pick up suggestion if weight still null
                _workoutState.update { state ->
                    state.copy(
                        exerciseBlocks = state.exerciseBlocks.map { blk ->
                            if (blk.exerciseId == exerciseId) {
                                blk.copy(
                                    sets = blk.sets.mapIndexed { index, s ->
                                        if (s.id == tempId) {
                                            val perSet = blk.suggestedWeightsKg
                                                .let { it.getOrNull(index) ?: it.lastOrNull() }
                                            s.copy(
                                                id = dto.id,
                                                isPending = false,
                                                weightKg = s.weightKg ?: perSet ?: blk.suggestedWeightKg
                                            )
                                        } else s
                                    }
                                )
                            } else blk
                        }
                    )
                }
            }
            result.onFailure { e ->
                removeSetLocally(tempId)
                _workoutState.update { it.copy(error = "Failed to add set: ${e.message}") }
            }
        }
    }

    fun addExercise(exerciseId: String, exerciseName: String) {
        viewModelScope.launch {
            val alreadyExists = _workoutState.value.exerciseBlocks.any { it.exerciseId == exerciseId }
            if (!alreadyExists) {
                _workoutState.update { state ->
                    state.copy(
                        exerciseBlocks = state.exerciseBlocks + ExerciseBlock(
                            exerciseId = exerciseId,
                            exerciseName = exerciseName,
                            sets = emptyList()
                        )
                    )
                }
                fetchSuggestion(exerciseId)
            }
            addSet(exerciseId)
        }
    }

    fun removeExercise(exerciseId: String) {
        viewModelScope.launch {
            _workoutState.update { state ->
                state.copy(
                    exerciseBlocks = state.exerciseBlocks.filterNot { it.exerciseId == exerciseId }
                )
            }
            workoutRepository.deleteExercise(workoutId, exerciseId)
        }
    }

    fun finishWorkout() {
        viewModelScope.launch {
            _workoutState.update { it.copy(isLoading = true) }
            val result = workoutRepository.finishWorkout(workoutId)
            result.onSuccess {
                _workoutState.update { state -> state.copy(isCompleted = true, isLoading = false) }
                dismissRestTimer()
            }
            result.onFailure { e ->
                _workoutState.update { state ->
                    state.copy(isLoading = false, error = e.message ?: "Failed to finish workout")
                }
            }
        }
    }

    fun startRestTimer(seconds: Int) {
        timerJob?.cancel()
        _timerFinished.value = false
        val endMs = System.currentTimeMillis() + seconds * 1000L
        _restTimerState.value = RestTimerState(running = true, endTimeMs = endMs, remainingSeconds = seconds)
        timerJob = viewModelScope.launch {
            while (true) {
                delay(500L)
                val currentEndMs = _restTimerState.value.endTimeMs
                val remaining = ((currentEndMs - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
                _restTimerState.update { it.copy(remainingSeconds = remaining) }
                if (remaining <= 0) {
                    _restTimerState.update { it.copy(running = false) }
                    _timerFinished.value = true
                    break
                }
            }
        }
    }

    fun adjustRestTimer(deltaSeconds: Int) {
        val current = _restTimerState.value
        if (!current.running) return
        val newEndMs = (current.endTimeMs + deltaSeconds * 1000L)
            .coerceAtLeast(System.currentTimeMillis())
        val newRemaining = ((newEndMs - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
        _restTimerState.update { it.copy(endTimeMs = newEndMs, remainingSeconds = newRemaining) }
        if (newRemaining <= 0) {
            timerJob?.cancel()
            _restTimerState.update { it.copy(running = false) }
        }
    }

    fun dismissRestTimer() {
        timerJob?.cancel()
        _restTimerState.value = RestTimerState()
        _timerFinished.value = false
    }

    // ─── Local state helpers ──────────────────────────────────────────────────

    private fun findSet(setId: String): SetUiModel? =
        _workoutState.value.exerciseBlocks.flatMap { it.sets }.find { it.id == setId }

    private fun updateSetLocally(setId: String, transform: (SetUiModel) -> SetUiModel) {
        _workoutState.update { state ->
            state.copy(
                exerciseBlocks = state.exerciseBlocks.map { block ->
                    block.copy(sets = block.sets.map { s -> if (s.id == setId) transform(s) else s })
                }
            )
        }
    }

    private fun removeSetLocally(setId: String) {
        _workoutState.update { state ->
            state.copy(
                exerciseBlocks = state.exerciseBlocks.map { block ->
                    block.copy(sets = block.sets.filterNot { it.id == setId })
                }.filterNot { it.sets.isEmpty() }
            )
        }
    }

    private fun addSetLocally(exerciseId: String, set: SetUiModel) {
        _workoutState.update { state ->
            state.copy(
                exerciseBlocks = state.exerciseBlocks.map { block ->
                    if (block.exerciseId == exerciseId) {
                        block.copy(sets = block.sets + set)
                    } else block
                }
            )
        }
    }

    companion object {
        const val DEFAULT_REST_SECONDS = 90
    }
}

private fun WorkoutSetEntity.toUiModel() = SetUiModel(
    id = id,
    setNumber = setNumber,
    weightKg = weightKg,
    repsCompleted = repsCompleted,
    isWarmup = isWarmup,
    isCompleted = completedAt != null
)
