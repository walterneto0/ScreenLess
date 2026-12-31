package com.screenless

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val HOME = "home"
private const val SETTINGS = "settings"
private const val LANGUAGE = "language"

/** One activity: home, settings, language and the rules of one app (or the whole phone). */
class MainActivity : ComponentActivity() {
    private val policy by lazy { Policy(this) }
    private val permissions by lazy { Permissions(this) }
    private val exit by lazy { Exit(this) }
    private val languages by lazy { Languages(this) }
    private val videos by lazy { ShortVideos(this) }

    override fun attachBaseContext(base: Context) = super.attachBaseContext(base.localized())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AppTheme { Content() } }
    }

    @Composable
    private fun Content() {
        var screen by rememberSaveable { mutableStateOf(HOME) }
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
        Crossfade(screen, animationSpec = tween(150), label = "screen") { shown ->
            when (shown) {
                HOME -> HomeScreen(
                    remember(tick, installed) { homeState(installed) }, query, { query = it }, list,
                    openApp = { screen = it }, openSettings = { screen = SETTINGS }, fix,
                    setVideo = { video, on -> if (on) videos.turnOn(video) else videos.turnOff(video); tick++ }
                )
                SETTINGS -> {
                    val (missing, phase) = remember(tick) { permissions.missing() to exit.phase() }
                    SettingsScreen(missing, phase, fix, languages.current(),
                        openLanguage = { screen = LANGUAGE },
                        ask = { askExit { exit.ask(); tick++ } },
                        cancel = { exit.cancel(); tick++ },
                        uninstall = ::uninstall, back = { screen = HOME })
                }
                LANGUAGE -> LanguageScreen(languages.current(), { languages.choose(this, it) }, back = { screen = SETTINGS })
                else -> {
                    val app = installed.firstOrNull { it.pkg == shown }
                    // After being recreated, the screen waits for the app list
                    if (shown == ALL || app != null) AppScreen(
                        remember(tick, app) { ruleState(shown, app) }, actions(shown) { tick++ }, back = { screen = HOME }
                    )
                }
            }
        }
    }

    private fun homeState(installed: List<AppInfo>) = HomeState(
        permissions.missing(), Schedule.at(policy.versions(ALL), policy.today()), policy.generalLeft(), policy.store.left(),
        videos.installed().map { VideoStatus(it, getString(it.nameRes), videos.blocked(it), videos.blocked(it) && videos.offFrom(it) != ShortRules.ON) },
        installed.map { AppStatus(it, policy.ownLeft(it.pkg), rule(it)) }
    )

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
    }

    private fun askExit(done: () -> Unit) =
        if (hasPassword()) askPassword(getString(R.string.uninstall_ask), done) else done()

    /** Removing the device admin is asynchronous: waits up to 5 s before opening the uninstaller. */
    private fun uninstall() {
        if (!exit.confirm()) return
        lifecycleScope.launch {
            repeat(25) { if (exit.adminActive()) delay(200) }
            startActivity(exit.uninstallIntent())
        }
    }
}
