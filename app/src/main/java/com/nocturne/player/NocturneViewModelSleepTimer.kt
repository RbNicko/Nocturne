package com.nocturne.player

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

fun NocturneViewModel.setSleepTimer(minutes: Int) {
    sleepTimerJob?.cancel()
    sleepTimerJob = null

    if (minutes <= 0) {
        sleepTimerEndsAtMs = 0L
        sleepTimerRemainingMs = 0L
        return
    }

    val totalMs = minutes * 60_000L

    sleepTimerEndsAtMs = System.currentTimeMillis() + totalMs
    sleepTimerRemainingMs = totalMs

    sleepTimerJob = viewModelScope.launch {
        while (true) {
            val remaining = sleepTimerEndsAtMs - System.currentTimeMillis()

            if (remaining <= 0L) {
                sleepTimerEndsAtMs = 0L
                sleepTimerRemainingMs = 0L
                sleepTimerJob = null
                playbackController.pause()
                break
            }

            sleepTimerRemainingMs = remaining
            delay(500L)
        }
    }
}

fun NocturneViewModel.cancelSleepTimer() {
    setSleepTimer(0)
}
