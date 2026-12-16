package com.example.todolist.data.repository

import com.example.todolist.data.local.CachedPage
import com.example.todolist.data.local.Task
import com.example.todolist.data.local.TaskDao
import com.example.todolist.data.remote.ApiService
import com.example.todolist.data.remote.RetryPolicy
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException

/**
 * Репозиторий для работы с задачами.
 * Объединяет локальные (Room) и удалённые (API) источники данных.
 *
 * @param taskDao DAO для работы с локальной БД.
 * @param apiService Сервис для работы с удалённым API.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
class TaskRepository(
    private val taskDao: TaskDao,
    private val apiService: ApiService
) {

    private val sending = Mutex()

    companion object {
        const val TTL = 5 * 60 * 1000L
        private const val LIMIT = 10
    }

    /** Номер страницы и признак продолжения списка. */
    fun lastPage(): Flow<CachedPage?> = taskDao.lastPage()

    /**
     * Получить все задачи (из локального кеша).
     * Подписывается на Flow из Room.
     */
    fun getAllTasks(): Flow<List<Task>> = taskDao.getAllTasks()

    /**
     * Загрузить задачи из сети и сохранить в кеш.
     *
     * @return Список задач или null при ошибке.
     */
    suspend fun fetchTasksFromNetwork(page: Int = 1): List<Task>? {
        return try {
            // 1. Загрузить данные из API
            val taskDTOs = RetryPolicy.execute {
                apiService.getPage(page, LIMIT)
            }
            val now = System.currentTimeMillis()

            // 2. Преобразовать DTO в Entity
            val tasks = taskDTOs.map { dto ->
                Task(
                    id = dto.id,
                    title = dto.title,
                    isCompleted = dto.completed,
                    userId = dto.userId,
                    isSynced = true,
                    remoteId = dto.id,
                    page = page,
                    createdAt = now
                )
            }

            // 3. Сохранить в базу данных
            val metadata = CachedPage(page, now, tasks.size == LIMIT)
            taskDao.savePage(tasks, metadata)

            tasks
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            // Ошибка сети
            null
        } catch (e: Exception) {
            // Другие ошибки
            null
        }
    }

    /**
     * Добавить новую задачу (локально).
     */
    suspend fun insertTask(task: Task) {
        sending.withLock {
            taskDao.insert(task.copy(id = taskDao.nextId()))
        }
    }

    /**
     * Обновить задачу.
     */
    suspend fun updateTask(task: Task) {
        sending.withLock {
            val current = taskDao.find(task.id) ?: return
            val updated = current.copy(
                title = task.title,
                category = task.category,
                isCompleted = task.isCompleted,
                edited = true
            )
            taskDao.update(updated)
        }
    }

    /**
     * Удалить задачу.
     */
    suspend fun deleteTask(task: Task) {
        sending.withLock {
            val current = taskDao.find(task.id) ?: return
            if (current.remoteId == null) {
                taskDao.delete(current)
            } else {
                taskDao.update(current.copy(deleted = true, isSynced = false))
            }
        }
    }

    /**
     * Переключить статус выполнения задачи.
     */
    suspend fun toggleTaskCompletion(task: Task) {
        val updatedTask = task.copy(isCompleted = !task.isCompleted)
        updateTask(updatedTask)
    }

    /** При ручном обновлении проверяет все страницы, иначе только устаревшие. */
    suspend fun refreshPages(force: Boolean): Boolean {
        val pages = taskDao.pages()
        if (pages.isEmpty()) return fetchTasksFromNetwork() != null

        for (page in pages) {
            val age = System.currentTimeMillis() - page.savedAt
            if (force || age !in 0L until TTL) {
                if (fetchTasksFromNetwork(page.number) == null) return false
            }
        }
        return true
    }

    /** Повторяет незавершённые отправки при появлении связи. */
    suspend fun syncPending() {
        sending.withLock {
            for (task in taskDao.pending()) {
                if (task.deleted) {
                    sendDelete(task)
                } else {
                    sendNewTask(task)
                }
            }
        }
    }

    /** Формирует тело POST с помощью kotlinx.serialization. */
    private suspend fun sendNewTask(task: Task) {
        val json = buildJsonObject {
            put("title", task.title)
            put("completed", task.isCompleted)
            put("userId", task.userId)
        }
        val body = json.toString().toRequestBody("application/json".toMediaType())
        val response = RetryPolicy.execute { apiService.addTask(body) }
        require(response.id > 0)
        taskDao.confirm(task.id, response.id)
    }

    /** Для тестового API сохраняет отметку удаления серверной записи. */
    private suspend fun sendDelete(task: Task) {
        val id = requireNotNull(task.remoteId)
        try {
            RetryPolicy.execute { apiService.deleteTask(id) }
        } catch (e: HttpException) {
            if (e.code() != 404) throw e
        }
        if (task.id < 0) {
            taskDao.delete(task)
        } else {
            taskDao.confirm(task.id, id)
        }
    }
}
