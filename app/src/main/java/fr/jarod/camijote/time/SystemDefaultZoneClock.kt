package fr.jarod.camijote.time

import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/** System clock that follows the device time zone as it changes while the process is alive. */
object SystemDefaultZoneClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()

    override fun withZone(zone: ZoneId): Clock = system(zone)

    override fun instant(): Instant = Instant.now()
}
