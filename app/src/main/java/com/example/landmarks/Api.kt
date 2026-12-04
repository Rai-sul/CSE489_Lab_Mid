package com.example.landmarks

import com.google.gson.annotations.SerializedName
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query

// ---- What the server sends / expects ----
data class ApiLandmark(
    val id: Int,
    val title: String?,
    val lat: Double?,
    val lon: Double?,
    val image: String?,
    @SerializedName("visit_count") val visitCount: Int?,
    val score: Double?
)

data class VisitBody(
    @SerializedName("landmark_id") val landmarkId: Int,
    @SerializedName("user_lat") val userLat: Double,
    @SerializedName("user_lon") val userLon: Double
)

data class JobResponse(@SerializedName("job_id") val jobId: Int, val status: String?)

// status is "pending", "done" or "failed"
data class JobStatus(val status: String?, val distance: Double?, val error: String?)

interface Api {
    @GET("api.php?action=get_landmarks")
    suspend fun getLandmarks(): List<ApiLandmark>

    @POST("api.php?action=visit_landmark")
    suspend fun visitLandmark(@Body body: VisitBody): JobResponse

    @GET("api.php?action=get_job_status")
    suspend fun getJobStatus(@Query("job_id") jobId: Int): JobStatus

    @Multipart
    @POST("api.php?action=create_landmark")
    suspend fun createLandmark(
        @Part("title") title: RequestBody,
        @Part("lat") lat: RequestBody,
        @Part("lon") lon: RequestBody,
        @Part image: MultipartBody.Part?
    ): ResponseBody

    @FormUrlEncoded
    @POST("api.php?action=delete_landmark")
    suspend fun deleteLandmark(@Field("id") id: Int): ResponseBody
}

fun createApi(): Api {
    val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            // add ?key=YOUR_KEY to every request
            val url = chain.request().url.newBuilder().addQueryParameter("key", API_KEY).build()
            chain.proceed(chain.request().newBuilder().url(url).build())
        }
        .build()
    return Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(Api::class.java)
}
