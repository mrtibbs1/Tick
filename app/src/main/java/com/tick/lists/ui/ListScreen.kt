package com.tick.lists.ui

import android.Manifest
import android.content.Intent
import com.tick.lists.data.Share
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.tick.lists.TextSizes
import com.tick.lists.data.Item
import com.tick.lists.data.ListStore
import com.tick.lists.data.Phrase
import com.tick.lists.data.TickList
import com.tick.lists.data.VoiceInput
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private class Undo(val label: String, val snapshot: List<Item>)

@Composable
fun ListScreen(store: ListStore, list: TickList, onBack: () -> Unit) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val accent = listColor(list.color)

    var text by remember { mutableStateOf("") }
    var menuOpen by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Item?>(null) }
    var undo by remember { mutableStateOf<Undo?>(null) }
    var flash by remember { mutableStateOf<String?>(null) }

    val todo = list.todo
    val ticked = list.ticked

    fun scrollToNewest() {
        scope.launch {
            if (list.todo.isNotEmpty()) listState.animateScrollToItem(list.todo.size) // header + items
        }
    }

    fun add(items: List<String>) {
        if (store.addItems(list, items) > 0) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            scrollToNewest()
        }
    }

    fun submitTyped() {
        val parsed = Phrase.parse(text, listenForStop = false)
        text = ""
        add(parsed.items)
    }

    // ---- voice ----
    val voice = remember { VoiceInput(context.applicationContext) }
    val currentList by rememberUpdatedState(list)
    voice.onPhrase = { said ->
        val parsed = Phrase.parse(said, listenForStop = true)
        if (parsed.items.isNotEmpty()) {
            store.addItems(currentList, parsed.items)
            flash = parsed.items.joinToString(" · ") { it.replaceFirstChar { c -> c.uppercase() } }
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            scrollToNewest()
        }
        !parsed.stop
    }
    DisposableEffect(Unit) { onDispose { voice.destroy() } }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { voice.stop() }

    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) voice.start() else voice.message = "Allow the microphone to add items by voice."
    }
    fun toggleMic() {
        if (voice.listening) { voice.stop(); return }
        val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (ok) voice.start() else askMic.launch(Manifest.permission.RECORD_AUDIO)
    }

    LaunchedEffect(undo) { if (undo != null) { delay(4500); undo = null } }
    LaunchedEffect(flash) { if (flash != null) { delay(1800); flash = null } }
    LaunchedEffect(voice.message) { if (voice.message != null) { delay(4000); voice.message = null } }

    Column(Modifier.fillMaxSize()) {
        // ---- header ----
        Column(Modifier.statusBarsPadding().padding(horizontal = 18.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                CircleButton(size = 44.dp, onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.weight(1f))
                Box {
                    CircleButton(size = 44.dp, onClick = { menuOpen = true }) {
                        Icon(Icons.Default.MoreVert, "More", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(text = { Text("Share by text", color = Palette.Teal) }, onClick = {
                            menuOpen = false
                            val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                                .putExtra(Intent.EXTRA_SUBJECT, list.name)
                                .putExtra(Intent.EXTRA_TEXT, Share.message(list))
                            runCatching { context.startActivity(Intent.createChooser(send, "Share “${list.name}”")) }
                        })
                        DropdownMenuItem(text = { Text("Untick all") }, enabled = list.doneCount > 0, onClick = {
                            menuOpen = false
                            undo = Undo("Unticked everything", store.untickAll(list))
                        })
                        DropdownMenuItem(text = { Text("Clear ticked items") }, enabled = list.doneCount > 0, onClick = {
                            menuOpen = false
                            val n = list.doneCount
                            undo = Undo("Cleared $n ticked", store.clearTicked(list))
                        })
                        DropdownMenuItem(
                            text = { Text("Text size: ${TextSizes[store.textSize].label}") },
                            onClick = { store.textSize = (store.textSize + 1) % TextSizes.size },
                        )
                        DropdownMenuItem(text = { Text("Rename / colour") }, onClick = { menuOpen = false; renaming = true })
                        DropdownMenuItem(text = { Text("Delete list", color = Palette.Pink) }, onClick = { menuOpen = false; confirmDelete = true })
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(list.name, color = Palette.Text, fontSize = 34.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val allDone = list.items.isNotEmpty() && list.remaining == 0
                    if (allDone) {
                        Spacer(Modifier.height(4.dp))
                        Chip("ALL DONE", Palette.Green)
                    } else {
                        Text(
                            if (list.items.isEmpty()) "Nothing on the list yet" else "${list.remaining} left · ${list.doneCount} ticked",
                            color = Palette.TextDim, fontSize = 15.sp,
                        )
                    }
                }
                val progress by animateFloatAsState(list.progress, spring(stiffness = 120f), label = "ring")
                val ringColor by animateColorAsState(if (list.items.isNotEmpty() && list.remaining == 0) Palette.Green else accent, label = "rc")
                ProgressRing(progress, Modifier.size(64.dp), stroke = 7.dp, color = ringColor) {
                    Text("${(list.progress * 100).toInt()}%", color = Palette.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // ---- items ----
        Box(Modifier.weight(1f)) {
            if (list.items.isEmpty()) {
                Column(
                    Modifier.fillMaxSize().padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Type an item and press Next,", color = Palette.TextDim, fontSize = 16.sp)
                    Text("or tap the mic and say", color = Palette.TextDim, fontSize = 16.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("“milk next eggs next bread”", color = Palette.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "h-todo") { Spacer(Modifier.height(0.dp)) }
                items(todo, key = { it.id }) { item ->
                    SwipeRow(Modifier.animateItem(), onDelete = {
                        store.deleteItem(list, item)?.let { undo = Undo("Deleted “${item.text}”", it) }
                    }) {
                        ItemRow(item, accent, onToggle = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            store.toggle(list, item)
                        }, onLongPress = { editing = item })
                    }
                }
                if (ticked.isNotEmpty()) {
                    item(key = "h-done") {
                        Row(
                            Modifier.fillMaxWidth().animateItem().padding(top = 14.dp, start = 4.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("TICKED · ${ticked.size}", color = Palette.TextDim, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp, modifier = Modifier.weight(1f))
                            Text(
                                "Clear", color = Palette.Blue, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clip(RoundedCornerShape(50)).clickable {
                                    val n = list.doneCount
                                    undo = Undo("Cleared $n ticked", store.clearTicked(list))
                                }.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    items(ticked, key = { it.id }) { item ->
                        SwipeRow(Modifier.animateItem(), onDelete = {
                            store.deleteItem(list, item)?.let { undo = Undo("Deleted “${item.text}”", it) }
                        }) {
                            ItemRow(item, accent, onToggle = { store.toggle(list, item) }, onLongPress = { editing = item })
                        }
                    }
                }
            }

            // Undo toast
            androidx.compose.animation.AnimatedVisibility(
                visible = undo != null,
                modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 18.dp, vertical = 8.dp),
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                val u = undo
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xEE262A55))
                        .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
                        .padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(u?.label.orEmpty(), color = Palette.Text, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "UNDO", color = Palette.Teal, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable {
                            u?.let { store.restore(list, it.snapshot) }
                            undo = null
                        }.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
        }

        // ---- entry bar ----
        EntryBar(
            store = store, list = list, text = text,
            onText = { text = it },
            onSubmit = { submitTyped() },
            onSuggestion = { add(listOf(it)) },
            voice = voice,
            flash = flash,
            onMic = { toggleMic() },
        )
    }

    if (renaming) {
        ListDialog("Rename list", "Save", list.name, list.color, onDismiss = { renaming = false }) { name, color ->
            renaming = false
            store.updateList(list, name, color)
        }
    }
    if (confirmDelete) {
        ConfirmDialog(
            "Delete “${list.name}”?", "This removes the list and all ${list.items.size} items.", "Delete",
            onDismiss = { confirmDelete = false },
        ) {
            confirmDelete = false
            voice.stop()
            store.deleteList(list)
            onBack()
        }
    }
    editing?.let { item ->
        EditItemDialog(
            item.text,
            onDismiss = { editing = null },
            onSave = { store.editItem(list, item, it); editing = null },
            onDelete = {
                editing = null
                store.deleteItem(list, item)?.let { undo = Undo("Deleted “${item.text}”", it) }
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ItemRow(item: Item, accent: Color, onToggle: () -> Unit, onLongPress: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val fill by animateColorAsState(if (item.done) Palette.Green else Color.Transparent, label = "fill")
    val pop by animateFloatAsState(
        if (item.done) 1f else 0.9f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pop",
    )
    val textColor by animateColorAsState(if (item.done) Palette.TextFaint else Palette.Text, label = "tc")

    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF181C40).copy(alpha = if (item.done) 0.55f else 0.85f))
            .border(1.dp, Color.White.copy(alpha = if (item.done) 0.06f else 0.14f), shape)
            .combinedClickable(onClick = onToggle, onLongClick = onLongPress)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(28.dp)
                .scale(pop)
                .clip(CircleShape)
                .background(fill)
                .border(2.dp, if (item.done) Palette.Green else accent.copy(alpha = 0.8f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (item.done) Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(
            item.text,
            color = textColor,
            fontSize = 17.sp,
            textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None,
            modifier = Modifier.weight(1f),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeRow(modifier: Modifier, onDelete: () -> Unit, content: @Composable () -> Unit) {
    val del by rememberUpdatedState(onDelete)
    val state = rememberSwipeToDismissBoxState(confirmValueChange = { v ->
        if (v != SwipeToDismissBoxValue.Settled) { del(); true } else false
    })
    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        backgroundContent = {
            val dir = state.dismissDirection
            if (dir != SwipeToDismissBoxValue.Settled) {
                Box(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(Palette.Pink).padding(horizontal = 22.dp),
                    contentAlignment = if (dir == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd,
                ) {
                    Icon(Icons.Default.Delete, "Delete", tint = Color.White)
                }
            }
        },
    ) { content() }
}

@Composable
private fun EntryBar(
    store: ListStore,
    list: TickList,
    text: String,
    onText: (String) -> Unit,
    onSubmit: () -> Unit,
    onSuggestion: (String) -> Unit,
    voice: VoiceInput,
    flash: String?,
    onMic: () -> Unit,
) {
    val suggestions = store.suggestions(list, text)
    Column(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
            .padding(bottom = 10.dp),
    ) {
        // Status line: voice prompt, what was just heard/added, or an error
        val status = when {
            voice.message != null -> voice.message
            flash != null -> "Added: $flash"
            voice.listening && voice.partial.isNotEmpty() -> "“${voice.partial}”"
            voice.listening -> "Listening… say an item, then “next”. Say “done” to stop."
            else -> null
        }
        AnimatedVisibility(visible = status != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Text(
                status.orEmpty(),
                color = when {
                    voice.message != null -> Palette.Orange
                    flash != null -> Palette.Green
                    else -> Palette.Text
                },
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp),
            )
        }

        // Suggestions from things you've added before
        AnimatedVisibility(visible = suggestions.isNotEmpty() && !voice.listening) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp),
            ) {
                items(suggestions, key = { it }) { s ->
                    Text(
                        "+ $s",
                        color = Palette.Text,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .animateItem()
                            .clip(RoundedCornerShape(50))
                            .background(Palette.Glass)
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                            .clickable { onSuggestion(s) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }

        val shape = RoundedCornerShape(30.dp)
        Row(
            Modifier
                .padding(horizontal = 14.dp)
                .fillMaxWidth()
                .clip(shape)
                .background(Color(0xE6161A36))
                .border(1.dp, Color.White.copy(alpha = 0.2f), shape)
                .padding(start = 20.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = text,
                onValueChange = onText,
                singleLine = true,
                textStyle = TextStyle(color = Palette.Text, fontSize = 17.sp),
                cursorBrush = SolidColor(Palette.Blue),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { onSubmit() }),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (text.isEmpty()) Text("Add an item…", color = Palette.TextFaint, fontSize = 17.sp)
                        inner()
                    }
                },
            )
            Spacer(Modifier.width(6.dp))
            MicButton(voice.listening, voice.level, onMic)
            Spacer(Modifier.width(6.dp))
            CircleButton(
                size = 48.dp,
                color = if (text.isNotBlank()) Palette.Blue else Palette.GlassStrong,
                onClick = { if (text.isNotBlank()) onSubmit() },
            ) {
                Icon(Icons.Default.Add, "Add", tint = Color.White, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
private fun MicButton(listening: Boolean, level: Float, onClick: () -> Unit) {
    val t = rememberInfiniteTransition(label = "mic")
    val pulse by t.animateFloat(
        0f, 1f, infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart), label = "pulse",
    )
    val bg by animateColorAsState(if (listening) Palette.Pink else Palette.GlassStrong, label = "micbg")
    val lvl by animateFloatAsState(level, tween(90), label = "lvl")
    Box(contentAlignment = Alignment.Center) {
        if (listening) {
            // Ripple ring that grows with your voice
            Box(
                Modifier
                    .size(48.dp)
                    .scale(1f + 0.35f * pulse + 0.25f * lvl)
                    .clip(CircleShape)
                    .background(Palette.Pink.copy(alpha = 0.35f * (1f - pulse))),
            )
        }
        CircleButton(size = 48.dp, color = bg, onClick = onClick) {
            MicGlyph(Color.White)
        }
    }
}
