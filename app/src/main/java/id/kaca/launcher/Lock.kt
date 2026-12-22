package id.kaca.launcher
import android.app.Activity
import android.app.KeyguardManager
import android.content.Intent
import android.graphics.Typeface
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import android.os.Bundle
import android.view.*
import android.widget.*

class Lock : Activity() {
  private var downY = 0f
  private var torch = false

  override fun onCreate(b: Bundle?) { super.onCreate(b); setShowWhenLocked(true) }
  override fun onResume() { super.onResume(); draw() }
  @Deprecated("lock") override fun onBackPressed() {}

  private fun open() {
    getSystemService(KeyguardManager::class.java).requestDismissKeyguard(this, null); finish()
  }
  override fun dispatchTouchEvent(e: MotionEvent): Boolean {
    if (e.action == MotionEvent.ACTION_DOWN) downY = e.y
    if (e.action == MotionEvent.ACTION_UP && downY - e.y > dp(120)) { open(); return true }
    return super.dispatchTouchEvent(e)
  }

  private fun text(s: String, size: Float) = TextView(this).apply { text = s; textSize = size; gravity = 17; setTextColor(-1) }

  private fun draw() {
    val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(40), dp(16), dp(24)) }
    box.addView(text("🔒", 20f))
    box.addView(TextClock(this).apply { format12Hour = "EEEE, d MMM"; format24Hour = "EEEE, d MMM"; textSize = 18f; gravity = 17; setTextColor(-1) })
    box.addView(TextClock(this).apply {
      format12Hour = "HH:mm"; format24Hour = "HH:mm"; textSize = 104f; gravity = 17; setTextColor(0xCCFFFFFF.toInt())
      typeface = Typeface.create("sans-serif-thin", Typeface.NORMAL); includeFontPadding = false; scaleY = 1.7f
    }, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(52), 0, dp(52)) })

    val notes = runCatching { Island.live?.activeNotifications?.filter { !it.isOngoing && it.notification.flags and android.app.Notification.FLAG_GROUP_SUMMARY == 0 } }.getOrNull() ?: listOf()
    notes.maxByOrNull { it.postTime }?.let { n ->
      val app = runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(n.packageName, 0)).toString() }.getOrDefault("Notifikasi")
      val show = Style.prefs(this).getBoolean("content", false)
      val body = if (show) "${n.notification.extras.getCharSequence("android.title") ?: ""}\n${n.notification.extras.getCharSequence("android.text") ?: ""}" else "Isi disembunyikan"
      box.addView(text("$app\n$body\n${notes.size} notifikasi", 14f).apply {
        gravity = Gravity.START; maxLines = 4; setPadding(dp(18), dp(12), dp(18), dp(12)); background = Style.glass(dp(26).toFloat())
      })
    }
    box.addView(View(this), LinearLayout.LayoutParams(-1, 0, 1f))
    val level = getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    box.addView(text("$level%", 18f).apply { gravity = Gravity.START })
    box.addView(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { progress = level }, LinearLayout.LayoutParams(dp(150), -2))

    fun circle(s: String, action: () -> Unit) = text(s, 22f).apply { background = Style.glass(dp(32).toFloat()); setOnClickListener { action() } }
    val bottom = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
    bottom.addView(circle("🔦") {
      runCatching {
        val cm = getSystemService(CameraManager::class.java)
        val cam = cm.cameraIdList.first { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
        torch = !torch; cm.setTorchMode(cam, torch)
      }
    }, LinearLayout.LayoutParams(dp(64), dp(64)))
    bottom.addView(text("Geser ke atas", 14f), LinearLayout.LayoutParams(0, -2, 1f))
    bottom.addView(circle("📷") { runCatching { startActivity(Intent("android.media.action.STILL_IMAGE_CAMERA_SECURE")) } }, LinearLayout.LayoutParams(dp(64), dp(64)))
    box.addView(bottom, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
    setContentView(screen(this, box))
  }
}
