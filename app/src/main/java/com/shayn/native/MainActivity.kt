package com.shayn.native
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.shayn.native.ui.ShaynApp
import com.shayn.native.ui.theme.ShaynTheme
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ShaynTheme { ShaynApp(Modifier.fillMaxSize()) } }
    }
}
