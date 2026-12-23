package id.kaca.launcher
import android.content.Context
import android.view.View
import android.widget.*

fun pinHash(c: Context, pin: String): String = java.security.MessageDigest.getInstance("SHA-256")
  .digest((c.packageName + ":" + pin).toByteArray()).joinToString("") { "%02x".format(it) }

fun hasPin(c: Context) = Style.prefs(c).getString("pin", null) != null
fun pinOk(c: Context, pin: String) = Style.prefs(c).getString("pin", null) == pinHash(c, pin)

fun pinPad(c: Context, title: String, cancel: () -> Unit, done: (String) -> Boolean): View {
  val box = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; gravity = 1; setPadding(0, c.dp(72), 0, c.dp(24)) }
  box.addView(TextView(c).apply { text = title; textSize = 18f; setTextColor(-1) })
  val dots = TextView(c).apply { textSize = 22f; setTextColor(-1); setPadding(0, c.dp(18), 0, c.dp(28)) }
  var entry = ""
  fun show() { dots.text = (0..3).joinToString("  ") { if (it < entry.length) "●" else "○" } }
  show(); box.addView(dots)
  val grid = GridLayout(c).apply { columnCount = 3 }
  listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "Batal", "0", "⌫").forEach { k ->
    val key = TextView(c).apply {
      text = k; gravity = 17; setTextColor(-1); textSize = if (k == "Batal") 14f else 28f
      if (k != "Batal" && k != "⌫") background = Style.glass(c.dp(38).toFloat())
      setOnClickListener { v ->
        v.animate().scaleX(.88f).scaleY(.88f).setDuration(60).withEndAction { v.animate().scaleX(1f).scaleY(1f).setDuration(90).start() }
        when (k) {
          "Batal" -> cancel()
          "⌫" -> { entry = entry.dropLast(1); show() }
          else -> if (entry.length < 4) {
            entry += k; show()
            if (entry.length == 4 && !done(entry)) {
              entry = ""; show()
              dots.translationX = c.dp(20).toFloat()
              dots.animate().translationX(0f).setInterpolator(android.view.animation.BounceInterpolator()).setDuration(350).start()
            }
          }
        }
      }
    }
    grid.addView(key, GridLayout.LayoutParams().apply { width = c.dp(76); height = c.dp(76); setMargins(c.dp(10), c.dp(7), c.dp(10), c.dp(7)) })
  }
  box.addView(grid, LinearLayout.LayoutParams(-2, -2))
  return box
}
