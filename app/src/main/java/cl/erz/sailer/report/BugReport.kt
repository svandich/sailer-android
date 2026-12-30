package cl.erz.sailer.report

import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import cl.erz.sailer.BuildConfig
import cl.erz.sailer.page.SiteClient
import java.io.File

/**
 * What goes along with a bug report: the page on screen, a picture of it and, if
 * the app closed on its own, why. There's one at a time, in files, so that it's
 * still there after a crash. Nothing leaves the phone by itself: [email] opens
 * the user's mail app, where they send it.
 */
object BugReport {

    const val ADDRESS = "dev.sailer@erz.cl"
    private const val DIR = "report"
    private const val ANY_TYPE = "*/*"

    // The site's last page that was fetched: what a crash is most likely about.
    @Volatile private var lastPage: SiteClient.Page? = null

    fun saw(page: SiteClient.Page) {
        lastPage = page
    }

    class Contents(val url: String?, val page: File?, val screen: File?, val crash: File?)

    /** Starts a new report, over the one before. */
    fun save(context: Context, page: SiteClient.Page?, screen: ByteArray?) = write(context, page, screen, null)

    fun saveCrash(context: Context, trace: String, screen: ByteArray?) = write(context, lastPage, screen, trace)

    private fun write(context: Context, page: SiteClient.Page?, screen: ByteArray?, crash: String?) {
        val dir = dir(context)
        dir.deleteRecursively()
        dir.mkdirs()
        // The reason first: the rest may not fit in a phone that's full.
        crash?.let {
            File(dir, CRASH).writeText(it)
            File(dir, UNSEEN).createNewFile()
        }
        page?.let {
            File(dir, URL).writeText(it.url)
            // The mark says it's UTF-8, whatever the page says of itself.
            if (it.html.isNotEmpty()) File(dir, PAGE).writeText("\uFEFF" + it.html)
        }
        screen?.let { File(dir, SCREEN).writeBytes(it) }
    }

    fun read(context: Context): Contents {
        fun file(name: String) = File(dir(context), name).takeIf { it.length() > 0 }
        return Contents(file(URL)?.readText(), file(PAGE), file(SCREEN), file(CRASH))
    }

    /** Whether the app closed on its own and nobody was told. */
    fun hasUnseenCrash(context: Context) = File(dir(context), UNSEEN).exists()

    fun markSeen(context: Context) {
        File(dir(context), UNSEEN).delete()
    }

    /** It has the pages of whoever was signed in. */
    fun clear(context: Context) {
        lastPage = null
        dir(context).deleteRecursively()
    }

    /** The mail apps that take files. */
    fun mailApps(context: Context): List<ResolveInfo> {
        val packages = context.packageManager
        return packages.queryIntentActivities(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")), 0)
            .distinctBy { it.activityInfo.packageName }
            .mapNotNull { packages.resolveActivity(Intent(Intent.ACTION_SEND_MULTIPLE).setType(ANY_TYPE).setPackage(it.activityInfo.packageName), 0) }
    }

    /**
     * A message to [ADDRESS], for one of [mailApps]. With its type: without one
     * K-9 Mail leaves the files out, and with one a `mailto:` selector finds no app.
     */
    fun email(context: Context, comment: String, url: String?, crash: String?, files: List<File>): Intent {
        val uris = ArrayList<Uri>(files.map { FileProvider.getUriForFile(context, "${context.packageName}.files", it) })
        return Intent(Intent.ACTION_SEND_MULTIPLE)
            .setType(ANY_TYPE)
            .putExtra(Intent.EXTRA_EMAIL, arrayOf(ADDRESS))
            .putExtra(Intent.EXTRA_SUBJECT, subject(BuildConfig.VERSION_NAME, crash))
            .putExtra(Intent.EXTRA_TEXT, body(comment, url, crash, device()))
            .putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    private fun device() = "Sailer ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}${if (BuildConfig.DEBUG) ", debug" else ""})\n" +
        "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n${Build.MANUFACTURER} ${Build.MODEL}"

    internal fun subject(version: String, crash: String?): String {
        // Only the kind of error: its message can carry something from the page.
        val kind = crash?.lineSequence()?.firstOrNull()?.substringBefore(':')?.substringAfterLast('.')?.trim()
        return if (kind.isNullOrEmpty()) "Sailer $version: bug" else "Sailer $version: crash, $kind"
    }

    internal fun body(comment: String, url: String?, crash: String?, device: String): String = listOfNotNull(
        comment.trim().ifEmpty { null },
        "---\n$device" + url?.let { "\n$it" }.orEmpty(),
        crash?.lineSequence()?.take(TRACE_LINES)?.joinToString("\n"),
    ).joinToString("\n\n")

    private fun dir(context: Context) = File(context.cacheDir, DIR)

    private const val URL = "url.txt"
    private const val PAGE = "page.html"
    private const val SCREEN = "screen.png"
    private const val CRASH = "crash.txt"
    private const val UNSEEN = "unseen"
    // The whole of it goes attached.
    private const val TRACE_LINES = 12
}
