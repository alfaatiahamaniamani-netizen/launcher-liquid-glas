package id.kaca.launcher
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.TextClock

object Style {
  val colors = listOf("#1D4E89", "#6A2C70", "#0F6E5C", "#9A3B3B", "#22252B")
  fun prefs(c: Context) = c.getSharedPreferences("s", 0)
  fun color(c: Context) = Color.parseColor(colors[prefs(c).getInt("color", 0)])
  fun glass(radius: Float) = GradientDrawable(GradientDrawable.Orientation.TL_BR,
    intArrayOf(0x55FFFFFF, 0x18FFFFFF, 0x30FFFFFF)).apply { cornerRadius = radius; setStroke(2, 0x66FFFFFF) }
  fun clock(t: TextClock) {
    val mode = prefs(t.context).getInt("clock", 0)
    val f = if (mode == 2) "HH\nmm" else "HH:mm"
    t.format12Hour = f; t.format24Hour = f
    t.typeface = Typeface.create(if (mode == 1) "sans-serif-thin" else "sans-serif-medium", Typeface.NORMAL)
    t.textSize = if (mode == 2) 96f else 76f
    t.setTextColor(Color.WHITE); t.gravity = 17; t.setLineSpacing(0f, 0.85f)
  }
}
