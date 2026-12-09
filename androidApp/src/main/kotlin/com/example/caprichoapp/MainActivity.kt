package com.example.caprichoapp

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.caprichoapp.core.invite.InviteInbox

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Al recrear la actividad (rotación) el intent es el mismo: no se vuelve a ofrecer la invitación
        if (savedInstanceState == null) InviteInbox.offer(intent?.dataString)

        setContent {
            App()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        InviteInbox.offer(intent.dataString)
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}