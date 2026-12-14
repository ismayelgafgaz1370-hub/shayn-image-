package com.shayn.app.chat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalLayoutDirection

@Composable
fun ChatScreen(state: ChatState, onMenu: () -> Unit, onSend: (String) -> Unit, onNewChat: () -> Unit) {
    var draft by remember { mutableStateOf("") }
    val list = rememberLazyListState()
    LaunchedEffect(state.messages.lastOrNull()?.id) {
        if (state.messages.isNotEmpty()) { kotlinx.coroutines.yield(); list.animateScrollToItem(state.messages.lastIndex, -72) }
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMenu) { Icon(Icons.Default.Menu, "منو") }
            Text("شاین", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = onNewChat) { Icon(Icons.Default.Add, "گفتگوی جدید") }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (state.messages.isEmpty()) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("شاین", style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.height(8.dp)); Text("چه کمکی از دستم برمی‌آید؟")
                }
            } else {
                LazyColumn(state = list, modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 16.dp)) {
                    items(state.messages, key = { it.id }) { MessageBubble(it) }
                }
            }
        }
        state.status?.let { status ->
            val downloading = status.contains("در حال دانلود")
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                Text(status, style = MaterialTheme.typography.labelMedium)
                if (downloading) {
                    val percent = Regex("""(\d+)%""").find(status)?.groupValues?.getOrNull(1)?.toFloatOrNull()?.div(100f) ?: 0f
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(progress = { percent }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(8.dp)))
                }
            }
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                shape = RoundedCornerShape(28.dp),
                tonalElevation = 3.dp,
                shadowElevation = 2.dp
            ) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(horizontal = 5.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    FilledIconButton(
                        onClick = { if (draft.isNotBlank()) { onSend(draft); draft = "" } },
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape
                    ) {
                        Icon(if (draft.isBlank()) Icons.Default.Mic else Icons.Default.Send, "ارسال")
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        BasicTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            modifier = Modifier.weight(1f).padding(horizontal = 4.dp, vertical = 7.dp),
                            textStyle = LocalTextStyle.current.copy(color = MaterialTheme.colorScheme.onSurface),
                            maxLines = 6,
                            decorationBox = { innerTextField ->
                                Box(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 14.dp, vertical = 9.dp)
                                ) {
                                    if (draft.isBlank()) Text("پیام خود را بنویسید...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    innerTextField()
                                }
                            }
                        )
                    }
                    IconButton(onClick = {}, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Default.AttachFile, "افزودن فایل")
                    }
                }
            }
        }
    }
}
@Composable
private fun MessageBubble(m: ChatMessage) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.fromUser) Arrangement.Start else Arrangement.End) {
        Box(Modifier.widthIn(max = 330.dp).clip(RoundedCornerShape(18.dp)).background(if (m.fromUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant).padding(16.dp, 11.dp)) { Text(m.text) }
    }
}
