package id.kaca.launcher
import android.app.Activity
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Outline
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.LayerDrawable
import android.os.BatteryManager
import android.text.Editable
import android.text.TextWatcher
import android.view.*
import android.widget.*

class Home : Activity() {
  override fun onResume() { super.onResume(); draw() }
  @Deprecated("launcher") override fun onBackPressed() {}

  private fun id(a: ResolveInfo) = a.activityInfo.packageName + "/" + a.activityInfo.name
  private fun dockIds() = Style.prefs(this).getString("dock", "")!!.split(",").filter { it.isNotEmpty() }

  private fun icon(a: ResolveInfo, label: Boolean): View {
    var pic = a.loadIcon(packageManager)
    (pic as? AdaptiveIconDrawable)?.let { ad ->
      if (ad.background != null && ad.foreground != null) pic = LayerDrawable(arrayOf(ad.background, ad.foreground)).apply {
        for (i in 0..1) setLayerInset(i, -dp(13), -dp(13), -dp(13), -dp(13))
      }
    }
    val image = ImageView(this).apply {
      setImageDrawable(pic); clipToOutline = true
      outlineProvider = object : ViewOutlineProvider() {
        override fun getOutline(v: View, o: Outline) = o.setRoundRect(0, 0, v.width, v.height, dp(15).toFloat())
      }
    }
    return LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL; gravity = 17
      addView(image, LinearLayout.LayoutParams(dp(54), dp(54)))
      if (label) addView(TextView(context).apply { text = a.loadLabel(packageManager); textSize = 11f; setSingleLine(); gravity = 17; setTextColor(-1); setPadding(dp(2), dp(5), dp(2), 0) })
      setOnClickListener {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
          .setClassName(a.activityInfo.packageName, a.activityInfo.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      }
      setOnLongClickListener {
        val d = dockIds().toMutableList()
        if (!d.remove(id(a)) && d.size < 4) d.add(id(a))
        Style.prefs(context).edit().putString("dock", d.joinToString(",")).apply(); draw(); true
      }
    }
  }

  private fun draw() {
    val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val apps = packageManager.queryIntentActivities(main, 0).sortedBy { it.loadLabel(packageManager).toString().lowercase() }
    val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(40), 0, dp(10)); isFocusableInTouchMode = true }
    fun side() = LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(14), 0, dp(14), dp(10)) }

    val widget = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL; setPadding(0, dp(12), 0, dp(12)); background = Style.glass(dp(30).toFloat())
      addView(TextClock(context).also { Style.clock(it) })
      addView(TextClock(context).apply { format12Hour = "EEEE, d MMMM"; format24Hour = "EEEE, d MMMM"; gravity = 17; setTextColor(-1) })
      val level = getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
      addView(TextView(context).apply { text = "Baterai $level%"; textSize = 12f; gravity = 17; setTextColor(0xB3FFFFFF.toInt()) })
      setOnClickListener { startActivity(Intent(context, Panel::class.java)) }
      setOnLongClickListener { startActivity(Intent(context, Control::class.java)); true }
    }
    root.addView(widget, side())
    val search = EditText(this).apply {
      hint = "Cari aplikasi"; setSingleLine(); textSize = 14f; gravity = 17; setTextColor(-1); setHintTextColor(0x99FFFFFF.toInt())
      background = Style.glass(dp(22).toFloat()); setPadding(dp(16), dp(10), dp(16), dp(10))
    }
    root.addView(search, side())

    val row = LinearLayout(this)
    val pager = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; overScrollMode = View.OVER_SCROLL_NEVER; addView(row) }
    val dots = TextView(this).apply { gravity = 17; setTextColor(-1) }
    val width = resources.displayMetrics.widthPixels
    var pages = 1
    fun mark(p: Int) { dots.text = (0 until pages).joinToString("  ") { if (it == p) "●" else "○" } }
    fun fill(list: List<ResolveInfo>) {
      row.removeAllViews(); pager.scrollTo(0, 0)
      val cols = Style.prefs(this).getInt("grid", 0) + 4
      val rows = maxOf(1, pager.height / dp(88))
      val chunks = list.chunked(cols * rows); pages = maxOf(1, chunks.size)
      chunks.forEach { chunk ->
        val page = GridLayout(this).apply { columnCount = cols; setPadding(dp(8), 0, dp(8), 0) }
        chunk.forEach { page.addView(icon(it, true), GridLayout.LayoutParams().apply { this.width = (width - dp(16)) / cols; height = dp(88) }) }
        row.addView(page, LinearLayout.LayoutParams(width, -1))
      }
      mark(0)
    }
    var start = 0
    pager.setOnTouchListener { _, e ->
      if (e.action == MotionEvent.ACTION_UP || e.action == MotionEvent.ACTION_CANCEL) {
        val moved = pager.scrollX - start * width
        val target = (start + if (moved > width / 6) 1 else if (moved < -width / 6) -1 else 0).coerceIn(0, pages - 1)
        start = target; mark(target); pager.post { pager.smoothScrollTo(target * width, 0) }; true
      } else false
    }
    search.addTextChangedListener(object : TextWatcher {
      override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
      override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) { start = 0; fill(apps.filter { it.loadLabel(packageManager).contains(s ?: "", true) }) }
      override fun afterTextChanged(s: Editable?) {}
    })
    root.addView(pager, LinearLayout.LayoutParams(-1, 0, 1f))
    root.addView(dots)

    val dock = LinearLayout(this).apply { setPadding(dp(8), dp(12), dp(8), dp(12)); background = Style.glass(dp(32).toFloat()) }
    val chosen = dockIds().mapNotNull { key -> apps.find { id(it) == key } }
    chosen.forEach { dock.addView(icon(it, false), LinearLayout.LayoutParams(0, -2, 1f)) }
    if (chosen.isEmpty()) dock.addView(TextView(this).apply { text = "Tahan aplikasi untuk masuk dock"; gravity = 17; setTextColor(-1) }, LinearLayout.LayoutParams(-1, dp(54)))
    root.addView(dock, side())
    setContentView(screen(this, root))
    pager.post { fill(apps) }
  }
}
