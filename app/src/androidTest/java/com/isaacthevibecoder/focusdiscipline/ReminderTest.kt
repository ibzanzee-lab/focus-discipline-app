package com.isaacthevibecoder.focusdiscipline

import android.app.Notification
import android.app.NotificationManager
import androidx.test.platform.app.InstrumentationRegistry
import com.isaacthevibecoder.focusdiscipline.data.Commitment
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Test

/** Sets a real alarm on Android and waits for the notification. */
class ReminderTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext
        .applicationContext as FocusDisciplineApplication

    @Test
    fun aReminderNotificationAppearsAtTheChosenTime(): Unit = runBlocking {
        val manager = app.getSystemService(NotificationManager::class.java)
        manager.cancelAll()
        val due = LocalDateTime.now().plusMinutes(1).truncatedTo(ChronoUnit.MINUTES)
        val title = "Reminder test"
        app.repository.add(
            Commitment(
                title = title,
                startDate = due.toLocalDate(),
                reminder = due.toLocalTime(),
                createdOn = due.toLocalDate(),
            ),
        )

        val shown = withTimeoutOrNull(150_000) {
            while (manager.activeNotifications.none {
                    it.notification.extras
                        .getCharSequence(Notification.EXTRA_TITLE)?.toString() == title
                }
            ) {
                delay(1_000)
            }
            true
        }

        manager.cancelAll()
        app.database.clearAllTables()
        assertEquals("No reminder appeared", true, shown)
    }
}
