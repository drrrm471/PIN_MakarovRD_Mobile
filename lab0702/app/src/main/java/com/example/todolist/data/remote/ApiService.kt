package com.example.todolist.data.remote

import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Интерфейс для взаимодействия с удалённым API.
 * Retrofit автоматически генерирует реализацию.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
interface ApiService {

    /**
     * Получить список всех задач.
     *
     * @return Список задач в формате TaskDTO.
     */
    @GET("todos")
    suspend fun getTasks(): List<TaskDTO>

    /** Загружает одну страницу для дополнительного задания. */
    @GET("todos")
    suspend fun getPage(
        @Query("_page") page: Int,
        @Query("_limit") limit: Int
    ): List<TaskDTO>

    /** Отправляет JSON с новой задачей. */
    @POST("todos")
    suspend fun addTask(@Body task: RequestBody): TaskDTO

    /** Удаляет запись по серверному идентификатору. */
    @DELETE("todos/{id}")
    suspend fun deleteTask(@Path("id") id: Int)
}
