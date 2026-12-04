package com.example.myapplication

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.yandex.mapkit.geometry.BoundingBox
import com.yandex.mapkit.geometry.Geometry
import com.yandex.mapkit.geometry.Point
import com.yandex.mapkit.search.Response
import com.yandex.mapkit.search.SearchFactory
import com.yandex.mapkit.search.SearchManager
import com.yandex.mapkit.search.SearchManagerType
import com.yandex.mapkit.search.SearchOptions
import com.yandex.mapkit.search.SearchType
import com.yandex.mapkit.search.Session
import com.yandex.runtime.Error
import com.yandex.runtime.network.NetworkError
import com.yandex.runtime.network.RemoteError
import java.util.Locale

class MapViewModel : ViewModel() {

    companion object {
        private const val TAG = "MapViewModel"
    }

    var state by mutableStateOf(MapState())
        private set

    private var searchSession: Session? = null
    private var searchManager: SearchManager? = null
    private var appContext: Context? = null

    data class MapState(
        val points: List<Point> = emptyList(),
        val distanceText: String = "",
        // Точка, к которой нужно переместить камеру (только при поиске)
        val cameraTarget: Point? = null
    )

    fun initSearch(context: Context) {
        appContext = context.applicationContext
        try {
            searchManager = SearchFactory.getInstance().createSearchManager(SearchManagerType.COMBINED)
            Log.d(TAG, "SearchManager initialized successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize SearchManager", e)
        }
    }

    // Добавляем параметр moveCamera: при тапе — false, при поиске — true
    fun addPoint(point: Point, moveCamera: Boolean = false) {
        Log.d(TAG, "Adding point: ${point.latitude}, ${point.longitude}, moveCamera=$moveCamera")
        val newPoints = state.points + point
        val newText = calculateDistanceText(newPoints)
        state = state.copy(
            points = newPoints,
            distanceText = newText,
            cameraTarget = if (moveCamera) point else null
        )
    }

    // Вызывается из UI после того, как камера была перемещена
    fun onCameraMovedToTarget() {
        state = state.copy(cameraTarget = null)
    }

    fun clearMap() {
        Log.d(TAG, "Clearing map")
        state = state.copy(points = emptyList(), distanceText = "", cameraTarget = null)
    }

    fun searchAddress(query: String) {
        Log.d(TAG, "Searching for: $query")

        if (query.isBlank()) {
            showToast("Введите адрес для поиска")
            return
        }

        searchSession?.cancel()

        if (searchManager == null) {
            Log.w(TAG, "SearchManager is null, reinitializing...")
            try {
                searchManager = SearchFactory.getInstance().createSearchManager(SearchManagerType.COMBINED)
            } catch (e: Exception) {
                Log.e(TAG, "Reinitialization failed", e)
                showToast("Ошибка инициализации поиска")
                return
            }
        }

        val manager = searchManager ?: return

        val southWest = Point(-90.0, -180.0)
        val northEast = Point(90.0, 180.0)
        val boundingBox = BoundingBox(southWest, northEast)
        val geometry = Geometry.fromBoundingBox(boundingBox)

        searchSession = manager.submit(
            query,
            geometry,
            SearchOptions().apply {
                searchTypes = SearchType.GEO.value
            },
            object : Session.SearchListener {
                override fun onSearchResponse(response: Response) {
                    val children = response.collection.children
                    if (children.isEmpty()) {
                        showToast("Ничего не найдено")
                        return
                    }

                    val obj = children.firstOrNull()?.obj
                    if (obj == null) {
                        showToast("Не удалось получить данные")
                        return
                    }

                    val point = obj.geometry.firstOrNull()?.point
                    if (point == null) {
                        showToast("Не удалось получить координаты")
                        return
                    }

                    Log.d(TAG, "Found: ${obj.name} at ${point.latitude}, ${point.longitude}")
                    // moveCamera = true — камера переместится к найденной точке
                    addPoint(point, moveCamera = true)
                }

                override fun onSearchError(error: Error) {
                    Log.e(TAG, "Search error: $error")
                    val errorMessage = when (error) {
                        is NetworkError -> "Нет подключения к интернету"
                        is RemoteError -> "Ошибка сервера Яндекс.Карт"
                        else -> "Ошибка поиска: ${error.javaClass.simpleName}"
                    }
                    showToast(errorMessage)
                }
            }
        )
    }

    private fun showToast(message: String) {
        appContext?.let { context ->
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun calculateDistanceText(points: List<Point>): String {
        if (points.size < 2) return ""

        val p1 = points[points.size - 2]
        val p2 = points.last()

        val result = FloatArray(1)
        android.location.Location.distanceBetween(
            p1.latitude, p1.longitude,
            p2.latitude, p2.longitude,
            result
        )

        val meters = result[0]
        return if (meters >= 1000) {
            String.format(Locale.getDefault(), "%.2f км", meters / 1000)
        } else {
            String.format(Locale.getDefault(), "%.0f м", meters)
        }
    }
}