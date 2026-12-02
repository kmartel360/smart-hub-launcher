package com.smarthub.launcher.data

import android.content.Context
import android.content.SharedPreferences
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Lightweight crash recorder that persists the last uncaught exception to SharedPreferences
 * so device-only crashes can be viewed or copied right inside Settings without needing ADB.
 */
object CrashLogStore {
    private const val PREFS_NAME = "smart_hub_crash_log"
    private const val KEY_LAST_CRASH = "last_crash_trace"
    private const val KEY_LAST_CRASH_TIME = "last_crash_time"
    private const val MAX_CHARS = 3_500

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            val appCtx = context.applicationContext
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching {
                    saveCrash(appCtx, thread.name, throwable)
                }
                previous?.uncaughtException(thread, throwable)
            }
            installed = true
        }
    }

    fun recordNonFatal(context: Context, tag: String, throwable: Throwable) {
        runCatching {
            saveCrash(context.applicationContext, tag, throwable, nonFatal = true)
        }
    }

    fun formatThrowable(threadName: String, throwable: Throwable, nonFatal: Boolean = false): String {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val prefix = if (nonFatal) "[Non-Fatal · $threadName]" else "[Crash · $threadName]"
        return "$prefix ${throwable.javaClass.simpleName}: ${throwable.message.orEmpty()}\n$sw"
            .take(MAX_CHARS)
    }

    private fun saveCrash(
        context: Context,
        threadName: String,
        throwable: Throwable,
        nonFatal: Boolean = false,
    ) {
        val prefs = prefs(context)
        val formatted = formatThrowable(threadName, throwable, nonFatal)
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        // Synchronous commit so crash log survives process termination
        prefs.edit()
            .putString(KEY_LAST_CRASH, formatted)
            .putString(KEY_LAST_CRASH_TIME, stamp)
            .commit()
    }

    fun readLastCrash(context: Context): Pair<String, String>? {
        val prefs = prefs(context)
        val trace = prefs.getString(KEY_LAST_CRASH, null)?.takeIf { it.isNotBlank() } ?: return null
        val time = prefs.getString(KEY_LAST_CRASH_TIME, null).orEmpty()
        return time to trace
    }

    fun clear(context: Context) {
        prefs(context).edit()
            .remove(KEY_LAST_CRASH)
            .remove(KEY_LAST_CRASH_TIME)
            .apply()
    }

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
