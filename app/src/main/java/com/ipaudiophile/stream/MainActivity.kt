package com.ipaudiophile.stream

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels

class MainActivity : ComponentActivity() {
    private val state: PodState by viewModels()

    private val pickSticker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { state.stickers.addImage(it) }
    }

    private val perms = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        state.refreshLibrary()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        state.requestPermission = { perms.launch(state.neededPermissions()) }
        state.pickImage = { try { pickSticker.launch(arrayOf("image/*")) } catch (_: Exception) {} }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!state.back()) { isEnabled = false; onBackPressedDispatcher.onBackPressed() }
            }
        })
        setContent { PodApp(state) }
        state.refreshLibrary()
        if (!state.hasPermission && state.guideStep < 0) state.requestPermission()
    }

    override fun onStart() {
        super.onStart()
        state.connect()
        state.refreshLibrary()
        state.refreshStream()
    }
}
