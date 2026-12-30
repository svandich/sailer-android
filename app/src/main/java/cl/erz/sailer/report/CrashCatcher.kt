package cl.erz.sailer.report

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.os.Process
import android.util.Log
import cl.erz.sailer.ui.CrashActivity
import java.lang.ref.WeakReference
import kotlin.system.exitProcess

/**
 * When the app is about to close on its own, keeps what's needed to report it and
 * offers to, in [CrashActivity]: a process apart, as this one is over. If nothing
 * was on screen it's left to the system, and HomeActivity offers it next time.
 */
class CrashCatcher private constructor(private val app: Application, private val next: Thread.UncaughtExceptionHandler?) :
    Thread.UncaughtExceptionHandler, Application.ActivityLifecycleCallbacks {

    private var shown = WeakReference<Activity>(null)
    private var startedCount = 0
    private var isCrashing = false

    override fun uncaughtException(thread: Thread, error: Throwable) {
        synchronized(this) {
            if (isCrashing) return // Another thread, while the first is dealt with.
            isCrashing = true
        }
        val isOffered = runCatching {
            val screen = shown.get()?.let(Screenshot::take)?.let { bitmap -> runCatching { Screenshot.png(bitmap) }.getOrNull() }
            BugReport.saveCrash(app, Log.getStackTraceString(error).ifEmpty { error.toString() }, screen)
            if (startedCount > 0) {
                app.startActivity(Intent(app, CrashActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                true
            } else false
        }.getOrDefault(false)
        if (!isOffered) next?.uncaughtException(thread, error)
        Process.killProcess(Process.myPid())
        exitProcess(10)
    }

    override fun onActivityStarted(activity: Activity) {
        startedCount++
    }

    override fun onActivityResumed(activity: Activity) {
        shown = WeakReference(activity)
    }

    override fun onActivityStopped(activity: Activity) {
        startedCount--
        if (startedCount == 0) shown = WeakReference(null)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit

    companion object {
        fun install(app: Application) {
            val catcher = CrashCatcher(app, Thread.getDefaultUncaughtExceptionHandler())
            app.registerActivityLifecycleCallbacks(catcher)
            Thread.setDefaultUncaughtExceptionHandler(catcher)
        }
    }
}
