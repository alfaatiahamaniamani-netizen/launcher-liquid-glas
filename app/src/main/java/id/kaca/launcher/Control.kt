package id.kaca.launcher
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.Settings
import android.view.*
import android.widget.*

class Pill(c: Context, private val icon: String, var value: Float, private val change: (Float) -> Unit) : View(c) {
  private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = c.dp(24).toFloat() }
  override fun onDraw(cv: Canvas) {
    val r = width / 2.2f
    cv.clipPath(Path().apply { addRoundRect(0f, 0f, width.toFloat(), height.toFloat(), r, r, Path.Direction.CW) })
    p.color = 0x55FFFFFF; cv.drawRect(0f, 0f, width.toFloat(), height.toFloat(), p)
    p.color = 0xEEFFFFFF.toInt(); cv.drawRect(0f, height * (1 - value), width.toFloat(), height.toFloat(), p)
    glyph(cv, icon, width / 2f, height - context.dp(30).toFloat(), context.dp(11).toFloat(), 0xFF555555.toInt())
  }
  override fun onTouchEvent(e: MotionEvent): Boolean {
    parent.requestDisallowInterceptTouchEvent(true)
    value = (1 - e.y / height).coerceIn(0f, 1f); change(value); invalidate(); return true
  }
}

class Control : Activity() {
  private var torch = false
  override fun onWindowFocusChanged(f: Boolean) { super.onWindowFocusChanged(f); if (f) hideBar(this) }
  private var tick: () -> Unit = {}
  override fun onResume() { super.onResume(); draw(); tick() }

  private fun go(i: Intent) { runCatching { startActivity(i) }.onFailure { Toast.makeText(this, "Tidak tersedia di HP ini", 0).show() } }
  private fun round(s: String, size: Int, action: (TextView) -> Unit) = TextView(this).apply {
    if (s in glyphNames) foreground = Glyph(s) else text = s
    textSize = 22f; gravity = 17; setTextColor(-1); background = Style.glass(dp(size).toFloat() / 2)
    setOnClickListener { action(this) }
  }

  private fun draw() {
    val gap = dp(12)
    val cell = (resources.displayMetrics.widthPixels - dp(56)) / 2
    val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(22), dp(4), dp(22), dp(24)) }
    box.addView(statusBar(this) { finish() }, LinearLayout.LayoutParams(-1, dp(38)).apply { bottomMargin = dp(20) })
    fun half(left: View, right: View, h: Int) = box.addView(LinearLayout(this).apply {
      addView(left, LinearLayout.LayoutParams(cell, h).apply { rightMargin = gap }); addView(right, LinearLayout.LayoutParams(cell, h))
    }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = gap })

    val net = GridLayout(this).apply { columnCount = 2; setPadding(dp(8), dp(8), dp(8), dp(8)); background = Style.glass(dp(32).toFloat()) }
    listOf("✈" to Settings.ACTION_AIRPLANE_MODE_SETTINGS, "📶" to Settings.Panel.ACTION_WIFI,
      "📱" to Settings.Panel.ACTION_INTERNET_CONNECTIVITY, "ᛒ" to Settings.ACTION_BLUETOOTH_SETTINGS).forEach { (s, a) ->
      val tint = when (s) { "✈" -> 0xFFFF9F0A; "📱" -> 0xFF30D158; else -> 0xFF0A84FF }.toInt()
      net.addView(round(s, 60) { go(Intent(a)) }.apply { background = dark(dp(60).toFloat(), tint) }, GridLayout.LayoutParams().apply { width = (cell - dp(16)) / 2; height = (cell - dp(16)) / 2 })
    }
    val (music, update) = musicCard(this); tick = update
    half(net, music, cell)

    val am = getSystemService(AudioManager::class.java)
    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    val light = Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128) / 255f
    val bright = Pill(this, "☀", light) { v ->
      if (Settings.System.canWrite(this)) {
        Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, 0)
        Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, maxOf(5, (v * 255).toInt()))
      } else go(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:$packageName")))
    }
    val volume = Pill(this, "🔊", am.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat()) { v ->
      runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(v * max), 0) }
    }
    val pills = LinearLayout(this).apply {
      addView(bright, LinearLayout.LayoutParams(0, -1, 1f).apply { rightMargin = gap }); addView(volume, LinearLayout.LayoutParams(0, -1, 1f))
    }
    val side = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    fun wide(s: String, action: () -> Unit) = side.addView(round(s, 60) { action() }.apply { textSize = 14f }, LinearLayout.LayoutParams(-1, 0, 1f).apply { bottomMargin = dp(6) })
    wide("Jangan ganggu") { go(Intent("android.settings.ZEN_MODE_SETTINGS")) }
    wide("Suara") { go(Intent(Settings.Panel.ACTION_VOLUME)) }
    wide("Pengaturan Kaca") { go(Intent(this, Panel::class.java)) }
    half(side, pills, cell)

    val row = LinearLayout(this)
    fun quick(s: String, action: (TextView) -> Unit) = row.addView(LinearLayout(this).apply {
      gravity = 17; addView(round(s, 64, action), LinearLayout.LayoutParams(dp(64), dp(64)))
    }, LinearLayout.LayoutParams(0, -2, 1f))
    quick("🔦") { t ->
      runCatching {
        val cm = getSystemService(CameraManager::class.java)
        val cam = cm.cameraIdList.first { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
        torch = !torch; cm.setTorchMode(cam, torch); t.alpha = if (torch) .6f else 1f
      }
    }
    quick("⏱") { go(Intent(AlarmClock.ACTION_SHOW_TIMERS)) }
    quick("🧮") { go(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR)) }
    quick("📷") { go(Intent("android.media.action.STILL_IMAGE_CAMERA")) }
    box.addView(row)
    val root = screen(this, ScrollView(this).apply { setBackgroundColor(0x66000000); addView(box) }) as FrameLayout
    if (android.os.Build.VERSION.SDK_INT >= 31) for (i in 0 until root.childCount - 1) root.getChildAt(i).setRenderEffect(RenderEffect.createBlurEffect(40f, 40f, Shader.TileMode.CLAMP))
    setContentView(root)
  }
}
