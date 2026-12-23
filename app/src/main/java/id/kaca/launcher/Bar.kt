package id.kaca.launcher
import android.app.Activity
import android.content.Context
import android.graphics.*
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.telephony.TelephonyManager
import android.view.View
import android.widget.*

@Suppress("DEPRECATION")
fun hideBar(a: Activity) {
  a.window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
}

class Signals(c: Context) : View(c) {
  private val p = Paint(Paint.ANTI_ALIAS_FLAG)
  override fun onDraw(cv: Canvas) {
    val d = resources.displayMetrics.density
    val level = runCatching { context.getSystemService(TelephonyManager::class.java).signalStrength?.level }.getOrNull() ?: 0
    val wifi = runCatching {
      val cm = context.getSystemService(ConnectivityManager::class.java)
      cm.getNetworkCapabilities(cm.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }.getOrNull() == true
    for (i in 0..3) {
      p.color = if (i < level) -1 else 0x55FFFFFF
      cv.drawRoundRect(i * 5 * d, (14 - 3 * (i + 1)) * d, (i * 5 + 3) * d, 14 * d, d, d, p)
    }
    if (wifi) glyph(cv, "📶", 31 * d, 6 * d, 7 * d, -1)
    val b = battery(context)
    p.color = 0x55FFFFFF; cv.drawRoundRect(44 * d, d, 72 * d, 14 * d, 4 * d, 4 * d, p)
    cv.drawRoundRect(73 * d, 5 * d, 75 * d, 10 * d, d, d, p)
    p.color = if (b <= 20) 0xFFFF453A.toInt() else -1; cv.drawRoundRect(44 * d, d, (44 + 28 * b / 100f) * d, 14 * d, 4 * d, 4 * d, p)
    p.color = 0xFF222222.toInt(); p.textSize = 10 * d; p.textAlign = Paint.Align.CENTER; p.typeface = Typeface.DEFAULT_BOLD
    cv.drawText("$b", 58 * d, 11 * d, p)
    postInvalidateDelayed(10000)
  }
}

fun statusBar(c: Context, island: () -> Unit) = FrameLayout(c).apply {
  addView(TextClock(c).apply { format12Hour = "HH:mm"; format24Hour = "HH:mm"; textSize = 15f; setTextColor(-1); typeface = Typeface.DEFAULT_BOLD },
    FrameLayout.LayoutParams(-2, -2, 16 or 3).apply { leftMargin = c.dp(20) })
  addView(View(c).apply { background = dark(c.dp(17).toFloat(), 0xFF000000.toInt()); setOnClickListener { island() } },
    FrameLayout.LayoutParams(c.dp(112), c.dp(32), 17))
  addView(Signals(c), FrameLayout.LayoutParams(c.dp(76), c.dp(15), 16 or 5).apply { rightMargin = c.dp(16) })
}
