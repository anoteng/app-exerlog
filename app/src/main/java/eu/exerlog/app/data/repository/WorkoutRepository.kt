package eu.exerlog.app.data.repository

import eu.exerlog.app.data.local.dao.WorkoutDao
import eu.exerlog.app.data.local.dao.WorkoutSetDao
import eu.exerlog.app.data.local.entity.WorkoutEntity
import eu.exerlog.app.data.local.entity.WorkoutSetEntity
import eu.exerlog.app.data.network.ApiService
import eu.exerlog.app.data.network.dto.AddSetRequest
import eu.exerlog.app.data.network.dto.StartWorkoutRequest
import eu.exerlog.app.data.network.dto.UpdateSetRequest
import eu.exerlog.app.data.network.dto.UpdateWorkoutRequest
import eu.exerlog.app.data.network.dto.WorkoutDto
import eu.exerlog.app.data.network.dto.WorkoutSetDto
import eu.exerlog.app.util.DateUtils
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface WorkoutRepository {
    fun getWorkouts(): Flow<List<WorkoutEntity>>
    suspend fun refreshWorkouts(): Result<Unit>
    suspend fun getWorkout(id: String): WorkoutEntity?
    suspend fun fetchWorkoutWithSets(id: String): Result<Unit>
    suspend fun startWorkout(programmeId: String?): Result<WorkoutDto>
    suspend fun updateWorkout(id: String, notes: String?, completedAt: String?, startedAt: String? = null): Result<WorkoutDto>
    suspend fun finishWorkout(id: String): Result<WorkoutDto>
    suspend fun addSet(workoutId: String, request: AddSetRequest): Result<WorkoutSetDto>
    suspend fun updateSet(workoutId: String, setId: String, request: UpdateSetRequest): Result<WorkoutSetDto>
    suspend fun deleteSet(workoutId: String, setId: String): Result<Unit>
    suspend fun deleteExercise(workoutId: String, exerciseId: String): Result<Unit>
    suspend fun deleteWorkout(id: String): Result<Unit>
    suspend fun syncPendingWorkouts()
}

@Singleton
class WorkoutRepositoryImpl @Inject constructor(
    private val apiService: ApiService,
    private val workoutDao: WorkoutDao,
    private val workoutSetDao: WorkoutSetDao
) : WorkoutRepository {

    override fun getWorkouts(): Flow<List<WorkoutEntity>> = workoutDao.getAll()

    override suspend fun refreshWorkouts(): Result<Unit> {
        return try {
            var page = 1
            val allWorkouts = mutableListOf<WorkoutDto>()
            while (true) {
                val response = apiService.listWorkouts(page = page, perPage = 50)
                allWorkouts.addAll(response.items)
                if (allWorkouts.size >= response.total) break
                page++
            }
            allWorkouts.forEach { workoutDao.insert(it.toEntity()) }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getWorkout(id: String): WorkoutEntity? = workoutDao.getById(id)

    override suspend fun fetchWorkoutWithSets(id: String): Result<Unit> {
        return try {
            val dto = apiService.getWorkout(id)
            workoutDao.insert(dto.toEntity())
            dto.sets.forEach { workoutSetDao.insert(it.toEntity()) }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun startWorkout(programmeId: String?): Result<WorkoutDto> {
        return try {
            val dto = apiService.startWorkout(StartWorkoutRequest(programmeId))
            workoutDao.insert(dto.toEntity())
            dto.sets.forEach { setDto ->
                workoutSetDao.insert(setDto.toEntity())
            }
            Result.success(dto)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateWorkout(
        id: String,
        notes: String?,
        completedAt: String?,
        startedAt: String?
    ): Result<WorkoutDto> {
        return try {
            val dto = apiService.updateWorkout(id, UpdateWorkoutRequest(notes, startedAt, completedAt))
            workoutDao.insert(dto.toEntity())
            Result.success(dto)
        } catch (e: Exception) {
            // Update locally and mark pending sync
            val existing = workoutDao.getById(id)
            if (existing != null) {
                workoutDao.update(existing.copy(
                    notes = notes,
                    startedAt = startedAt ?: existing.startedAt,
                    completedAt = completedAt,
                    pendingSync = true
                ))
            }
            Result.failure(e)
        }
    }

    override suspend fun finishWorkout(id: String): Result<WorkoutDto> {
        val now = DateUtils.nowUtcIso()
        return updateWorkout(id, null, now)
    }

    override suspend fun addSet(
        workoutId: String,
        request: AddSetRequest
    ): Result<WorkoutSetDto> {
        return try {
            val dto = apiService.addSet(workoutId, request)
            workoutSetDao.insert(dto.toEntity())
            Result.success(dto)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateSet(
        workoutId: String,
        setId: String,
        request: UpdateSetRequest
    ): Result<WorkoutSetDto> {
        return try {
            val dto = apiService.updateSet(workoutId, setId, request)
            workoutSetDao.insert(dto.toEntity())
            Result.success(dto)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteSet(workoutId: String, setId: String): Result<Unit> {
        return try {
            apiService.deleteSet(workoutId, setId)
            workoutSetDao.delete(setId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteExercise(workoutId: String, exerciseId: String): Result<Unit> {
        return try {
            apiService.deleteExercise(workoutId, exerciseId)
            workoutSetDao.deleteByWorkoutAndExercise(workoutId, exerciseId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteWorkout(id: String): Result<Unit> {
        return try {
            apiService.deleteWorkout(id)
            workoutSetDao.deleteByWorkoutId(id)
            workoutDao.delete(id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun syncPendingWorkouts() {
        val pending = workoutDao.getPendingSync()
        for (workout in pending) {
            try {
                apiService.updateWorkout(
                    workout.id,
                    UpdateWorkoutRequest(workout.notes, workout.startedAt, workout.completedAt)
                )
                workoutDao.update(workout.copy(pendingSync = false))
            } catch (_: Exception) {
                // Will retry on next sync
            }
        }
    }

    private fun WorkoutDto.toEntity() = WorkoutEntity(
        id = id,
        userId = userId,
        programmeId = programmeId,
        programmeName = programmeName,
        startedAt = startedAt,
        completedAt = completedAt,
        notes = notes,
        unitUsed = unitUsed,
        pendingSync = false
    )

    private fun WorkoutSetDto.toEntity() = WorkoutSetEntity(
        id = id,
        workoutId = workoutId,
        exerciseId = exerciseId,
        exerciseName = exerciseName,
        setNumber = setNumber,
        repsCompleted = repsCompleted,
        weightKg = weightKg,
        isWarmup = isWarmup,
        notes = notes,
        completedAt = completedAt
    )
}
