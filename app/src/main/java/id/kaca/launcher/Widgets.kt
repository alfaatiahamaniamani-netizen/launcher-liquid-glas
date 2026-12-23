package id.kaca.launcher
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.BatteryManager
import android.view.View
import android.widget.*

fun dockList(c: Context): List<String> {
  val p = Style.prefs(c)
  if (!p.getBoolean("dock4", false)) {
    val apps = listOf("com.samsung.android.dialer", "com.google.android.dialer", "com.android.chrome", "com.whatsapp",
      "com.samsung.android.messaging", "com.google.android.apps.messaging", "com.sec.android.app.camera", "com.sec.android.gallery3d")
      .mapNotNull { c.packageManager.getLaunchIntentForPackage(it)?.component }.map { it.packageName + "/" + it.className }
    val mine = p.getString("dock", "")!!.split(",").filter { it.isNotEmpty() }
    p.edit().putString("dock", (mine + apps).distinct().take(4).joinToString(",")).putBoolean("dock4", true).apply()
  }
  val saved = Style.prefs(c).getString("dock", "")!!.split(",").filter { it.isNotEmpty() }
  if (saved.isNotEmpty()) return saved
  return listOf(Intent(Intent.ACTION_DIAL), Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
    Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")), Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MUSIC))
    .mapNotNull { i -> c.packageManager.resolveActivity(i, 0)?.activityInfo?.packageName?.let { c.packageManager.getLaunchIntentForPackage(it)?.component } }
    .map { it.packageName + "/" + it.className }.distinct()
}

fun battery(c: Context) = c.getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)

fun dark(radius: Float, color: Int = 0xE61C1C1E.toInt()) = GradientDrawable().apply { setColor(color); cornerRadius = radius; setStroke(2, 0x33FFFFFF) }

fun batteryCard(c: Context): View = LinearLayout(c).apply {
  orientation = LinearLayout.VERTICAL; setPadding(c.dp(16), c.dp(16), c.dp(16), c.dp(10)); background = dark(c.dp(26).toFloat())
  val level = battery(c)
  addView(object : View(c) {
    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = c.dp(7).toFloat(); strokeCap = Paint.Cap.ROUND }
    override fun onDraw(cv: Canvas) {
      val m = p.strokeWidth
      p.style = Paint.Style.STROKE; p.color = 0xFF8E8E93.toInt(); cv.drawArc(m, m, width - m, height - m, 0f, 360f, false, p)
      p.color = if (level <= 20) 0xFFFF453A.toInt() else 0xFF32D74B.toInt(); cv.drawArc(m, m, width - m, height - m, -90f, level * 3.6f, false, p)
      p.strokeWidth = c.dp(2).toFloat(); p.color = -1
      cv.drawRoundRect(width * .4f, height * .32f, width * .6f, height * .68f, 6f, 6f, p); p.strokeWidth = m
    }
  }, LinearLayout.LayoutParams(c.dp(66), c.dp(66)))
  addView(View(c), LinearLayout.LayoutParams(1, 0, 1f))
  addView(TextView(c).apply { text = "$level%"; textSize = 36f; setTextColor(-1); typeface = Typeface.create("sans-serif-light", Typeface.NORMAL) })
}

fun musicCard(c: Context): Pair<View, () -> Unit> {
  fun session() = runCatching {
    c.getSystemService(MediaSessionManager::class.java).getActiveSessions(ComponentName(c, Island::class.java)).firstOrNull()
  }.getOrNull()
  val art = ImageView(c).apply { background = dark(c.dp(12).toFloat(), 0xFF333336.toInt()); clipToOutline = true; scaleType = ImageView.ScaleType.CENTER_CROP }
  val note = TextView(c).apply { text = "♪"; textSize = 28f; gravity = 17; setTextColor(0xFFAAAAAA.toInt()) }
  val title = TextView(c).apply { textSize = 13f; maxLines = 2; setTextColor(-1); typeface = Typeface.DEFAULT_BOLD }
  val play = TextView(c).apply { gravity = 17; textSize = 18f; setTextColor(-1); background = dark(c.dp(23).toFloat(), 0xFF3A3A3C.toInt()) }
  val update = {
    val s = session()
    val m = s?.metadata
    val pic = m?.getBitmap("android.media.metadata.ALBUM_ART")
    art.setImageBitmap(pic); note.visibility = if (pic == null) View.VISIBLE else View.GONE
    title.text = m?.getString("android.media.metadata.TITLE") ?: "Tidak diputar"
    play.text = if (s?.playbackState?.state == PlaybackState.STATE_PLAYING) "❚❚" else "▶"
  }
  play.setOnClickListener {
    session()?.let { if (it.playbackState?.state == PlaybackState.STATE_PLAYING) it.transportControls.pause() else it.transportControls.play() }
    play.postDelayed({ update() }, 400)
  }
  title.setOnClickListener { session()?.transportControls?.skipToNext(); title.postDelayed({ update() }, 600) }
  val box = FrameLayout(c).apply { background = dark(c.dp(26).toFloat()); setPadding(c.dp(14), c.dp(14), c.dp(12), c.dp(12)) }
  box.addView(art, FrameLayout.LayoutParams(c.dp(62), c.dp(62)))
  box.addView(note, FrameLayout.LayoutParams(c.dp(62), c.dp(62)))
  box.addView(title, FrameLayout.LayoutParams(-1, -2, 80).apply { rightMargin = c.dp(50); bottomMargin = c.dp(6) })
  box.addView(play, FrameLayout.LayoutParams(c.dp(46), c.dp(46), 85))
  update()
  return box to update
}

class TallClock(c: Context) : View(c) {
  private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create("sans-serif-condensed-light", Typeface.NORMAL); textAlign = Paint.Align.CENTER }
  override fun onDraw(cv: Canvas) {
    val t = android.text.format.DateFormat.format("HH:mm", System.currentTimeMillis()).toString()
    p.textScaleX = 1f; p.textSize = height * 1.3f
    p.textScaleX = minOf(1f, width * .94f / p.measureText(t))
    val r = Rect(); p.getTextBounds(t, 0, t.length, r)
    val y = height / 2f - r.exactCenterY()
    p.style = Paint.Style.FILL; p.shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), 0xB3FFFFFF.toInt(), 0x55FFFFFF, Shader.TileMode.CLAMP)
    cv.drawText(t, width / 2f, y, p)
    p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = 0xCCFFFFFF.toInt()
    cv.drawText(t, width / 2f, y, p)
    postInvalidateDelayed(5000)
  }
}

fun calendarCard(c: Context): View = LinearLayout(c).apply {
  orientation = LinearLayout.VERTICAL; setPadding(c.dp(10), c.dp(12), c.dp(10), c.dp(8)); background = dark(c.dp(26).toFloat())
  val now = java.util.Calendar.getInstance()
  val today = now.get(java.util.Calendar.DAY_OF_MONTH)
  val days = now.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
  now.set(java.util.Calendar.DAY_OF_MONTH, 1)
  val offset = now.get(java.util.Calendar.DAY_OF_WEEK) - 1
  addView(TextView(c).apply { text = android.text.format.DateFormat.format("MMMM", System.currentTimeMillis()).toString().uppercase(); textSize = 11f; setTextColor(0xFFFF453A.toInt()); typeface = Typeface.DEFAULT_BOLD })
  val grid = GridLayout(c).apply { columnCount = 7 }
  val cells = listOf("M", "S", "S", "R", "K", "J", "S") + List(offset) { "" } + (1..days).map { "$it" }
  cells.forEachIndexed { i, s ->
    grid.addView(TextView(c).apply {
      text = s; textSize = 9f; gravity = 17; setTextColor(if (i < 7) 0xFF8E8E93.toInt() else -1)
      if (s == "$today") background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0xFFFF453A.toInt()) }
    }, GridLayout.LayoutParams(GridLayout.spec(i / 7, 1f), GridLayout.spec(i % 7, 1f)).apply { width = 0; height = 0 })
  }
  addView(grid, LinearLayout.LayoutParams(-1, 0, 1f))
}

fun clockCard(c: Context): View = FrameLayout(c).apply {
  background = dark(c.dp(26).toFloat()); setPadding(c.dp(18), c.dp(18), c.dp(18), c.dp(18))
  addView(AnalogClock(c), FrameLayout.LayoutParams(-1, -1, 17))
}

fun photoCard(c: Context): View = FrameLayout(c).apply {
  background = dark(c.dp(26).toFloat()); clipToOutline = true
  val bmp = Style.prefs(c).getString("photo", null)?.let { s -> runCatching {
    android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(c.contentResolver, Uri.parse(s))) { d, info, _ ->
      d.setTargetSampleSize(maxOf(1, info.size.width / 600)) }
  }.getOrNull() }
  if (bmp != null) addView(ImageView(c).apply { scaleType = ImageView.ScaleType.CENTER_CROP; setImageBitmap(bmp) }, -1, -1)
  else addView(TextView(c).apply { text = "Pilih foto di Pengaturan"; gravity = 17; setTextColor(-1) }, -1, -1)
}
