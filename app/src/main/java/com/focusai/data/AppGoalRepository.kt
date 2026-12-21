package com.focusai.data

import kotlinx.coroutines.flow.Flow

class AppGoalRepository(private val dao: AppGoalDao) {
    val goals: Flow<List<AppGoalEntity>> = dao.observeAll()

    suspend fun setGoal(packageName: String, limitMinutes: Int) {
        dao.upsert(
            AppGoalEntity(
                packageName = packageName,
                limitMinutes = limitMinutes.coerceIn(5, 720),
                enabled = true
            )
        )
    }

    suspend fun setEnabled(packageName: String, enabled: Boolean) {
        dao.setEnabled(packageName, enabled)
    }

    suspend fun delete(packageName: String) = dao.delete(packageName)

    suspend fun deleteAll() = dao.deleteAll()
}
