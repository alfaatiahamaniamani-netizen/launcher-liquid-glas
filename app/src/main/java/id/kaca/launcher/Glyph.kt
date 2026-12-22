package id.kaca.launcher
import android.graphics.*
import android.graphics.drawable.Drawable

val glyphNames = setOf("✈", "📶", "📱", "ᛒ", "🔦", "⏱", "🧮", "📷", "☀", "🔊")

fun glyph(cv: Canvas, n: String, x: Float, y: Float, s: Float, color: Int) {
  val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.STROKE; strokeWidth = s * .18f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
  fun line(vararg v: Float) {
    val path = Path().apply { moveTo(x + v[0] * s, y + v[1] * s); for (i in 2 until v.size step 2) lineTo(x + v[i] * s, y + v[i + 1] * s) }
    cv.drawPath(path, p)
  }
  fun circle(dx: Float, dy: Float, r: Float) = cv.drawCircle(x + dx * s, y + dy * s, r * s, p)
  fun box(l: Float, t: Float, r: Float, b: Float) = cv.drawRoundRect(x + l * s, y + t * s, x + r * s, y + b * s, s * .2f, s * .2f, p)
  when (n) {
    "✈" -> { line(0f, -1f, 0f, .9f); line(-1f, .25f, 0f, -.3f, 1f, .25f); line(-.45f, 1f, 0f, .7f, .45f, 1f) }
    "📶" -> { for (r in listOf(.55f, 1.1f)) cv.drawArc(x - r * s, y + .6f * s - r * s, x + r * s, y + .6f * s + r * s, 225f, 90f, false, p); circle(0f, .6f, .08f) }
    "📱" -> for (i in 0..3) line(-.75f + i * .5f, .8f, -.75f + i * .5f, .4f - i * .4f)
    "ᛒ" -> line(-.55f, -.5f, .55f, .5f, 0f, 1f, 0f, -1f, .55f, -.5f, -.55f, .5f)
    "🔦" -> { line(-.55f, -1f, .55f, -1f, .55f, -.55f, .28f, -.15f, .28f, 1f, -.28f, 1f, -.28f, -.15f, -.55f, -.55f, -.55f, -1f); line(0f, .15f, 0f, .4f) }
    "⏱" -> { circle(0f, .1f, .85f); line(0f, .1f, .35f, -.3f); line(-.25f, -1f, .25f, -1f) }
    "🧮" -> { box(-.75f, -1f, .75f, 1f); line(-.4f, -.55f, .4f, -.55f); for (i in -1..1) for (j in 0..1) circle(i * .38f, .1f + j * .45f, .04f) }
    "📷" -> { box(-1f, -.55f, 1f, .8f); circle(0f, .1f, .38f); line(-.4f, -.55f, -.22f, -.85f, .22f, -.85f, .4f, -.55f) }
    "☀" -> { circle(0f, 0f, .4f); for (i in 0..7) { val a = i * Math.PI / 4; val c = Math.cos(a).toFloat(); val d = Math.sin(a).toFloat(); line(c * .75f, d * .75f, c, d) } }
    "🔊" -> { line(-1f, -.35f, -.55f, -.35f, -.05f, -.8f, -.05f, .8f, -.55f, .35f, -1f, .35f, -1f, -.35f); for (r in listOf(.45f, .85f)) cv.drawArc(x - r * s, y - r * s, x + r * s, y + r * s, -45f, 90f, false, p) }
  }
}

class Glyph(private val name: String) : Drawable() {
  override fun draw(cv: Canvas) = glyph(cv, name, bounds.exactCenterX(), bounds.exactCenterY(), minOf(bounds.width(), bounds.height()) * .2f, -1)
  override fun setAlpha(a: Int) {}
  override fun setColorFilter(f: ColorFilter?) {}
  @Deprecated("") override fun getOpacity() = PixelFormat.TRANSLUCENT
}
