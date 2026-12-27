package app.lifepin.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ParkingSignTest {
    private fun parse(vararg lines: String) = ParkingSign.parse(lines.toList())

    @Test fun basement() = assertEquals(ParkingSpot("B2", null), parse("B2", "Lifts →"))
    @Test fun basementWithDash() = assertEquals(ParkingSpot("B2", null), parse("B-2"))
    @Test fun parkingLevel() = assertEquals(ParkingSpot("P3", null), parse("P3"))
    @Test fun levelKeyword() = assertEquals(ParkingSpot("4", null), parse("LEVEL 4"))
    @Test fun levelOnTwoLines() = assertEquals(ParkingSpot("4", null), parse("4", "Level"))
    @Test fun levelKeywordSplit() = assertEquals("4", parse("Level", "Exit", "4").floor)
    @Test fun floorSuffix() = assertEquals(ParkingSpot("5", null), parse("5F"))
    @Test fun ordinal() = assertEquals("3", parse("3rd Floor").floor)
    @Test fun thaiFloor() = assertEquals("3", parse("ชั้น 3").floor)
    @Test fun thaiZone() = assertEquals(ParkingSpot("2", "B"), parse("ชั้น 2 โซน B").let { ParkingSpot(it.floor, it.zone) })
    @Test fun zoneKeyword() = assertEquals(ParkingSpot("B1", "C"), parse("B1", "ZONE C"))
    @Test fun floorDashZone() = assertEquals(ParkingSpot("B2", "C12"), parse("B2-C12"))
    @Test fun bigLetterIsZone() = assertEquals(ParkingSpot("3", "D"), parse("D", "3"))
    @Test fun parkingLogoIsNotZone() = assertEquals(ParkingSpot("2", null), parse("P", "2"))
    @Test fun oReadAsZero() = assertEquals("B10", parse("B1O").floor)
    @Test fun ground() = assertEquals("G", parse("G").floor)
    @Test fun roof() = assertEquals("Roof", parse("Rooftop Parking").floor)
    @Test fun nothing() = assertTrue(parse("EXIT", "Pay here").isEmpty)
    @Test fun ignoresLongNumbers() = assertTrue(parse("1234", "Open 24 hours").floor == null)
}
