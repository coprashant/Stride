package com.stride.app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.stride.app.data.local.db.dao.ActivityDao
import com.stride.app.data.local.db.dao.DailyStepDao
import com.stride.app.data.local.db.dao.IntradayStepBucketDao
import com.stride.app.data.local.db.entity.ActivityEntity
import com.stride.app.data.local.db.entity.DailyStepEntity
import com.stride.app.data.local.db.entity.IntradayStepBucketEntity
import com.stride.app.data.local.db.entity.RoutePointEntity

@Database(
    entities = [
        DailyStepEntity::class,
        ActivityEntity::class,
        RoutePointEntity::class,
        IntradayStepBucketEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class StrideDatabase : RoomDatabase() {
    abstract fun dailyStepDao(): DailyStepDao
    abstract fun activityDao(): ActivityDao
    abstract fun intradayStepBucketDao(): IntradayStepBucketDao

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

        // Version 3 replaces the session index with one that also orders by time
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP INDEX IF EXISTS index_route_points_sessionId")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_route_points_sessionId_timestamp " +
                        "ON route_points (sessionId, timestamp)"
                )
            }
        }

        // Version 4 stores step counts in two-hour buckets for the intraday dashboard chart
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS intraday_step_buckets (" +
                        "adDate TEXT NOT NULL, " +
                        "startHour INTEGER NOT NULL, " +
                        "steps INTEGER NOT NULL, " +
                        "PRIMARY KEY(adDate, startHour))"
                )
            }
        }
    }
}
