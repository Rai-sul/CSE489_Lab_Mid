package com.example.landmarks

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
fun AddScreen(vm: MainViewModel) {
    var title by remember { mutableStateOf("") }
    var lat by remember { mutableStateOf("") }
    var lon by remember { mutableStateOf("") }
    var image by remember { mutableStateOf<Uri?>(null) }
    var showGpsError by remember { mutableStateOf(false) }

    val getGps = rememberLocationGetter { location ->
        if (location != null) {
            lat = location.latitude.toString()
            lon = location.longitude.toString()
        } else if (showGpsError) {
            vm.error.value = "Could not get your GPS location. Turn on location and allow the permission."
        }
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { image = it }

    // Fill latitude/longitude automatically when this tab opens
    LaunchedEffect(Unit) { getGps() }

    Column(
        Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Add a landmark", style = MaterialTheme.typography.titleLarge)

        OutlinedTextField(title, { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            lat, { lat = it }, label = { Text("Latitude") }, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )
        OutlinedTextField(
            lon, { lon = it }, label = { Text("Longitude") }, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )
        OutlinedButton(onClick = { showGpsError = true; getGps() }) { Text("Use my GPS location") }

        OutlinedButton(onClick = {
            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }) { Text(if (image == null) "Pick image" else "Change image") }

        image?.let {
            AsyncImage(
                model = it, contentDescription = "Selected image", contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(160.dp)
            )
        }

        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val latitude = lat.toDoubleOrNull()
                val longitude = lon.toDoubleOrNull()
                if (title.isBlank() || latitude == null || longitude == null) {
                    vm.error.value = "Please fill in title, latitude and longitude."
                } else {
                    vm.addLandmark(title.trim(), latitude, longitude, image) {
                        title = ""
                        image = null
                    }
                }
            }
        ) { Text("Save landmark") }
    }
}
