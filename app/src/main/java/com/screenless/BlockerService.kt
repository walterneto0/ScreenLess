package com.screenless

import android.accessibilityservice.AccessibilityService
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast

class BlockerService : AccessibilityService() {
    private var screenPackage = ""
    private var screenClass = ""

    private var shownAt = 0L
    private var guardAt = 0L
    private var shortsAt = 0L
    private val shorts by lazy { ShortVideos(this) }
    private val exit by lazy { Exit(this) }
    private val bankHelp by lazy { BankHelp(this) }
    private val screens by lazy { SystemScreens(this) }
    private var tickAt = 0L
    private val policy by lazy { Policy(this) }
    private val handler = Handler(Looper.getMainLooper())

    // Catches the app that is already open when the 5 minutes end
    private val tick = object : Runnable {
        override fun run() {
            val now = SystemClock.elapsedRealtime()
            val spent = (now - tickAt).coerceAtMost(3_000)
            tickAt = now
            // Only works while the screen is on
            if (getSystemService(PowerManager::class.java).isInteractive) {
                rootInActiveWindow?.packageName?.toString()?.let {
                    bankHelp.front(it)
                    if (it == screenPackage) guard(it)
                    leaveShorts(it)
                    if (!check(it) && policy.limits.current(it) != null) {
                        policy.limits.add(it, spent)
                    }
                }
            }
            handler.postDelayed(this, 2_000)
        }
    }

    override fun onServiceConnected() {
        running = true
        current = this
        Keeper(this).connected()
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    override fun onDestroy() {
        running = false
        if (current === this) current = null
        handler.removeCallbacks(tick)
        super.onDestroy()
    }

    private fun check(pkg: String): Boolean {
        if (policy.reason(pkg) == null) return false
        bankHelp.blocked()
        // A slow phone may still be drawing the block screen: starting it again would only delay it
        if (SystemClock.elapsedRealtime() - shownAt < if (BlockActivity.started > 0) PATIENCE + 500 else 1_500) return true
        shownAt = SystemClock.elapsedRealtime()
        startActivity(Intent(this, BlockActivity::class.java).putExtra("pkg", pkg)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        // If the manufacturer prevents the block screen, go to the home screen
        handler.postDelayed({ if (BlockActivity.started == 0) leave(pkg) }, 1_200)
        // Started but still behind the app: split screen
        handler.postDelayed({ leave(pkg) }, PATIENCE)
        return true
    }

    private fun leave(pkg: String) {
        if (rootInActiveWindow?.packageName?.toString() == pkg && policy.reason(pkg) != null) {
            performGlobalAction(GLOBAL_ACTION_HOME)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val pkg = event.packageName?.toString() ?: return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            screenPackage = pkg
            screenClass = event.className?.toString() ?: ""
            if (check(pkg) || BankPause.start(this, pkg)) return
            bankHelp.opened(pkg)
        }
        if (pkg == screenPackage) guard(pkg)
        leaveShorts(pkg)
    }

    private fun showsShorts(video: ShortVideo): Boolean {
        val root = rootInActiveWindow?.takeIf { it.packageName?.toString() in video.pkgs } ?: return false
        // Instagram: without a refresh, the player comes back still marked as hidden.
        // YouTube: the refresh fails and keeps the value already read, which is right. So its result is ignored.
        fun visible(id: String) = root.findAccessibilityNodeInfosByViewId(id).filter { it.refresh(); it.isVisibleToUser }
        return when (val target = video.target) {
            Target.WholeApp -> true
            is Target.Player -> visible(target.viewId).isNotEmpty()
            // While focused, the text is what is being typed, not the open page
            is Target.Address -> visible(target.viewId).any { !it.isFocused && ShortUrls.matches(it.text?.toString().orEmpty()) }
        }
    }

    /** Leaves the short-video player without closing the app. */
    private fun leaveShorts(pkg: String) {
        val video = ShortVideos.of(pkg) ?: return
        val now = SystemClock.elapsedRealtime()
        // Videos fire many events: at most one lookup every 300 ms
        if (now < shortsAt || !shorts.blocked(video)) return
        shortsAt = now + 300
        if (!showsShorts(video)) return
        // Waits for the previous screen, so it does not go back twice
        shortsAt = now + 1_500
        Toast.makeText(this, localized().run { getString(R.string.video_blocked, getString(video.nameRes)) }, Toast.LENGTH_SHORT).show()
        if (video.target == Target.WholeApp) {
            performGlobalAction(GLOBAL_ACTION_HOME)
            return
        }
        performGlobalAction(GLOBAL_ACTION_BACK)
        handler.postDelayed({
            if (showsShorts(video)) {
                if (video.target is Target.Address) leavePage(video) else performGlobalAction(GLOBAL_ACTION_HOME)
            }
        }, 1_200)
    }

    /** The previous page was also a short video: opens another one so the browser is not stuck on it. */
    private fun leavePage(video: ShortVideo) {
        shortsAt = SystemClock.elapsedRealtime() + 3_000
        val page = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/"))
            .setPackage(rootInActiveWindow?.packageName?.toString() ?: video.key).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { startActivity(page) } catch (e: ActivityNotFoundException) { }
        handler.postDelayed({ if (showsShorts(video)) performGlobalAction(GLOBAL_ACTION_HOME) }, 2_500)
    }

    /** Closes the screens that would turn off or remove ScreenLess. */
    private fun guard(pkg: String) {
        if (SystemClock.elapsedRealtime() < guardAt || !Barrier.watches(pkg, screens.texts()) || exit.released()) return
        val root = rootInActiveWindow?.takeIf { it.packageName?.toString() == pkg } ?: return
        // At most one scan every 250 ms; the tick catches whatever changed in between
        guardAt = SystemClock.elapsedRealtime() + 250
        // The direct search does not see inside Compose screens, which newer Settings use
        val texts by lazy { visibleTexts(root) }
        val system = screens.texts()
        val guarded = Barrier.guarded(pkg, screenClass, exit.adminActive(), screens.description, system) {
            root.findAccessibilityNodeInfosByText(it).isNotEmpty() || texts.any { t -> t.contains(it, ignoreCase = true) }
        }
        if (guarded) {
            guardAt = SystemClock.elapsedRealtime() + 500
            block(localized().getString(R.string.protected_notice))
        }
    }

    /** Used only to decide on the protected screens, then discarded. */
    private fun visibleTexts(root: AccessibilityNodeInfo): List<String> {
        val texts = mutableListOf<String>()
        val queue = ArrayDeque(listOf(root))
        var visited = 0
        while (queue.isNotEmpty() && visited++ < MAX_NODES) {
            val node = queue.removeFirst()
            node.text?.let { texts += it.toString() }
            node.contentDescription?.let { texts += it.toString() }
            for (i in 0 until node.childCount) node.getChild(i)?.let(queue::add)
        }
        return texts
    }

    private fun block(message: String) {
        performGlobalAction(GLOBAL_ACTION_HOME)
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onInterrupt() {}

    companion object {
        private const val PATIENCE = 3_000L
        private const val MAX_NODES = 600

        /** Bound in this process; goes away with it on a crash. */
        @Volatile var running = false
            private set

        private var current: BlockerService? = null

        /** Really off, also in Settings: only BankPause does this, and turns it back on. */
        fun turnOff() { current?.disableSelf() }
    }
}
