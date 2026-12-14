package com.example.navigation.data

/**
 * Data class, представляющий пользователя.
 *
 * @property id Уникальный идентификатор пользователя.
 * @property name Имя пользователя.
 * @property age Возраст пользователя.
 * @property city Город проживания.
 * @property email Электронная почта.
 * @property avatarUrl URL аватара (опционально).
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
data class User(
    val id: Int,
    val name: String,
    val age: Int,
    val city: String,
    val email: String = "",
    val avatarUrl: String? = null
)

/**
 * Заглушка с данными для тестирования.
 */
fun getSampleUsers(): List<User> = listOf(
    User(1, "Алексей Смирнов", 25, "Москва", "alex@mail.ru"),
    User(2, "Мария Иванова", 30, "Санкт-Петербург", "maria@mail.ru"),
    User(3, "Иван Петров", 22, "Казань", "ivan@mail.ru"),
    User(4, "Екатерина Сидорова", 28, "Новосибирск", "ekaterina@mail.ru"),
    User(5, "Дмитрий Козлов", 35, "Екатеринбург", "dmitry@mail.ru")
)
