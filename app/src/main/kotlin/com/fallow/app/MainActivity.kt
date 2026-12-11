package com.fallow.app

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    private val askNotifications = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MilestoneNotice.ensureChannel(this)
        enableEdgeToEdge()
        setContent {
            val model: FallowViewModel = viewModel()
            FallowApp(model)
        }
    }

    override fun onStart() {
        super.onStart()
        AppVisibility.foreground = true
        val app = applicationContext
        thread(name = "fallow-milestone", isDaemon = true) {
            MilestoneSync.refresh(app)
        }
        askForMilestones()
    }

    override fun onStop() {
        AppVisibility.foreground = false
        super.onStop()
    }

    private fun askForMilestones() {
        if (Build.VERSION.SDK_INT < 33 || asked) return
        val permission = android.Manifest.permission.POST_NOTIFICATIONS
        if (checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) return
        asked = true
        askNotifications.launch(permission)
    }

    private companion object {
        private var asked = false
    }
}
