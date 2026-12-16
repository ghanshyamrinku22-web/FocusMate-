package com.focusmate.app.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ActiveFocusState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isAppLockEnabled: Boolean = true,
    val plannedMinutes: Int = 25,
    val remainingSeconds: Int = 25 * 60,
    val startedAtMillis: Long = 0L,
    val linkedTaskTitle: String? = null,
    val blockedPackages: Set<String> = emptySet(),
    val blockedAttemptCount: Int = 0
) {
    val isBlockingActive: Boolean
        get() = isRunning && !isPaused && isAppLockEnabled && blockedPackages.isNotEmpty()
}

object FocusSessionStateHolder {
    private val _state = MutableStateFlow(ActiveFocusState())
    val state: StateFlow<ActiveFocusState> = _state.asStateFlow()

    fun updateBlockedPackages(packages: Set<String>) {
        _state.update { it.copy(blockedPackages = packages) }
    }

    fun updateState(transform: (ActiveFocusState) -> ActiveFocusState) {
        _state.update(transform)
    }

    fun incrementBlockedAttempts() {
        _state.update { it.copy(blockedAttemptCount = it.blockedAttemptCount + 1) }
    }
}
