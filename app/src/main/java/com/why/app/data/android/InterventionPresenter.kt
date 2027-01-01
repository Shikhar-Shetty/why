package com.why.app.data.android

import android.content.Context
import com.why.app.ui.intervention.InterventionActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InterventionPresenter @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    fun showIntentionPrompt(packageName: String) {
        val intent = InterventionActivity.createIntentionIntent(context, packageName)
        runCatching { context.startActivity(intent) }
    }

    fun showChallenge(packageName: String) {
        val intent = InterventionActivity.createChallengeIntent(context, packageName)
        runCatching { context.startActivity(intent) }
    }

    fun showWindowBlocked(packageName: String) {
        val intent = InterventionActivity.createBlockedIntent(context, packageName)
        runCatching { context.startActivity(intent) }
    }
}
