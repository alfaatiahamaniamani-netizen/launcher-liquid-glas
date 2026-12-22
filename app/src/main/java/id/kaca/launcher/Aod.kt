package id.kaca.launcher
import android.service.dreams.DreamService
import android.widget.TextClock

class Aod : DreamService() {
  override fun onAttachedToWindow() {
    super.onAttachedToWindow()
    isFullscreen = true; isScreenBright = false
    val clock = TextClock(this).also { Style.clock(it); it.alpha = .6f; it.setBackgroundColor(-16777216) }
    setContentView(clock)
    val move = object : Runnable {
      override fun run() { clock.translationY = (-60..60).random().toFloat(); clock.postDelayed(this, 60000) }
    }
    move.run()
  }
}
