package com.example.navigation.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.navigation.components.DetailCard
import com.example.navigation.data.getSampleUsers

/**
 * Детальный экран пользователя.
 *
 * @param userId Идентификатор пользователя (передаётся через навигацию).
 * @param navController Контроллер навигации для возврата.
 * @param modifier Модификатор для настройки внешнего вида.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserDetailScreen(
    userId: Int,
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val user = getSampleUsers().find { it.id == userId }
    val names = remember { navController.previousBackStackEntry?.savedStateHandle }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Профиль пользователя") },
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            if (user == null) {
                Text(text = "Пользователь не найден")
            } else {
                val name = names?.get<String>("name_$userId") ?: user.name

                DetailCard(user = user.copy(name = name))

                Button(
                    onClick = { navController.navigate("edit/$userId") }
                ) {
                    Text(text = "Редактировать")
                }
            }
        }
    }
}

/** Предпросмотр экрана профиля. */
@Preview(showBackground = true)
@Composable
private fun UserDetailScreenPreview() {
    UserDetailScreen(userId = 1, navController = rememberNavController())
}
