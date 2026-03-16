package eu.exerlog.app.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import eu.exerlog.app.data.repository.AuthRepository
import eu.exerlog.app.data.repository.AuthRepositoryImpl
import eu.exerlog.app.data.repository.ExerciseRepository
import eu.exerlog.app.data.repository.ExerciseRepositoryImpl
import eu.exerlog.app.data.repository.ProgrammeRepository
import eu.exerlog.app.data.repository.ProgrammeRepositoryImpl
import eu.exerlog.app.data.repository.TokenRepository
import eu.exerlog.app.data.repository.TokenRepositoryImpl
import eu.exerlog.app.data.repository.WorkoutRepository
import eu.exerlog.app.data.repository.WorkoutRepositoryImpl
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindTokenRepository(impl: TokenRepositoryImpl): TokenRepository

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindWorkoutRepository(impl: WorkoutRepositoryImpl): WorkoutRepository

    @Binds
    @Singleton
    abstract fun bindExerciseRepository(impl: ExerciseRepositoryImpl): ExerciseRepository

    @Binds
    @Singleton
    abstract fun bindProgrammeRepository(impl: ProgrammeRepositoryImpl): ProgrammeRepository
}
