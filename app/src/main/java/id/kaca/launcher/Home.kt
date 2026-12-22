package id.kaca.launcher
import android.app.Activity
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.*
import android.widget.*

class Home : Activity() {
  override fun onResume() { super.onResume(); draw() }
  @Deprecated("launcher") override fun onBackPressed() {}

  private fun draw() {
    val d = resources.displayMetrics.density
    fun px(v: Int) = (v * d).toInt()
    val root = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL; setPadding(px(16), px(48), px(16), px(16))
      background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Style.color(context), 0xFF05070A.toInt()))
    }
    root.addView(TextClock(this).also { Style.clock(it) })
    val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val apps = packageManager.queryIntentActivities(main, 0)
      .map { Triple(it.loadLabel(packageManager).toString(), it.loadIcon(packageManager), it.activityInfo) }
      .sortedBy { it.first.lowercase() }
    val grid = GridView(this).apply { numColumns = 4; verticalSpacing = px(14); isVerticalScrollBarEnabled = false }
    grid.adapter = object : BaseAdapter() {
      override fun getCount() = apps.size
      override fun getItem(i: Int) = apps[i]
      override fun getItemId(i: Int) = i.toLong()
      override fun getView(i: Int, old: View?, p: ViewGroup): View {
        val t = old as? TextView ?: TextView(this@Home).apply {
          gravity = 17; textSize = 11f; setSingleLine(); setTextColor(-1); compoundDrawablePadding = px(6)
        }
        val icon = apps[i].second.apply { setBounds(0, 0, px(56), px(56)) }
        t.setCompoundDrawables(null, icon, null, null); t.text = apps[i].first
        return t
      }
    }
    grid.setOnItemClickListener { _, v, i, _ ->
      v.animate().scaleX(.9f).scaleY(.9f).setDuration(70).withEndAction {
        v.scaleX = 1f; v.scaleY = 1f
        val a = apps[i].third
        startActivity(Intent(main).setClassName(a.packageName, a.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      }
    }
    root.addView(grid, LinearLayout.LayoutParams(-1, 0, 1f))
    val dock = TextView(this).apply {
      text = "Atur tampilan"; gravity = 17; setTextColor(-1); setPadding(0, px(16), 0, px(16))
      background = Style.glass(px(28).toFloat()); setOnClickListener { menu() }
    }
    root.addView(dock)
    setContentView(root)
  }

  private fun menu() {
    val items = arrayOf("Ganti warna", "Ganti gaya jam", "Izin tampil di atas aplikasi", "Izin baca notifikasi", "Aktifkan AOD (screensaver)", "Tes pulau QRIS", "Jadikan launcher utama")
    android.app.AlertDialog.Builder(this).setItems(items) { _, n ->
      val p = Style.prefs(this)
      when (n) {
        0 -> { p.edit().putInt("color", (p.getInt("color", 0) + 1) % Style.colors.size).apply(); draw() }
        1 -> { p.edit().putInt("clock", (p.getInt("clock", 0) + 1) % 3).apply(); draw() }
        2 -> startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        3 -> startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        4 -> startActivity(Intent(Settings.ACTION_DREAM_SETTINGS))
        5 -> Island.show(applicationContext, "TES: QRIS Rp10.000")
        6 -> startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
      }
    }.show()
  }
}
