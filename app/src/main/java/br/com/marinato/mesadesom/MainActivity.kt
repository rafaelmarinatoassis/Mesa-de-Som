package br.com.marinato.mesadesom

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import br.com.marinato.mesadesom.ui.MesaStartup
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
    companion object { private val started = java.util.concurrent.atomic.AtomicBoolean(false) }
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        val firstLaunch = started.compareAndSet(false, true)
        val playIntro = firstLaunch && savedInstanceState == null && (intent.action == Intent.ACTION_MAIN || intent.action == null)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        vm = ViewModelProvider(this)[MesaViewModel::class.java]
        if (savedInstanceState == null) handleShare(intent)
        setContent {
            val preferences by vm.preferences.collectAsStateWithLifecycle()
            MesaTheme(preferences) { MesaStartup(playIntro) { MesaScreen(vm) } }
        }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShare(intent)
    }
    private fun handleShare(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)?.let(vm::receiveSharedText)
        } else if (intent.type?.startsWith("audio/") == true) {
            val uris = when (intent.action) {
                Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
                Intent.ACTION_SEND_MULTIPLE -> IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
                else -> emptyList()
            }
            if (uris.isNotEmpty()) vm.receiveSharedFiles(uris)
        }
    }
    override fun onStop() { super.onStop(); if (!isChangingConfigurations && ::vm.isInitialized) vm.engine.stopAll() }
}
