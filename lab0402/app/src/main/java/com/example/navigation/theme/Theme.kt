package com.example.navigation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * Применяет тему Material 3 к содержимому.
 *
 * @param content Содержимое темы.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Composable
fun NavigationTheme(content: @Composable () -> Unit) {
    MaterialTheme(content = content)
}
