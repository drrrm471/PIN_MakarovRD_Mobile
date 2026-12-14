package com.example.navigation.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.navigation.R
import com.example.navigation.data.User

/**
 * Показывает аватар и контактные данные выбранного пользователя.
 *
 * @param user Данные пользователя.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Composable
fun DetailCard(user: User) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.person),
            contentDescription = "Аватар пользователя",
            modifier = Modifier.size(100.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = user.name,
            style = MaterialTheme.typography.headlineSmall
        )
        Text(text = "Возраст: ${user.age} лет")
        Text(text = "Город: ${user.city}")
        Text(text = "Email: ${user.email}")
    }
}
