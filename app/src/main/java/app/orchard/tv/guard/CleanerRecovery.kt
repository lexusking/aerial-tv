package app.orchard.tv.guard

/** Bounded recovery after the stock cleaner has removed Home's task. */
internal class CleanerRecovery {
    enum class Decision { WAIT, RETURN_HOME, STOP }

    var active = false
        private set

    private var startedAt = 0L
    private var backgroundSince: Long? = null

    fun onWindow(packageName: String, now: Long) {
        if (packageName != PACKAGE) {
            cancel()
        } else if (!active) {
            active = true
            startedAt = now
            backgroundSince = null
        }
    }

    fun sample(now: Long, cleanerVisible: Boolean?, screenOn: Boolean, aerialResumed: Boolean): Decision {
        if (!active) return Decision.STOP
        if (!screenOn || aerialResumed || now - startedAt >= WINDOW_MS) {
            cancel()
            return Decision.STOP
        }
        // An unavailable window query is not evidence that the cleaner has exited.
        if (cleanerVisible != false) {
            backgroundSince = null
            return Decision.WAIT
        }
        val since = backgroundSince ?: now.also { backgroundSince = it }
        if (now - since < SETTLE_MS) return Decision.WAIT
        cancel()
        return Decision.RETURN_HOME
    }

    fun cancel() {
        active = false
        backgroundSince = null
    }

    companion object {
        const val PACKAGE = "com.helios.cleantools"
        const val SETTLE_MS = 1_000L
        const val WINDOW_MS = 60_000L

        fun windowVisible(canRetrieve: Boolean, activeRootPresent: () -> Boolean): Boolean? =
            if (canRetrieve) runCatching(activeRootPresent).getOrNull() else null
    }
}
