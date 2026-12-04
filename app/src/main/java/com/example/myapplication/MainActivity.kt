package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import com.yandex.mapkit.MapKitFactory
import androidx.compose.ui.Modifier

class MainActivity : ComponentActivity() {
    private val viewModel = MapViewModel()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        MapKitFactory.setApiKey("aa71fed9-97a4-41b6-ac1c-8ea7afb601f7")
        MapKitFactory.initialize(this)
        viewModel.initSearch(this)
        setContent {
            MapScreen(
                modifier = Modifier.fillMaxSize(),
                viewModel = viewModel
            )
        }
    }
    override fun onStart() {
        super.onStart()
        MapKitFactory.getInstance().onStart()
    }

    override fun onStop() {
        MapKitFactory.getInstance().onStop()
        super.onStop()
    }
}

