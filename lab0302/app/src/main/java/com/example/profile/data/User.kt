package com.example.profile.data

/**
 * Data class, представляющий пользователя.
 *
 * @property name Имя пользователя.
 * @property surname Фамилия пользователя.
 * @property status Статус пользователя (например, "Онлайн").
 * @property followers Количество подписчиков.
 * @property isSubscribed Подписан ли текущий пользователь.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
data class User(
    val name: String = "Роман",
    val surname: String = "Макаров",
    val status: String = "Занимаюсь мобильной разработкой 📱",
    val followers: Int = 128,
    val isSubscribed: Boolean = false
)
