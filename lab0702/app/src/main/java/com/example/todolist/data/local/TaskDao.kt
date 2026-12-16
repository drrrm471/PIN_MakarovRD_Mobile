package com.example.todolist.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Запросы к задачам и метаданным страниц. */
@Dao
interface TaskDao {

    /** Записывает одну задачу. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: Task): Long

    /** Записывает полученные задачи. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<Task>)

    /** Обновляет запись по идентификатору. */
    @Update
    suspend fun update(task: Task)

    /** Удаляет локальную запись. */
    @Delete
    suspend fun delete(task: Task)

    /** Очищает таблицу задач. */
    @Query("DELETE FROM tasks")
    suspend fun deleteAll()

    /** Наблюдает за списком без удалённых задач. */
    @Query("SELECT * FROM tasks WHERE deleted = 0 ORDER BY createdAt DESC")
    fun getAllTasks(): Flow<List<Task>>

    /** Отбирает видимые задачи по статусу. */
    @Query("SELECT * FROM tasks WHERE deleted = 0 AND isCompleted = :isCompleted")
    fun getTasksByStatus(isCompleted: Boolean): Flow<List<Task>>

    /** Читает сведения о последней открытой странице. */
    @Query("SELECT * FROM pages ORDER BY number DESC LIMIT 1")
    fun lastPage(): Flow<CachedPage?>

    /** Возвращает загруженные страницы по порядку. */
    @Query("SELECT * FROM pages ORDER BY number")
    suspend fun pages(): List<CachedPage>

    /** Сохраняет время успешной загрузки. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun mark(page: CachedPage)

    /** Находит свободный отрицательный идентификатор. */
    @Query("SELECT MIN(COALESCE(MIN(id), 0), 0) - 1 FROM tasks")
    suspend fun nextId(): Int

    /** Возвращает очередь локальных изменений. */
    @Query("SELECT * FROM tasks WHERE isSynced = 0 ORDER BY createdAt")
    suspend fun pending(): List<Task>

    /** Читает актуальное состояние перед записью. */
    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun find(id: Int): Task?

    /** Удаляет только неизменённые записи одной страницы. */
    @Query("DELETE FROM tasks WHERE page = :number AND edited = 0 AND deleted = 0")
    suspend fun clearPage(number: Int)

    /** Отмечает успешную отправку операции. */
    @Query("UPDATE tasks SET isSynced = 1, remoteId = :remoteId WHERE id = :id")
    suspend fun confirm(id: Int, remoteId: Int)

    /** Обновляет кеш и время страницы одной транзакцией, сохраняя локальные правки. */
    @Transaction
    suspend fun savePage(tasks: List<Task>, page: CachedPage) {
        clearPage(page.number)
        val incoming = tasks.filter { task ->
            val old = find(task.id)
            old?.edited != true && old?.deleted != true
        }
        insertAll(incoming)
        mark(page)
    }
}
