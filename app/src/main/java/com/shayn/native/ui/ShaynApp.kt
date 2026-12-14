package com.shayn.app.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shayn.app.chat.ChatScreen
import com.shayn.app.chat.ChatViewModel

@Composable
fun ShaynApp(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val vm: ChatViewModel = viewModel(factory = object : ViewModelProvider.Factory {
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
            ChatViewModel(context) as T
    })
    var drawerOpen by remember { mutableStateOf(false) }

    Surface(modifier) {
        Row(Modifier.fillMaxSize()) {
            if (drawerOpen) {
                ChatDrawer(
                    vm.chats,
                    vm.selectedChatId,
                    { vm.newChat(); drawerOpen = false },
                    { vm.selectChat(it); drawerOpen = false },
                    { drawerOpen = false },
                    {}
                )
            }
            ChatScreen(vm.state, { drawerOpen = true }, vm::send, vm::newChat, false)
        }
    }
}
