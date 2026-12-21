package com.shayn.app.chat
import android.content.Intent
import coil.compose.AsyncImage
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.window.Dialog

@Composable
fun ChatScreen(
    state: ChatState,
    onMenu: () -> Unit,
    onSend: (String) -> Unit,
    onNewChat: () -> Unit,
    onAttach: () -> Unit,
    onMic: () -> Unit,
    attachMenuOpen: Boolean = false,
    onDismissAttachMenu: () -> Unit = {},
    onPickPhoto: () -> Unit = {},
    onPickFile: () -> Unit = {},
    onCamera: () -> Unit = {}
) {
    var draft by remember { mutableStateOf("") }
    val list = rememberLazyListState()
    val visibleMessages = remember(state.messages) { state.messages.filterNot { it.pending } }
    val lastUserMessageId = visibleMessages.lastOrNull { it.fromUser }?.id
    var selectedShaynMessageId by remember { mutableStateOf<Long?>(null) }
    var expandedSourceMessageId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(lastUserMessageId, visibleMessages.size) {
        val targetId = lastUserMessageId ?: return@LaunchedEffect
        val targetIndex = visibleMessages.indexOfFirst { it.id == targetId }
        if (targetIndex >= 0) {
            kotlinx.coroutines.yield()
            kotlinx.coroutines.delay(50)
            list.scrollToItem(targetIndex, 0)
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMenu) { Icon(Icons.Default.Menu, "منو") }
            Text("شاین", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = onNewChat) { Icon(Icons.Default.Add, "گفتگوی جدید") }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (visibleMessages.isEmpty()) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("شاین", style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.height(8.dp))
                    Text("چه کمکی از دستم برمی‌آید؟")
                }
            } else {
                LazyColumn(
                    state = list,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    userScrollEnabled = true,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp)
                ) {
                    items(visibleMessages, key = { it.id }) { message -> MessageBubble(message, selectedShaynMessageId, { selectedShaynMessageId = it }, expandedSourceMessageId, { expandedSourceMessageId = if (expandedSourceMessageId == it) null else it }) }
                }
            }
        }
        if (state.busy && state.messages.lastOrNull()?.pending == true) {
            TypingDots()
        }
        state.status?.let { status ->
            val downloading = status.contains("در حال دانلود")
            val percent = Regex("""(\d+)%""").find(status)?.groupValues?.getOrNull(1)?.toFloatOrNull()?.div(100f)
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                tonalElevation = 1.dp
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (downloading) {
                        Icon(Icons.Default.Download, contentDescription = "دانلود مدل", modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                    } else if (status.contains("آماده‌سازی")) {
                        Icon(Icons.Default.Memory, contentDescription = "آماده‌سازی مدل", modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(status, style = MaterialTheme.typography.labelMedium)
                        if (downloading) {
                            Spacer(Modifier.height(5.dp))
                            LinearProgressIndicator(
                                progress = { percent ?: 0f },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(8.dp))
                            )
                        }
                    }
                }
            }
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                shape = RoundedCornerShape(28.dp),
                tonalElevation = 3.dp,
                shadowElevation = 2.dp
            ) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(horizontal = 5.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Box {
                        IconButton(onClick = onAttach, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Default.AttachFile, "پیوست")
                        }
                        DropdownMenu(
                            expanded = attachMenuOpen,
                            onDismissRequest = onDismissAttachMenu
                        ) {
                            DropdownMenuItem(
                                text = { Text("ارسال عکس") },
                                leadingIcon = { Icon(Icons.Default.Image, null) },
                                onClick = onPickPhoto
                            )
                            DropdownMenuItem(
                                text = { Text("ارسال فایل") },
                                leadingIcon = { Icon(Icons.Default.InsertDriveFile, null) },
                                onClick = onPickFile
                            )
                            DropdownMenuItem(
                                text = { Text("دوربین") },
                                leadingIcon = { Icon(Icons.Default.CameraAlt, null) },
                                onClick = onCamera
                            )
                        }
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        BasicTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 5.dp),
                            textStyle = LocalTextStyle.current.copy(color = MaterialTheme.colorScheme.onSurface),
                            maxLines = 6,
                            decorationBox = { innerTextField ->
                                Box(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp)) {
                                    if (draft.isBlank()) Text("پیام خود را بنویسید...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    innerTextField()
                                }
                            }
                        )
                    }
                    FilledIconButton(
                        onClick = { if (draft.isNotBlank()) { onSend(draft); draft = "" } else { onMic() } },
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape
                    ) {
                        Icon(if (draft.isBlank()) Icons.Default.Mic else Icons.Default.Send, "ارسال")
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(
    m: ChatMessage,
    selectedShaynMessageId: Long?,
    onSelectShaynMessage: (Long?) -> Unit,
    expandedSourceMessageId: Long?,
    onToggleSources: (Long) -> Unit
) {
    val context = LocalContext.current
    val isShayn = !m.fromUser && !m.pending
    val selected = isShayn && selectedShaynMessageId == m.id
    val sourcesExpanded = isShayn && expandedSourceMessageId == m.id

    if (!isShayn) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                modifier = Modifier.widthIn(max = 330.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primary,
                tonalElevation = 1.dp
            ) {
                Text(
                    text = m.text,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                onSelectShaynMessage(if (selected) null else m.id)
            },
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = m.text,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp)
        )

        if (isShayn && m.chartPoints.size >= 2) {
            Spacer(Modifier.height(10.dp))
            PriceChart(title = m.chartTitle ?: "نمودار تغییرات قیمت", points = m.chartPoints)
        }

        if (isShayn && m.imageUrls.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                m.imageUrls.forEach { url ->
                    SearchImagePreview(url)
                }
            }
        }

        if (isShayn && m.sources.isNotEmpty()) {
            // Keep source details hidden by default. Show only a compact source
            // indicator under the answer, and reveal the actual sources when the
            // user taps the message, similar to the ChatGPT-style interaction.
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 2.dp, top = 2.dp),
                horizontalArrangement = Arrangement.Start
            ) {
                Surface(
                    modifier = Modifier
                        .size(32.dp)
                        .clickable { onToggleSources(m.id) },
                    shape = CircleShape,
                    tonalElevation = 1.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Link,
                            contentDescription = if (sourcesExpanded) "بستن منابع" else "نمایش منابع",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (sourcesExpanded) {
                Column(
                    Modifier.fillMaxWidth().padding(start = 4.dp, top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("منابع", style = MaterialTheme.typography.labelMedium)
                    m.sources.forEach { source ->
                        TextButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, android.net.Uri.parse(source.url))
                                    )
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp)
                        ) { Text(source.name, style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }

        if (selected) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 2.dp),
                horizontalArrangement = Arrangement.Start
            ) {
                IconButton(
                    onClick = {
                        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("پیام شاین", m.text))
                    },
                    modifier = Modifier.size(30.dp)
                ) { Icon(Icons.Default.ContentCopy, "کپی", modifier = Modifier.size(17.dp)) }
                IconButton(
                    onClick = {
                        context.startActivity(Intent.createChooser(
                            Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, m.text)
                            },
                            "اشتراک‌گذاری پیام"
                        ))
                    },
                    modifier = Modifier.size(30.dp)
                ) { Icon(Icons.Default.Share, "اشتراک‌گذاری", modifier = Modifier.size(17.dp)) }
            }
        }
    }
}

@Composable
private fun SearchImagePreview(url: String) {
    var zoomed by remember(url) { mutableStateOf(false) }

    AsyncImage(
        model = url,
        contentDescription = "تصویر نتیجه جستجو؛ برای بزرگ‌نمایی لمس کنید",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 220.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { zoomed = true }
    )

    if (zoomed) {
        Dialog(onDismissRequest = { zoomed = false }) {
            var scale by remember { mutableFloatStateOf(1f) }
            var offsetX by remember { mutableFloatStateOf(0f) }
            var offsetY by remember { mutableFloatStateOf(0f) }

            Box(
                Modifier
                    .fillMaxSize()
                    .background(androidx.compose.ui.graphics.Color.Black)
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            if (scale > 1f) {
                                offsetX += pan.x
                                offsetY += pan.y
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    }
                    .clickable { zoomed = false },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = url,
                    contentDescription = "نمایش بزرگ تصویر",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY
                        )
                )
                Text(
                    "برای بستن لمس کنید • برای زوم دو انگشتی استفاده کنید",
                    color = androidx.compose.ui.graphics.Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp)
                )
            }
        }
    }
}

@Composable
private fun TypingDots() {
    var count by remember { mutableIntStateOf(1) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(350)
            count = if (count == 4) 1 else count + 1
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.End
    ) {
        Column(
            modifier = Modifier.widthIn(max = 330.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(".".repeat(count), style = MaterialTheme.typography.titleLarge)
        }
    }
}


@Composable
private fun PriceChart(title: String, points: List<ChatChartPoint>) {
    val safe = points.filter { it.value.isFinite() }
    if (safe.size < 2) return
    val min = safe.minOf { it.value }
    val max = safe.maxOf { it.value }
    val range = (max - min).takeIf { it > 0.0 } ?: 1.0
    val chartColor = MaterialTheme.colorScheme.primary
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            Canvas(
                Modifier.fillMaxWidth().height(170.dp)
            ) {
                val path = Path()
                safe.forEachIndexed { index, point ->
                    val x = size.width * index / (safe.lastIndex.toFloat())
                    val y = size.height - ((point.value - min) / range * (size.height - 16f)).toFloat() - 8f
                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = chartColor,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5f)
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(safe.first().label, style = MaterialTheme.typography.labelSmall)
                Text(safe.last().label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
