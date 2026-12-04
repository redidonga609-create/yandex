package com.example.myapplication

import android.annotation.SuppressLint
import android.view.MotionEvent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.yandex.mapkit.geometry.Polyline
import com.yandex.mapkit.map.CameraPosition
import com.yandex.mapkit.map.InputListener
import com.yandex.mapkit.map.MapObjectCollection
import com.yandex.mapkit.mapview.MapView
import com.example.myapplication.ui.theme.AppColors
import java.lang.ref.WeakReference

@SuppressLint("ClickableViewAccessibility")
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
                placeholder = { Text("Введите адрес...", style = AppTypography.InputText) },
                singleLine = true,
                textStyle = AppTypography.InputText
            )
            Button(onClick = { viewModel.searchAddress(searchQuery) }) {
                Text("Найти", style = AppTypography.ButtonText)
            }
        }

        if (distanceText.isNotEmpty()) {
            Text(
                text = "Расстояние: $distanceText",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                style = AppTypography.DistanceText,
                color = AppColors.PrimaryBlue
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

                        // Перехватываем события через dispatchTouchEvent
                        setOnTouchListener { _, event ->
                            if (event.action == MotionEvent.ACTION_SCROLL) {
                                handleScroll(event)
                                true // Потребляем событие
                            } else {
                                false // Передаём дальше (тапы, жесты)
                            }
                        }
                    }
                },
                update = { _ ->
                    val collection = mapObjectCollection ?: return@AndroidView
                    val mapView = mapViewRef ?: return@AndroidView

                    collection.clear()

                    points.forEach { point ->
                        collection.addPlacemark().apply {
                            geometry = point
                        }
                    }

                    if (points.size >= 2) {
                        val lastPoint = points.last()
                        val prevPoint = points[points.size - 2]

                        val polyline = collection.addPolyline()
                        polyline.geometry = Polyline(listOf(prevPoint, lastPoint))

                        @Suppress("DEPRECATION")
                        polyline.setStrokeColor(AppColors.MapKit.POLYLINE_COLOR)
                        @Suppress("DEPRECATION")
                        polyline.setStrokeWidth(AppColors.MapKit.POLYLINE_WIDTH)
                    }

                    if (cameraTarget != null) {
                        @Suppress("DEPRECATION")
                        val currentPos = mapView.map.cameraPosition
                        @Suppress("DEPRECATION")
                        mapView.map.move(
                            CameraPosition(
                                cameraTarget,
                                currentPos.zoom,
                                currentPos.azimuth,
                                currentPos.tilt
                            )
                        )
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
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.ErrorRed)
                ) {
                    Text("Очистить", style = AppTypography.ButtonText)
                }
            }
        }
    }
}

// Функция обработки скролла вынесена отдельно
private fun MapView.handleScroll(event: MotionEvent) {
    @Suppress("DEPRECATION")
    val currentZoom = map.cameraPosition.zoom
    val scrollValue = event.getAxisValue(MotionEvent.AXIS_VSCROLL)

    // Прокрутка вверх — приближение, вниз — отдаление
    val zoomStep = 0.5f // Более плавный зум
    val newZoom = if (scrollValue > 0) {
        (currentZoom + zoomStep).coerceAtMost(21f)
    } else {
        (currentZoom - zoomStep).coerceAtLeast(2f)
    }

    @Suppress("DEPRECATION")
    map.move(
        CameraPosition(
            map.cameraPosition.target,
            newZoom,
            map.cameraPosition.azimuth,
            map.cameraPosition.tilt
        )
    )
}