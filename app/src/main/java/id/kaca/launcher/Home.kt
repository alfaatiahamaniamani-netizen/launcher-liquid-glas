package id.kaca.launcher
import android.app.Activity
import android.content.Intent
import android.content.pm.ResolveInfo
import android.view.*
import android.widget.*

class Home : Activity() {
  override fun onResume() { super.onResume(); draw() }
  @Deprecated("launcher") override fun onBackPressed() {}

  private fun id(a: ResolveInfo) = a.activityInfo.packageName + "/" + a.activityInfo.name
  private fun dockIds() = Style.prefs(this).getString("dock", "")!!.split(",").filter { it.isNotEmpty() }

  private fun icon(a: ResolveInfo, label: Boolean) = TextView(this).apply {
    gravity = 17; textSize = 11f; setSingleLine(); setTextColor(-1)
    val pic = a.loadIcon(packageManager).apply { setBounds(0, 0, dp(54), dp(54)) }
    setCompoundDrawables(null, pic, null, null)
    if (label) text = a.loadLabel(packageManager)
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

  private fun draw() {
    val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val apps = packageManager.queryIntentActivities(main, 0).sortedBy { it.loadLabel(packageManager).toString().lowercase() }
    val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(48), dp(12), dp(12)) }
    root.addView(TextClock(this).also { Style.clock(it); it.setOnClickListener { _ -> startActivity(Intent(this, Panel::class.java)) }; it.setOnLongClickListener { _ -> startActivity(Intent(this, Control::class.java)); true } })
    val grid = GridView(this).apply { numColumns = Style.prefs(context).getInt("grid", 0) + 4; verticalSpacing = dp(14); isVerticalScrollBarEnabled = false }
    grid.adapter = object : BaseAdapter() {
      override fun getCount() = apps.size
      override fun getItem(i: Int) = apps[i]
      override fun getItemId(i: Int) = i.toLong()
      override fun getView(i: Int, old: View?, p: ViewGroup): View = icon(apps[i], true)
    }
    root.addView(grid, LinearLayout.LayoutParams(-1, 0, 1f))
    val dock = LinearLayout(this).apply { setPadding(dp(8), dp(12), dp(8), dp(12)); background = Style.glass(dp(32).toFloat()) }
    val chosen = dockIds().mapNotNull { key -> apps.find { id(it) == key } }
    chosen.forEach { dock.addView(icon(it, false), LinearLayout.LayoutParams(0, -2, 1f)) }
    if (chosen.isEmpty()) dock.addView(TextView(this).apply { text = "Tahan aplikasi untuk masuk dock"; gravity = 17; setTextColor(-1) }, LinearLayout.LayoutParams(-1, dp(54)))
    root.addView(dock)
    setContentView(screen(this, root))
  }
}
