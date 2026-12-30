package com.voicereminder.network

import android.content.Context
import android.util.Log
import com.voicereminder.ui.components.RhiviiCalendarMode
import com.voicereminder.ui.components.RhiviiCalendarPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CloudSyncSummary(
    val synced: Boolean,
    val profileName: String? = null,
    val companionsCount: Int = 0,
    val tasksCount: Int = 0,
    val remindersCount: Int = 0,
    val notesCount: Int = 0,
    val habitsCount: Int = 0,
    val medicinesCount: Int = 0,
    val memoriesCount: Int = 0,
    val notificationsCount: Int = 0,
    val error: String? = null,
)

/**
 * Coordinates authenticated sync across all RHIVII `/api/v1/` modules
 * without blocking offline usage or crashing when the network is unavailable.
 */
object RhiviiCloudSync {
    private const val TAG = "RhiviiCloudSync"
    private const val SYNC_PREFS = "rhivii_cloud_sync"

    fun hasRealSession(): Boolean {
        val token = AuthManager.accessToken
        return !token.isNullOrBlank() && token != "lightweight_dummy_token"
    }

    suspend fun syncAll(context: Context): CloudSyncSummary = withContext(Dispatchers.IO) {
        if (!hasRealSession()) {
            return@withContext CloudSyncSummary(synced = false, error = "Not signed in to Supabase Auth.")
        }

        val api = RhiviiBackendClient.get()
        try {
            // 1. Bootstrap & fetch user profile
            val boot = api.bootstrapProfile()
            var profileName: String? = null
            if (boot.isSuccessful) {
                boot.body()?.let { p ->
                    profileName = p.displayName.takeIf { it.isNotBlank() }
                    context.getSharedPreferences("rhivii_profile_prefs", Context.MODE_PRIVATE).edit().apply {
                        if (p.displayName.isNotBlank()) putString("full_name", p.displayName)
                        if (p.email.isNotBlank()) putString("email", p.email)
                        apply()
                    }
                }
            }

            // 2. Sync shared Calendar Preview preference (WEEK / MONTH / COMPACT)
            val calResp = api.getCalendarPreference()
            if (calResp.isSuccessful) {
                val modeStr = calResp.body()?.previewMode
                val mode = RhiviiCalendarMode.entries.firstOrNull { it.name.equals(modeStr, ignoreCase = true) }
                if (mode != null) {
                    RhiviiCalendarPrefs.setMode(context, mode)
                }
            }

            // 3. Fetch live module inventories & record sync metadata
            val companionsCount = runCatching { api.getCompanions().body()?.total ?: 0 }.getOrDefault(0)
            val tasksCount = runCatching { (api.getTasks().body()?.get("items") as? List<*>)?.size ?: 0 }.getOrDefault(0)
            val remindersCount = runCatching { (api.getReminders().body()?.get("items") as? List<*>)?.size ?: 0 }.getOrDefault(0)
            val notesCount = runCatching { (api.getNotes().body()?.get("items") as? List<*>)?.size ?: 0 }.getOrDefault(0)
            val habitsCount = runCatching { (api.getHabits().body()?.get("items") as? List<*>)?.size ?: 0 }.getOrDefault(0)
            val medicinesCount = runCatching { (api.getMedicines().body()?.get("items") as? List<*>)?.size ?: 0 }.getOrDefault(0)
            val memoriesCount = runCatching { (api.getMemories().body()?.get("items") as? List<*>)?.size ?: 0 }.getOrDefault(0)
            val notificationsCount = runCatching { (api.getNotifications().body()?.get("items") as? List<*>)?.size ?: 0 }.getOrDefault(0)

            context.getSharedPreferences(SYNC_PREFS, Context.MODE_PRIVATE).edit().apply {
                putLong("last_sync_ms", System.currentTimeMillis())
                putInt("companions_count", companionsCount)
                putInt("tasks_count", tasksCount)
                putInt("reminders_count", remindersCount)
                putInt("notes_count", notesCount)
                putInt("habits_count", habitsCount)
                putInt("medicines_count", medicinesCount)
                putInt("memories_count", memoriesCount)
                putInt("notifications_count", notificationsCount)
                apply()
            }

            Log.d(TAG, "Synced OK: companions=$companionsCount tasks=$tasksCount reminders=$remindersCount notes=$notesCount habits=$habitsCount")
            CloudSyncSummary(
                synced = true,
                profileName = profileName,
                companionsCount = companionsCount,
                tasksCount = tasksCount,
                remindersCount = remindersCount,
                notesCount = notesCount,
                habitsCount = habitsCount,
                medicinesCount = medicinesCount,
                memoriesCount = memoriesCount,
                notificationsCount = notificationsCount,
            )
        } catch (e: Exception) {
            Log.w(TAG, "Cloud sync failed: ${e.message}")
            CloudSyncSummary(synced = false, error = e.localizedMessage)
        }
    }
}
