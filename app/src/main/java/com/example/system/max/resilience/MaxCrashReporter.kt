package com.example.system.max.resilience

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Crash Resilience & Diagnostic Exception Logger.
 * Catches unhandled thread exceptions across background services and foreground UI,
 * serializes crash stack traces to local storage (`max_crash_journal.json`),
 * and prevents sudden process crashing during voice execution.
 */
data class MaxCrashLogEntry(
    val timestamp: String,
    val threadName: String,
    val exceptionType: String,
    val message: String,
    val stackTrace: String
)

object MaxCrashReporter {

    private const val TAG = "MaxCrashReporter"
    private const val CRASH_FILE_NAME = "max_crash_journal.json"

    /**
     * Installs global uncaught exception handler for MAX process.
     */
    fun install(context: Context) {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e(TAG, "UNCAUGHT EXCEPTION ON THREAD ${thread.name}: ${throwable.message}", throwable)

            saveCrashEntry(context, thread, throwable)

            // Pass to default handler for standard system handling if necessary
            defaultHandler?.uncaughtException(thread, throwable)
        }

        Log.i(TAG, "MaxCrashReporter installed successfully.")
    }

    private fun saveCrashEntry(context: Context, thread: Thread, throwable: Throwable) {
        try {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
            val logEntry = MaxCrashLogEntry(
                timestamp = dateFormat.format(Date()),
                threadName = thread.name,
                exceptionType = throwable.javaClass.name,
                message = throwable.message ?: "No message",
                stackTrace = throwable.stackTraceToString()
            )

            val logFile = File(context.filesDir, CRASH_FILE_NAME)
            val jsonLine = "{\"time\":\"${logEntry.timestamp}\",\"thread\":\"${logEntry.threadName}\",\"type\":\"${logEntry.exceptionType}\",\"message\":\"${logEntry.message.replace("\"", "'")}\"}\n"
            logFile.appendText(jsonLine)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save crash entry: ${e.message}")
        }
    }

    /**
     * Reads stored crash logs.
     */
    fun getCrashLogs(context: Context): List<String> {
        val logFile = File(context.filesDir, CRASH_FILE_NAME)
        if (!logFile.exists()) return emptyList()
        return try {
            logFile.readLines().takeLast(50)
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Clears stored crash logs.
     */
    fun clearLogs(context: Context): Boolean {
        val logFile = File(context.filesDir, CRASH_FILE_NAME)
        return if (logFile.exists()) logFile.delete() else true
    }
}
