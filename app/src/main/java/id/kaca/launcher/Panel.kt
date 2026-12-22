package id.kaca.launcher
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.*

class Panel : Activity() {
  private lateinit var list: LinearLayout
  override fun onCreate(b: Bundle?) { super.onCreate(b); draw() }

  private fun text(s: String, size: Float, color: Int = -1) = TextView(this).apply { text = s; textSize = size; setTextColor(color) }
  private fun head(s: String) = list.addView(text(s, 12f, 0xB3FFFFFF.toInt()).apply { setPadding(dp(8), dp(20), 0, dp(8)) })
  private fun card(title: String, sub: String, action: () -> Unit) {
    val card = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(14), dp(20), dp(14))
      background = Style.glass(dp(26).toFloat())
      addView(text(title, 16f)); addView(text(sub, 12f, 0xB3FFFFFF.toInt()))
      setOnClickListener { v -> v.animate().scaleX(.96f).scaleY(.96f).setDuration(70).withEndAction { v.scaleX = 1f; v.scaleY = 1f; action() } }
    }
    list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
  }
  private fun next(key: String, count: Int) {
    val p = Style.prefs(this)
    p.edit().putInt(key, (p.getInt(key, 0) + 1) % count).apply(); draw()
  }

  private fun draw() {
    list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(56), dp(16), dp(32)) }
    list.addView(text("Pengaturan", 34f).apply { setPadding(dp(4), 0, 0, dp(8)) })
    head("TAMPILAN")
    card("Wallpaper", "Pilih foto dari galeri") {
      startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), 1)
    }
    card("Warna tema", "Dipakai kalau tanpa wallpaper") { Style.prefs(this).edit().remove("wall").apply(); next("color", Style.colors.size) }
    card("Gaya jam AOD", "Gaya ${Style.prefs(this).getInt("clock", 0) + 1} dari 5") { next("clock", 5) }
    card("Kisi layar", "${Style.prefs(this).getInt("grid", 0) + 4} kolom") { next("grid", 2) }
    head("LAYAR KUNCI")
    fun toggle(key: String, name: String) {
      val on = Style.prefs(this).getBoolean(key, false)
      card(name, if (on) "Aktif" else "Mati") { Style.prefs(this).edit().putBoolean(key, !on).apply(); draw() }
    }
    toggle("lock", "Layar kunci Kaca")
    toggle("content", "Tampilkan isi notifikasi")
    card("Lihat contoh", "Buka layar kunci sekarang") { startActivity(Intent(this, Lock::class.java)) }
    head("PULAU NOTIFIKASI")
    val stay = Style.prefs(this).getBoolean("stay", false)
    card("Selalu tampil", if (stay) "Aktif" else "Mati") {
      Style.prefs(this).edit().putBoolean("stay", !stay).apply()
      if (stay) Island.hide(applicationContext) else Island.idle(applicationContext)
      draw()
    }
    card("Tes QRIS", "Munculkan contoh notifikasi") { Island.show(applicationContext, "TES: QRIS Rp10.000") }
    head("IZIN DAN SISTEM")
    card("Tampil di atas aplikasi", "Wajib untuk pulau") { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
    card("Baca notifikasi", "Untuk notifikasi pembayaran") { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
    card("Screensaver AOD", "Jam redup saat dicas") { startActivity(Intent(Settings.ACTION_DREAM_SETTINGS)) }
    card("Launcher utama", "Jadikan tombol Home membuka Kaca") { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
    card("Privasi", "Cara Kaca memakai notifikasi") {
      android.app.AlertDialog.Builder(this).setTitle("Privasi")
        .setMessage("Notifikasi hanya dibaca di HP ini untuk pulau, angka di ikon, dan widget musik. Aplikasi ini tidak punya izin internet. Notifikasi di pulau bukan bukti pembayaran; cek mutasi di aplikasi resmi.")
        .setPositiveButton("Mengerti", null).show()
    }
    setContentView(screen(this, ScrollView(this).apply { addView(list) }))
  }

  override fun onActivityResult(req: Int, res: Int, data: Intent?) {
    val uri = data?.data ?: return
    contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    Style.prefs(this).edit().putString("wall", uri.toString()).apply(); draw()
  }
}
