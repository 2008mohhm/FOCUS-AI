package com.focusai

import android.app.Application
import androidx.room.Room
import com.focusai.data.FocusDatabase
import com.focusai.data.FocusPreferences
import com.focusai.data.TaskRepository
import com.focusai.data.UsageRepository

class FocusApplication : Application() {
    lateinit var database: FocusDatabase
        private set
    lateinit var preferences: FocusPreferences
        private set
    lateinit var tasks: TaskRepository
        private set
    lateinit var usage: UsageRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(
            applicationContext,
            FocusDatabase::class.java,
            "focus-ai.db"
        ).build()
        preferences = FocusPreferences(applicationContext)
        tasks = TaskRepository(database.taskDao())
        usage = UsageRepository(applicationContext, database.usageDao())
    }
}
