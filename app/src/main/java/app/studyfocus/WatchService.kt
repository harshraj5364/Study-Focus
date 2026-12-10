package app.studyfocus

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.WindowManager

/**
 * Quietly notices which app is open (via Usage access) and, while study mode is on, covers
 * blocked apps with a calm full-screen card (via "Display over other apps").
 * No accessibility permission is used anywhere.
 */
class WatchService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var prefs: Prefs
    private lateinit var wm: WindowManager

    private var overlay: BlockView? = null
    private var overlayPkg: String? = null
    private var current: String? = null
    private var lastEventTime = 0L
    private var suppressUntil = 0L
    private var lastBeat = 0L
    private var focusReq: AudioFocusRequest? = null

    private val loop = object : Runnable {
        override fun run() {
            try {
                tick()
            } catch (e: Exception) {
                // never let one bad tick stop the watcher
            }
            handler.postDelayed(this, if (prefs.active()) 700L else 3000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        startAsForeground()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        handler.removeCallbacks(loop)
        handler.post(loop)
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        handler.removeCallbacks(loop)
        removeOverlay()
        super.onDestroy()
    }

    /* ---------- foreground notification ---------- */

    private fun startAsForeground() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Study Focus", NotificationManager.IMPORTANCE_LOW)
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("Study Focus is standing guard")
            .setContentText("Waiting quietly for your study time.")
            .setContentIntent(open)
            .setOngoing(true)
            .setShowWhen(false)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }

    /* ---------- the watching loop ---------- */

    private fun tick() {
        val t = System.currentTimeMillis()
        if (t - lastBeat > 3000L) {
            lastBeat = t
            prefs.heartbeat = t
        }
        if (!Perms.usageAccess(this)) {
            removeOverlay()
            return
        }
        readForeground()
        val pkg = current
        val now = System.currentTimeMillis()
        val block = pkg != null &&
            now >= suppressUntil &&
            prefs.active() &&
            Perms.canOverlay(this) &&
            prefs.blockedPackages().contains(pkg)
        if (block && pkg != null) showOverlay(pkg) else removeOverlay()
    }

    /** Replays usage events to learn which app is in front right now. */
    @Suppress("DEPRECATION")
    private fun readForeground() {
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val begin = if (lastEventTime == 0L) now - 3_600_000L else lastEventTime
        val events = usm.queryEvents(begin, now)
        val e = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            when (e.eventType) {
                UsageEvents.Event.MOVE_TO_FOREGROUND -> current = e.packageName
                UsageEvents.Event.MOVE_TO_BACKGROUND -> if (e.packageName == current) current = null
            }
            if (e.timeStamp > lastEventTime) lastEventTime = e.timeStamp
        }
    }

    /* ---------- the calm screen ---------- */

    private fun showOverlay(pkg: String) {
        if (overlay != null && overlayPkg == pkg) return
        removeOverlay()

        val view = BlockView(this, appLabel(pkg), prefs.untilText()) { goHome() }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        try {
            wm.addView(view, lp)
            overlay = view
            overlayPkg = pkg
            grabAudio()
        } catch (e: Exception) {
            // overlay permission was withdrawn; nothing to show
        }
    }

    private fun removeOverlay() {
        val v = overlay ?: return
        try {
            wm.removeView(v)
        } catch (e: Exception) {
        }
        overlay = null
        overlayPkg = null
        releaseAudio()
    }

    /** Always lets the person leave: hides the card for a moment and opens the home screen. */
    private fun goHome() {
        suppressUntil = System.currentTimeMillis() + 2500L
        removeOverlay()
        val home = Intent(Intent.ACTION_MAIN)
        home.addCategory(Intent.CATEGORY_HOME)
        home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(home)
        } catch (e: Exception) {
        }
    }

    /** Taking audio focus makes most players (reels, videos) pause while the card is up. */
    private fun grabAudio() {
        try {
            val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setOnAudioFocusChangeListener(AudioManager.OnAudioFocusChangeListener { })
                .build()
            am.requestAudioFocus(req)
            focusReq = req
        } catch (e: Exception) {
        }
    }

    private fun releaseAudio() {
        val req = focusReq ?: return
        try {
            val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.abandonAudioFocusRequest(req)
        } catch (e: Exception) {
        }
        focusReq = null
    }

    private fun appLabel(pkg: String): String {
        try {
            return packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) {
        }
        return when (pkg) {
            Prefs.INSTAGRAM, Prefs.INSTAGRAM_LITE -> "Instagram"
            Prefs.YOUTUBE -> "YouTube"
            else -> "This app"
        }
    }

    companion object {
        private const val CHANNEL = "study_focus_guard"
        private const val NOTIF_ID = 7
    }
}
