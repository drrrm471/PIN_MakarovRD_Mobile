package com.example.counter.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.counter.data.CounterState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel для экрана счётчика.
 * Хранит состояние и содержит бизнес-логику.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
class CounterViewModel(
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    // Приватный изменяемый поток состояния
    private val _state = MutableStateFlow(CounterState())

    // Публичный неизменяемый поток (только для чтения)
    val state: StateFlow<CounterState> = _state.asStateFlow()

    init {
        if (savedStateHandle.contains("count")) {
            _state.value = CounterState(
                count = savedStateHandle["count"] ?: 0,
                step = savedStateHandle["step"] ?: 1,
                history = savedStateHandle.get<IntArray>("history")?.toList().orEmpty(),
                loading = false
            )
        } else {
            loadInitialValue()
        }
    }

    /** Сохраняет значения для восстановления после завершения процесса. */
    private fun saveState() {
        val current = _state.value
        savedStateHandle["count"] = current.count
        savedStateHandle["step"] = current.step
        savedStateHandle["history"] = current.history.toIntArray()
    }

    /**
     * Увеличить счётчик на значение шага.
     * Если достигнут максимум, ничего не происходит.
     */
    fun increment() {
        val current = _state.value
        val next = current.count + current.step
        if (next > current.maxValue) return

        _state.update {
            it.copy(
                count = next,
                history = (it.history + next).takeLast(10)
            )
        }
        saveState()
    }

    /**
     * Уменьшить счётчик на значение шага.
     * Если счётчик станет отрицательным, установить 0.
     */
    fun decrement() {
        val current = _state.value
        if (current.count == 0) return

        val next = (current.count - current.step).coerceAtLeast(0)
        _state.update {
            it.copy(
                count = next,
                history = (it.history + next).takeLast(10)
            )
        }
        saveState()
    }

    /**
     * Сбросить счётчик в 0.
     * Очистить историю.
     */
    fun reset() {
        _state.update { it.copy(count = 0, history = emptyList()) }
        saveState()
    }

    /**
     * Установить шаг счётчика.
     *
     * @param newStep Новое значение шага (1, 5, 10, 25).
     */
    fun setStep(newStep: Int) {
        if (newStep !in listOf(1, 5, 10, 25)) return
        _state.update { it.copy(step = newStep) }
        saveState()
    }

    /**
     * Асинхронная загрузка начального значения.
     * Имитирует загрузку данных из сети или БД.
     */
    fun loadInitialValue() {
        viewModelScope.launch {
            delay(1000)
            _state.update { it.copy(count = 42, loading = false) }
            saveState()
        }
    }
}
