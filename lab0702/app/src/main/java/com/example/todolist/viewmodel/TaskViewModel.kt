package com.example.todolist.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.todolist.data.local.Task
import com.example.todolist.data.repository.TaskRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * ViewModel для экрана списка задач.
 *
 * @param repository Репозиторий для доступа к данным.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
class TaskViewModel(
    private val repository: TaskRepository
) : ViewModel() {

    private val _tasks = MutableStateFlow<List<Task>>(emptyList())
    val tasks: StateFlow<List<Task>> = _tasks.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    val lastPage = repository.lastPage().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        // Подписываемся на изменения в БД
        viewModelScope.launch {
            repository.getAllTasks().collect { taskList ->
                _tasks.value = taskList
            }
        }

        // Загружаем начальные данные
        loadTasks()
        viewModelScope.launch {
            while (isActive) {
                delay(TaskRepository.TTL)
                loadTasks()
            }
        }
    }

    /**
     * Загрузить задачи.
     * Сначала показывает кеш, затем обновляет из сети.
     */
    fun loadTasks() {
        if (_isLoading.value || _isRefreshing.value) return
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            try {
                // 1. Сначала пробуем загрузить из кеша (уже подписаны через Flow)
                // 2. Затем обновляем из сети
                refreshFromNetwork()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = "Ошибка загрузки данных: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Обновить данные из сети.
     */
    private suspend fun refreshFromNetwork() {
        val success = repository.refreshPages(force = _isRefreshing.value)
        if (!success) {
            _errorMessage.value = "Не удалось загрузить данные из сети"
        } else {
            _errorMessage.value = null
            syncChanges()
        }
    }

    /**
     * Принудительное обновление (свайп вниз).
     */
    fun refresh() {
        if (_isLoading.value || _isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            _errorMessage.value = null

            try {
                refreshFromNetwork()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = "Ошибка обновления: ${e.message}"
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    /**
     * Добавить новую задачу.
     */
    fun addTask(title: String, category: String = "Личное") {
        if (title.isBlank()) return

        viewModelScope.launch {
            val task = Task(
                id = 0,
                title = title.trim(),
                category = category,
                userId = 1,
                isSynced = false
            )
            repository.insertTask(task)
            syncChanges()
        }
    }

    /**
     * Удалить задачу.
     */
    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task)
            syncChanges()
        }
    }

    /**
     * Переключить статус выполнения задачи.
     */
    fun toggleTaskCompletion(task: Task) {
        viewModelScope.launch {
            repository.toggleTaskCompletion(task)
        }
    }

    /**
     * Сбросить сообщение об ошибке.
     */
    fun clearError() {
        _errorMessage.value = null
    }

    /** Загружает следующую страницу только после завершения предыдущей. */
    fun nextPage() {
        val page = lastPage.value ?: return
        if (!page.hasMore || _isRefreshing.value || _isLoading.value) return

        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                if (repository.fetchTasksFromNetwork(page.number + 1) == null) {
                    _errorMessage.value = "Не удалось загрузить следующую страницу"
                }
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    /** Сообщает пользователю о локально сохранённых изменениях. */
    private suspend fun syncChanges() {
        try {
            repository.syncPending()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _errorMessage.value = "Не удалось отправить изменения. Они сохранены на устройстве."
        }
    }

    /** Обновляет название и категорию выбранной задачи. */
    fun editTask(task: Task, title: String, category: String) {
        if (title.isBlank()) return

        viewModelScope.launch {
            val updatedTask = task.copy(title = title.trim(), category = category)
            repository.updateTask(updatedTask)
        }
    }
}
