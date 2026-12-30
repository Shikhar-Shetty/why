package com.why.app.domain.coordinator

import com.why.app.domain.model.ForegroundEvent
import com.why.app.domain.model.InterventionAction
import com.why.app.domain.model.PendingChallenge
import com.why.app.domain.model.SessionState
import com.why.app.domain.model.SessionStatus
import com.why.app.domain.session.SessionManager

/**
 * Pure decision coordinator determining what intervention (if any) should occur when a
 * foreground event arrives.
 *
 * Priority order:
 * 1. If an unresolved challenge exists for the app, always show it (cannot be bypassed).
 * 2. If the app is not monitored, do nothing.
 * 3. If a valid session exists and still has remaining time, resume it.
 * 4. Otherwise, show the initial intention prompt.
 */
class InterventionCoordinator(
    private val sessionManager: SessionManager,
) {
    fun decide(
        event: ForegroundEvent,
        monitoredPackages: Set<String>,
        sessionForPackage: SessionState?,
        unresolvedChallenge: PendingChallenge?,
    ): InterventionAction {
        if (event.packageName !in monitoredPackages) {
            return InterventionAction.None
        }

        if (unresolvedChallenge != null && !unresolvedChallenge.isResolved) {
            return InterventionAction.ShowPendingChallenge(
                packageName = event.packageName,
                challenge = unresolvedChallenge,
            )
        }

        if (sessionForPackage != null) {
            val evaluated = sessionManager.resume(
                session = sessionForPackage,
                nowMonotonicMillis = event.timestampMonotonicMillis,
                nowWallMillis = event.timestampWallMillis,
            )
            return if (evaluated.status == SessionStatus.ACTIVE && evaluated.remainingMillis > 0L) {
                InterventionAction.ResumeSession(evaluated)
            } else {
                // Expired session without a pending challenge record yet; caller will create one.
                InterventionAction.ShowIntentionPrompt(event.packageName)
            }
        }

        return InterventionAction.ShowIntentionPrompt(event.packageName)
    }
}
