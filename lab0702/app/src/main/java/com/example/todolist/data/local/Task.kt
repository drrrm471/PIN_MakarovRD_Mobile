package com.example.todolist.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity, представляющий задачу в базе данных.
 *
 * @property id Уникальный идентификатор задачи.
 * @property title Название задачи.
 * @property isCompleted Статус выполнения задачи.
 * @property userId Идентификатор пользователя (из API).
 * @property createdAt Дата создания.
 * @property isSynced Флаг синхронизации с сервером.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = false)
    val id: Int,
    val title: String,
    val isCompleted: Boolean = false,
    val userId: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = true,
    val category: String = "Личное",
    val remoteId: Int? = null,
    val edited: Boolean = false,
    val deleted: Boolean = false,
    val page: Int = 0
) {
    companion object {
        /**
         * Категории для диалога и фильтра.
         *
         * @author Макаров Р. Д. (ПИН-б-о-24-1)
         * @since 2026-12-13
         */
        val categories = listOf("Личное", "Учёба", "Работа")
    }
}

/**
 * Метаданные успешно загруженной страницы, включая время записи.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Entity(tableName = "pages")
data class CachedPage(
    @PrimaryKey val number: Int,
    val savedAt: Long,
    val hasMore: Boolean
)
