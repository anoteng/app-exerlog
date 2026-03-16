package eu.exerlog.app.data.network.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CategoryDto(
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String
)

@JsonClass(generateAdapter = true)
data class MuscleGroupDto(
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String
)

@JsonClass(generateAdapter = true)
data class MuscleGroupLinkDto(
    @Json(name = "muscle_group_id") val muscleGroupId: String,
    @Json(name = "is_primary") val isPrimary: Boolean
)

@JsonClass(generateAdapter = true)
data class ExerciseDto(
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String,
    @Json(name = "description") val description: String?,
    @Json(name = "category_id") val categoryId: String?,
    @Json(name = "category") val category: CategoryDto?,
    @Json(name = "is_global") val isGlobal: Boolean,
    @Json(name = "progressive_overload_default") val progressiveOverloadDefault: Boolean,
    @Json(name = "muscle_groups") val muscleGroups: List<MuscleGroupLinkDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class CreateExerciseRequest(
    @Json(name = "name") val name: String,
    @Json(name = "description") val description: String?,
    @Json(name = "category_id") val categoryId: String,
    @Json(name = "progressive_overload_default") val progressiveOverloadDefault: Boolean,
    @Json(name = "muscle_group_ids") val muscleGroupIds: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PaginatedExerciseResponse(
    @Json(name = "items") val items: List<ExerciseDto>,
    @Json(name = "total") val total: Int,
    @Json(name = "page") val page: Int,
    @Json(name = "per_page") val perPage: Int
)
