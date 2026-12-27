package com.duvarkagidi.canli

import android.app.Application
import android.content.Intent
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

class CanliApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val crashFile = File(filesDir, "last_crash.txt")

        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, ex ->
            try {
                val sw = StringWriter()
                ex.printStackTrace(PrintWriter(sw))
                crashFile.writeText("Thread: ${thread.name}\n$sw")
            } catch (_: Exception) {}
            defaultHandler?.uncaughtException(thread, ex)
        }

        if (crashFile.exists()) {
            val crash = try { crashFile.readText() } catch (_: Exception) { "Okunamadı." }
            crashFile.delete()
            startActivity(Intent(this, CrashActivity::class.java).apply {
                putExtra("crash", crash)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
    }
}
