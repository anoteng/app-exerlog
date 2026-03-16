package eu.exerlog.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workouts")
data class WorkoutEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val programmeId: String?,
    val programmeName: String?,
    val startedAt: String,
    val completedAt: String?,
    val notes: String?,
    val unitUsed: String,
    val pendingSync: Boolean = false
)
