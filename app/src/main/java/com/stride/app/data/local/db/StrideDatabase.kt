package com.stride.app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.stride.app.data.local.db.dao.ActivityDao
import com.stride.app.data.local.db.dao.DailyStepDao
import com.stride.app.data.local.db.entity.ActivityEntity
import com.stride.app.data.local.db.entity.DailyStepEntity
import com.stride.app.data.local.db.entity.RoutePointEntity

@Database(
    entities = [
        DailyStepEntity::class,
        ActivityEntity::class,
        RoutePointEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class StrideDatabase : RoomDatabase() {
    abstract fun dailyStepDao(): DailyStepDao
    abstract fun activityDao(): ActivityDao

    companion object {
        // Version 2 adds activity types and richer stats and altitude for route points
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE walk_sessions ADD COLUMN type TEXT NOT NULL DEFAULT 'WALK'")
                db.execSQL("ALTER TABLE walk_sessions ADD COLUMN title TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE walk_sessions ADD COLUMN pausedAt INTEGER")
                db.execSQL("ALTER TABLE walk_sessions ADD COLUMN pausedTotalMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE walk_sessions ADD COLUMN movingTimeMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE walk_sessions ADD COLUMN elevationGainMeters REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE walk_sessions ADD COLUMN maxSpeedMps REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE walk_sessions ADD COLUMN caloriesKcal INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE route_points ADD COLUMN altitude REAL")
                db.execSQL("ALTER TABLE route_points ADD COLUMN speed REAL")
            }
        }
    }
}
