package eu.exerlog.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import eu.exerlog.app.data.local.dao.ExerciseDao
import eu.exerlog.app.data.local.dao.ProgrammeDao
import eu.exerlog.app.data.local.dao.WorkoutDao
import eu.exerlog.app.data.local.dao.WorkoutSetDao
import eu.exerlog.app.data.local.entity.ExerciseEntity
import eu.exerlog.app.data.local.entity.ProgrammeEntity
import eu.exerlog.app.data.local.entity.WorkoutEntity
import eu.exerlog.app.data.local.entity.WorkoutSetEntity

@Database(
    entities = [
        WorkoutEntity::class,
        WorkoutSetEntity::class,
        ExerciseEntity::class,
        ProgrammeEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ExerLogDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao
    abstract fun workoutSetDao(): WorkoutSetDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun programmeDao(): ProgrammeDao
}
