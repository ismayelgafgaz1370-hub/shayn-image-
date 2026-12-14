package com.shayn.app
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.shayn.app.ui.ShaynApp
import com.shayn.app.ui.theme.ShaynTheme
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ShaynTheme { ShaynApp(Modifier.fillMaxSize()) } }
    }
}
