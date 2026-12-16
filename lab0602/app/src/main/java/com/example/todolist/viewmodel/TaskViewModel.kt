package com.example.todolist.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.todolist.data.Task
import com.example.todolist.data.TaskRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    private var observation: Job? = null

    init {
        loadTasks()
    }

    /**
     * Загрузить все задачи из базы данных.
     * Подписывается на Flow из репозитория.
     */
    fun loadTasks() {
        if (observation?.isActive == true) return

        _isLoading.value = true
        observation = viewModelScope.launch {
            repository.getAllTasks().collect { taskList ->
                _tasks.value = taskList
                _isLoading.value = false
            }
        }
    }

    /**
     * Добавить новую задачу.
     *
     * @param title Название задачи.
     */
    fun addTask(title: String, category: String = "Личное") {
        if (title.isBlank()) return

        viewModelScope.launch {
            val task = Task(title = title.trim(), category = category)
            repository.insertTask(task)
        }
    }

    /**
     * Удалить задачу.
     *
     * @param task Задача для удаления.
     */
    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task)
        }
    }

    /**
     * Переключить статус выполнения задачи.
     *
     * @param task Задача для изменения.
     */
    fun toggleTaskCompletion(task: Task) {
        viewModelScope.launch {
            repository.toggleTaskCompletion(task)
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
