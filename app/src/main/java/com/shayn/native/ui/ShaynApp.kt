package com.shayn.app.ui

import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.shayn.app.chat.ChatScreen
import com.shayn.app.chat.ChatViewModel

@Composable
fun ShaynApp(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val vm = remember { ChatViewModel(context) }
    var drawerOpen by remember { mutableStateOf(false) }

    val attachLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            Toast.makeText(context, "فایل انتخاب شد؛ تحلیل فایل در مرحله ابزار فایل شاین فعال می‌شود.", Toast.LENGTH_SHORT).show()
        }
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val text = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
            ?.trim()
            .orEmpty()
        if (text.isNotBlank()) vm.send(text)
    }

    fun startMic() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "پیامتان را بگویید")
        }
        try {
            micLauncher.launch(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "تشخیص صدا روی این دستگاه در دسترس نیست.", Toast.LENGTH_SHORT).show()
        }
    }

    Surface(modifier) {
        Row(Modifier.fillMaxSize()) {
            if (drawerOpen) {
                ChatDrawer(
                    vm.chats,
                    vm.selectedChatId,
                    { vm.newChat(); drawerOpen = false },
                    { vm.selectChat(it); drawerOpen = false },
                    { drawerOpen = false }
                )
            }
            ChatScreen(
                state = vm.state,
                onMenu = { drawerOpen = true },
                onSend = vm::send,
                onNewChat = vm::newChat,
                onAttach = { attachLauncher.launch(arrayOf("*/*")) },
                onMic = ::startMic
            )
        }
    }
}
