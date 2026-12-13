package com.example.profile.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.profile.data.User
import com.example.profile.ui.components.ActionButtons
import com.example.profile.ui.components.Avatar
import com.example.profile.ui.components.ProfileInfo
import com.example.profile.ui.theme.ProfileTheme

/**
 * Основной экран профиля пользователя.
 *
 * @param user Исходные данные пользователя.
 * @param modifier Модификатор для настройки внешнего вида.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Composable
fun ProfileScreen(
    user: User = User(),
    modifier: Modifier = Modifier
) {
    val initialUser = user
    var isSubscribed by remember { mutableStateOf(user.isSubscribed) }
    var clicks by remember { mutableStateOf(0) }
    var name by remember { mutableStateOf(user.name) }
    var dark by remember { mutableStateOf(false) }

    ProfileTheme(dark = dark) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState()),
            color = MaterialTheme.colorScheme.background
        ) {
            val user = initialUser.copy(
                name = name,
                isSubscribed = isSubscribed,
                followers = when {
                    isSubscribed == initialUser.isSubscribed -> initialUser.followers
                    isSubscribed -> initialUser.followers + 1
                    else -> initialUser.followers - 1
                }
            )

            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Аватар
                Avatar()

                // Информация о пользователе
                ProfileInfo(user = user)

                TextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Имя") },
                    singleLine = true
                )

                // Разделитель
                Divider()

                // Кнопки действий
                ActionButtons(
                    isSubscribed = user.isSubscribed,
                    onSubscribeClick = { isSubscribed = !isSubscribed },
                    onResetClick = { name = initialUser.name }
                )

                Text(text = "Количество нажатий: $clicks")
                Button(
                    onClick = { clicks++ }
                ) {
                    Text(text = "+")
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(text = "Тёмная тема")
                    Switch(
                        checked = dark,
                        onCheckedChange = { dark = it }
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileScreenPreview() {
    ProfileScreen()
}
