package com.example.landmarks

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun imageUrl(path: String?): String? =
    if (path.isNullOrBlank()) null else BASE_URL + path.trimStart('/')

fun formatTime(millis: Long): String =
    SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(millis))

@SuppressLint("MissingPermission")
fun getLocation(context: Context, onResult: (Location?) -> Unit) {
    try {
        LocationServices.getFusedLocationProviderClient(context)
            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { onResult(it) }
            .addOnFailureListener { onResult(null) }
    } catch (e: SecurityException) {
        onResult(null)
    }
}

// Returns a function. Call it to: ask permission (if needed) -> read GPS -> call onResult.
// onResult gets null if permission was denied or GPS is unavailable.
@Composable
fun rememberLocationGetter(onResult: (Location?) -> Unit): () -> Unit {
    val context = LocalContext.current
    val latestOnResult = rememberUpdatedState(onResult)
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) getLocation(context) { latestOnResult.value(it) } else latestOnResult.value(null)
    }
    return {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) getLocation(context) { latestOnResult.value(it) }
        else permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
    }
}
