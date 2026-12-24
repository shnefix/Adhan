package com.example.prayeralarm.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.prayeralarm.data.local.dao.LocationDao
import com.example.prayeralarm.data.local.dao.PlanDao
import com.example.prayeralarm.data.local.entity.GoalEntity
import com.example.prayeralarm.data.local.entity.LocationEntity
import com.example.prayeralarm.data.local.entity.RepeatDays
import com.example.prayeralarm.data.local.entity.TaskEntity
import com.example.prayeralarm.data.local.entity.TopicEntity
import com.example.prayeralarm.data.local.entity.TopicIcon
import com.example.prayeralarm.domain.model.PrayerType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

/**
 * Main Room SQLite database definition for the Prayer Alarm application.
 */
@Database(
    entities = [LocationEntity::class, TopicEntity::class, GoalEntity::class, TaskEntity::class],
    version = 5,
    exportSchema = true
)
abstract class PrayerAlarmDatabase : RoomDatabase() {

    abstract fun locationDao(): LocationDao

    abstract fun planDao(): PlanDao

    companion object {
        private const val DATABASE_NAME = "prayer_alarm.db"

        @Volatile
        private var INSTANCE: PrayerAlarmDatabase? = null

        /**
         * Singleton accessor for the database instance.
         */
        fun getInstance(context: Context, scope: CoroutineScope = CoroutineScope(Dispatchers.IO)): PrayerAlarmDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext, scope).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context, scope: CoroutineScope): PrayerAlarmDatabase {
            return Room.databaseBuilder(
                context,
                PrayerAlarmDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                .addCallback(SEED_PLAN_ON_CREATE)
                .build()
        }

        suspend fun populateInitialLocations(dao: LocationDao): Long {
            return dao.insertLocations(DefaultLocations.all).first()
        }

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                DefaultLocations.all.forEach { location ->
                    database.execSQL(
                        """
                        INSERT INTO saved_locations (name, latitude, longitude, timezone_id)
                        SELECT ?, ?, ?, ?
                        WHERE NOT EXISTS (
                            SELECT 1 FROM saved_locations
                            WHERE name = ? AND latitude = ? AND longitude = ? AND timezone_id = ?
                        )
                        """.trimIndent(),
                        arrayOf(
                            location.name,
                            location.latitude,
                            location.longitude,
                            location.timeZoneId,
                            location.name,
                            location.latitude,
                            location.longitude,
                            location.timeZoneId
                        )
                    )
                }
            }
        }

        /**
         * Adds per-location prayer-time minute adjustments (existing rows default to 0) and an
         * optional per-location calculation method (NULL = follow the app setting).
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                listOf("fajr", "dhuhr", "asr", "maghrib", "isha").forEach { prayer ->
                    database.execSQL(
                        "ALTER TABLE saved_locations ADD COLUMN ${prayer}_adjustment INTEGER NOT NULL DEFAULT 0"
                    )
                }
                database.execSQL("ALTER TABLE saved_locations ADD COLUMN calculation_method TEXT")
            }
        }

        /** Adds the "My day" tables: topics, their goals, and one-off tasks. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `topics` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, `icon` TEXT NOT NULL)"
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `goals` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `topic_id` INTEGER NOT NULL, " +
                        "`title` TEXT NOT NULL, `next_step` TEXT NOT NULL, `progress` INTEGER NOT NULL, " +
                        "`target` INTEGER NOT NULL, `unit` TEXT NOT NULL, `prayer` TEXT NOT NULL, " +
                        "`last_done_on` INTEGER, " +
                        "FOREIGN KEY(`topic_id`) REFERENCES `topics`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_topic_id` ON `goals` (`topic_id`)")
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tasks` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, `prayer` TEXT NOT NULL, `done_on` INTEGER)"
                )
                seedTopics(database)
            }
        }

        /** Lets goals and tasks come before a prayer and repeat on chosen weekdays. */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE goals ADD COLUMN is_before INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE goals ADD COLUMN days INTEGER NOT NULL DEFAULT 127")
                database.execSQL("ALTER TABLE tasks ADD COLUMN is_before INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE tasks ADD COLUMN days INTEGER NOT NULL DEFAULT 0")
                seedDailyTasks(database)
            }
        }

        /** Starter topics and tasks for new installs; updates get them from the migrations. */
        val SEED_PLAN_ON_CREATE = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                seedTopics(db)
                seedDailyTasks(db)
            }
        }

        /** Brushing teeth, first thing in the day and before Isha. Runs once, like [seedTopics]. */
        private fun seedDailyTasks(database: SupportSQLiteDatabase) {
            listOf(PrayerType.FAJR, PrayerType.ISHA).forEach { prayer ->
                database.execSQL(
                    "INSERT INTO tasks (title, prayer, is_before, days) VALUES (?, ?, 1, ?)",
                    arrayOf<Any>("Brush teeth", prayer.name, RepeatDays.EVERY_DAY)
                )
            }
        }

        /** Runs once per install, so a starter topic the user deletes does not come back. */
        private fun seedTopics(database: SupportSQLiteDatabase) {
            listOf(
                "Machine learning" to TopicIcon.NETWORK,
                "Life" to TopicIcon.HEART,
                "Religious" to TopicIcon.BOOK,
                "English" to TopicIcon.LANGUAGE
            ).forEach { (name, icon) ->
                database.execSQL("INSERT INTO topics (name, icon) VALUES (?, ?)", arrayOf(name, icon.name))
            }
        }
    }
}
