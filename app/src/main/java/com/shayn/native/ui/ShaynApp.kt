package com.shayn.native.ui
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.shayn.native.chat.ChatScreen
import com.shayn.native.chat.ChatViewModel
@Composable
fun ShaynApp(modifier: Modifier = Modifier) {
    val vm = remember { ChatViewModel() }
    var drawerOpen by remember { mutableStateOf(false) }
    Surface(modifier) {
        Row(Modifier.fillMaxSize()) {
            if (drawerOpen) ChatDrawer(vm.chats, vm.selectedChatId, { vm.newChat(); drawerOpen=false }, { vm.selectChat(it); drawerOpen=false }, { drawerOpen=false })
            ChatScreen(vm.state, { drawerOpen=true }, vm::send, vm::newChat)
        }
    }
}
