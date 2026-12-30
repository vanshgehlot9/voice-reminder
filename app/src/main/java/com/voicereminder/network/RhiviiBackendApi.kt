package com.voicereminder.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.voicereminder.BuildConfig
import okhttp3.Interceptor
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class V1ProfileDto(
    val id: String,
    @Json(name = "display_name") val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val bio: String = "",
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    @Json(name = "preferred_language") val preferredLanguage: String = "en-IN",
    val timezone: String = "Asia/Kolkata",
    @Json(name = "default_companion_id") val defaultCompanionId: String? = null,
)

@JsonClass(generateAdapter = true)
data class V1CalendarPrefDto(
    @Json(name = "preview_mode") val previewMode: String = "WEEK",
)

@JsonClass(generateAdapter = true)
data class V1CompanionDto(
    val id: String,
    val slug: String,
    val name: String,
    val tagline: String = "",
    val description: String = "",
    val personality: String = "",
    val tone: String = "",
    val category: String = "",
    @Json(name = "avatar_ref") val avatarRef: String = "",
    val capabilities: List<String> = emptyList(),
    @Json(name = "is_available") val isAvailable: Boolean = true,
    @Json(name = "is_favourite") val isFavourite: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class V1VoiceParseRequest(
    val transcript: String,
    val timezone: String = "Asia/Kolkata",
    val language: String = "en-IN",
)

@JsonClass(generateAdapter = true)
data class V1VoiceParseResponse(
    @Json(name = "session_id") val sessionId: String,
    @Json(name = "transcript_id") val transcriptId: String,
    val intent: String,
    val title: String,
    @Json(name = "scheduled_at_iso") val scheduledAtIso: String? = null,
    @Json(name = "repeat_rule") val repeatRule: String = "none",
    val confidence: Float = 0f,
    @Json(name = "needs_confirmation") val needsConfirmation: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class V1StorageAssetDto(
    val id: String,
    @Json(name = "asset_id") val assetId: String,
    @Json(name = "public_id") val publicId: String,
    @Json(name = "resource_type") val resourceType: String,
    @Json(name = "asset_category") val assetCategory: String,
    @Json(name = "original_filename") val originalFilename: String = "",
    val format: String = "",
    @Json(name = "mime_type") val mimeType: String = "",
    @Json(name = "file_size") val fileSize: Long = 0L,
    val width: Int? = null,
    val height: Int? = null,
    val duration: Double? = null,
    @Json(name = "access_type") val accessType: String = "authenticated",
    val url: String? = null,
    @Json(name = "expires_at") val expiresAt: Long? = null,
)

@JsonClass(generateAdapter = true)
data class V1StorageUsageDto(
    @Json(name = "total_assets") val totalAssets: Int = 0,
    @Json(name = "total_bytes") val totalBytes: Long = 0L,
    @Json(name = "total_mb") val totalMb: Double = 0.0,
)

@JsonClass(generateAdapter = true)
data class V1SignedUrlDto(
    @Json(name = "asset_id") val assetId: String,
    val url: String,
    @Json(name = "access_type") val accessType: String,
    @Json(name = "expires_at") val expiresAt: Long? = null,
)

@JsonClass(generateAdapter = true)
data class V1ListResponse<T>(
    val items: List<T> = emptyList(),
    val total: Int = 0,
)

/**
 * Retrofit contract for the versioned RHIVII FastAPI backend (`/api/v1/`).
 * Uses verified Supabase JWT access tokens via Authorization header (never embeds service keys in APK).
 */
interface RhiviiBackendApi {

    @POST("api/v1/auth/profile")
    suspend fun bootstrapProfile(): Response<V1ProfileDto>

    @GET("api/v1/users/me")
    suspend fun getMe(): Response<V1ProfileDto>

    @PATCH("api/v1/users/me")
    suspend fun updateMe(@Body body: Map<String, Any?>): Response<Map<String, Any?>>

    @DELETE("api/v1/users/me")
    suspend fun deleteMe(): Response<Map<String, Any?>>

    @GET("api/v1/preferences/calendar")
    suspend fun getCalendarPreference(): Response<V1CalendarPrefDto>

    @PUT("api/v1/preferences/calendar")
    suspend fun setCalendarPreference(@Body body: V1CalendarPrefDto): Response<V1CalendarPrefDto>

    @GET("api/v1/companions")
    suspend fun getCompanions(
        @Query("category") category: String? = null,
        @Query("q") query: String? = null,
    ): Response<V1ListResponse<V1CompanionDto>>

    @POST("api/v1/companions/{id}/favourite")
    suspend fun toggleCompanionFavourite(@Path("id") companionId: String): Response<Map<String, Any?>>

    @POST("api/v1/voice/parse")
    suspend fun parseVoiceCommand(@Body body: V1VoiceParseRequest): Response<V1VoiceParseResponse>

    @GET("api/v1/tasks")
    suspend fun getTasks(@Query("category") category: String? = null): Response<Map<String, Any?>>

    @GET("api/v1/reminders")
    suspend fun getReminders(): Response<Map<String, Any?>>

    @GET("api/v1/notes")
    suspend fun getNotes(@Query("category") category: String? = null): Response<Map<String, Any?>>

    @GET("api/v1/habits")
    suspend fun getHabits(): Response<Map<String, Any?>>

    @GET("api/v1/nutrition/meals")
    suspend fun getMeals(@Query("day_key") dayKey: String): Response<Map<String, Any?>>

    @GET("api/v1/medicines")
    suspend fun getMedicines(): Response<Map<String, Any?>>

    @GET("api/v1/memory")
    suspend fun getMemories(): Response<Map<String, Any?>>

    @GET("api/v1/search")
    suspend fun search(@Query("q") query: String): Response<Map<String, Any?>>

    @GET("health")
    suspend fun healthCheck(): Response<HealthResponse>

    @GET("api/v1/notifications")
    suspend fun getNotifications(): Response<Map<String, Any?>>

    // ── Cloudinary Storage (authenticated via backend; ZERO secrets in APK) ──

    @Multipart
    @POST("api/v1/storage/upload")
    suspend fun uploadStorageAsset(
        @Part("category") category: RequestBody,
        @Part file: MultipartBody.Part,
    ): Response<V1StorageAssetDto>

    @POST("api/v1/storage/upload/signature")
    suspend fun createUploadSignature(
        @Body body: Map<String, String>,
    ): Response<Map<String, Any?>>

    @GET("api/v1/storage/assets")
    suspend fun listStorageAssets(
        @Query("category") category: String? = null,
    ): Response<V1ListResponse<V1StorageAssetDto>>

    @GET("api/v1/storage/assets/{assetId}/url")
    suspend fun getStorageSignedUrl(
        @Path("assetId") assetId: String,
        @Query("ttl_seconds") ttlSeconds: Int = 900,
    ): Response<V1SignedUrlDto>

    @DELETE("api/v1/storage/assets/{assetId}")
    suspend fun deleteStorageAsset(
        @Path("assetId") assetId: String,
    ): Response<Map<String, Any?>>

    @GET("api/v1/storage/usage")
    suspend fun getStorageUsage(): Response<V1StorageUsageDto>
}

/**
 * Built-in Retrofit client for RHIVII FastAPI `/api/v1/`.
 * Always uses compile-time [BuildConfig.BASE_URL] (never exposes an editable server URL in UI).
 */
object RhiviiBackendClient {
    @Volatile
    private var instance: RhiviiBackendApi? = null

    fun get(): RhiviiBackendApi = instance ?: synchronized(this) {
        instance ?: build().also { instance = it }
    }

    private fun build(): RhiviiBackendApi {
        val authInterceptor = Interceptor { chain ->
            val token = AuthManager.accessToken
            val req = chain.request().newBuilder().apply {
                if (!token.isNullOrBlank() && token != "lightweight_dummy_token") {
                    header("Authorization", "Bearer $token")
                }
            }.build()
            chain.proceed(req)
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        return Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(RhiviiBackendApi::class.java)
    }
}
