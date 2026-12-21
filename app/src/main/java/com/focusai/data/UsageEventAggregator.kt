package com.focusai.data

data class ForegroundEvent(
    val timestampMillis: Long,
    val packageName: String,
    val resumed: Boolean,
    val activityName: String = packageName
)

data class UsageDuration(
    val totalMillis: Long,
    val longestSessionMillis: Long
)

object UsageEventAggregator {
    fun aggregate(
        events: List<ForegroundEvent>,
        rangeStartMillis: Long,
        rangeEndMillis: Long,
        includedPackages: Set<String>
    ): Map<String, UsageDuration> {
        if (rangeEndMillis <= rangeStartMillis || includedPackages.isEmpty()) return emptyMap()

        val totals = mutableMapOf<String, Long>()
        val longestSessions = mutableMapOf<String, Long>()
        val activeActivities = mutableMapOf<String, String>()
        val foregroundOrder = mutableListOf<String>()
        var foregroundPackage: String? = null
        var sessionPackage: String? = null
        var sessionMillis = 0L
        var cursor = rangeStartMillis

        fun accrue(untilMillis: Long) {
            val active = foregroundPackage
            val clippedStart = maxOf(cursor, rangeStartMillis)
            val clippedEnd = minOf(untilMillis, rangeEndMillis)
            if (active != null && active in includedPackages && clippedEnd > clippedStart) {
                val duration = clippedEnd - clippedStart
                totals[active] = (totals[active] ?: 0L) + duration
                if (sessionPackage == active) sessionMillis += duration
            }
        }

        fun switchSession(nextPackage: String?) {
            if (sessionPackage == nextPackage) return
            sessionPackage?.let { packageName ->
                if (packageName in includedPackages) {
                    longestSessions[packageName] = maxOf(
                        longestSessions[packageName] ?: 0L,
                        sessionMillis
                    )
                }
            }
            sessionPackage = nextPackage
            sessionMillis = 0L
        }

        events.asSequence()
            .filter { it.timestampMillis <= rangeEndMillis }
            .sortedBy { it.timestampMillis }
            .forEach { event ->
                accrue(event.timestampMillis)
                cursor = maxOf(cursor, event.timestampMillis)
                if (event.resumed) {
                    activeActivities[event.activityName] = event.packageName
                    foregroundOrder.remove(event.packageName)
                    foregroundOrder += event.packageName
                    foregroundPackage = event.packageName
                    switchSession(foregroundPackage)
                } else {
                    if (activeActivities[event.activityName] == event.packageName) {
                        activeActivities.remove(event.activityName)
                    }
                    if (foregroundPackage == event.packageName &&
                        event.packageName !in activeActivities.values
                    ) {
                        foregroundOrder.remove(event.packageName)
                        foregroundPackage = foregroundOrder.lastOrNull { it in activeActivities.values }
                        switchSession(foregroundPackage)
                    }
                }
            }

        accrue(rangeEndMillis)
        switchSession(null)
        return totals.entries.mapNotNull { (packageName, duration) ->
            if (duration <= 0L) null else packageName to UsageDuration(
                duration,
                longestSessions[packageName] ?: 0L
            )
        }.toMap()
    }
}
