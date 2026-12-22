package id.kaca.launcher
import android.app.Activity
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Bundle
import android.provider.Settings
import android.widget.*

class Control : Activity() {
  private var torch = false

  override fun onCreate(b: Bundle?) {
    super.onCreate(b)
    val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(64), dp(16), dp(24)) }
    box.addView(TextView(this).apply { text = "Pusat Kontrol"; textSize = 30f; setTextColor(-1); setPadding(0, 0, 0, dp(20)) })
    val grid = GridLayout(this).apply { columnCount = 2 }
    val width = (resources.displayMetrics.widthPixels - dp(48)) / 2
    fun tile(name: String, action: (TextView) -> Unit) {
      val t = TextView(this).apply {
        text = name; textSize = 15f; gravity = 17; setTextColor(-1); background = Style.glass(dp(28).toFloat())
        setOnClickListener { action(this) }
      }
      grid.addView(t, GridLayout.LayoutParams().apply { this.width = width; height = dp(88); setMargins(dp(4), dp(4), dp(4), dp(4)) })
    }
    fun open(action: String) = runCatching { startActivity(Intent(action)) }
    tile("Senter") { t ->
      runCatching {
        val cm = getSystemService(CameraManager::class.java)
        val cam = cm.cameraIdList.first { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
        torch = !torch; cm.setTorchMode(cam, torch); t.text = if (torch) "Senter: nyala" else "Senter"
      }
    }
    tile("Internet") { open(Settings.Panel.ACTION_INTERNET_CONNECTIVITY) }
    tile("Bluetooth") { open(Settings.ACTION_BLUETOOTH_SETTINGS) }
    tile("Layar") { open(Settings.ACTION_DISPLAY_SETTINGS) }
    tile("Kamera") { open("android.media.action.STILL_IMAGE_CAMERA") }
    tile("Pengaturan Kaca") { startActivity(Intent(this, Panel::class.java)) }
    box.addView(grid)
    val am = getSystemService(AudioManager::class.java)
    box.addView(TextView(this).apply { text = "Volume media"; setTextColor(-1); setPadding(dp(8), dp(20), 0, dp(8)) })
    box.addView(SeekBar(this).apply {
      max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC); progress = am.getStreamVolume(AudioManager.STREAM_MUSIC)
      setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(s: SeekBar, v: Int, user: Boolean) { if (user) runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0) } }
        override fun onStartTrackingTouch(s: SeekBar) {}
        override fun onStopTrackingTouch(s: SeekBar) {}
      })
    })
    setContentView(screen(this, ScrollView(this).apply { addView(box) }))
  }
}
