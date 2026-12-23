package id.kaca.launcher
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.*
import android.view.animation.DecelerateInterpolator
import android.widget.TextView

class Island : NotificationListenerService() {
  override fun onNotificationPosted(s: StatusBarNotification) {
    val title = s.notification.extras.getCharSequence("android.title")?.toString()
    if (s.notification.extras.containsKey("android.mediaSession")) {
      if (title != null && title != song) { song = title; show(applicationContext, "♪ $title") }
      return
    }
    if (s.packageName !in pay) {
      if (Style.prefs(this).getBoolean("allNotif", false) && !s.isOngoing && s.packageName != packageName && s.notification.flags and android.app.Notification.FLAG_GROUP_SUMMARY == 0)
        show(applicationContext, "${title ?: ""}\n${s.notification.extras.getCharSequence("android.text") ?: ""}", runCatching { packageManager.getApplicationIcon(s.packageName) }.getOrNull())
      return
    }
    val e = s.notification.extras
    val msg = "${e.getCharSequence("android.title") ?: ""} ${e.getCharSequence("android.text") ?: ""}"
    if (Regex("qris|pembayaran|diterima|berhasil", RegexOption.IGNORE_CASE).containsMatchIn(msg)) show(applicationContext, msg)
  }
  private var song: String? = null
  private var charging = false
  private val power = object : android.content.BroadcastReceiver() {
    override fun onReceive(c: Context, i: android.content.Intent) {
      if (i.action == android.content.Intent.ACTION_SCREEN_OFF) {
        if (Style.prefs(c).getBoolean("lock", false) && Settings.canDrawOverlays(c))
          runCatching { startActivity(android.content.Intent(this@Island, Lock::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
        return
      }
      val level = c.getSystemService(android.os.BatteryManager::class.java).getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)
      show(applicationContext, "⚡ Mengisi daya $level%")
    }
  }
  override fun onDestroy() { stopWatch(); if (charging) runCatching { unregisterReceiver(power) }; super.onDestroy() }
  override fun onListenerConnected() {
    live = this
    stopWatch()
    getSystemService(android.hardware.camera2.CameraManager::class.java).registerAvailabilityCallback(cameraWatch, h)
    h.postDelayed(ticker, 1000)
    if (!charging) { registerReceiver(power, android.content.IntentFilter(android.content.Intent.ACTION_POWER_CONNECTED).apply { addAction(android.content.Intent.ACTION_SCREEN_OFF) }); charging = true }
    if (Style.prefs(this).getBoolean("stay", false)) idle(applicationContext) }
  private val h = Handler(Looper.getMainLooper())
  private var camera = false
  private var since = 0L
  private var shown = ""
  private val cameraWatch = object : android.hardware.camera2.CameraManager.AvailabilityCallback() {
    override fun onCameraUnavailable(id: String) { camera = true }
    override fun onCameraAvailable(id: String) { camera = false }
  }
  private val ticker: Runnable = object : Runnable { override fun run() { runCatching { refresh() }; h.postDelayed(this, 1000) } }
  private fun refresh() {
    val now = System.currentTimeMillis()
    if (now < busyUntil) return
    if (dirty) { shown = "?"; dirty = false }
    val recording = getSystemService(android.media.AudioManager::class.java).activeRecordingConfigurations.isNotEmpty()
    val playing = runCatching {
      getSystemService(android.media.session.MediaSessionManager::class.java)
        .getActiveSessions(android.content.ComponentName(this, Island::class.java))
        .firstOrNull { it.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING }
    }.getOrNull()
    val text = if (recording) {
      if (since == 0L) since = now
      val sec = (now - since) / 1000
      "🔴 " + (if (camera) "Merekam" else "Mikrofon") + " %02d:%02d".format(sec / 60, sec % 60)
    } else {
      since = 0L
      if (playing != null) "♪ " + (playing.metadata?.getString("android.media.metadata.TITLE") ?: "Musik") else ""
    }
    if (text == shown) return
    shown = text
    if (text.isNotEmpty()) show(applicationContext, text, live = true)
    else if (Style.prefs(this).getBoolean("stay", false)) idle(applicationContext) else hide(applicationContext)
  }
  private fun stopWatch() {
    h.removeCallbacks(ticker)
    runCatching { getSystemService(android.hardware.camera2.CameraManager::class.java).unregisterAvailabilityCallback(cameraWatch) }
  }
  override fun onListenerDisconnected() { stopWatch(); live = null }
  companion object {
    var live: Island? = null
    var busyUntil = 0L
    var dirty = false
    private val pay = setOf("id.dana", "ovo.id", "com.gojek.app", "com.gojek.gopay", "com.gojek.resto", "com.shopee.id",
      "com.shopeepay.id", "com.telkom.mwallet", "com.bca", "com.bca.mybca.android", "id.co.bri.brimo", "id.bmri.livin", "id.bni.wondr")
    private var current: View? = null
    fun hide(c: Context) {
      val wm = c.getSystemService(Context.WINDOW_SERVICE) as WindowManager
      current?.let { runCatching { wm.removeView(it) } }; current = null
    }
    fun idle(c: Context) = show(c, "")
    fun show(c: Context, msg: String, icon: android.graphics.drawable.Drawable? = null, live: Boolean = false) {
      if (!Settings.canDrawOverlays(c)) return
      val wm = c.getSystemService(Context.WINDOW_SERVICE) as WindowManager
      current?.let { runCatching { wm.removeView(it) } }
      val d = c.resources.displayMetrics.density
      val v = TextView(c).apply {
        text = msg; maxLines = 2
        icon?.let { val n = (34 * d).toInt(); it.setBounds(0, 0, n, n); setCompoundDrawables(it, null, null, null); compoundDrawablePadding = (10 * d).toInt() }
        gravity = 17; setTextColor(-1); textSize = size(c, "islandT", 13).toFloat()
        setPadding((20 * d).toInt(), (10 * d).toInt(), (20 * d).toInt(), (10 * d).toInt())
        background = GradientDrawable().apply { setColor(0xF2000000.toInt()); cornerRadius = size(c, "islandR", 40) * d }
        scaleX = .3f; alpha = 0f
      }
      val lp = WindowManager.LayoutParams(((if (live) 210 else if (msg.isEmpty()) size(c, "idleW", 110) else size(c, "islandW", 320)) * d).toInt(), ((if (live) size(c, "idleH", 30) + 8 else if (msg.isEmpty()) size(c, "idleH", 30) else size(c, "islandH", 52)) * d).toInt(), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, -3)
      lp.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; lp.y = (size(c, "islandY", 6) * d).toInt(); lp.x = (size(c, "islandX", 0) * d).toInt(); lp.alpha = .8f
      wm.addView(v, lp); current = v
      v.animate().scaleX(1f).alpha(1f).setDuration(280).setInterpolator(DecelerateInterpolator())
      if (msg.isNotEmpty() && !live) { busyUntil = System.currentTimeMillis() + size(c, "islandS", 5) * 1000L; dirty = true }
      if (msg.isNotEmpty() && !live) Handler(Looper.getMainLooper()).postDelayed({
        if (current === v) { runCatching { wm.removeView(v) }; current = null; if (Style.prefs(c).getBoolean("stay", false)) idle(c) }
      }, size(c, "islandS", 5) * 1000L)
    }
  }
}
