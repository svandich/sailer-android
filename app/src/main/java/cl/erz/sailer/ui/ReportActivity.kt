package cl.erz.sailer.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.View
import androidx.activity.addCallback
import cl.erz.sailer.R
import cl.erz.sailer.databinding.ActivityReportBinding
import cl.erz.sailer.report.BugReport
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar

/** Reviews a [BugReport] and leaves it written in the user's mail app, for them to send. */
open class ReportActivity : SailerActivity() {

    private lateinit var binding: ActivityReportBinding
    private var isInMail = false

    override val canReport get() = false
    protected open val isCrash get() = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReportBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        binding.toolbar.setNavigationOnClickListener { leave() }
        onBackPressedDispatcher.addCallback(this) { leave() }
        isInMail = savedInstanceState?.getBoolean(STATE_IN_MAIL) ?: false

        BugReport.markSeen(this)
        val report = BugReport.read(this)
        if (isCrash) {
            supportActionBar?.setTitle(R.string.crash_title)
            binding.intro.setText(R.string.crash_intro)
        }
        val screen = report.screen?.let { file ->
            BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = PREVIEW_SAMPLE })
        }
        binding.screen.setImageBitmap(screen)
        binding.screen.visibility = if (screen != null) View.VISIBLE else View.GONE
        binding.withScreen.visibility = binding.screen.visibility
        binding.withScreen.setOnCheckedChangeListener { _, isChecked -> binding.screen.alpha = if (isChecked) 1f else 0.3f }
        binding.withPage.visibility = if (report.page != null) View.VISIBLE else View.GONE
        binding.notice.text = getString(R.string.report_notice, BugReport.ADDRESS)

        binding.send.setOnClickListener {
            val files = listOfNotNull(
                report.crash,
                report.page.takeIf { binding.withPage.isChecked },
                report.screen.takeIf { screen != null && binding.withScreen.isChecked },
            )
            val email = BugReport.email(this, binding.comment.text.toString(), report.url, report.crash?.readText(), files)
            val apps = BugReport.mailApps(this)
            when (apps.size) {
                0 -> Snackbar.make(binding.root, getString(R.string.report_no_mail, BugReport.ADDRESS), Snackbar.LENGTH_INDEFINITE)
                    .setAnchorView(binding.notice) // The button would cover it.
                    // Whatever else can take it: some mail apps don't say they are.
                    .setAction(R.string.share_chooser_title) { startActivity(Intent.createChooser(email, null)) }
                    .show()
                1 -> open(email, apps[0])
                else -> MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.report_send)
                    .setItems(apps.map { it.loadLabel(packageManager) }.toTypedArray()) { _, i -> open(email, apps[i]) }
                    .show()
            }
        }
    }

    private fun open(email: Intent, app: ResolveInfo) {
        try {
            startActivity(email.setClassName(app.activityInfo.packageName, app.activityInfo.name))
            isInMail = true
        } catch (e: ActivityNotFoundException) { // Uninstalled meanwhile.
            startActivity(Intent.createChooser(email.setComponent(null), null))
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_IN_MAIL, isInMail)
    }

    // Back from the mail app: there's nothing left to do here.
    override fun onRestart() {
        super.onRestart()
        if (isInMail) leave()
    }

    protected open fun leave() = finish()

    companion object {
        private const val STATE_IN_MAIL = "in_mail"
        private const val PREVIEW_SAMPLE = 2

        fun intent(context: Context) = Intent(context, ReportActivity::class.java)
    }
}

/** The same once the app closed on its own (see CrashCatcher), in a process of its own. Leaving it starts the app again. */
class CrashActivity : ReportActivity() {

    override val isCrash get() = true

    override fun leave() {
        startActivity(Intent(this, HomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        finish()
    }
}
