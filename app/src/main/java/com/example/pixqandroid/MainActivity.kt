package com.example.pixqandroid

import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.fragment.app.FragmentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import com.example.pixqandroid.data.AppPrefs
import com.example.pixqandroid.data.chat.PixQApi
import com.example.pixqandroid.data.firebase.FirebaseRepo
import com.example.pixqandroid.model.PixQSettings
import com.example.pixqandroid.ui.nav.AppNav
import com.example.pixqandroid.ui.theme.PixQAndroidTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessaging

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // CRITICAL: ensures adjustResize actually works (keyboard resizes the window)
        WindowCompat.setDecorFitsSystemWindows(window, true)

        // Save FCM token for push notifications
        saveFcmToken()

        setContent {
            var darkTheme by remember {
                mutableStateOf(AppPrefs.getNightModeEnabled(this))
            }

            PixQSettings.nightModeEnabled = darkTheme
            PixQSettings.loadHiddenDashboards(this)
            PixQSettings.appLockEnabled = AppPrefs.isAppLockEnabled(this)
            PixQSettings.readReceiptsEnabled = AppPrefs.isReadReceiptsEnabled(this)

            PixQAndroidTheme(darkTheme = darkTheme) {
                AppNav(
                    onThemeChanged = { enabled ->
                        AppPrefs.setNightModeEnabled(this, enabled)
                        PixQSettings.nightModeEnabled = enabled
                        darkTheme = enabled
                    }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Set online presence
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid != null && !PixQSettings.appearOfflineEverywhere) {
            PixQApi.setOnlinePresence(true)
        }
    }

    override fun onStop() {
        super.onStop()
        // Set offline presence
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid != null) {
            PixQApi.setOnlinePresence(false)
        }
    }

    private fun saveFcmToken() {
        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
            val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@addOnSuccessListener
            FirebaseRepo.saveFcmToken(uid, token)
            Log.d("MainActivity", "FCM token saved")
        }
    }
}
