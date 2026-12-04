package com.example.myapplication.ui.theme

import androidx.compose.ui.graphics.Color

val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)


object AppColors {
    // Цвета для Compose UI
    val PrimaryBlue = Color(0xFF1976D2)
    val ErrorRed = Color(0xFFD32F2F)
    val TextDark = Color(0xFF1C1B1F)
    val BackgroundLight = Color(0xFFFFFBFE)

    // Цвета для Yandex MapKit (Android Color Int)
    object MapKit {
        val POLYLINE_COLOR: Int = android.graphics.Color.parseColor("#1976D2")
        val POLYLINE_WIDTH: Float = 5f
    }
}