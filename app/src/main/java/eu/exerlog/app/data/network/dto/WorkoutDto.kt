package eu.exerlog.app.data.network.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class WorkoutSetDto(
    @Json(name = "id") val id: String,
    @Json(name = "workout_id") val workoutId: String,
    @Json(name = "exercise_id") val exerciseId: String,
    @Json(name = "exercise_name") val exerciseName: String,
    @Json(name = "set_number") val setNumber: Int,
    @Json(name = "reps_completed") val repsCompleted: Int?,
    @Json(name = "weight_kg") val weightKg: Double?,
    @Json(name = "is_warmup") val isWarmup: Boolean,
    @Json(name = "notes") val notes: String?,
    @Json(name = "completed_at") val completedAt: String?
)

@JsonClass(generateAdapter = true)
data class WorkoutDto(
    @Json(name = "id") val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "programme_id") val programmeId: String?,
    @Json(name = "programme_name") val programmeName: String?,
    @Json(name = "started_at") val startedAt: String,
    @Json(name = "completed_at") val completedAt: String?,
    @Json(name = "notes") val notes: String?,
    @Json(name = "unit_used") val unitUsed: String,
    @Json(name = "sets") val sets: List<WorkoutSetDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class StartWorkoutRequest(
    @Json(name = "programme_id") val programmeId: String?
)

@JsonClass(generateAdapter = true)
data class UpdateWorkoutRequest(
    @Json(name = "notes") val notes: String?,
    @Json(name = "started_at") val startedAt: String? = null,
    @Json(name = "completed_at") val completedAt: String?
)

@JsonClass(generateAdapter = true)
data class AddSetRequest(
    @Json(name = "exercise_id") val exerciseId: String,
    @Json(name = "set_number") val setNumber: Int,
    @Json(name = "reps_completed") val repsCompleted: Int = 0,
    @Json(name = "weight_kg") val weightKg: Double?,
    @Json(name = "is_warmup") val isWarmup: Boolean,
    @Json(name = "notes") val notes: String?
)

@JsonClass(generateAdapter = true)
data class UpdateSetRequest(
    @Json(name = "reps_completed") val repsCompleted: Int?,
    @Json(name = "weight_kg") val weightKg: Double?,
    @Json(name = "is_warmup") val isWarmup: Boolean?,
    @Json(name = "notes") val notes: String?,
    @Json(name = "completed_at") val completedAt: String?
)

@JsonClass(generateAdapter = true)
data class PaginatedWorkoutResponse(
    @Json(name = "items") val items: List<WorkoutDto>,
    @Json(name = "total") val total: Int,
    @Json(name = "page") val page: Int,
    @Json(name = "per_page") val perPage: Int
)

@JsonClass(generateAdapter = true)
data class WeightSuggestionDto(
    @Json(name = "exercise_id") val exerciseId: String,
    @Json(name = "last_weight_kg") val lastWeightKg: Double?,
    @Json(name = "last_reps") val lastReps: Int?,
    @Json(name = "suggested_weight_kg") val suggestedWeightKg: Double?,
    @Json(name = "suggested_weights_kg") val suggestedWeightsKg: List<Double?> = emptyList(),
    @Json(name = "progressive_overload_enabled") val progressiveOverloadEnabled: Boolean = false,
    @Json(name = "last_workout_date") val lastWorkoutDate: String? = null,
    @Json(name = "weight_increment_kg") val weightIncrementKg: Double = 2.5
)

@JsonClass(generateAdapter = true)
data class ExerciseHistoryItemDto(
    @Json(name = "set_id") val setId: String,
    @Json(name = "workout_date") val workoutDate: String,
    @Json(name = "set_number") val setNumber: Int,
    @Json(name = "reps_completed") val repsCompleted: Int?,
    @Json(name = "weight_kg") val weightKg: Double?,
    @Json(name = "is_warmup") val isWarmup: Boolean
)
