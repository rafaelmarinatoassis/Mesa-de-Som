package br.com.marinato.mesadesom

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.marinato.mesadesom.ui.MesaTheme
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
            val preferences by vm.preferences.collectAsStateWithLifecycle()
            MesaTheme(preferences) { MesaScreen(vm) }
        }
    }
    override fun onStop() { super.onStop(); if (!isChangingConfigurations && ::vm.isInitialized) vm.engine.stopAll() }
}
