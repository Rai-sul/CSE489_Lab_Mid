package com.example.landmarks

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun ActivityScreen(visits: List<VisitEntity>) {
    if (visits.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No visits yet") }
        return
    }
    LazyColumn(Modifier.fillMaxSize().padding(8.dp)) {
        items(visits, key = { it.id }) { v ->
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text(v.landmarkTitle, style = MaterialTheme.typography.titleMedium)
                    Text("Time: ${formatTime(v.time)}")
                    Text(
                        when (v.status) {
                            "DONE" -> "Distance: ${v.distance?.roundToInt() ?: "?"} m"
                            "FAILED" -> "Failed. ${v.note ?: ""}"
                            "PENDING" -> "Server is calculating the distance..."
                            else -> "Waiting to be sent (needs internet)..."
                        }
                    )
                }
            }
        }
    }
}
