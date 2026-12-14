package com.example.counter.data

/**
 * Состояние счётчика.
 *
 * @property count Текущее значение счётчика.
 * @property step Шаг изменения счётчика.
 * @property maxValue Максимальное допустимое значение.
 * @property history Список изменений (опционально).
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
data class CounterState(
    val count: Int = 0,
    val step: Int = 1,
    val maxValue: Int = 100,
    val history: List<Int> = emptyList(),
    val loading: Boolean = true
)
