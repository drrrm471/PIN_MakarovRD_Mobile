package com.example.todolist.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.todolist.data.AppDatabase
import com.example.todolist.data.Task
import com.example.todolist.data.TaskRepository
import com.example.todolist.ui.components.SwipeTaskItem
import com.example.todolist.viewmodel.TaskViewModel
import com.example.todolist.viewmodel.TaskViewModelFactory

/**
 * Экран со списком задач.
 *
 * @param viewModel ViewModel для управления задачами.
 * @param modifier Модификатор для настройки внешнего вида.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(
    viewModel: TaskViewModel = viewModel(
        factory = TaskViewModelFactory(
            TaskRepository(AppDatabase.getInstance(LocalContext.current).taskDao())
        )
    ),
    modifier: Modifier = Modifier
) {
    val tasks by viewModel.tasks.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var showDialog by rememberSaveable { mutableStateOf(false) }
    var editId by rememberSaveable { mutableStateOf<Int?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Все") }
    var order by rememberSaveable { mutableStateOf("По дате") }

    val visibleTasks = remember(tasks, query, category, order) {
        filterTasks(tasks, query, category, order)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Список задач") }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showDialog = true }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Добавить задачу")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Поиск по названию") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ChoiceMenu("Категория: $category", listOf("Все") + Task.categories) {
                    category = it
                }
                ChoiceMenu(order, listOf("По дате", "По алфавиту", "По статусу")) {
                    order = it
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize()) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
            } else if (tasks.isEmpty()) {
                Text(text = "Список задач пуст", modifier = Modifier.padding(16.dp))
            } else if (visibleTasks.isEmpty()) {
                Text(text = "Задачи не найдены", modifier = Modifier.padding(16.dp))
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 90.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = visibleTasks,
                        key = { it.id }
                    ) { task ->
                        SwipeTaskItem(
                            task = task,
                            onEdit = { editId = task.id },
                            onDelete = { viewModel.deleteTask(task) },
                            onToggle = {
                                viewModel.toggleTaskCompletion(task)
                            }
                        )
                    }
                }
            }
        }

        // Диалог добавления и редактирования задачи
        val selected = tasks.find { it.id == editId }
        if (showDialog || selected != null) {
            AddTaskDialog(
                task = selected,
                onSave = { title, group ->
                    if (selected == null) {
                        viewModel.addTask(title, group)
                    } else {
                        viewModel.editTask(selected, title, group)
                    }
                    showDialog = false
                    editId = null
                },
                onDismiss = {
                    showDialog = false
                    editId = null
                }
            )
        }
    }
}

/** Отбирает задачи по категории и названию и применяет выбранный порядок. */
private fun filterTasks(
    tasks: List<Task>,
    query: String,
    category: String,
    order: String
): List<Task> {
    val filtered = tasks.filter { task ->
        (category == "Все" || task.category == category) &&
            task.title.contains(query.trim(), ignoreCase = true)
    }

    return when (order) {
        "По алфавиту" -> filtered.sortedBy { it.title.lowercase() }
        "По статусу" -> filtered.sortedBy { it.isCompleted }
        else -> filtered.sortedByDescending { it.createdAt }
    }
}

/**
 * Выпадающее меню для выбора категории или сортировки.
 *
 * @param label Надпись на кнопке.
 * @param options Варианты выбора.
 * @param onSelect Обработчик выбора пункта.
 */
@Composable
private fun ChoiceMenu(
    label: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        TextButton(onClick = { expanded = true }) {
            Text(label)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item) },
                    onClick = {
                        onSelect(item)
                        expanded = false
                    }
                )
            }
        }
    }
}
