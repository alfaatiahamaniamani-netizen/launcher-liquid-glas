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
    intArrayOf(0x70FFFFFF, 0x1CFFFFFF, 0x10FFFFFF, 0x48FFFFFF)).apply { cornerRadius = radius; setStroke(2, 0x66FFFFFF) }
  fun clock(t: TextClock) {
    val mode = prefs(t.context).getInt("clock", 0)
    val f = if (mode == 2) "HH\nmm" else "HH:mm"
    t.format12Hour = f; t.format24Hour = f
    t.typeface = Typeface.create(listOf("sans-serif-medium", "sans-serif-thin", "sans-serif-medium", "serif", "monospace")[mode], Typeface.NORMAL)
    t.textSize = if (mode == 2) 96f else 76f
    t.setTextColor(Color.WHITE); t.gravity = 17; t.setLineSpacing(0f, 0.85f)
  }
}

fun Context.dp(v: Int) = (v * resources.displayMetrics.density).toInt()

fun screen(c: Context, content: android.view.View): android.view.View {
  val root = android.widget.FrameLayout(c)
  root.background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Style.color(c), 0xFF05070A.toInt()))
  Style.prefs(c).getString("wall", null)?.let { s ->
    runCatching {
      val src = android.graphics.ImageDecoder.createSource(c.contentResolver, android.net.Uri.parse(s))
      val bmp = android.graphics.ImageDecoder.decodeBitmap(src) { d, info, _ -> d.setTargetSampleSize(maxOf(1, info.size.height / 1600)) }
      root.addView(android.widget.ImageView(c).apply { scaleType = android.widget.ImageView.ScaleType.CENTER_CROP; setImageBitmap(bmp); setColorFilter(0x55000000, android.graphics.PorterDuff.Mode.SRC_ATOP) }, -1, -1)
    }
  }
  if (Style.prefs(c).getString("wall", null) == null) blobs(c, root)
  root.addView(content, -1, -1)
  return root
}

fun blobs(c: Context, root: android.widget.FrameLayout) {
  listOf(Triple(0x665E5CE6, -170, -100), Triple(0x5564D2FF, 80, 220), Triple(0x44BF5AF2, -140, 480)).forEach { (color, x, y) ->
    val v = android.view.View(c)
    v.background = GradientDrawable().apply { shape = GradientDrawable.OVAL; gradientType = GradientDrawable.RADIAL_GRADIENT; gradientRadius = c.dp(260).toFloat(); colors = intArrayOf(color.toInt(), 0) }
    root.addView(v, android.widget.FrameLayout.LayoutParams(c.dp(520), c.dp(520)).apply { leftMargin = c.dp(x); topMargin = c.dp(y) })
  }
}

fun size(c: Context, key: String, def: Int) = Style.prefs(c).getInt(key, def)
