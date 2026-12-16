package com.example.todolist

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.todolist.data.local.AppDatabase
import com.example.todolist.data.remote.RetrofitClient
import com.example.todolist.data.repository.TaskRepository
import com.example.todolist.ui.TaskListScreen
import com.example.todolist.theme.ToDoListTheme
import com.example.todolist.viewmodel.TaskViewModel
import com.example.todolist.viewmodel.TaskViewModelFactory

/** Создаёт репозиторий и открывает список задач. */
class MainActivity : ComponentActivity() {

    /** Устанавливает интерфейс при создании Activity. */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val repository = TaskRepository(
            taskDao = AppDatabase.getInstance(this).taskDao(),
            apiService = RetrofitClient.apiService
        )

        setContent {
            ToDoListTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val viewModel: TaskViewModel = viewModel(
                        factory = TaskViewModelFactory(repository)
                    )
                    TaskListScreen(viewModel = viewModel)
                }
            }
        }
    }
}
