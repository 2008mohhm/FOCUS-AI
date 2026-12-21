package com.focusai.data

import org.junit.Assert.assertEquals
import org.junit.Test

class UsageEventAggregatorTest {
    @Test
    fun countsOnlyTheMostRecentlyResumedPackage() {
        val events = listOf(
            ForegroundEvent(0, "app.one", true),
            ForegroundEvent(10_000, "app.two", true),
            ForegroundEvent(10_000, "app.one", false),
            ForegroundEvent(20_000, "app.two", false),
        )

        assertEquals(
            mapOf(
                "app.one" to UsageDuration(10_000L, 10_000L),
                "app.two" to UsageDuration(10_000L, 10_000L)
            ),
            UsageEventAggregator.aggregate(events, 0, 40_000, setOf("app.one", "app.two"))
        )
    }

    @Test
    fun carriesForegroundStateIntoWindowWithoutCountingBeforeIt() {
        val events = listOf(
            ForegroundEvent(1_000, "app.one", true),
            ForegroundEvent(15_000, "app.one", false)
        )

        assertEquals(
            mapOf("app.one" to UsageDuration(5_000L, 5_000L)),
            UsageEventAggregator.aggregate(events, 10_000, 30_000, setOf("app.one"))
        )
    }

    @Test
    fun ignoresUnlaunchablePackagesAndDoesNotCountAfterPause() {
        val events = listOf(
            ForegroundEvent(0, "system.package", true),
            ForegroundEvent(5_000, "system.package", false)
        )

        assertEquals(
            emptyMap<String, UsageDuration>(),
            UsageEventAggregator.aggregate(events, 0, 30_000, setOf("app.one"))
        )
    }

    @Test
    fun pausingOneActivityDoesNotStopAnotherActivityFromTheSameApp() {
        val events = listOf(
            ForegroundEvent(0, "app.one", true, "ActivityA"),
            ForegroundEvent(5_000, "app.one", true, "ActivityB"),
            ForegroundEvent(10_000, "app.one", false, "ActivityA"),
            ForegroundEvent(20_000, "app.one", false, "ActivityB")
        )

        assertEquals(
            mapOf("app.one" to UsageDuration(20_000L, 20_000L)),
            UsageEventAggregator.aggregate(events, 0, 30_000, setOf("app.one"))
        )
    }
}
