package eu.exerlog.app.data.network.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ProgrammeExerciseDto(
    @Json(name = "id") val id: String,
    @Json(name = "exercise_id") val exerciseId: String,
    @Json(name = "exercise") val exercise: ExerciseDto?,
    @Json(name = "order_index") val orderIndex: Int,
    @Json(name = "target_sets") val targetSets: Int?,
    @Json(name = "target_reps_min") val targetRepsMin: Int?,
    @Json(name = "target_reps_max") val targetRepsMax: Int?,
    @Json(name = "rest_seconds") val restSeconds: Int?,
    @Json(name = "notes") val notes: String?,
    @Json(name = "overload_increment_kg") val overloadIncrementKg: String?
)

@JsonClass(generateAdapter = true)
data class ProgrammeExerciseRequest(
    @Json(name = "exercise_id") val exerciseId: String,
    @Json(name = "order_index") val orderIndex: Int,
    @Json(name = "target_sets") val targetSets: Int,
    @Json(name = "target_reps_min") val targetRepsMin: Int?,
    @Json(name = "target_reps_max") val targetRepsMax: Int?,
    @Json(name = "rest_seconds") val restSeconds: Int?,
    @Json(name = "overload_increment_kg") val overloadIncrementKg: Double?
)

@JsonClass(generateAdapter = true)
data class ProgrammeDto(
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String,
    @Json(name = "description") val description: String?,
    @Json(name = "progressive_overload_enabled") val progressiveOverloadEnabled: Boolean,
    @Json(name = "default_overload_increment_kg") val defaultOverloadIncrementKg: Double?,
    @Json(name = "can_edit") val canEdit: Boolean,
    @Json(name = "exercises") val exercises: List<ProgrammeExerciseDto> = emptyList(),
    @Json(name = "created_at") val createdAt: String
)

@JsonClass(generateAdapter = true)
data class CreateProgrammeRequest(
    @Json(name = "name") val name: String,
    @Json(name = "description") val description: String?,
    @Json(name = "progressive_overload_enabled") val progressiveOverloadEnabled: Boolean,
    @Json(name = "default_overload_increment_kg") val defaultOverloadIncrementKg: Double?,
    @Json(name = "exercises") val exercises: List<ProgrammeExerciseRequest> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PaginatedProgrammeResponse(
    @Json(name = "items") val items: List<ProgrammeDto>,
    @Json(name = "total") val total: Int,
    @Json(name = "page") val page: Int,
    @Json(name = "per_page") val perPage: Int
)

@JsonClass(generateAdapter = true)
data class ShareProgrammeRequest(
    @Json(name = "target_user_id") val targetUserId: String
)

@JsonClass(generateAdapter = true)
data class ProgrammeShareDto(
    @Json(name = "id") val id: String,
    @Json(name = "programme_id") val programmeId: String,
    @Json(name = "programme_name") val programmeName: String,
    @Json(name = "shared_by_id") val sharedById: String,
    @Json(name = "shared_by_name") val sharedByName: String,
    @Json(name = "created_at") val createdAt: String
)
