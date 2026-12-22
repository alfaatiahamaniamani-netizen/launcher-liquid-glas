package id.kaca.launcher
import android.service.dreams.DreamService
import android.widget.TextClock

class Aod : DreamService() {
  override fun onAttachedToWindow() {
    super.onAttachedToWindow()
    isFullscreen = true; isScreenBright = false
    val clock = TextClock(this).also { Style.clock(it); it.alpha = .6f; it.setBackgroundColor(-16777216) }
    val info = android.widget.TextView(this).apply { gravity = 17; setTextColor(0x99FFFFFF.toInt()); textSize = 16f }
    val box = android.widget.LinearLayout(this).apply {
      orientation = android.widget.LinearLayout.VERTICAL; gravity = 17; setBackgroundColor(-16777216); addView(clock); addView(info)
    }
    setContentView(box)
    val move = object : Runnable {
      override fun run() {
        val level = getSystemService(android.os.BatteryManager::class.java).getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)
        info.text = android.text.format.DateFormat.format("EEEE, d MMMM", System.currentTimeMillis()).toString() + "  •  $level%"
        info.translationY = clock.translationY
        clock.translationY = (-60..60).random().toFloat(); clock.postDelayed(this, 60000) }
    }
    move.run()
  }
}
