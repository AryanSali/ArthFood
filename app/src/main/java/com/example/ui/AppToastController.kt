package com.example.ui

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

enum class ToastTone {
    INFO,
    SUCCESS,
    WARNING,
    ERROR
}

data class AppToastItem(
    val id: Long,
    val message: String,
    val tone: ToastTone = ToastTone.INFO,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    val durationMs: Long = 3200L
)

/**
 * Manages up to 3 active floating toasts (newest first), with back-to-back deduplication
 * and pause-aware auto-dismiss timers (paused while user holds or expands the stack).
 */
class AppToastController(
    private val scope: CoroutineScope,
    private val maxVisible: Int = 3
) {
    private val nextId = AtomicLong(1L)
    private val _toasts = MutableStateFlow<List<AppToastItem>>(emptyList())
    val toasts: StateFlow<List<AppToastItem>> = _toasts.asStateFlow()

    private val _latestMessage = MutableStateFlow<String?>(null)
    val latestMessage: StateFlow<String?> = _latestMessage.asStateFlow()

    private val timerJobs = mutableMapOf<Long, Job>()
    private val remainingMsById = mutableMapOf<Long, Long>()

    @Volatile
    private var isPaused: Boolean = false

    fun show(
        message: String,
        tone: ToastTone = inferToastTone(message),
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null,
        durationMs: Long = 3200L
    ): Long {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) return -1L

        val current = _toasts.value
        val existingTop = current.firstOrNull()
        if (existingTop != null &&
            existingTop.message == trimmed &&
            existingTop.tone == tone &&
            existingTop.actionLabel == actionLabel
        ) {
            // Back-to-back duplicate: reset timer on existing top toast without duplicating pill
            remainingMsById[existingTop.id] = durationMs
            _latestMessage.value = trimmed
            return existingTop.id
        }

        val id = nextId.getAndIncrement()
        val item = AppToastItem(
            id = id,
            message = trimmed,
            tone = tone,
            actionLabel = actionLabel,
            onAction = onAction,
            durationMs = durationMs
        )

        val updated = (listOf(item) + current)
        val kept = updated.take(maxVisible)
        val evicted = updated.drop(maxVisible)
        evicted.forEach { old ->
            timerJobs.remove(old.id)?.cancel()
            remainingMsById.remove(old.id)
        }

        _toasts.value = kept
        _latestMessage.value = trimmed
        startTimer(id, durationMs)
        return id
    }

    fun dismiss(id: Long) {
        timerJobs.remove(id)?.cancel()
        remainingMsById.remove(id)
        val remaining = _toasts.value.filterNot { it.id == id }
        _toasts.value = remaining
        _latestMessage.value = remaining.firstOrNull()?.message
    }

    fun clearAll() {
        timerJobs.values.forEach { it.cancel() }
        timerJobs.clear()
        remainingMsById.clear()
        _toasts.value = emptyList()
        _latestMessage.value = null
    }

    fun clearLatestMessage() {
        _latestMessage.value = null
    }

    fun setPaused(paused: Boolean) {
        isPaused = paused
    }

    private fun startTimer(id: Long, durationMs: Long) {
        timerJobs.remove(id)?.cancel()
        remainingMsById[id] = durationMs
        timerJobs[id] = scope.launch {
            val stepMs = 50L
            while (true) {
                delay(stepMs)
                if (isPaused) continue
                val left = (remainingMsById[id] ?: 0L) - stepMs
                if (left <= 0L) {
                    dismiss(id)
                    break
                } else {
                    remainingMsById[id] = left
                }
            }
        }
    }

    companion object {
        fun inferToastTone(message: String): ToastTone {
            val lower = message.lowercase()
            return when {
                lower.contains("could not") ||
                    lower.contains("failed") ||
                    lower.contains("invalid") ||
                    lower.contains("error") -> ToastTone.ERROR

                lower.contains("not available") ||
                    lower.contains("choose an auto-backup") ||
                    lower.contains("disabled") ||
                    lower.contains("cancelled") ||
                    lower.contains("removed") ||
                    lower.contains("deleted") ||
                    lower.contains("reverted") ||
                    lower.contains("unpaid") ||
                    lower.contains("unassigned") -> ToastTone.WARNING

                lower.contains("saved") ||
                    lower.contains("ready") ||
                    lower.contains("copied") ||
                    lower.contains("updated") ||
                    lower.contains("recorded") ||
                    lower.contains("paid") ||
                    lower.contains("sent") ||
                    lower.contains("merged") ||
                    lower.contains("enabled") ||
                    lower.contains("unlocked") ||
                    lower.contains("activated") ||
                    lower.contains("assigned") ||
                    lower.contains("connected") -> ToastTone.SUCCESS

                else -> ToastTone.INFO
            }
        }
    }
}
