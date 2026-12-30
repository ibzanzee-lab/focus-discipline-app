package com.isaacthevibecoder.focusdiscipline

import android.app.Application
import androidx.room.Room
import com.isaacthevibecoder.focusdiscipline.data.PlannerDatabase
import com.isaacthevibecoder.focusdiscipline.data.PlannerRepository
import com.isaacthevibecoder.focusdiscipline.platform.AlarmReminders
import com.isaacthevibecoder.focusdiscipline.platform.createReminderChannel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Creates the one database and repository that the whole app shares. */
class FocusDisciplineApplication : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database by lazy {
        Room.databaseBuilder(this, PlannerDatabase::class.java, "planner.db").build()
    }

    val repository by lazy { PlannerRepository(database, AlarmReminders(this)) }

    override fun onCreate() {
        super.onCreate()
        createReminderChannel(this)
        scope.launch { repository.syncReminders() }
    }
}
