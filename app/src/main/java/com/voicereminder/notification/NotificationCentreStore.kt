package com.voicereminder.notification

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class NotificationCategory(val label: String) {
    REMINDER("Reminders"),
    TASK("Tasks"),
    CHAT("Chat"),
    NOTE("Notes"),
    SYSTEM("System"),
}

data class RhiviiNotificationRecord(
    val id: String,
    val type: NotificationCategory,
    val title: String,
    val message: String,
    val createdAtMs: Long,
    val isRead: Boolean = false,
    val relatedEntityType: String,
    val relatedEntityId: String,
)

object NotificationCentreStore {
    private const val PREFS_NAME = "rhivii_notification_centre"

    private fun userKey(context: Context): String {
        val email = context.getSharedPreferences("rhivii_profile_prefs", Context.MODE_PRIVATE)
            .getString("email", "default")
            ?.trim()
            ?.ifEmpty { "default" } ?: "default"
        return "records_$email"
    }

    fun getAll(context: Context): List<RhiviiNotificationRecord> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(userKey(context), null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        RhiviiNotificationRecord(
                            id = o.optString("id"),
                            type = runCatching { NotificationCategory.valueOf(o.optString("type", "SYSTEM")) }
                                .getOrDefault(NotificationCategory.SYSTEM),
                            title = o.optString("title", "Notification"),
                            message = o.optString("message", ""),
                            createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                            isRead = o.optBoolean("isRead", false),
                            relatedEntityType = o.optString("relatedEntityType", "system"),
                            relatedEntityId = o.optString("relatedEntityId", ""),
                        ),
                    )
                }
            }.sortedByDescending { it.createdAtMs }
        }.getOrDefault(emptyList())
    }

    fun record(context: Context, item: RhiviiNotificationRecord) {
        val existing = getAll(context).toMutableList()
        if (existing.any { it.id == item.id }) return
        existing.add(0, item)
        saveAll(context, existing.take(150))
    }

    fun setRead(context: Context, id: String, read: Boolean): List<RhiviiNotificationRecord> {
        val updated = getAll(context).map { if (it.id == id) it.copy(isRead = read) else it }
        saveAll(context, updated)
        return updated
    }

    fun markManyRead(context: Context, ids: Set<String>): List<RhiviiNotificationRecord> {
        val updated = getAll(context).map { if (it.id in ids) it.copy(isRead = true) else it }
        saveAll(context, updated)
        return updated
    }

    fun markAllRead(context: Context): List<RhiviiNotificationRecord> {
        val updated = getAll(context).map { it.copy(isRead = true) }
        saveAll(context, updated)
        return updated
    }

    fun deleteIds(context: Context, ids: Set<String>): List<RhiviiNotificationRecord> {
        val updated = getAll(context).filterNot { it.id in ids }
        saveAll(context, updated)
        return updated
    }

    fun clearAll(context: Context): List<RhiviiNotificationRecord> {
        saveAll(context, emptyList())
        return emptyList()
    }

    private fun saveAll(context: Context, list: List<RhiviiNotificationRecord>) {
        val arr = JSONArray()
        list.forEach { n ->
            arr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("type", n.type.name)
                    put("title", n.title)
                    put("message", n.message)
                    put("createdAtMs", n.createdAtMs)
                    put("isRead", n.isRead)
                    put("relatedEntityType", n.relatedEntityType)
                    put("relatedEntityId", n.relatedEntityId)
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(userKey(context), arr.toString())
            .apply()
    }
}
