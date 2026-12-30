package cl.erz.sailer.report

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.view.PixelCopy
import java.io.ByteArrayOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** A picture of an activity's own window: no menus or dialogs over it, nor the system's bars. */
object Screenshot {

    /** As it is now, or null if it can't be. Waits for it, also while the app is crashing. */
    fun take(activity: Activity): Bitmap? = runCatching {
        val view = activity.window.peekDecorView() ?: return null
        if (view.width == 0 || view.height == 0) return null
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // On a thread of its own: the main one is the one waiting.
            val thread = HandlerThread("screenshot").apply { start() }
            try {
                val done = CountDownLatch(1)
                var result = -1
                PixelCopy.request(activity.window, bitmap, { result = it; done.countDown() }, Handler(thread.looper))
                bitmap.takeIf { done.await(TIMEOUT_MS, TimeUnit.MILLISECONDS) && result == PixelCopy.SUCCESS }
            } finally {
                thread.quit()
            }
        } else {
            view.draw(Canvas(bitmap))
            bitmap
        }
    }.getOrNull()

    fun png(bitmap: Bitmap): ByteArray = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()

    private const val TIMEOUT_MS = 1_000L
}
