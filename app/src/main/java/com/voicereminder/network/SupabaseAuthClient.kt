package com.voicereminder.network

import com.voicereminder.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class SupabaseAuthResult(
    val success: Boolean,
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val userId: String? = null,
    val email: String? = null,
    val fullName: String? = null,
    val requiresEmailConfirmation: Boolean = false,
    val errorMessage: String? = null,
)

/**
 * Direct Supabase Auth REST client using ONLY the public publishable/anon key.
 * NEVER embed the Supabase service-role / secret key in the Android APK.
 */
object SupabaseAuthClient {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun signIn(email: String, password: String): SupabaseAuthResult = withContext(Dispatchers.IO) {
        val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/auth/v1/token?grant_type=password"
        val bodyJson = JSONObject().apply {
            put("email", email.trim())
            put("password", password)
        }
        val req = Request.Builder()
            .url(url)
            .post(bodyJson.toString().toRequestBody(jsonMedia))
            .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
            .addHeader("Content-Type", "application/json")
            .build()

        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(raw) }.getOrNull()
                if (resp.isSuccessful && json != null) {
                    val user = json.optJSONObject("user")
                    val meta = user?.optJSONObject("user_metadata")
                    SupabaseAuthResult(
                        success = true,
                        accessToken = json.optString("access_token").takeIf { it.isNotBlank() },
                        refreshToken = json.optString("refresh_token").takeIf { it.isNotBlank() },
                        userId = user?.optString("id")?.takeIf { it.isNotBlank() },
                        email = user?.optString("email")?.takeIf { it.isNotBlank() } ?: email.trim(),
                        fullName = meta?.optString("full_name")?.takeIf { it.isNotBlank() },
                    )
                } else {
                    val msg = json?.optString("error_description")?.takeIf { it.isNotBlank() }
                        ?: json?.optString("msg")?.takeIf { it.isNotBlank() }
                        ?: json?.optString("message")?.takeIf { it.isNotBlank() }
                        ?: "Sign in failed (${resp.code})."
                    SupabaseAuthResult(success = false, errorMessage = msg)
                }
            }
        }.getOrElse { err ->
            SupabaseAuthResult(success = false, errorMessage = "Network error: ${err.localizedMessage ?: "unable to reach Supabase"}")
        }
    }

    suspend fun signUp(fullName: String, email: String, password: String): SupabaseAuthResult = withContext(Dispatchers.IO) {
        val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/auth/v1/signup"
        val bodyJson = JSONObject().apply {
            put("email", email.trim())
            put("password", password)
            put("data", JSONObject().apply { put("full_name", fullName.trim()) })
        }
        val req = Request.Builder()
            .url(url)
            .post(bodyJson.toString().toRequestBody(jsonMedia))
            .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
            .addHeader("Content-Type", "application/json")
            .build()

        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(raw) }.getOrNull()
                if (resp.isSuccessful && json != null) {
                    val token = json.optString("access_token").takeIf { it.isNotBlank() }
                    val user = json.optJSONObject("user") ?: json
                    SupabaseAuthResult(
                        success = true,
                        accessToken = token,
                        refreshToken = json.optString("refresh_token").takeIf { it.isNotBlank() },
                        userId = user.optString("id").takeIf { it.isNotBlank() },
                        email = user.optString("email").takeIf { it.isNotBlank() } ?: email.trim(),
                        fullName = fullName.trim(),
                        requiresEmailConfirmation = token == null,
                    )
                } else {
                    val msg = json?.optString("error_description")?.takeIf { it.isNotBlank() }
                        ?: json?.optString("msg")?.takeIf { it.isNotBlank() }
                        ?: json?.optString("message")?.takeIf { it.isNotBlank() }
                        ?: "Sign up failed (${resp.code})."
                    SupabaseAuthResult(success = false, errorMessage = msg)
                }
            }
        }.getOrElse { err ->
            SupabaseAuthResult(success = false, errorMessage = "Network error: ${err.localizedMessage ?: "unable to reach Supabase"}")
        }
    }
}
