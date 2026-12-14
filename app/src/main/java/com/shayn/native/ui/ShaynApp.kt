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
fun ShaynApp(modifier:Modifier=Modifier){
    val context=LocalContext.current
    val vm:ChatViewModel=viewModel(factory=object:ViewModelProvider.Factory{
        override fun <T:androidx.lifecycle.ViewModel> create(modelClass:Class<T>):T=ChatViewModel(context) as T
    })
    var drawerOpen by remember{mutableStateOf(false)}
    var settingsOpen by remember{mutableStateOf(false)}
    var codeSettingsOpen by remember{mutableStateOf(false)}
    Surface(modifier){
        Row(Modifier.fillMaxSize()){
            if(drawerOpen) ChatDrawer(vm.chats,vm.selectedChatId,{vm.newChat();drawerOpen=false},{vm.selectChat(it);drawerOpen=false},{drawerOpen=false},{settingsOpen=true},{codeSettingsOpen=true})
            ChatScreen(vm.state,{drawerOpen=true},vm::send,vm::newChat,vm.modelBusy)
        }
        if(settingsOpen) ModelSettingsDialog(vm.getModelConfig(),{settingsOpen=false}){e,k,m->vm.setModelConfig(e,k,m);settingsOpen=false}
        if(codeSettingsOpen) CodeSettingsDialog(vm.getGitHubConfig(),{codeSettingsOpen=false}){t,r,b->vm.setGitHubConfig(t,r,b);codeSettingsOpen=false}
    }
}