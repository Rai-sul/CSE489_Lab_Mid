package com.example.landmarks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
fun LandmarksScreen(vm: MainViewModel, landmarks: List<LandmarkEntity>) {
    var minText by remember { mutableStateOf("") }
    var highFirst by remember { mutableStateOf(true) }
    var visiting by remember { mutableStateOf<LandmarkEntity?>(null) }
    var deleting by remember { mutableStateOf<LandmarkEntity?>(null) }
    val loading by vm.loading.collectAsState()

    // Visit button -> get GPS -> save the visit
    val getGps = rememberLocationGetter { location ->
        val landmark = visiting
        if (landmark != null && location != null) {
            vm.visit(landmark, location.latitude, location.longitude)
        } else {
            vm.error.value = "Could not get your GPS location. Turn on location and allow the permission."
        }
    }

    // Filter by minimum score, then sort by score
    val minScore = minText.toDoubleOrNull() ?: Double.NEGATIVE_INFINITY
    val filtered = landmarks.filter { it.score >= minScore }
    val shown = if (highFirst) filtered.sortedByDescending { it.score } else filtered.sortedBy { it.score }

    Column(Modifier.fillMaxSize().padding(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedTextField(
                value = minText,
                onValueChange = { minText = it },
                label = { Text("Min score") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { highFirst = !highFirst }) { Text(if (highFirst) "Sort: high first" else "Sort: low first") }
            TextButton(onClick = { vm.refresh() }, enabled = !loading) { Text(if (loading) "..." else "Refresh") }
        }

        LazyColumn(Modifier.fillMaxSize()) {
            items(shown, key = { it.id }) { landmark ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = imageUrl(landmark.image),
                            contentDescription = landmark.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(80.dp)
                        )
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(landmark.title, style = MaterialTheme.typography.titleMedium)
                            Text("Score: ${"%.1f".format(landmark.score)}")
                        }
                        Column {
                            Button(onClick = { visiting = landmark; getGps() }) { Text("Visit") }
                            TextButton(onClick = { deleting = landmark }) { Text("Delete") }
                        }
                    }
                }
            }
        }
    }

    deleting?.let { landmark ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete landmark?") },
            text = { Text(landmark.title) },
            confirmButton = { TextButton(onClick = { vm.delete(landmark); deleting = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }
        )
    }
}
