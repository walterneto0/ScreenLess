package com.screenless

import android.app.admin.DevicePolicyManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val HOME = "home"
private const val ONBOARDING = "onboarding"
internal const val SETTINGS = "settings"
private const val LANGUAGE = "language"
private const val USAGE = "usage"
internal const val SETUP = "setup"

/** One activity: first setup, home, settings, language, setup, screen time and the rules of one app (or the whole phone). */
class MainActivity : ComponentActivity() {
    private val policy by lazy { Policy(this) }
    private val permissions by lazy { Permissions(this) }
    private val exit by lazy { Exit(this) }
    private val languages by lazy { Languages(this) }
    private val goals by lazy { GoalStore(this) }
    private val updates by lazy { Updates(this) }
    private val videos by lazy { ShortVideos(this) }
    private val bankHelp by lazy { BankHelp(this) }

    private val ready by lazy { Ready(this) }
    private val reminder by lazy { DebugReminder(this) }

    override fun attachBaseContext(base: Context) = super.attachBaseContext(base.localized())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AppTheme { Content() } }
    }

    override fun onResume() {
        super.onResume()
        Updater.resume(this)
    }

    override fun onStart() {
        super.onStart()
        reminder.returned()
    }

    /** While the setup runs, it tells on its own whether the person went to Settings or gave up. */
    override fun onStop() {
        super.onStop()
        if (!PhoneSetup.running) reminder.left()
    }

    /** Whoever already had everything before this screen existed does not see it. */
    private fun setUp(): Boolean {
        if (!ready.done && !ready.started && Onboarding.next(permissions.missing(), permissions.asksPopup()) == null) ready.done = true
        return ready.done
    }

    @Composable
    private fun Content() {
        // A notice may open one of these directly. Any other value is ignored
        var screen by rememberSaveable { mutableStateOf(intent.getStringExtra(SCREEN)?.takeIf { it == SETUP || it == SETTINGS } ?: HOME) }
        var query by rememberSaveable { mutableStateOf("") }
        val list = rememberLazyListState()
        // Changes on every action and every 2 s, so the screens read the rules again
        var tick by remember { mutableIntStateOf(0) }
        LaunchedEffect(Unit) { while (true) { delay(2_000); tick++ } }
        val installed by produceState(emptyList<AppInfo>()) {
            value = withContext(Dispatchers.Default) {
                policy.apps().map { (pkg, name) -> AppInfo(pkg, name, policy.autoFree.contains(pkg)) }
            }
        }
        // Where an app was opened from, to go back there
        var origin by rememberSaveable { mutableStateOf(HOME) }
        var period by rememberSaveable { mutableStateOf(Period.Day) }
        val allowed = remember(tick) { permissions.usage() }
        val usage by produceState<UsageData?>(null, allowed) {
            if (!allowed) { value = null; return@produceState }
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    value = withContext(Dispatchers.IO) { UsageReader(this@MainActivity).load() }
                    delay(60_000)
                }
            }
        }
        val scope = rememberCoroutineScope()
        var checking by remember { mutableStateOf(false) }
        suspend fun check(force: Boolean) {
            checking = force
            withContext(Dispatchers.IO) { updates.check(force) }
            checking = false
            tick++
        }
        LaunchedEffect(Unit) { repeatOnLifecycle(Lifecycle.State.STARTED) { check(force = false) } }
        val update = remember(tick) { updates.state() }
        val step = Updater.step
        var hidden by rememberSaveable { mutableStateOf(false) }
        val startUpdate = { hidden = false; updates.later(); tick++; Updater.start(this) }
        // A failure shows even if the dialog was hidden
        if (update.available != null && (if (step == UpdateStep.Idle) update.ask && screen == HOME && ready.done else !hidden || step == UpdateStep.Failed)) {
            UpdateDialog(update, step, { updates.later(); Updater.close(); tick++ }, startUpdate, permissions::openInstallSettings) { hidden = true }
        }
        val open = remember(tick) { setUp() }
        Crossfade(if (open || screen == SETTINGS || screen == LANGUAGE) screen else ONBOARDING, animationSpec = tween(150), label = "screen") { shown ->
            when (shown) {
                ONBOARDING -> OnboardingScreen(remember(tick, PhoneSetup.step, RestartProgress.trust) { onboardingState() },
                    granting { screen = HOME; tick++ }) { screen = SETTINGS }
                HOME -> HomeScreen(
                    remember(tick, installed) { homeState(installed) },
                    UsageEntry(usage, allowed) { screen = USAGE }, query, { query = it }, list,
                    openApp = { origin = HOME; screen = it }, openSettings = { screen = SETTINGS }, openSetup = { origin = HOME; screen = SETUP }, fix,
                    setVideo = { video, on -> if (on) videos.turnOn(video) else videos.turnOff(video); tick++ }
                )
                SETTINGS -> {
                    val (missing, phase) = remember(tick) { permissions.missing() to exit.phase() }
                    SettingsScreen(missing.takeIf { open }, phase, fix, languages.current(),
                        openLanguage = { screen = LANGUAGE }, openSetup = { origin = SETTINGS; screen = SETUP }, openSite = ::openSite, update, checking,
                        onVersion = { if (update.available != null) startUpdate() else if (!checking) scope.launch { check(force = true) } },
                        ask = { askExit { exit.ask(); tick++ } },
                        cancel = { exit.cancel(); tick++ },
                        uninstall = ::uninstall, back = { screen = HOME })
                }
                USAGE -> UsageScreen(usage, allowed, period, { period = it },
                    AppLookup(
                        name = { pkg -> installed.firstOrNull { it.pkg == pkg }?.name ?: label(pkg) },
                        category = ::category, listed = { pkg -> installed.any { it.pkg == pkg } },
                        open = { pkg -> if (installed.any { it.pkg == pkg }) { origin = USAGE; screen = pkg } }
                    ),
                    remember(tick) { goals.get() }, { percent -> usage?.let { goals.set(percent, it) }; tick++ }, fix, back = { screen = HOME })
                SETUP -> SetupScreen(remember(tick, PhoneSetup.step, RestartProgress.trust) { SetupState.read(this) }, back = { screen = origin })
                LANGUAGE -> LanguageScreen(languages.current(), { languages.choose(this, it) }, back = { screen = SETTINGS })
                else -> {
                    val app = installed.firstOrNull { it.pkg == shown }
                    // After being recreated, the screen waits for the app list
                    if (shown == ALL || app != null) AppScreen(
                        remember(tick, app) { ruleState(shown, app) }, actions(shown) { tick++ },
                        usage, allowed, period, { period = it }, fix, back = { screen = origin }
                    )
                }
            }
        }
    }

    private val restrictedOption by lazy { SystemScreens(this).restrictedOption() }

    private fun onboardingState() = permissions.missing().let {
        val next = Onboarding.next(it, permissions.asksPopup())
        OnboardingState(ready.started, next, it, permissions.popupUnknown(), SetupState.read(this),
            next?.grant?.takeIf(permissions::restricted)?.let { restrictedOption })
    }

    private fun granting(done: () -> Unit) = object : Granting, Fix by fix {
        override fun askBattery() = permissions.askBattery()
        override fun confirmPopup() { permissions.confirmPopup(); done() }
        override fun turnOnAccessibility() = Keeper(this@MainActivity).turnOnNow()
        override fun start() { ready.started = true; done() }
        override fun finish() { ready.done = true; done() }
    }

    private fun homeState(installed: List<AppInfo>) = HomeState(
        permissions.missing(), bankHelp.waiting(), Schedule.at(policy.versions(ALL), policy.today()), policy.generalLeft(), policy.store.left(),
        videos.installed().map { VideoStatus(it, videos.app(it), getString(it.nameRes), videos.blocked(it), videos.blocked(it) && videos.offFrom(it) != ShortRules.ON) },
        installed.map { AppStatus(it, policy.ownLeft(it.pkg), rule(it)) }
    )

    /** Apps outside the list, such as Settings. null: uninstalled. */
    private fun label(pkg: String) = runCatching {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    }.getOrNull()

    /** Declared by the app or by the store, with Android's own name for it. null if it has none. */
    private fun category(pkg: String) = runCatching {
        ApplicationInfo.getCategoryTitle(this, packageManager.getApplicationInfo(pkg, 0).category)?.toString()
    }.getOrNull()

    private fun rule(app: AppInfo): String? = listOfNotNull(
        Schedule.at(policy.versions(app.pkg), policy.today())?.let { windowText(it) },
        policy.limits.current(app.pkg)?.let { getString(R.string.per_day, duration(it.toLong())) },
        if (!app.auto && policy.freeFrom(app.pkg) <= policy.today()) getString(R.string.excluded) else null
    ).joinToString(" · ").ifEmpty { null }

    private fun ruleState(key: String, app: AppInfo?): RuleState {
        val windows = policy.versions(key)
        val limits = policy.limits.versions(key)
        val day = policy.limits.day(key)
        val free = policy.freeFrom(key)
        val block = policy.store.get(key)
        return RuleState(
            app, if (app == null) policy.generalLeft() else policy.ownLeft(key),
            block != null && Rules.remaining(block, policy.store.now()) > 0,
            Schedule.at(windows, policy.today()), Schedule.at(windows, policy.today() + 1),
            Schedule.at(limits, day)?.start, Schedule.at(limits, day + 1)?.start,
            free = free <= policy.today(), leaving = free != Long.MAX_VALUE && free > policy.today()
        )
    }

    private fun actions(key: String, done: () -> Unit) = object : RuleActions {
        override fun window(value: Window?) { policy.setWindow(key, value); done() }
        override fun limit(minutes: Int?) { policy.limits.set(key, minutes); done() }
        override fun free(value: Boolean) { policy.setFree(key, value); done() }
        override fun blockDay() { policy.store.start(key); done() }
    }

    private val fix = object : Fix {
        override fun accessibility() = startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        override fun admin() = startActivity(
            Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).putExtra(
                DevicePolicyManager.EXTRA_DEVICE_ADMIN, ComponentName(this@MainActivity, AdminReceiver::class.java)
            )
        )
        override fun popup() = permissions.openPopupSettings()
        override fun notices() = permissions.openNoticeSettings()
        override fun battery() = permissions.openBatterySettings()
        override fun usage() = permissions.openUsageSettings()
        override fun restricted() = permissions.openAppInfo()
    }

    private fun askExit(done: () -> Unit) =
        if (hasPassword()) askPassword(getString(R.string.uninstall_ask), done) else done()

    /** Removing the device admin is asynchronous: waits up to 5 s before opening the uninstaller. */
    /** In the language of the app; without a choice, the site follows the browser. */
    private fun openSite() {
        val page = Uri.parse(SITE).buildUpon().apply { languages.current()?.let { appendQueryParameter("lang", it) } }.build()
        try { startActivity(Intent(Intent.ACTION_VIEW, page)) } catch (e: ActivityNotFoundException) { }
    }

    private fun uninstall() {
        if (!exit.confirm()) return
        lifecycleScope.launch {
            repeat(25) { if (exit.adminActive()) delay(200) }
            startActivity(exit.uninstallIntent())
        }
    }

    companion object {
        /** Extra of the intent: the screen to open first. */
        const val SCREEN = "screen"
        private const val SITE = "https://screenless-app.github.io/"
    }
}
