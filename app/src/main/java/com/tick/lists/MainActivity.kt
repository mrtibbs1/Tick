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
import com.tick.lists.data.ListStore
import com.tick.lists.ui.GlassBackground
import com.tick.lists.ui.HomeScreen
import com.tick.lists.ui.ListScreen
import com.tick.lists.ui.Palette

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Palette.Blue)) {
                App()
            }
        }
    }
}

@Composable
private fun App() {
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
    }
}

class TextSize(val label: String, val scale: Float)
val TextSizes = listOf(TextSize("Small", 0.88f), TextSize("Medium", 1f), TextSize("Large", 1.2f))
