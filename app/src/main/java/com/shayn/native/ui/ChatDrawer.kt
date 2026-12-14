package com.shayn.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shayn.app.chat.ChatSummary

data class DrawerAction(val id: String, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
fun ChatDrawer(
    chats: List<ChatSummary>,
    selectedId: String?,
    onNewChat: () -> Unit,
    onSelect: (String) -> Unit,
    onAction: (String) -> Unit,
    onClose: () -> Unit
) {
    val actions = listOf(
        DrawerAction("search", "جستجو", Icons.Outlined.Search),
        DrawerAction("projects", "پروژه‌ها", Icons.Outlined.Folder),
        DrawerAction("tools", "ابزارها", Icons.Outlined.Extension),
        DrawerAction("files", "فایل‌ها", Icons.Outlined.AttachFile),
        DrawerAction("personalization", "شخصی‌سازی", Icons.Outlined.Palette),
        DrawerAction("permissions", "دسترسی‌ها", Icons.Outlined.Security),
        DrawerAction("wallet", "کیف پول", Icons.Outlined.AccountBalanceWallet),
        DrawerAction("settings", "تنظیمات", Icons.Outlined.Settings)
    )

    Surface(
        tonalElevation = 2.dp,
        modifier = Modifier.widthIn(min = 260.dp, max = 310.dp).fillMaxHeight()
    ) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("شاین", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, "بستن")
                }
            }

            Button(onClick = onNewChat, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.Add, null)
                Spacer(Modifier.width(8.dp))
                Text("گفتگوی جدید")
            }

            Spacer(Modifier.height(8.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(actions, key = { it.id }) { action ->
                    NavigationDrawerItem(
                        label = { Text(action.title) },
                        selected = false,
                        onClick = { onAction(action.id) },
                        icon = { Icon(action.icon, null) }
                    )
                }

                item {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "گفتگوهای اخیر",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                items(chats, key = { it.id }) { chat ->
                    NavigationDrawerItem(
                        label = { Text(chat.title, maxLines = 1) },
                        selected = chat.id == selectedId,
                        onClick = { onSelect(chat.id) },
                        icon = { Icon(Icons.Outlined.ChatBubbleOutline, null) }
                    )
                }
            }
        }
    }
}
