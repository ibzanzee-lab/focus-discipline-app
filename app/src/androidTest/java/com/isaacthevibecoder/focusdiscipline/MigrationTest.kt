package com.isaacthevibecoder.focusdiscipline

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.isaacthevibecoder.focusdiscipline.data.MissCause
import com.isaacthevibecoder.focusdiscipline.data.MissReason
import com.isaacthevibecoder.focusdiscipline.data.PlannerDatabase
import com.isaacthevibecoder.focusdiscipline.data.Status
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** Plans saved by version 0.4.0 must survive the move to the new database layout. */
class MigrationTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "migration-test.db"

    /** What version 0.4.0 ran to create its database. */
    private val versionOne = listOf(
        "CREATE TABLE IF NOT EXISTS `commitments` (`id` INTEGER PRIMARY KEY " +
            "AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, " +
            "`type` TEXT NOT NULL, `startDate` INTEGER NOT NULL, `time` INTEGER, `priority` " +
            "TEXT NOT NULL, `reminder` INTEGER, `repeat` TEXT NOT NULL, `repeatDays` INTEGER " +
            "NOT NULL, `endDate` INTEGER, `movedFromId` INTEGER, `movedFromDate` INTEGER, " +
            "`createdOn` INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `day_records` (`commitmentId` INTEGER NOT NULL, " +
            "`date` INTEGER NOT NULL, `status` TEXT NOT NULL, `completedAt` TEXT, `movedTo` " +
            "INTEGER, PRIMARY KEY(`commitmentId`, `date`), FOREIGN KEY(`commitmentId`) " +
            "REFERENCES `commitments`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY " +
            "KEY,identity_hash TEXT)",
        "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, " +
            "'c5dfc39754b1489824751374502aca7d')",
    )

    @Before
    @After
    fun remove() {
        context.deleteDatabase(name)
    }

    @Test
    fun savedPlansSurviveTheUpgrade(): Unit = runBlocking {
        val day = LocalDate.of(2030, 1, 9)
        context.getDatabasePath(name).parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name), null).use { old ->
            versionOne.forEach { old.execSQL(it) }
            old.execSQL(
                "INSERT INTO commitments (id, title, description, type, startDate, priority, " +
                    "`repeat`, repeatDays, createdOn) VALUES (7, 'Revision', 'Chapter 1', " +
                    "'ANYTIME', ${day.toEpochDay()}, 'HIGH', 'NONE', 0, ${day.toEpochDay()})",
            )
            old.execSQL(
                "INSERT INTO day_records (commitmentId, date, status, completedAt) VALUES " +
                    "(7, ${day.toEpochDay()}, 'COMPLETED', '2030-01-09T10:15')",
            )
            old.version = 1
        }

        val upgraded =
            Room.databaseBuilder(context, PlannerDatabase::class.java, name).build()
        try {
            val commitment = upgraded.dao().allCommitments().single()
            assertEquals("Revision", commitment.title)
            assertEquals("Chapter 1", commitment.description)
            val record = upgraded.dao().allRecords().single()
            assertEquals(Status.COMPLETED, record.status)
            assertEquals(LocalDateTime.of(2030, 1, 9, 10, 15), record.completedAt)

            val reason = MissReason(7, day, MissCause.OTHER, "New table", day.atTime(21, 0))
            upgraded.dao().save(reason)
            assertEquals(listOf(reason), upgraded.dao().allMissReasons())
        } finally {
            upgraded.close()
        }
    }
}
