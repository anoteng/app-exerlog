package eu.exerlog.app.data.repository

import eu.exerlog.app.data.local.dao.ExerciseDao
import eu.exerlog.app.data.local.entity.ExerciseEntity
import eu.exerlog.app.data.network.ApiService
import eu.exerlog.app.data.network.dto.ExerciseDto
import eu.exerlog.app.data.network.dto.ExerciseHistoryItemDto
import eu.exerlog.app.data.network.dto.WeightSuggestionDto
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface ExerciseRepository {
    fun getExercises(search: String = "", categoryId: String? = null): Flow<List<ExerciseEntity>>
    suspend fun refreshExercises(): Result<Unit>
    suspend fun getSuggestion(exerciseId: String): Result<WeightSuggestionDto>
    suspend fun getHistory(exerciseId: String, limit: Int = 10): Result<List<ExerciseHistoryItemDto>>
}

@Singleton
class ExerciseRepositoryImpl @Inject constructor(
    private val apiService: ApiService,
    private val exerciseDao: ExerciseDao
) : ExerciseRepository {

    override fun getExercises(search: String, categoryId: String?): Flow<List<ExerciseEntity>> {
        return if (search.isBlank()) {
            exerciseDao.getAll()
        } else {
            exerciseDao.searchByName(search)
        }
    }

    override suspend fun refreshExercises(): Result<Unit> {
        return try {
            var page = 1
            val allExercises = mutableListOf<ExerciseDto>()
            while (true) {
                val response = apiService.getExercises(page = page, perPage = 100)
                allExercises.addAll(response.items)
                if (allExercises.size >= response.total) break
                page++
            }
            val entities = allExercises.map { it.toEntity() }
            exerciseDao.insertAll(entities)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getSuggestion(exerciseId: String): Result<WeightSuggestionDto> {
        return try {
            Result.success(apiService.getSuggestion(exerciseId))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getHistory(
        exerciseId: String,
        limit: Int
    ): Result<List<ExerciseHistoryItemDto>> {
        return try {
            Result.success(apiService.getExerciseHistory(exerciseId, limit))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun ExerciseDto.toEntity() = ExerciseEntity(
        id = id,
        name = name,
        description = description,
        categoryId = categoryId ?: "",
        categoryName = category?.name ?: "",
        isGlobal = isGlobal,
        progressiveOverloadDefault = progressiveOverloadDefault
    )
}
