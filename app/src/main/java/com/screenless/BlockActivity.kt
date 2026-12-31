package com.screenless

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

class BlockActivity : ComponentActivity() {
    override fun attachBaseContext(base: Context) = super.attachBaseContext(base.localized())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = goHome()
        })
        show()
    }

    override fun onStart() {
        super.onStart()
        started++
    }

    override fun onStop() {
        started--
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        show()
    }

    private fun show() {
        val pkg = intent.getStringExtra("pkg") ?: return finish()
        val policy = Policy(this)
        val store = policy.store
        val reason = policy.reason(pkg) ?: return finish()
        val left = store.left()
        val secure = hasPassword()
        val name = runCatching {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        }.getOrDefault("App")
        setContent {
            AppTheme {
                Column(Modifier.safeDrawingPadding().padding(horizontal = 16.dp, vertical = 24.dp)) {
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                        Arrangement.Center, Alignment.CenterHorizontally) {
                        AppIcon(pkg, 56.dp)
                        Text(stringResource(R.string.app_blocked, name), Modifier.padding(top = 16.dp), textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleMedium)
                        Text(durationText(reason.minutes), Modifier.padding(top = 8.dp), textAlign = TextAlign.Center,
                            fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.displaySmall)
                        Text(stringResource(R.string.remaining), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button({ goHome() }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.go_home)) }
                    Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (left > 0 && secure) LinkButton({ unlock(pkg, reason.keys) }) { Text(unlockText()) }
                        Text(unlocksText(left), color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    private fun unlockText() = getString(R.string.unlock, duration(minutesLeft(Rules.UNLOCK_TIME)))

    private fun unlock(pkg: String, keys: List<String>) = askPassword(unlockText()) {
        if (BlockStore(this).unlock(keys)) {
            packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it) }
            finish()
        }
    }

    private fun goHome() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    companion object {
        /** A count, because a new instance starts before the previous one stops. Main thread only. */
        var started = 0
            private set
    }
}
