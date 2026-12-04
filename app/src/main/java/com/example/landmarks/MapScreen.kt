package com.example.landmarks

import android.graphics.drawable.GradientDrawable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@Composable
fun MapScreen(landmarks: List<LandmarkEntity>) {
    Box(Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                MapView(context).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    controller.setZoom(7.0)
                    controller.setCenter(GeoPoint(23.685, 90.356))  // Bangladesh
                }
            },
            update = { map ->
                map.overlays.clear()
                val low = landmarks.minOfOrNull { it.score } ?: 0.0
                val high = landmarks.maxOfOrNull { it.score } ?: 0.0
                for (l in landmarks) {
                    val marker = Marker(map)
                    marker.position = GeoPoint(l.lat, l.lon)
                    marker.title = l.title                                       // shown when tapped
                    marker.snippet = "Score: ${"%.1f".format(l.score)}  |  Visits: ${l.visitCount}"
                    marker.icon = dot(scoreColor(l.score, low, high))
                    marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    map.overlays.add(marker)
                }
                map.invalidate()
            }
        )
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            shadowElevation = 6.dp
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(
                    "Marker score",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Red = low  ·  Yellow = medium  ·  Green = high",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// low score -> red (hue 0), high score -> green (hue 120)
private fun scoreColor(score: Double, low: Double, high: Double): Int {
    val fraction = if (high > low) ((score - low) / (high - low)).toFloat() else 1f
    return android.graphics.Color.HSVToColor(floatArrayOf(fraction * 120f, 1f, 0.9f))
}

private fun dot(color: Int) = GradientDrawable().apply {
    shape = GradientDrawable.OVAL
    setColor(color)
    setSize(50, 50)
    setStroke(4, android.graphics.Color.WHITE)
}
