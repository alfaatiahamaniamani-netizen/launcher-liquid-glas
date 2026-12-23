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

private val iconCache = HashMap<String, android.graphics.drawable.Drawable>()

class Home : Activity() {
  private var tick: () -> Unit = {}
  private var badges = mapOf<String, Int>()
  private val loop = object : Runnable { override fun run() { tick(); window.decorView.postDelayed(this, 2000) } }
  override fun onResume() { super.onResume(); draw(); askHome(); window.decorView.postDelayed(loop, 2000) }
  override fun onPause() { super.onPause(); window.decorView.removeCallbacks(loop) }
  @Deprecated("launcher") override fun onBackPressed() { draw() }

  private var downX = 0f
  private var downY = 0f
  override fun dispatchTouchEvent(e: MotionEvent): Boolean {
    if (e.action == MotionEvent.ACTION_DOWN) { downX = e.x; downY = e.y }
    if (e.action == MotionEvent.ACTION_UP && downY < dp(130) && e.y - downY > dp(110) && e.y - downY > 2 * Math.abs(e.x - downX)) {
      startActivity(Intent(this, Control::class.java))
      e.action = MotionEvent.ACTION_CANCEL
    }
    return super.dispatchTouchEvent(e)
  }

  private fun id(a: ResolveInfo) = a.activityInfo.packageName + "/" + a.activityInfo.name
  private fun dockIds() = dockList(this)

  private fun icon(a: ResolveInfo, label: Boolean): View {
    val cached = iconCache.getOrPut(id(a)) { a.loadIcon(packageManager) }
    var pic = cached.constantState?.newDrawable()?.mutate() ?: cached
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
      image.foreground = android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
        intArrayOf(0x55FFFFFF, 0, 0)).apply { cornerRadius = dp(15).toFloat(); setStroke(2, 0x66FFFFFF) }
      val holder = FrameLayout(context)
      holder.addView(image, FrameLayout.LayoutParams(dp(size(context, "icon", 68)), dp(size(context, "icon", 68)), 17))
      badges[a.activityInfo.packageName]?.let { n ->
        holder.addView(TextView(context).apply {
          text = if (n > 99) "99+" else "$n"; textSize = 10f; gravity = 17; setTextColor(-1); minWidth = dp(20); setPadding(dp(4), 0, dp(4), 0)
          background = android.graphics.drawable.GradientDrawable().apply { setColor(0xFFFF3B30.toInt()); cornerRadius = dp(10).toFloat() }
        }, FrameLayout.LayoutParams(-2, dp(20), Gravity.TOP or Gravity.END))
      }
      addView(holder, LinearLayout.LayoutParams(dp(size(context, "icon", 68) + 8), dp(size(context, "icon", 68) + 4)))
      if (label) addView(TextView(context).apply { text = if (a.activityInfo.packageName == packageName) "Pengaturan Kaca" else a.loadLabel(packageManager); textSize = 11f; setSingleLine(); gravity = 17; setTextColor(-1); setPadding(dp(2), dp(5), dp(2), 0) })
      setOnTouchListener { v, e ->
        val down = e.action == MotionEvent.ACTION_DOWN
        if (down || e.action == MotionEvent.ACTION_UP || e.action == MotionEvent.ACTION_CANCEL)
          v.animate().scaleX(if (down) .88f else 1f).scaleY(if (down) .88f else 1f).setDuration(120).start()
        false
      }
      setOnClickListener {
        if (a.activityInfo.packageName == packageName) { startActivity(Intent(context, Panel::class.java)); return@setOnClickListener }
        val key = "n_" + a.activityInfo.packageName
        Style.prefs(context).edit().putInt(key, size(context, key, 0) + 1).apply()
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

  private fun category(a: ResolveInfo): String {
    val p = a.activityInfo.packageName.lowercase()
    fun has(vararg k: String) = k.any { p.contains(it) }
    return when {
      a.activityInfo.applicationInfo.category == 0 -> "Game"
      has("whatsapp", "facebook", "instagram", "telegram", "tiktok", "musically", "twitter", "discord", "messag") -> "Sosial"
      has("dana", "ovo", "bank", "bca", "bri", "pay", "wallet", "gojek", "shopee", "tokopedia") -> "Keuangan & Belanja"
      has("youtube", "music", "video", "spotify", "radio", "gallery", "camera", "capcut", "alight") -> "Hiburan & Kreasi"
      has("docs", "drive", "gmail", "office", "calendar", "note", "onedrive", "meet") -> "Produktivitas"
      has("samsung", "sec.android", "android", "google") -> "Utilitas"
      else -> "Lainnya"
    }
  }

  private fun library(apps: List<ResolveInfo>): View {
    val box = GridLayout(this).apply { columnCount = 2 }
    val cell = (resources.displayMetrics.widthPixels - dp(20)) / 2
    val inner = (cell - dp(40)) / 2
    fun spot() = GridLayout.LayoutParams().apply { width = inner; height = inner }
    fun folder(name: String, list: List<ResolveInfo>) {
      if (list.isEmpty()) return
      val tile = GridLayout(this).apply { columnCount = 2; background = Style.glass(dp(30).toFloat()); setPadding(dp(12), dp(12), dp(12), dp(12)) }
      val big = if (list.size > 4) 3 else list.size
      list.take(big).forEach { a -> tile.addView(ImageView(this).apply {
        setImageDrawable(a.loadIcon(packageManager)); setPadding(dp(3), dp(3), dp(3), dp(3)); setOnClickListener { icon(a, false).performClick() }
      }, spot()) }
      if (list.size > 4) {
        val mini = GridLayout(this).apply { columnCount = 2 }
        list.drop(3).take(4).forEach { a -> mini.addView(ImageView(this).apply { setImageDrawable(a.loadIcon(packageManager)); setPadding(dp(2), dp(2), dp(2), dp(2)) }, GridLayout.LayoutParams().apply { width = inner / 2; height = inner / 2 }) }
        val open = View.OnClickListener {
          val all = GridLayout(this).apply { columnCount = 4 }
          list.forEach { all.addView(icon(it, true), GridLayout.LayoutParams().apply { width = dp(72); height = dp(100) }) }
          android.app.AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog).setTitle(name).setView(ScrollView(this).apply { addView(all) }).show()
        }
        mini.setOnClickListener(open)
        for (i in 0 until mini.childCount) mini.getChildAt(i).setOnClickListener(open)
        tile.addView(mini, spot())
      }
      val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = 1; setPadding(dp(8), 0, dp(8), dp(12)) }
      wrap.addView(tile, LinearLayout.LayoutParams(cell - dp(16), cell - dp(16)))
      wrap.addView(TextView(this).apply { text = name; textSize = 12f; setTextColor(-1) })
      box.addView(wrap, GridLayout.LayoutParams().apply { width = cell })
    }
    folder("Saran", apps.sortedByDescending { size(this, "n_" + it.activityInfo.packageName, 0) }.take(4))
    folder("Baru ditambahkan", apps.sortedByDescending { runCatching { packageManager.getPackageInfo(it.activityInfo.packageName, 0).firstInstallTime }.getOrDefault(0L) }.take(7))
    apps.groupBy { category(it) }.forEach { (name, list) -> folder(name, list) }
    val page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(10), dp(8), dp(10), 0) }
    page.addView(TextView(this).apply { text = "\uD83D\uDD0D Pustaka aplikasi"; gravity = 17; setTextColor(-1); setPadding(0, dp(12), 0, dp(12)); background = Style.glass(dp(24).toFloat()) },
      LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(8), 0, dp(8), dp(14)) })
    page.addView(box)
    return ScrollView(this).apply { isVerticalScrollBarEnabled = false; addView(page) }
  }

  override fun onWindowFocusChanged(f: Boolean) { super.onWindowFocusChanged(f); if (f) hideBar(this) }

  private fun askHome() {
    if (Style.prefs(this).getBoolean("asked", false)) return
    val roles = getSystemService(android.app.role.RoleManager::class.java)
    if (!roles.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME) || roles.isRoleHeld(android.app.role.RoleManager.ROLE_HOME)) return
    Style.prefs(this).edit().putBoolean("asked", true).apply()
    runCatching { startActivityForResult(roles.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME), 2) }
  }

  private fun widget(type: Int): View {
    val v = when (type) {
      0 -> musicCard(this).let { tick = it.second; it.first }
      1 -> batteryCard(this)
      2 -> calendarCard(this)
      3 -> clockCard(this)
      else -> photoCard(this)
    }
    return v
  }

  private fun draw() {
    badges = runCatching {
      Island.live?.activeNotifications?.filter { !it.isOngoing && it.notification.flags and android.app.Notification.FLAG_GROUP_SUMMARY == 0 }
        ?.groupingBy { it.packageName }?.eachCount()
    }.getOrNull() ?: mapOf()
    val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val apps = packageManager.queryIntentActivities(main, 0).sortedBy { it.loadLabel(packageManager).toString().lowercase() }
    val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(6), 0, dp(10)); isFocusableInTouchMode = true }
    fun side() = LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(14), 0, dp(14), dp(10)) }

    val top = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    top.addView(TextClock(this).apply {
      format12Hour = "EEEE, d MMMM  •  HH:mm"; format24Hour = "EEEE, d MMMM  •  HH:mm"; gravity = 17; textSize = 16f; setTextColor(-1); setPadding(0, 0, 0, dp(10))
      setOnClickListener { startActivity(Intent(context, Panel::class.java)) }
      setOnLongClickListener { startActivity(Intent(context, Control::class.java)); true }
    })
    val widgets = LinearLayout(this)
    top.getChildAt(0).visibility = View.GONE
    tick = {}
    val h = dp(size(this, "widget", 165))
    listOf(size(this, "w0", 0), size(this, "w1", 1)).forEachIndexed { n, type ->
      widgets.addView(widget(type), LinearLayout.LayoutParams(0, h, 1f).apply { if (n == 0) rightMargin = dp(10) })
    }
    top.addView(widgets)
    root.addView(statusBar(this) { startActivity(Intent(this, Control::class.java)) }, LinearLayout.LayoutParams(-1, dp(38)))
    top.setPadding(dp(14), dp(10), dp(14), dp(12))
    val search = EditText(this).apply {
      hint = "\uD83D\uDD0D Cari"; setSingleLine(); textSize = 13f; gravity = 17; setTextColor(-1); setHintTextColor(-1); minWidth = dp(110)
      background = Style.glass(dp(18).toFloat()); setPadding(dp(16), dp(6), dp(16), dp(6))
      setOnFocusChangeListener { _, f -> if (f) widgets.visibility = View.GONE }
    }

    val row = LinearLayout(this)
    val pager = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; overScrollMode = View.OVER_SCROLL_NEVER; addView(row) }
    val dots = TextView(this).apply { gravity = 17; setTextColor(-1) }
    val width = resources.displayMetrics.widthPixels
    var pages = 1
    fun mark(p: Int) { search.hint = if (p == 0) "\uD83D\uDD0D Cari" else (0 until pages).joinToString(" ") { if (it == p) "●" else "○" } }
    fun fill(list: List<ResolveInfo>) {
      (top.parent as? ViewGroup)?.removeView(top)
      row.removeAllViews(); pager.scrollTo(0, 0)
      val searching = search.text.isNotEmpty()
      val cols = Style.prefs(this).getInt("grid", 0) + 4
      val rowH = dp(size(this, "icon", 68) + size(this, "gap", 26))
      val full = maxOf(1, pager.height / rowH)
      val first = if (searching || search.hasFocus()) full else maxOf(1, (pager.height - dp(size(this, "widget", 165) + 22)) / rowH)
      val shown = if (searching) list else list.filter { id(it) !in dockIds() }
      val chunks = listOf(shown.take(cols * first)) + shown.drop(cols * first).chunked(cols * full)
      chunks.forEachIndexed { n, chunk ->
        val page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        if (n == 0 && !searching && !search.hasFocus()) page.addView(top)
        val grid = GridLayout(this).apply { columnCount = cols; setPadding(dp(8), 0, dp(8), 0) }
        chunk.forEach { grid.addView(icon(it, searching), GridLayout.LayoutParams().apply { this.width = (width - dp(16)) / cols; height = rowH }) }
        page.addView(grid)
        page.setOnLongClickListener { startActivity(Intent(this, Panel::class.java)); true }
        row.addView(page, LinearLayout.LayoutParams(width, -1))
      }
      pages = chunks.size
      if (!searching) { row.addView(library(list), LinearLayout.LayoutParams(width, -1)); pages++ }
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
    root.addView(search, LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.CENTER_HORIZONTAL; setMargins(0, dp(6), 0, dp(8)) })

    val dock = LinearLayout(this).apply { setPadding(dp(8), dp(12), dp(8), dp(12)); background = Style.glass(dp(32).toFloat()) }
    val chosen = dockIds().mapNotNull { key -> apps.find { id(it) == key } }
    chosen.forEach { dock.addView(icon(it, false), LinearLayout.LayoutParams(0, -2, 1f)) }
    if (chosen.isEmpty()) dock.addView(TextView(this).apply { text = "Tahan aplikasi untuk masuk dock"; gravity = 17; setTextColor(-1) }, LinearLayout.LayoutParams(-1, dp(54)))
    root.addView(dock, side())
    setContentView(screen(this, root))
    root.alpha = .4f; root.scaleX = .97f; root.scaleY = .97f
    root.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(220).setInterpolator(android.view.animation.DecelerateInterpolator()).start()
    pager.post { fill(apps) }
  }
}
