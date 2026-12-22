package br.com.marinato.mesadesom.download

/** Persist wall-clock timestamps so the policy also survives app restarts. */
object EngineUpdatePolicy {
    const val SUCCESS_INTERVAL_MS = 24L * 60 * 60 * 1000
    const val RETRY_INTERVAL_MS = 60L * 60 * 1000
    private fun recent(now: Long, last: Long, interval: Long): Boolean =
        last > 0 && now >= last && now - last < interval

    fun shouldCheck(now: Long, lastSuccess: Long, lastAttempt: Long): Boolean =
        !recent(now, lastSuccess, SUCCESS_INTERVAL_MS) &&
            !recent(now, lastAttempt, RETRY_INTERVAL_MS)
}
