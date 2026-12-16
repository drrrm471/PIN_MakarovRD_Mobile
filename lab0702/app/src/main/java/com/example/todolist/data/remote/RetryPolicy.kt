package com.example.todolist.data.remote

import java.io.IOException
import kotlinx.coroutines.delay
import retrofit2.HttpException

/**
 * До трёх попыток с паузами 500 и 1000 мс при временных ошибках.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
object RetryPolicy {
    /**
     * Повторяет [request] при сбое транспорта, HTTP 408, 429 или 5xx.
     *
     * @author Макаров Р. Д. (ПИН-б-о-24-1)
     * @since 2026-12-13
     */
    suspend fun <T> execute(request: suspend () -> T): T {
        var pause = 500L
        repeat(2) {
            try {
                return request()
            } catch (e: HttpException) {
                if (e.code() !in 500..599 && e.code() !in listOf(408, 429)) throw e
            } catch (_: IOException) {
                // Повтор возможен после восстановления связи.
            }
            delay(pause)
            pause *= 2
        }
        return request()
    }
}
