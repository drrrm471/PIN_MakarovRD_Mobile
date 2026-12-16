package com.example.todolist.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.todolist.data.local.Task
import com.example.todolist.ui.components.SwipeTaskItem
import com.example.todolist.viewmodel.TaskViewModel

/**
 * Показывает задачи из кеша и состояние сетевых запросов.
 *
 * @param viewModel Модель экрана задач.
 * @param modifier Модификатор для настройки внешнего вида.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier
) {
    val tasks by viewModel.tasks.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    var showDialog by rememberSaveable { mutableStateOf(false) }
    var editId by rememberSaveable { mutableStateOf<Int?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Все") }
    var order by rememberSaveable { mutableStateOf("По дате") }

    val visibleTasks = remember(tasks, query, category, order) {
        filterTasks(tasks, query, category, order)
    }

    val page by viewModel.lastPage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Обработка ошибок
    if (errorMessage != null) {
        LaunchedEffect(errorMessage) {
            val result = snackbarHostState.showSnackbar(
                message = errorMessage.orEmpty(),
                actionLabel = "Повторить",
                duration = SnackbarDuration.Long
            )
            viewModel.clearError()
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.refresh()
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Список задач") },
                actions = {
                    if (isRefreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Обновить"
                        )
                    }
                }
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Задач: ${visibleTasks.size}")
                if (page?.hasMore == true) {
                    TextButton(
                        onClick = { viewModel.nextPage() },
                        enabled = !isRefreshing
                    ) {
                        Text("Загрузить ещё")
                    }
                }
            }
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    isLoading && tasks.isEmpty() -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    tasks.isEmpty() -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Список задач пуст")
                            Button(
                                onClick = { viewModel.refresh() },
                                modifier = Modifier.padding(top = 16.dp)
                            ) {
                                Text("Загрузить из сети")
                            }
                        }
                    }
                    visibleTasks.isEmpty() -> {
                        Text("Задачи не найдены", modifier = Modifier.align(Alignment.Center))
                    }
                    else -> {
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
