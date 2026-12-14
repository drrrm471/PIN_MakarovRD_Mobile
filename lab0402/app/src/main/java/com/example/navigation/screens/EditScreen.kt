package com.example.navigation.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.navigation.data.getSampleUsers

/**
 * Экран редактирования имени пользователя.
 *
 * @param userId Идентификатор пользователя.
 * @param navController Контроллер навигации для возврата в профиль.
 * @param modifier Модификатор для настройки внешнего вида.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(
    userId: Int,
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val user = getSampleUsers().find { it.id == userId }
    val names = remember {
        navController.currentBackStackEntry?.let {
            navController.getBackStackEntry("user_list").savedStateHandle
        }
    }
    var draft by rememberSaveable {
        mutableStateOf(names?.get<String>("name_$userId") ?: user?.name.orEmpty())
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Редактирование") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            if (user == null) {
                Text(text = "Пользователь не найден")
            } else {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Имя и фамилия") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        names?.set("name_$userId", draft.trim())
                        navController.popBackStack()
                    },
                    enabled = draft.isNotBlank()
                ) {
                    Text(text = "Сохранить")
                }

                TextButton(
                    onClick = { navController.popBackStack() }
                ) {
                    Text(text = "Отмена")
                }
            }
        }
    }
}

/** Предпросмотр экрана редактирования. */
@Preview(showBackground = true)
@Composable
private fun EditScreenPreview() {
    EditScreen(userId = 1, navController = rememberNavController())
}
