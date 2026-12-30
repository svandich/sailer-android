package cl.erz.sailer.ui

import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.MenuProvider
import androidx.lifecycle.lifecycleScope
import cl.erz.sailer.R
import cl.erz.sailer.page.SiteClient
import cl.erz.sailer.report.BugReport
import cl.erz.sailer.report.Screenshot
import cl.erz.sailer.settings.AppSettings
import cl.erz.sailer.settings.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** An activity in the chosen theme, with "Reportar un problema" last in its menu if it has a top bar. */
abstract class SailerActivity : AppCompatActivity() {

    private lateinit var shownTheme: AppTheme
    private var reportJob: Job? = null

    protected open val canReport get() = true

    /** The site's page on screen as the site sent it, for a bug report. */
    protected open suspend fun shownPage(): SiteClient.Page? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        shownTheme = AppSettings.theme(this)
        setTheme(shownTheme.style)
        super.onCreate(savedInstanceState)
        if (canReport) addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menu.add(Menu.NONE, MENU_REPORT, MENU_REPORT, R.string.report_title).setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                if (menuItem.itemId != MENU_REPORT) return false
                report()
                return true
            }
        })
    }

    override fun onStart() {
        super.onStart()
        // Changed in Ajustes meanwhile. AppCompat only recreates for the mode, not the style.
        if (AppSettings.theme(this) != shownTheme) window.decorView.post { recreate() }
    }

    private fun report() {
        if (reportJob?.isActive == true) return
        val screen = Screenshot.take(this)
        reportJob = lifecycleScope.launch {
            val page = withTimeoutOrNull(PAGE_TIMEOUT_MS) { shownPage() }
            withContext(Dispatchers.IO) {
                // Without them, if there's no room: what's written can be sent anyway.
                runCatching { BugReport.save(this@SailerActivity, page, screen?.let(Screenshot::png)) }
            }
            startActivity(ReportActivity.intent(this@SailerActivity))
        }
    }

    private companion object {
        const val MENU_REPORT = 9000 // Also its place: the last.
        const val PAGE_TIMEOUT_MS = 2_000L
    }
}
