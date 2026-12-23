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

  private fun gate(then: () -> Unit) {
    if (!hasPin(this)) then()
    else setContentView(screen(this, pinPad(this, "Masukkan PIN", { draw() }) { pin -> pinOk(this, pin).also { if (it) then() } }))
  }
  private fun open() = gate { getSystemService(KeyguardManager::class.java).requestDismissKeyguard(this, null); finish() }
  override fun dispatchTouchEvent(e: MotionEvent): Boolean {
    if (e.action == MotionEvent.ACTION_DOWN) downY = e.y
    if (e.action == MotionEvent.ACTION_UP && downY - e.y > dp(120)) { open(); return true }
    return super.dispatchTouchEvent(e)
  }

  private fun openNote(intent: android.app.PendingIntent?) {
    val km = getSystemService(KeyguardManager::class.java)
    fun go() { runCatching { intent?.send() }; finish() }
    if (!km.isKeyguardLocked) go()
    else km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() { override fun onDismissSucceeded() { go() } })
  }

  private fun text(s: String, size: Float) = TextView(this).apply { text = s; textSize = size; gravity = 17; setTextColor(-1) }

  private fun draw() {
    val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(40), dp(16), dp(24)) }
    box.addView(text("🔒", 20f))
    box.addView(TextClock(this).apply { format12Hour = "EEEE, d MMM"; format24Hour = "EEEE, d MMM"; textSize = 18f; gravity = 17; setTextColor(-1) })
    box.addView(TallClock(this), LinearLayout.LayoutParams(-1, (resources.displayMetrics.heightPixels * size(this, "clockH", 36) / 100f * (if (size(this, "l0", 0) + size(this, "l1", 0) > 0) .7f else 1f)).toInt()).apply { bottomMargin = dp(12) })

    val widgets = LinearLayout(this)
    listOf(size(this, "l0", 0), size(this, "l1", 0)).filter { it > 0 }.forEach { type ->
      val w = when (type) { 1 -> musicCard(this).first; 2 -> batteryCard(this); 3 -> calendarCard(this); 4 -> clockCard(this); else -> photoCard(this) }
      widgets.addView(w, LinearLayout.LayoutParams(0, dp(140), 1f).apply { setMargins(dp(4), 0, dp(4), 0) })
    }
    box.addView(widgets)
    box.addView(View(this), LinearLayout.LayoutParams(-1, 0, 1f))

    val notes = runCatching { Island.live?.activeNotifications?.filter { !it.isOngoing && it.notification.flags and android.app.Notification.FLAG_GROUP_SUMMARY == 0 } }.getOrNull() ?: listOf()
    notes.sortedByDescending { it.postTime }.take(3).forEach { n ->
      val app = runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(n.packageName, 0)).toString() }.getOrDefault("Notifikasi")
      val body = if (Style.prefs(this).getBoolean("content", false)) "${n.notification.extras.getCharSequence("android.title") ?: ""}: ${n.notification.extras.getCharSequence("android.text") ?: ""}" else "Ketuk untuk membuka"
      val item = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(dp(14), dp(8), dp(14), dp(8)); background = Style.glass(dp(22).toFloat()) }
      item.addView(ImageView(this).apply { runCatching { setImageDrawable(packageManager.getApplicationIcon(n.packageName)) } }, LinearLayout.LayoutParams(dp(36), dp(36)))
      item.addView(text("$app\n$body", 13f).apply { gravity = Gravity.START; maxLines = 2; setPadding(dp(12), 0, 0, 0) })
      item.setOnClickListener { gate { openNote(n.notification.contentIntent) } }
      box.addView(item, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) })
    }
    val level = battery(this)
    val info = LinearLayout(this).apply { gravity = Gravity.BOTTOM }
    val left = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    left.addView(text("▯ $level%\n${android.os.Build.MODEL}", 15f).apply { gravity = Gravity.START })
    left.addView(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
      progress = level; progressTintList = android.content.res.ColorStateList.valueOf(if (level <= 20) 0xFFFF453A.toInt() else 0xFF32D74B.toInt())
    }, LinearLayout.LayoutParams(dp(150), -2))
    info.addView(left, LinearLayout.LayoutParams(0, -2, 1f))
    dockList(this).take(2).forEach { key ->
      val pkg = key.substringBefore("/")
      info.addView(ImageView(this).apply {
        runCatching { setImageDrawable(packageManager.getApplicationIcon(pkg)) }
        setOnClickListener { packageManager.getLaunchIntentForPackage(pkg)?.let { app -> gate { startActivity(app); finish() } } }
      }, LinearLayout.LayoutParams(dp(40), dp(40)).apply { leftMargin = dp(16) })
    }
    box.addView(info)

    fun circle(s: String, action: () -> Unit) = text(s, 22f).apply { background = dark(dp(32).toFloat(), 0x99000000.toInt()); setOnClickListener { action() } }
    val bottom = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
    bottom.addView(circle("🔦") {
      runCatching {
        val cm = getSystemService(CameraManager::class.java)
        val cam = cm.cameraIdList.first { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
        torch = !torch; cm.setTorchMode(cam, torch)
      }
    }, LinearLayout.LayoutParams(dp(64), dp(64)))
    bottom.addView(text("● ${notes.size} notifikasi\nGeser ke atas", 13f), LinearLayout.LayoutParams(0, -2, 1f))
    bottom.addView(circle("📷") { runCatching { startActivity(Intent("android.media.action.STILL_IMAGE_CAMERA_SECURE")) } }, LinearLayout.LayoutParams(dp(64), dp(64)))
    box.addView(bottom, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
    setContentView(screen(this, box))
  }
}
