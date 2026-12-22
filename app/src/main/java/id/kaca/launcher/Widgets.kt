package id.kaca.launcher
import android.content.ComponentName
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.BatteryManager
import android.view.View
import android.widget.*

fun card(c: Context) = LinearLayout(c).apply {
  orientation = LinearLayout.VERTICAL; gravity = 17; setPadding(c.dp(12), c.dp(12), c.dp(12), c.dp(12))
  background = GradientDrawable().apply { setColor(0x99101014.toInt()); cornerRadius = c.dp(28).toFloat(); setStroke(2, 0x44FFFFFF) }
}

fun batteryCard(c: Context): View = card(c).apply {
  val level = c.getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
  addView(object : View(c) {
    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = c.dp(9).toFloat(); strokeCap = Paint.Cap.ROUND }
    override fun onDraw(cv: Canvas) {
      val m = p.strokeWidth
      p.color = 0x55FFFFFF; cv.drawArc(m, m, width - m, height - m, 0f, 360f, false, p)
      p.color = if (level <= 20) 0xFFFF453A.toInt() else 0xFF32D74B.toInt()
      cv.drawArc(m, m, width - m, height - m, -90f, level * 3.6f, false, p)
    }
  }, LinearLayout.LayoutParams(c.dp(82), c.dp(82)))
  addView(TextView(c).apply { text = "$level%"; textSize = 28f; gravity = 17; setTextColor(-1) })
}

fun musicCard(c: Context): Pair<View, () -> Unit> {
  fun session() = runCatching {
    c.getSystemService(MediaSessionManager::class.java).getActiveSessions(ComponentName(c, Island::class.java)).firstOrNull()
  }.getOrNull()
  val title = TextView(c).apply { textSize = 14f; maxLines = 2; gravity = 17; setTextColor(-1) }
  val row = LinearLayout(c).apply { gravity = 17 }
  val play = TextView(c)
  val update = {
    val s = session()
    title.text = s?.metadata?.getString("android.media.metadata.TITLE") ?: "Tidak ada musik"
    play.text = if (s?.playbackState?.state == PlaybackState.STATE_PLAYING) "❚❚" else "▶"
  }
  fun button(t: TextView, action: () -> Unit) {
    t.textSize = 20f; t.gravity = 17; t.setTextColor(-1)
    t.setOnClickListener { action(); t.postDelayed({ update() }, 400) }
    row.addView(t, LinearLayout.LayoutParams(0, c.dp(48), 1f))
  }
  button(TextView(c).apply { text = "⏮" }) { session()?.transportControls?.skipToPrevious() }
  button(play) { session()?.let { if (it.playbackState?.state == PlaybackState.STATE_PLAYING) it.transportControls.pause() else it.transportControls.play() } }
  button(TextView(c).apply { text = "⏭" }) { session()?.transportControls?.skipToNext() }
  val box = card(c)
  box.addView(title, LinearLayout.LayoutParams(-1, 0, 1f)); box.addView(row)
  update()
  return box to update
}
