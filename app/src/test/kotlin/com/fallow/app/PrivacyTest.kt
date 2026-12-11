package com.fallow.app

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PrivacyTest {
    @Test
    fun sourcesDoNotAskForNetworkOrAStandingWake() {
        val root = File("src/main")
        assertTrue("expected sources at ${root.absolutePath}", root.isDirectory)
        val banned = listOf(
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.RECEIVE_BOOT_COMPLETED",
            "android.permission.WAKE_LOCK",
            "android.permission.FOREGROUND_SERVICE",
            "android.permission.SCHEDULE_EXACT_ALARM",
            "android.permission.USE_EXACT_ALARM",
            "OkHttpClient",
            "HttpURLConnection",
            "retrofit2",
            "WorkManager",
            "PowerManager",
        )
        val hits = ArrayList<String>()
        root.walkTopDown()
            .filter { it.isFile && it.extension in setOf("kt", "xml", "kts") }
            .forEach { file ->
                val text = file.readText()
                banned.filter { it in text }.forEach { token ->
                    hits.add("${file.path}: $token")
                }
            }
        assertTrue(hits.joinToString("\n"), hits.isEmpty())
    }
}
