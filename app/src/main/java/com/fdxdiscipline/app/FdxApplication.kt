package com.fdxdiscipline.app

import android.app.Application
import androidx.room.Room
import com.fdxdiscipline.app.data.PlannerDatabase
import com.fdxdiscipline.app.data.PlannerRepository
import com.fdxdiscipline.app.platform.AlarmReminders
import com.fdxdiscipline.app.platform.createReminderChannel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Creates the one database and repository that the whole app shares. */
class FdxApplication : Application() {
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
