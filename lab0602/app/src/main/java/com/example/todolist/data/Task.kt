package com.example.todolist.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity, представляющий задачу в базе данных.
 *
 * @property id Уникальный идентификатор задачи (автогенерация).
 * @property title Название задачи.
 * @property isCompleted Статус выполнения задачи.
 * @property createdAt Дата создания (опционально).
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val category: String = "Личное"
) {
    companion object {
        /**
         * Доступные категории задач.
         *
         * @author Макаров Р. Д. (ПИН-б-о-24-1)
         * @since 2026-12-13
         */
        val categories = listOf("Личное", "Учёба", "Работа")
    }
}
