package com.vpet.mobile

import android.app.Application
import android.content.Context
import android.util.Log
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class VPetApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                saveCrashReport(this, thread.name, throwable)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to persist crash report", e)
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    companion object {
        private const val TAG = "VPetApplication"
        private const val CRASH_FILE_NAME = "last_crash.txt"

        fun crashFile(context: Context): File = File(context.filesDir, CRASH_FILE_NAME)

        fun readAndClearCrashReport(context: Context): String? {
            val file = crashFile(context)
            if (!file.exists()) return null
            return try {
                val text = file.readText().takeIf { it.isNotBlank() }
                file.delete()
                text
            } catch (_: Exception) {
                null
            }
        }

        private fun saveCrashReport(context: Context, threadName: String, throwable: Throwable) {
            val sw = StringWriter()
            throwable.printStackTrace(PrintWriter(sw))
            val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val report = "Time: $ts\nThread: $threadName\n${sw.toString().take(4000)}"
            crashFile(context).writeText(report)
        }
    }
}
