package com.example.todolist.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.todolist.data.local.Task

/**
 * Диалог создания и редактирования задачи.
 *
 * @param task Текущая задача или null при создании.
 * @param onSave Передаёт название и категорию в модель экрана.
 * @param onDismiss Закрывает диалог без сохранения.
 */
@Composable
fun AddTaskDialog(
    task: Task?,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var newTaskTitle by rememberSaveable(task?.id) { mutableStateOf(task?.title.orEmpty()) }
    var category by rememberSaveable(task?.id) { mutableStateOf(task?.category ?: "Личное") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (task == null) "Новая задача" else "Изменить задачу") },
        text = {
            Column {
                OutlinedTextField(
                    value = newTaskTitle,
                    onValueChange = { newTaskTitle = it },
                    label = { Text("Название задачи") },
                    singleLine = true
                )
                Text(text = "Категория", modifier = Modifier.padding(top = 12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Task.categories.forEach { item ->
                        FilterChip(
                            selected = category == item,
                            onClick = { category = item },
                            label = { Text(item) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(newTaskTitle.trim(), category) },
                enabled = newTaskTitle.isNotBlank()
            ) {
                Text(if (task == null) "Добавить" else "Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}
