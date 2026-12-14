package com.shayn.app.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shayn.app.chat.ChatSummary
@Composable
fun ChatDrawer(chats:List<ChatSummary>,selectedId:String?,onNewChat:()->Unit,onSelect:(String)->Unit,onClose:()->Unit,onSettings:()->Unit,onCodeSettings:()->Unit){
    Surface(tonalElevation=2.dp,modifier=Modifier.widthIn(min=260.dp,max=310.dp).fillMaxHeight()){
        Column(Modifier.fillMaxSize().padding(12.dp)){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("شاین",style=MaterialTheme.typography.titleLarge);IconButton(onClick=onClose){Icon(Icons.Default.Close,"بستن")}}
            Button(onClick=onNewChat,modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.Add,null);Spacer(Modifier.width(8.dp));Text("گفتگوی جدید")}
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick=onSettings,modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.Settings,null);Spacer(Modifier.width(8.dp));Text("اتصال مدل هوش مصنوعی")}
            Spacer(Modifier.height(6.dp))
            OutlinedButton(onClick=onCodeSettings,modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.Code,null);Spacer(Modifier.width(8.dp));Text("دسترسی کدهای شاین")}
            Spacer(Modifier.height(12.dp))
            LazyColumn(verticalArrangement=Arrangement.spacedBy(4.dp)){items(chats){chat->NavigationDrawerItem(label={Text(chat.title,maxLines=1)},selected=chat.id==selectedId,onClick={onSelect(chat.id)},icon={Icon(Icons.Default.ChatBubbleOutline,null)})}}
        }
    }
}