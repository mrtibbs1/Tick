package com.tick.lists

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import android.content.Intent
import com.tick.lists.data.ListStore
import com.tick.lists.data.Share
import com.tick.lists.ui.ImportDialog
import com.tick.lists.ui.GlassBackground
import com.tick.lists.ui.HomeScreen
import com.tick.lists.ui.ListScreen
import com.tick.lists.ui.Palette

class MainActivity : ComponentActivity() {
    /** A list that arrived through a shared link, waiting for you to accept it. */
    private val incoming = mutableStateOf<Share.Shared?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) readShare(intent)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Palette.Blue)) {
                App(incoming.value) { incoming.value = null }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readShare(intent)
    }

    private fun readShare(intent: Intent?) {
        val text = intent?.dataString ?: intent?.getStringExtra(Intent.EXTRA_TEXT)
        Share.decode(text)?.let { incoming.value = it }
    }
}

@Composable
private fun App(incoming: Share.Shared?, onIncomingDone: () -> Unit) {
    val context = LocalContext.current
    val store = remember { ListStore(context.applicationContext) }
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }

    BackHandler(enabled = openId != null) { openId = null }

    // Text size: scales every bit of text in the app on top of the phone's own font setting
    val base = LocalDensity.current
    val scale = TextSizes[store.textSize].scale
    CompositionLocalProvider(LocalDensity provides Density(base.density, base.fontScale * scale)) {
    GlassBackground {
        AnimatedContent(
            targetState = openId,
            transitionSpec = {
                if (targetState != null) {
                    (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it / 4 } + fadeOut())
                } else {
                    (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { it } + fadeOut())
                }
            },
            label = "nav",
        ) { id ->
            val list = store.find(id)
            if (list == null) {
                HomeScreen(store) { openId = it.id }
            } else {
                ListScreen(store, list, onBack = { openId = null })
            }
        }
    }
    if (incoming != null) {
        val same = store.lists.firstOrNull { it.name.equals(incoming.name, ignoreCase = true) }
        val blank = same?.takeIf { it.items.isEmpty() }
        ImportDialog(
            shared = incoming,
            mergeName = if (blank == null) same?.name else null,
            onDismiss = onIncomingDone,
            onAdd = { onIncomingDone(); openId = store.importShared(incoming, blank).id },
            onMerge = { onIncomingDone(); same?.let { openId = store.importShared(incoming, it).id } },
        )
    }
    }
}

class TextSize(val label: String, val scale: Float)
val TextSizes = listOf(TextSize("Small", 0.88f), TextSize("Medium", 1f), TextSize("Large", 1.2f))
