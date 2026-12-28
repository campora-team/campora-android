package cn.campora.app.feature.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyChannelPolicyTest {
    private val provider = cn.campora.app.school.api.SchoolProviders.resolve("bupt")
    private val defaultDailyDestinations = provider.channels.take(5)
    private fun normalize(raw: String?) = DailyChannelPolicy.forSchool(raw, provider)

    @Test
    fun normalizeFallsBackToDefaultFiveChannelsWhenBlankOrInvalid() {
        assertEquals(defaultDailyDestinations, normalize(null))
        assertEquals(defaultDailyDestinations, normalize(""))
        assertEquals(defaultDailyDestinations, normalize("unknown,invalid"))
    }

    @Test
    fun normalizeDeduplicatesAndPreservesOrder() {
        val result = normalize("bus, schedule, bus, exams, invalid")
        assertEquals(listOf("bus", "schedule", "exams"), result.map { it.route })
        assertEquals("bus,schedule,exams", DailyChannelPolicy.encode(result))
    }

    @Test
    fun removeAlwaysKeepsAtLeastOneChannel() {
        val one = normalize("schedule")
        assertEquals(one, DailyChannelPolicy.remove(one, "schedule"))

        val two = normalize("schedule,bus")
        val remaining = DailyChannelPolicy.remove(two, "schedule")
        assertEquals(listOf("bus"), remaining.map { it.route })
        assertEquals(remaining, DailyChannelPolicy.remove(remaining, "bus"))
    }

    @Test
    fun addAndMoveUpdateChannelsAcrossAllEightFeatures() {
        val initial = normalize("schedule,bus")
        val added = DailyChannelPolicy.add(initial, "electricity", provider.channels)
        assertEquals(listOf("schedule", "bus", "electricity"), added.map { it.route })
        assertEquals(added, DailyChannelPolicy.add(added, "electricity", provider.channels))
        assertEquals(added, DailyChannelPolicy.add(added, "nonexistent", provider.channels))

        val moved = DailyChannelPolicy.move(added, 2, 0)
        assertEquals(listOf("electricity", "schedule", "bus"), moved.map { it.route })
        assertEquals(moved, DailyChannelPolicy.move(moved, -1, 0))
        assertEquals(moved, DailyChannelPolicy.move(moved, 0, 10))

        val hidden = DailyChannelPolicy.hidden(moved, provider.channels)
        assertEquals(listOf("assignments", "exams", "rooms", "grades", "map"), hidden.map { it.route })
        assertTrue(hidden.none { h -> moved.any { it.route == h.route } })
    }
}
