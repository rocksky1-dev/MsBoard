package com.rocksky.msboard

import android.app.Application
import android.content.Intent
import android.os.Looper
import android.os.Process
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import kotlin.system.exitProcess

class MsBoardApp : Application() {
    override fun onCreate() {
        super.onCreate()
        installAntiCrashShield()
    }

    private fun installAntiCrashShield() {
        val prevHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                val crashFile = File(filesDir, "msboard_last_crash.log")
                crashFile.writeText(
                    "Thread: ${thread.name}\nTime: ${System.currentTimeMillis()}\n$sw"
                )
            }
            System.gc()

            val isMain = thread == Looper.getMainLooper().thread
            if (!isMain) {
                // Absorb non-fatal background/coroutine thread errors so they never kill the app
                return@setDefaultUncaughtExceptionHandler
            }

            // Gracefully relaunch MainActivity on main-thread crash instead of system crash dialog
            val restarted = runCatching {
                val intent = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                }
                startActivity(intent)
                true
            }.getOrDefault(false)

            if (restarted) {
                Process.killProcess(Process.myPid())
                exitProcess(0)
            } else {
                prevHandler?.uncaughtException(thread, throwable)
            }
        }
    }
}
