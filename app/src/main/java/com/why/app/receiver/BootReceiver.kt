package com.why.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.why.app.data.android.WhyRuntimeController
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject
    lateinit var runtimeController: WhyRuntimeController

    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            runtimeController.recoverPersistedState()
        }
    }
}
