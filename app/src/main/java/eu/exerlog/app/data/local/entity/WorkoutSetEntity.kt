package eu.exerlog.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workout_sets")
data class WorkoutSetEntity(
    @PrimaryKey val id: String,
    val workoutId: String,
    val exerciseId: String,
    val exerciseName: String,
    val setNumber: Int,
    val repsCompleted: Int?,
    val weightKg: Double?,
    val isWarmup: Boolean,
    val notes: String?,
    val completedAt: String?
)
