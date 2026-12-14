package com.example.navigation.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.navigation.components.UserCard
import com.example.navigation.data.getSampleUsers

/**
 * Экран со списком пользователей.
 *
 * @param navController Контроллер навигации для переходов.
 * @param modifier Модификатор для настройки внешнего вида.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserListScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val users = getSampleUsers()
    val context = LocalContext.current
    val names = remember {navController.currentBackStackEntry?.savedStateHandle }
    val listState = rememberSaveable(saver = LazyListState.Saver) {
        LazyListState()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Список пользователей") }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState
            ) {
                items(users) { user ->
                    val name = names?.get<String>("name_${user.id}") ?: user.name

                    UserCard(
                        user = user.copy(name = name),
                        onClick = {
                            navController.navigate("user_detail/${user.id}")
                            Toast.makeText(context, "Открыт профиль", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }
}

/** Предпросмотр экрана списка. */
@Preview(showBackground = true)
@Composable
private fun UserListScreenPreview() {
    UserListScreen(navController = rememberNavController())
}
