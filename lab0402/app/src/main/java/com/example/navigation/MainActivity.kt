package com.example.navigation

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.navigation.navigation.NavGraph
import com.example.navigation.theme.NavigationTheme

/**
 * Главная Activity приложения.
 * Использует NavGraph для управления навигацией между экранами.
 *
 * @author Макаров Р. Д. (ПИН-б-о-24-1)
 * @version 1.0
 * @since 2026-12-13
 */
class MainActivity : ComponentActivity() {

    /**
     * Создаёт интерфейс и записывает событие в журнал.
     * @param savedInstanceState Сохранённое состояние или null при первом запуске.
     *
     * @author Макаров Р. Д. (ПИН-б-о-24-1)
     * @since 2026-12-13
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d("Lab04", "onCreate")
        setContent {
            NavigationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    NavGraph()
                }
            }
        }
    }

    /**
     * Записывает переход Activity в видимое состояние.
     *
     * @author Макаров Р. Д. (ПИН-б-о-24-1)
     * @since 2026-12-13
     */
    override fun onStart() {
        super.onStart()
        Log.d("Lab04", "onStart")
    }

    /**
     * Отмечает готовность Activity к взаимодействию с пользователем.
     *
     * @author Макаров Р. Д. (ПИН-б-о-24-1)
     * @since 2026-12-13
     */
    override fun onResume() {
        super.onResume()
        Log.d("Lab04", "onResume")
    }

    /**
     * Регистрирует приостановку Activity.
     *
     * @author Макаров Р. Д. (ПИН-б-о-24-1)
     * @since 2026-12-13
     */
    override fun onPause() {
        super.onPause()
        Log.d("Lab04", "onPause")
    }

    /**
     * Отмечает момент, когда Activity перестаёт быть видимой.
     *
     * @author Макаров Р. Д. (ПИН-б-о-24-1)
     * @since 2026-12-13
     */
    override fun onStop() {
        super.onStop()
        Log.d("Lab04", "onStop")
    }

    /**
     * Регистрирует повторный запуск после остановки.
     *
     * @author Макаров Р. Д. (ПИН-б-о-24-1)
     * @since 2026-12-13
     */
    override fun onRestart() {
        super.onRestart()
        Log.d("Lab04", "onRestart")
    }

    /**
     * Записывает событие уничтожения Activity.
     *
     * @author Макаров Р. Д. (ПИН-б-о-24-1)
     * @since 2026-12-13
     */
    override fun onDestroy() {
        super.onDestroy()
        Log.d("Lab04", "onDestroy")
    }
}
