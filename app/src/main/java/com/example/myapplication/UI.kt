package com.example.myapplication

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.yandex.mapkit.geometry.Polyline
import com.yandex.mapkit.map.CameraPosition
import com.yandex.mapkit.map.InputListener
import com.yandex.mapkit.map.MapObjectCollection
import com.yandex.mapkit.mapview.MapView
import java.lang.ref.WeakReference

@Composable
fun MapScreen(modifier: Modifier = Modifier, viewModel: MapViewModel) {
    var searchQuery by remember { mutableStateOf("") }
    var mapObjectCollection by remember { mutableStateOf<MapObjectCollection?>(null) }
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }

    val inputListener = remember {
        object : InputListener {
            override fun onMapTap(
                map: com.yandex.mapkit.map.Map,
                point: com.yandex.mapkit.geometry.Point
            ) {
                // moveCamera = false — камера НЕ двигается при тапе
                viewModel.addPoint(point, moveCamera = false)
            }

            override fun onMapLongTap(
                map: com.yandex.mapkit.map.Map,
                point: com.yandex.mapkit.geometry.Point
            ) {
                viewModel.addPoint(point, moveCamera = false)
            }
        }
    }

    val points = viewModel.state.points
    val distanceText = viewModel.state.distanceText
    val cameraTarget = viewModel.state.cameraTarget

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Введите адрес...") },
                singleLine = true
            )
            Button(onClick = { viewModel.searchAddress(searchQuery) }) {
                Text("Найти")
            }
        }

        if (distanceText.isNotEmpty()) {
            Text(
                text = "Расстояние: $distanceText",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            AndroidView(
                factory = { context ->
                    MapView(context).apply {
                        mapViewRef = this

                        @Suppress("DEPRECATION")
                        map.addInputListener(WeakReference(inputListener))

                        @Suppress("DEPRECATION")
                        mapObjectCollection = map.mapObjects.addCollection()
                    }
                },
                update = { _ ->
                    val collection = mapObjectCollection ?: return@AndroidView
                    val mapView = mapViewRef ?: return@AndroidView

                    collection.clear()

                    // Рисуем маркеры
                    points.forEach { point ->
                        collection.addPlacemark().apply {
                            geometry = point
                        }
                    }

                    // Рисуем линию между двумя последними точками
                    if (points.size >= 2) {
                        val lastPoint = points.last()
                        val prevPoint = points[points.size - 2]

                        val polyline = collection.addPolyline()
                        polyline.geometry = Polyline(listOf(prevPoint, lastPoint))
                        @Suppress("DEPRECATION")
                        polyline.setStrokeColor(android.graphics.Color.BLUE)
                        @Suppress("DEPRECATION")
                        polyline.setStrokeWidth(5f)
                    }

                    // Перемещаем камеру ТОЛЬКО если есть цель от поиска
                    // При этом сохраняем ТЕКУЩИЙ зум, азимут и наклон
                    if (cameraTarget != null) {
                        @Suppress("DEPRECATION")
                        val currentPos = mapView.map.cameraPosition
                        @Suppress("DEPRECATION")
                        mapView.map.move(
                            CameraPosition(
                                cameraTarget,
                                currentPos.zoom,      // Сохраняем текущий зум
                                currentPos.azimuth,   // Сохраняем текущий поворот
                                currentPos.tilt       // Сохраняем текущий наклон
                            )
                        )
                        // Сбрасываем цель, чтобы камера не двигалась при следующих тапах
                        viewModel.onCameraMovedToTarget()
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            if (points.isNotEmpty()) {
                Button(
                    onClick = { viewModel.clearMap() },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("Очистить")
                }
            }
        }
    }
}