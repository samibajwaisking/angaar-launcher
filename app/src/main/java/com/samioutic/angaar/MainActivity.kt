package com.samioutic.angaar

import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import com.samioutic.angaar.audio.Greeter
import com.samioutic.angaar.data.Store
import com.samioutic.angaar.ui.Root

class MainActivity : ComponentActivity() {
    private val screen = mutableStateOf("home")
    private lateinit var greeter: Greeter
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        greeter = Greeter(applicationContext)
        val store = Store(applicationContext)
        setContent { Root(store, greeter, screen) }
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); screen.value = "home" }
    override fun onDestroy() { greeter.release(); super.onDestroy() }
}
