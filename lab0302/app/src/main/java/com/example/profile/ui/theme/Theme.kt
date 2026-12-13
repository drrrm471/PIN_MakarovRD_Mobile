package com.example.profile.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview

/**
 * Выбирает палитру Material 3.
 * @param dark Включает тёмные цвета.
 * @param content Содержимое темы.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Composable
fun ProfileTheme(dark: Boolean = false, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme(), content = content)
}

/**
 * Образец тёмной палитры.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @since 2026-12-13
 */
@Preview
@Composable
private fun ThemePreview() {
    ProfileTheme(true) { Surface { Text("Профиль") } }
}
