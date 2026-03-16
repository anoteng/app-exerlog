package eu.exerlog.app.data.repository

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import eu.exerlog.app.data.local.dao.ProgrammeDao
import eu.exerlog.app.data.local.entity.ProgrammeEntity
import eu.exerlog.app.data.network.ApiService
import eu.exerlog.app.data.network.dto.CreateProgrammeRequest
import eu.exerlog.app.data.network.dto.ProgrammeDto
import eu.exerlog.app.data.network.dto.ProgrammeExerciseDto
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface ProgrammeRepository {
    fun getProgrammes(): Flow<List<ProgrammeEntity>>
    suspend fun getProgramme(id: String): ProgrammeEntity?
    suspend fun fetchProgramme(id: String): Result<Unit>
    suspend fun refreshProgrammes(): Result<Unit>
    suspend fun createProgramme(request: CreateProgrammeRequest): Result<ProgrammeDto>
    suspend fun updateProgramme(id: String, request: CreateProgrammeRequest): Result<ProgrammeDto>
    suspend fun deleteProgramme(id: String): Result<Unit>
}

@Singleton
class ProgrammeRepositoryImpl @Inject constructor(
    private val apiService: ApiService,
    private val programmeDao: ProgrammeDao,
    private val moshi: Moshi
) : ProgrammeRepository {

    private val exercisesAdapter by lazy {
        val type = Types.newParameterizedType(List::class.java, ProgrammeExerciseDto::class.java)
        moshi.adapter<List<ProgrammeExerciseDto>>(type)
    }

    override fun getProgrammes(): Flow<List<ProgrammeEntity>> = programmeDao.getAll()

    override suspend fun getProgramme(id: String): ProgrammeEntity? = programmeDao.getById(id)

    override suspend fun fetchProgramme(id: String): Result<Unit> {
        return try {
            val dto = apiService.getProgramme(id)
            programmeDao.insert(dto.toEntity())
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun refreshProgrammes(): Result<Unit> {
        return try {
            var page = 1
            val allProgrammes = mutableListOf<ProgrammeDto>()
            while (true) {
                val response = apiService.getProgrammes(page = page, perPage = 50)
                allProgrammes.addAll(response.items)
                if (allProgrammes.size >= response.total) break
                page++
            }
            val entities = allProgrammes.map { it.toEntity() }
            programmeDao.insertAll(entities)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createProgramme(request: CreateProgrammeRequest): Result<ProgrammeDto> {
        return try {
            val dto = apiService.createProgramme(request)
            programmeDao.insert(dto.toEntity())
            Result.success(dto)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateProgramme(
        id: String,
        request: CreateProgrammeRequest
    ): Result<ProgrammeDto> {
        return try {
            val dto = apiService.updateProgramme(id, request)
            programmeDao.insert(dto.toEntity())
            Result.success(dto)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteProgramme(id: String): Result<Unit> {
        return try {
            apiService.deleteProgramme(id)
            programmeDao.delete(id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun ProgrammeDto.toEntity() = ProgrammeEntity(
        id = id,
        name = name,
        description = description,
        progressiveOverloadEnabled = progressiveOverloadEnabled,
        defaultOverloadIncrementKg = defaultOverloadIncrementKg,
        canEdit = canEdit,
        exercisesJson = exercisesAdapter.toJson(exercises)
    )
}
