package eu.exerlog.app.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import eu.exerlog.app.data.local.ExerLogDatabase
import eu.exerlog.app.data.local.dao.ExerciseDao
import eu.exerlog.app.data.local.dao.ProgrammeDao
import eu.exerlog.app.data.local.dao.WorkoutDao
import eu.exerlog.app.data.local.dao.WorkoutSetDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ExerLogDatabase =
        Room.databaseBuilder(
            context,
            ExerLogDatabase::class.java,
            "exerlog.db"
        ).build()

    @Provides
    fun provideWorkoutDao(db: ExerLogDatabase): WorkoutDao = db.workoutDao()

    @Provides
    fun provideWorkoutSetDao(db: ExerLogDatabase): WorkoutSetDao = db.workoutSetDao()

    @Provides
    fun provideExerciseDao(db: ExerLogDatabase): ExerciseDao = db.exerciseDao()

    @Provides
    fun provideProgrammeDao(db: ExerLogDatabase): ProgrammeDao = db.programmeDao()
}
