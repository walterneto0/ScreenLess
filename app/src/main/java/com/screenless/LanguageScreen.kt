package com.screenless

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** current and choose: a code from LANGUAGES, or null for the phone's language. */
@Composable
fun LanguageScreen(current: String?, choose: (String?) -> Unit, back: () -> Unit) {
    BackHandler(onBack = back)
    val row = Modifier.padding(horizontal = 16.dp)
    Scaffold(topBar = { BackBar(stringResource(R.string.language), back) }) { inner ->
        LazyColumn(Modifier.padding(inner)) {
            item { Choice(stringResource(R.string.language_system), current == null, row) { choose(null) } }
            items(LANGUAGES) { (code, name) -> Choice(name, current == code, row) { choose(code) } }
        }
    }
}
