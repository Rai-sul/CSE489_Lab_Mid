package com.example.landmarks

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.IOException
import kotlin.math.roundToInt

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as App

    // The screens just watch these. They always come from the phone database.
    val landmarks = app.dao.landmarks().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val visits = app.dao.visits().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val messages = MutableSharedFlow<String>(extraBufferCapacity = 8)  // shown as Snackbar
    val error = MutableStateFlow<String?>(null)                        // shown as dialog
    val loading = MutableStateFlow(false)

    init {
        refresh()

        // Tell the user when a visit finishes
        viewModelScope.launch {
            var old = mapOf<Int, String>()
            visits.collect { list ->
                for (v in list) {
                    val before = old[v.id]
                    val wasOpen = before == "QUEUED" || before == "PENDING"
                    if (wasOpen && v.status == "DONE") {
                        messages.tryEmit("Visited ${v.landmarkTitle}: ${v.distance?.roundToInt() ?: "?"} m away")
                    }
                    if (wasOpen && v.status == "FAILED") {
                        error.value = "Visit to ${v.landmarkTitle} failed. ${v.note ?: ""}"
                    }
                }
                old = list.associate { it.id to it.status }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            loading.value = true
            try {
                app.repo.refreshLandmarks()
            } catch (e: IOException) {
                messages.tryEmit("Offline - showing saved data")
            } catch (e: Exception) {
                error.value = explain(e)
            }
            loading.value = false
        }
    }

    fun visit(landmark: LandmarkEntity, lat: Double, lon: Double) {
        viewModelScope.launch {
            app.dao.insertVisit(
                VisitEntity(
                    landmarkId = landmark.id,
                    landmarkTitle = landmark.title,
                    userLat = lat,
                    userLon = lon,
                    time = System.currentTimeMillis()
                )
            )
            scheduleVisitWork(app)  // the worker sends it as soon as there is internet
            messages.tryEmit("Visit saved. It will be sent as soon as the internet is available.")
        }
    }

    fun delete(landmark: LandmarkEntity) {
        viewModelScope.launch {
            try {
                app.repo.api.deleteLandmark(landmark.id)
                app.repo.refreshLandmarks()
                messages.tryEmit("${landmark.title} deleted")
            } catch (e: Exception) {
                error.value = explain(e)
            }
        }
    }

    fun addLandmark(title: String, lat: Double, lon: Double, imageUri: Uri?, onSuccess: () -> Unit) {
        viewModelScope.launch {
            try {
                var imagePart: MultipartBody.Part? = null
                if (imageUri != null) {
                    val bytes = withContext(Dispatchers.IO) {
                        app.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
                    }
                    if (bytes == null) {
                        error.value = "Could not read the image."
                        return@launch
                    }
                    if (bytes.size > 2 * 1024 * 1024) {
                        error.value = "The image is bigger than 2 MB. Please pick a smaller one."
                        return@launch
                    }
                    val type = app.contentResolver.getType(imageUri) ?: "image/jpeg"
                    imagePart = MultipartBody.Part.createFormData(
                        "image", "photo." + type.substringAfter('/'), bytes.toRequestBody(type.toMediaType())
                    )
                }
                val text = "text/plain".toMediaType()
                app.repo.api.createLandmark(
                    title.toRequestBody(text),
                    lat.toString().toRequestBody(text),
                    lon.toString().toRequestBody(text),
                    imagePart
                )
                messages.tryEmit("Landmark added")
                onSuccess()
                refresh()
            } catch (e: Exception) {
                error.value = explain(e)
            }
        }
    }

    private fun explain(e: Exception): String = when {
        e is HttpException && e.code() == 403 -> "Your API key is invalid or expired. Check API_KEY in Config.kt."
        e is IOException -> "No internet connection. Please try again when you are online."
        else -> e.message ?: "Something went wrong."
    }
}
