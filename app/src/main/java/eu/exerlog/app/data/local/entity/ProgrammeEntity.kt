package eu.exerlog.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "programmes")
data class ProgrammeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String?,
    val progressiveOverloadEnabled: Boolean,
    val defaultOverloadIncrementKg: Double?,
    val canEdit: Boolean,
    val exercisesJson: String  // serialized JSON blob
)
