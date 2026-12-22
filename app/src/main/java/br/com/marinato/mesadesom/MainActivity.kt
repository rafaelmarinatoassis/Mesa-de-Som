package br.com.marinato.mesadesom

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModelProvider
import br.com.marinato.mesadesom.ui.MesaScreen
import br.com.marinato.mesadesom.ui.MesaViewModel

class MainActivity : ComponentActivity() {
    private lateinit var vm: MesaViewModel
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        vm = ViewModelProvider(this)[MesaViewModel::class.java]
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF66E6A6), background = Color(0xFF11151A), surface = Color(0xFF171D24))) { MesaScreen(vm) }
        }
    }
    override fun onStop() { super.onStop(); if (!isChangingConfigurations && ::vm.isInitialized) vm.engine.stopAll() }
}
