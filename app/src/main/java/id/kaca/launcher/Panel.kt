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

  private fun slider(label: String, key: String, low: Int, high: Int, def: Int, island: Boolean = false) {
    val title = text("$label: ${size(this, key, def)}", 14f)
    val bar = SeekBar(this).apply { min = low; max = high; progress = size(this@Panel, key, def) }
    bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
      override fun onProgressChanged(s: SeekBar, v: Int, user: Boolean) { title.text = "$label: $v" }
      override fun onStartTrackingTouch(s: SeekBar) {}
      override fun onStopTrackingTouch(s: SeekBar) {
        Style.prefs(this@Panel).edit().putInt(key, s.progress).apply()
        if (island) Island.show(applicationContext, if (key.startsWith("idle")) "" else "Contoh pulau: QRIS Rp10.000")
      }
    })
    val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(12)); background = Style.glass(dp(24).toFloat()); addView(title); addView(bar) }
    list.addView(box, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
  }

  private fun pin(first: String? = null) {
    val old = hasPin(this)
    val title = if (old) "Masukkan PIN lama" else if (first == null) "Buat PIN baru" else "Ulangi PIN"
    setContentView(screen(this, pinPad(this, title, { draw() }) { p ->
      when {
        old -> pinOk(this, p).also { if (it) { Style.prefs(this).edit().remove("pin").apply(); draw() } }
        first == null -> { pin(p); true }
        p == first -> { Style.prefs(this).edit().putString("pin", pinHash(this, p)).apply(); draw(); true }
        else -> false
      }
    }))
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
    head("WIDGET")
    val names = listOf("Musik", "Baterai", "Kalender", "Jam analog", "Foto")
    card("Widget kiri", names[size(this, "w0", 0)]) { next("w0", 5) }
    card("Widget kanan", names[size(this, "w1", 1)]) { next("w1", 5) }
    card("Foto untuk widget", "Pilih dari galeri") {
      startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), 3)
    }
    head("LAYAR KUNCI")
    fun toggle(key: String, name: String) {
      val on = Style.prefs(this).getBoolean(key, false)
      card(name, if (on) "Aktif" else "Mati") { Style.prefs(this).edit().putBoolean(key, !on).apply(); draw() }
    }
    toggle("lock", "Layar kunci Kaca")
    toggle("content", "Tampilkan isi notifikasi")
    val lockNames = listOf("Kosong") + names
    card("Widget kunci kiri", lockNames[size(this, "l0", 0)]) { next("l0", 6) }
    card("Widget kunci kanan", lockNames[size(this, "l1", 0)]) { next("l1", 6) }
    card("PIN Kaca", if (hasPin(this)) "Aktif, ketuk untuk menghapus" else "Buat PIN 4 angka") { pin() }
    card("Lihat contoh", "Buka layar kunci sekarang") { startActivity(Intent(this, Lock::class.java)) }
    head("PULAU NOTIFIKASI")
    toggle("allNotif", "Semua notifikasi di pulau")
    val stay = Style.prefs(this).getBoolean("stay", false)
    card("Selalu tampil", if (stay) "Aktif" else "Mati") {
      Style.prefs(this).edit().putBoolean("stay", !stay).apply()
      if (stay) Island.hide(applicationContext) else Island.idle(applicationContext)
      draw()
    }
    card("Tes QRIS", "Munculkan contoh notifikasi") { Island.show(applicationContext, "TES: QRIS Rp10.000") }
    head("UKURAN PULAU")
    slider("Panjang", "islandW", 120, 400, 320, true)
    slider("Tinggi", "islandH", 32, 120, 52, true)
    slider("Posisi atas-bawah", "islandY", 0, 80, 6, true)
    slider("Posisi kiri-kanan", "islandX", -120, 120, 0, true)
    slider("Kelengkungan", "islandR", 0, 60, 40, true)
    slider("Ukuran teks", "islandT", 9, 22, 13, true)
    slider("Lama tampil (detik)", "islandS", 2, 15, 5, true)
    slider("Panjang saat diam", "idleW", 40, 250, 110, true)
    slider("Tinggi saat diam", "idleH", 16, 60, 30, true)
    head("UKURAN LAYAR")
    slider("Ikon", "icon", 40, 80, 68)
    slider("Jarak antarbaris", "gap", 8, 60, 26)
    slider("Tinggi widget", "widget", 130, 220, 165)
    slider("Tinggi jam kunci (%)", "clockH", 15, 45, 36)
    card("Kembalikan ukuran awal", "Semua slider di atas") {
      val e = Style.prefs(this).edit()
      listOf("islandW", "islandH", "islandY", "islandX", "islandR", "islandT", "islandS", "idleW", "idleH", "icon", "gap", "widget", "clockH").forEach { e.remove(it) }
      e.apply(); draw()
    }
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
    Style.prefs(this).edit().putString(if (req == 3) "photo" else "wall", uri.toString()).apply(); draw()
  }
}
