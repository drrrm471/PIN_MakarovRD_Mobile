package com.example.todolist.data

import kotlinx.coroutines.flow.Flow

/**
 * Репозиторий для работы с задачами.
 * Инкапсулирует доступ к базе данных.
 *
 * @param taskDao DAO для работы с задачами.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
class TaskRepository(
    private val taskDao: TaskDao
) {

    /**
     * Получить все задачи.
     */
    fun getAllTasks(): Flow<List<Task>> = taskDao.getAllTasks()

    /**
     * Добавить новую задачу.
     */
    suspend fun insertTask(task: Task) {
        taskDao.insert(task)
    }

    /**
     * Обновить задачу.
     */
    suspend fun updateTask(task: Task) {
        taskDao.update(task)
    }

    /**
     * Удалить задачу.
     */
    suspend fun deleteTask(task: Task) {
        taskDao.delete(task)
    }

    /**
     * Изменить статус выполнения задачи.
     */
    suspend fun toggleTaskCompletion(task: Task) {
        val updatedTask = task.copy(isCompleted = !task.isCompleted)
        updateTask(updatedTask)
    }
}
