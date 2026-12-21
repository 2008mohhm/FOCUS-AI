package com.focusai.data

import kotlinx.coroutines.flow.Flow

class TaskRepository(private val dao: TaskDao) {
    val tasks: Flow<List<TaskEntity>> = dao.observeAll()

    suspend fun add(task: TaskEntity) = dao.insert(task)

    suspend fun setCompleted(id: String, completed: Boolean) {
        dao.completeAndRepeat(id, completed)
    }

    suspend fun deleteAll() = dao.deleteAll()
}
