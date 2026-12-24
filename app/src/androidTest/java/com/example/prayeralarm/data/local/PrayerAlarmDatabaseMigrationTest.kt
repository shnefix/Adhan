package com.example.prayeralarm.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.prayeralarm.data.local.entity.GoalEntity
import com.example.prayeralarm.data.local.entity.RepeatDays
import com.example.prayeralarm.data.local.entity.toDomain
import com.example.prayeralarm.domain.calculator.PrayerCalculationMethod
import com.example.prayeralarm.domain.model.PrayerTimeAdjustments
import com.example.prayeralarm.domain.model.PrayerType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Upgrades a database written by an older app version and opens it with the current Room
 * schema. Room validates every table and column on open, so a migration that leaves the
 * schema different from the entities fails here instead of crashing users on update.
 *
 * Versions 1 and 2 predate schema export, so their table is recreated from the SQL Room
 * generated for them.
 */
@RunWith(AndroidJUnit4::class)
class PrayerAlarmDatabaseMigrationTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val dbName = "migration-test.db"

    @Before
    @After
    fun deleteDatabase() {
        context.deleteDatabase(dbName)
    }

    private fun createLegacyDatabase(version: Int, block: SQLiteDatabase.() -> Unit = {}) {
        val db = SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(dbName), null)
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `saved_locations` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
                "`latitude` REAL NOT NULL, `longitude` REAL NOT NULL, `timezone_id` TEXT NOT NULL)"
        )
        db.block()
        db.version = version
        db.close()
    }

    private fun openCurrent(): PrayerAlarmDatabase = Room.databaseBuilder(
        context, PrayerAlarmDatabase::class.java, dbName
    )
        .addMigrations(
            PrayerAlarmDatabase.MIGRATION_1_2,
            PrayerAlarmDatabase.MIGRATION_2_3,
            PrayerAlarmDatabase.MIGRATION_3_4,
            PrayerAlarmDatabase.MIGRATION_4_5
        )
        .addCallback(PrayerAlarmDatabase.SEED_PLAN_ON_CREATE)
        .build()

    @Test
    fun migrate2ToCurrent_keepsLocationsWithNoAdjustmentsAndNoMethodOverride() = runBlocking {
        createLegacyDatabase(2) {
            execSQL(
                "INSERT INTO saved_locations (name, latitude, longitude, timezone_id) " +
                    "VALUES ('Sfax', 34.7406, 10.7603, 'Africa/Tunis')"
            )
        }

        val db = openCurrent()
        val sfax = db.locationDao().getAllLocations().first().single { it.name == "Sfax" }.toDomain()
        db.close()

        assertEquals(34.7406, sfax.latitude, 0.0)
        assertEquals(PrayerTimeAdjustments.NONE, sfax.adjustments)
        assertNull(sfax.calculationMethod)
    }

    @Test
    fun migrate1ToCurrent_seedsDefaultsAndNewColumnsRoundTrip() = runBlocking {
        createLegacyDatabase(1)

        val db = openCurrent()
        val dao = db.locationDao()
        assertEquals(DefaultLocations.all.size, dao.getLocationCount())

        val mahdia = dao.getAllLocations().first().single { it.name == "Mahdia" }
        dao.updateLocation(
            mahdia.copy(fajrAdjustment = 2, ishaAdjustment = -3, calculationMethod = PrayerCalculationMethod.EGYPTIAN.name)
        )
        val reloaded = dao.getLocationById(mahdia.id)!!.toDomain()
        db.close()

        assertEquals(PrayerTimeAdjustments(fajr = 2, isha = -3), reloaded.adjustments)
        assertEquals(PrayerCalculationMethod.EGYPTIAN, reloaded.calculationMethod)
    }

    @Test
    fun migrateToCurrent_addsStarterPlanOnce() = runBlocking {
        createLegacyDatabase(2)
        assertStarterPlan()
        // Opening it again must not add them a second time.
        assertStarterPlan()
    }

    @Test
    fun newInstall_hasTheSameStarterPlan() = runBlocking { assertStarterPlan() }

    private suspend fun assertStarterPlan() {
        val db = openCurrent()
        val names = db.planDao().getTopics().first().map { it.name }
        val tasks = db.planDao().getTasks().first()
        db.close()
        assertEquals(listOf(PrayerType.FAJR, PrayerType.ISHA), tasks.map { it.prayer })
        assertTrue(tasks.all { it.isBefore && it.days == RepeatDays.EVERY_DAY && it.doneOn == null })
        assertEquals(listOf("Machine learning", "Life", "Religious", "English"), names)
    }

    @Test
    fun editingATopicKeepsItsGoals_deletingItDeletesThem() = runBlocking {
        val db = openCurrent()
        val dao = db.planDao()
        val topic = dao.getTopics().first().last()
        dao.saveGoal(GoalEntity(topicId = topic.id, title = "Finish the course", target = 10, prayer = PrayerType.ISHA))

        dao.saveTopic(topic.copy(name = "English B2"))
        val kept = dao.getGoals().first().single()
        assertEquals(PrayerType.ISHA, kept.prayer)

        dao.deleteTopic(topic)
        val left = dao.getGoals().first()
        db.close()
        assertEquals(emptyList<GoalEntity>(), left)
    }
}
