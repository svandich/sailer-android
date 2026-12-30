package cl.erz.sailer

import android.app.Application
import android.os.Build
import android.webkit.WebView
import cl.erz.sailer.report.CrashCatcher
import cl.erz.sailer.settings.AppSettings
import cl.erz.sailer.settings.LauncherIcon
import java.io.File

class SailerApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // The one that reports a crash (CrashActivity) only needs its colors: an
        // error there is the system's to show, and the WebView can't be in two.
        val isMain = processName() == packageName
        if (isMain) {
            CrashCatcher.install(this)
            // Night mode isn't persisted by AppCompat (unlike the app language), so re-apply it every launch.
            AppSettings.migrateTheme(this)
        }
        AppSettings.applyMode(AppSettings.mode(this))
        if (!isMain) return
        LauncherIcon.follow(this)
        if (BuildConfig.DEBUG) {
            WebView.setWebContentsDebuggingEnabled(true)
        }
    }

    private fun processName(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) getProcessName()
        else runCatching { File("/proc/self/cmdline").readText().trim('\u0000', ' ') }.getOrDefault(packageName)
}
