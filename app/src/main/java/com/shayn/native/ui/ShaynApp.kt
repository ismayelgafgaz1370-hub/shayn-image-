package com.shayn.app.ui

import android.Manifest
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
    var attachMenuOpen by remember { mutableStateOf(false) }

    val fileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) Toast.makeText(context, "فایل انتخاب شد؛ پردازش فایل در مرحله ابزار فایل شاین متصل می‌شود.", Toast.LENGTH_SHORT).show()
    }

    val photoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) Toast.makeText(context, "عکس انتخاب شد؛ پردازش تصویر در مرحله ابزار تصویر شاین متصل می‌شود.", Toast.LENGTH_SHORT).show()
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) Toast.makeText(context, "عکس دوربین گرفته شد؛ پردازش تصویر در مرحله ابزار تصویر شاین متصل می‌شود.", Toast.LENGTH_SHORT).show()
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) cameraLauncher.launch(null)
        else Toast.makeText(context, "برای استفاده از دوربین، اجازه دوربین را فعال کنید.", Toast.LENGTH_SHORT).show()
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

    fun drawerAction(id: String) {
        drawerOpen = false
        val title = when (id) {
            "search" -> "جستجو"
            "projects" -> "پروژه‌ها"
            "tools" -> "ابزارها"
            "files" -> "فایل‌ها"
            "personalization" -> "شخصی‌سازی"
            "permissions" -> "دسترسی‌ها"
            "wallet" -> "کیف پول"
            "settings" -> "تنظیمات"
            else -> return
        }
        Toast.makeText(context, "$title در حال آماده‌سازی است.", Toast.LENGTH_SHORT).show()
    }

    Surface(modifier) {
        Row(Modifier.fillMaxSize()) {
            if (drawerOpen) {
                ChatDrawer(
                    chats = vm.chats,
                    selectedId = vm.selectedChatId,
                    onNewChat = { vm.newChat(); drawerOpen = false },
                    onSelect = { vm.selectChat(it); drawerOpen = false },
                    onAction = ::drawerAction,
                    onClose = { drawerOpen = false }
                )
            }
            ChatScreen(
                state = vm.state,
                onMenu = { drawerOpen = true },
                onSend = vm::send,
                onNewChat = vm::newChat,
                onAttach = { attachMenuOpen = true },
                attachMenuOpen = attachMenuOpen,
                onDismissAttachMenu = { attachMenuOpen = false },
                onPickPhoto = { attachMenuOpen = false; photoLauncher.launch("image/*") },
                onPickFile = { attachMenuOpen = false; fileLauncher.launch(arrayOf("*/*")) },
                onCamera = { attachMenuOpen = false; cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                onMic = ::startMic
            )
        }
    }
}
