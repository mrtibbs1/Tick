package com.tick.lists.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tick.lists.data.ListStore
import com.tick.lists.data.TickList
import com.tick.lists.TextSizes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(store: ListStore, onOpen: (TickList) -> Unit) {
    var creating by remember { mutableStateOf(false) }
    val dayLabel = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMM d"))
    val toGet = store.lists.sumOf { it.remaining }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "title") {
                Column {
                    LargeTitle("Lists", dayLabel)
                    Text(
                        when {
                            store.lists.isEmpty() -> "Make a list to get started"
                            toGet == 0 -> "Nothing left to get"
                            toGet == 1 -> "1 thing left to get"
                            else -> "$toGet things left to get"
                        },
                        color = Palette.TextDim, fontSize = 15.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                }
            }
            items(store.lists, key = { it.id }) { list ->
                ListCard(list, Modifier.animateItem()) { onOpen(list) }
            }
            item(key = "textsize") {
                Column(Modifier.animateItem().padding(top = 10.dp)) {
                    SectionLabel("Text size")
                    TextSizePicker(store.textSize) { store.textSize = it }
                }
            }
        }

        PillButton(
            "+  New list",
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 16.dp)
                .fillMaxWidth(),
        ) { creating = true }
    }

    if (creating) {
        ListDialog(
            title = "New list", confirm = "Create",
            initialName = "", initialColor = store.lists.size % ListColors.size,
            onDismiss = { creating = false },
        ) { name, color ->
            creating = false
            onOpen(store.createList(name, color))
        }
    }
}

@Composable
private fun ListCard(list: TickList, modifier: Modifier, onClick: () -> Unit) {
    val color = listColor(list.color)
    val allDone = list.items.isNotEmpty() && list.remaining == 0
    val progress by animateFloatAsState(list.progress, spring(stiffness = 120f), label = "p")

    GlassCard(modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(progress, Modifier.size(56.dp), stroke = 6.dp, color = if (allDone) Palette.Green else color) {
                if (allDone) {
                    Icon(Icons.Default.Check, null, tint = Palette.Green, modifier = Modifier.size(24.dp))
                } else {
                    Text("${list.remaining}", color = Palette.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(list.name, color = Palette.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val sub = when {
                    list.items.isEmpty() -> "Empty. Tap to add items"
                    allDone -> "All ${list.items.size} ticked"
                    else -> "${list.remaining} to get · ${list.doneCount} ticked"
                }
                Text(sub, color = Palette.TextDim, fontSize = 13.sp)
                val preview = list.todo.take(4).joinToString(", ") { it.text }
                if (preview.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(preview, color = Palette.TextFaint, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Segmented Small / Medium / Large control. Each label is drawn at its own size. */
@Composable
fun TextSizePicker(selected: Int, onSelect: (Int) -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Palette.Glass)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextSizes.forEachIndexed { i, size ->
            val on = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(if (on) Palette.Blue else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    size.label,
                    color = if (on) Color.White else Palette.TextDim,
                    fontSize = (13f + 2.5f * i).sp,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}
