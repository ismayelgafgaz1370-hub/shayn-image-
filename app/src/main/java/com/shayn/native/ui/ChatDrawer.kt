package com.shayn.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shayn.app.chat.ChatSummary
import kotlinx.coroutines.delay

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
    var shaynTapCount by remember { mutableIntStateOf(0) }
    var showDesignerCredit by remember { mutableStateOf(false) }

    LaunchedEffect(showDesignerCredit) {
        if (showDesignerCredit) {
            delay(5000)
            showDesignerCredit = false
        }
    }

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
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.End
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.Close, "بستن", modifier = Modifier.size(22.dp))
                }
                Text(
                    text = if (showDesignerCredit) {
                        "برنامه نویس و طراح: اسماعیل حسین زاده"
                    } else {
                        "شاین"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.clickable {
                        if (showDesignerCredit) return@clickable
                        shaynTapCount++
                        if (shaynTapCount >= 15) {
                            shaynTapCount = 0
                            showDesignerCredit = true
                        }
                    }
                )
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = onNewChat,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Outlined.Add, null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("گفتگوی جدید", textAlign = TextAlign.Center)
            }

            Spacer(Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(actions, key = { it.id }) { action ->
                    NavigationDrawerItem(
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        label = {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                Text(action.title, textAlign = TextAlign.Right)
                            }
                        },
                        selected = false,
                        onClick = { onAction(action.id) },
                        icon = {
                            Box(
                                modifier = Modifier.size(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(action.icon, null, modifier = Modifier.size(22.dp))
                            }
                        }
                    )
                }

                item {
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text(
                            "گفتگوهای اخیر",
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = TextAlign.Right,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                items(chats, key = { it.id }) { chat ->
                    NavigationDrawerItem(
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        label = {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                Text(chat.title, maxLines = 1, textAlign = TextAlign.Right)
                            }
                        },
                        selected = chat.id == selectedId,
                        onClick = { onSelect(chat.id) },
                        icon = {
                            Box(
                                modifier = Modifier.size(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.ChatBubbleOutline, null, modifier = Modifier.size(22.dp))
                            }
                        }
                    )
                }
            }
        }
    }
}
