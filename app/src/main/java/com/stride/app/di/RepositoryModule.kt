package com.stride.app.di

import com.stride.app.data.health.HealthSyncScheduler
import com.stride.app.data.repository.ActivityRepositoryImpl
import com.stride.app.data.repository.SettingsRepositoryImpl
import com.stride.app.data.repository.StepRepositoryImpl
import com.stride.app.domain.repository.ActivityRepository
import com.stride.app.domain.repository.HealthSyncTrigger
import com.stride.app.domain.repository.SettingsRepository
import com.stride.app.domain.repository.StepRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindStepRepository(impl: StepRepositoryImpl): StepRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindActivityRepository(impl: ActivityRepositoryImpl): ActivityRepository

    @Binds
    @Singleton
    abstract fun bindHealthSyncTrigger(impl: HealthSyncScheduler): HealthSyncTrigger
}
