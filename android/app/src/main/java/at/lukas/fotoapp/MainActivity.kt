package at.lukas.fotoapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import at.lukas.fotoapp.sicherung.Sicherung
import at.lukas.fotoapp.ui.FotoApp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { FotoApp() }
        // Eingeschaltete Sicherung nach Updates oder Neustarts wieder einplanen
        lifecycleScope.launch { Sicherung(applicationContext).sicherstellen() }
    }
}
