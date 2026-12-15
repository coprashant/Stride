package com.stride.app.di

import android.content.Context
import androidx.room.Room
import com.stride.app.data.local.db.StrideDatabase
import com.stride.app.data.local.db.dao.DailyStepDao
import com.stride.app.data.local.db.dao.ActivityDao
import com.stride.app.data.local.db.dao.IntradayStepBucketDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): StrideDatabase {
        return Room.databaseBuilder(context, StrideDatabase::class.java, "stride.db")
            .addMigrations(
                StrideDatabase.MIGRATION_1_2,
                StrideDatabase.MIGRATION_2_3,
                StrideDatabase.MIGRATION_3_4
            )
            .build()
    }

    @Provides
    fun provideDailyStepDao(database: StrideDatabase): DailyStepDao = database.dailyStepDao()

    @Provides
    fun provideActivityDao(database: StrideDatabase): ActivityDao = database.activityDao()

    @Provides
    fun provideIntradayStepBucketDao(database: StrideDatabase): IntradayStepBucketDao =
        database.intradayStepBucketDao()
}
