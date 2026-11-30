package com.smarthub.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.smarthub.launcher.data.model.HubTaskItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.tasksDataStore: DataStore<Preferences> by preferencesDataStore(name = "smart_hub_tasks")

/**
 * Persistent Tasks / Reminders repository.
 * Designed behind a clean API so Google Tasks OAuth sync can plug in cleanly later.
 */
interface TasksStore {
    val tasks: Flow<List<HubTaskItem>>
    suspend fun addTask(title: String)
    suspend fun toggleTask(id: String)
    suspend fun deleteTask(id: String)
    suspend fun clearCompleted()
}

class LocalTasksRepository(private val context: Context) : TasksStore {
    private val tasksJsonKey = stringPreferencesKey("tasks_json_v1")

    override val tasks: Flow<List<HubTaskItem>> = context.tasksDataStore.data.map { prefs ->
        decodeTasks(prefs[tasksJsonKey].orEmpty())
    }

    override suspend fun addTask(title: String) {
        val cleaned = title.trim()
        if (cleaned.isEmpty()) return
        context.tasksDataStore.edit { editable ->
            val current = decodeTasks(editable[tasksJsonKey].orEmpty())
            val next = listOf(
                HubTaskItem(
                    id = UUID.randomUUID().toString(),
                    title = cleaned,
                    isDone = false,
                    createdAtMillis = System.currentTimeMillis(),
                ),
            ) + current
            editable[tasksJsonKey] = encodeTasks(next)
        }
    }

    override suspend fun toggleTask(id: String) {
        context.tasksDataStore.edit { editable ->
            val current = decodeTasks(editable[tasksJsonKey].orEmpty())
            val next = current.map { if (it.id == id) it.copy(isDone = !it.isDone) else it }
            editable[tasksJsonKey] = encodeTasks(next)
        }
    }

    override suspend fun deleteTask(id: String) {
        context.tasksDataStore.edit { editable ->
            val current = decodeTasks(editable[tasksJsonKey].orEmpty())
            editable[tasksJsonKey] = encodeTasks(current.filterNot { it.id == id })
        }
    }

    override suspend fun clearCompleted() {
        context.tasksDataStore.edit { editable ->
            val current = decodeTasks(editable[tasksJsonKey].orEmpty())
            editable[tasksJsonKey] = encodeTasks(current.filterNot { it.isDone })
        }
    }

    companion object {
        internal fun encodeTasks(tasks: List<HubTaskItem>): String {
            val array = JSONArray()
            for (task in tasks) {
                array.put(
                    JSONObject().apply {
                        put("id", task.id)
                        put("title", task.title)
                        put("done", task.isDone)
                        put("created", task.createdAtMillis)
                    },
                )
            }
            return array.toString()
        }

        internal fun decodeTasks(raw: String): List<HubTaskItem> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(raw)
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        add(
                            HubTaskItem(
                                id = obj.getString("id"),
                                title = obj.getString("title"),
                                isDone = obj.optBoolean("done", false),
                                createdAtMillis = obj.optLong("created", 0L),
                            ),
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}
