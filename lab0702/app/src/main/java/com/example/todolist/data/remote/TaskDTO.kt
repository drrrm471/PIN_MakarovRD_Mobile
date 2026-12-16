package com.example.todolist.data.remote

import kotlinx.serialization.Serializable

/**
 * DTO (Data Transfer Object) для задач из удалённого API.
 *
 * @property id Идентификатор задачи.
 * @property userId Идентификатор пользователя.
 * @property title Название задачи.
 * @property completed Статус выполнения.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Serializable
data class TaskDTO(
    val id: Int,
    val userId: Int,
    val title: String,
    val completed: Boolean
)
