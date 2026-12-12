package app.navigator.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class DemoTimetableTest {
    private val tt = DemoTimetable()
    private fun st(name: String) = runBlocking { tt.searchStations(name).first() }

    @Test fun stationSearchHandlesUmlautsAndPrefix() = runBlocking {
        assertEquals("Köln Hbf", tt.searchStations("koeln").first().name)
        assertEquals("Düsseldorf Hbf", tt.searchStations("Düss").first().name)
        assertTrue(tt.searchStations("x").isEmpty())
    }

    @Test fun departureSearchReturnsOrderedJourneysAfterTime() = runBlocking {
        val t = LocalDateTime.of(2026, 12, 12, 15, 0)
        val js = tt.journeys(SearchQuery(st("Köln Hbf"), st("Berlin Hbf"), t, arrival = false))
        assertEquals(5, js.size)
        assertFalse(js.first().plannedDeparture.isBefore(t))
        js.zipWithNext().forEach { (a, b) -> assertTrue(a.plannedDeparture.isBefore(b.plannedDeparture)) }
        // Köln–Berlin realistisch zwischen 3,5 und 6 h
        js.forEach { assertTrue(it.duration.toMinutes() in 210..360) }
    }

    @Test fun arrivalSearchArrivesBeforeTime() = runBlocking {
        val t = LocalDateTime.of(2026, 12, 12, 18, 0)
        val js = tt.journeys(SearchQuery(st("Bonn Hbf"), st("Düsseldorf Hbf"), t, arrival = true))
        assertTrue(js.isNotEmpty())
        js.forEach { assertFalse(it.plannedArrival.isAfter(t)) }
    }

    @Test fun tripIsReproducibleFromId() = runBlocking {
        val t = LocalDateTime.of(2026, 12, 12, 15, 0)
        val j = tt.journeys(SearchQuery(st("Köln Hbf"), st("Hamburg Hbf"), t, false)).first()
        val trip = tt.trip(j.first.tripId)
        assertEquals(j.first.origin, trip.stopovers.first())
        assertEquals(j.last.destination, trip.stopovers.last())
        assertTrue(trip.stopovers.size >= 3)
    }

    @Test fun positionFollowsTimetable() = runBlocking {
        val t = LocalDateTime.of(2026, 12, 12, 15, 0)
        val j = tt.journeys(SearchQuery(st("Köln Hbf"), st("Berlin Hbf"), t, false)).first()
        val trip = tt.trip(j.first.tripId)
        val dep = trip.stopovers.first().departure!!
        assertTrue(trip.positionAt(dep.minusMinutes(5)) is TrainPosition.NotStarted)
        assertEquals(TrainPosition.Arrived, trip.positionAt(trip.stopovers.last().arrival!!.plusMinutes(1)))
        val mid = trip.positionAt(dep.plusMinutes(1))
        assertTrue(mid is TrainPosition.Between && mid.from == 0 && mid.speedKmh in 30..320)
        assertEquals(1, trip.nextStopIndex(dep.plusMinutes(1)))
    }
}
