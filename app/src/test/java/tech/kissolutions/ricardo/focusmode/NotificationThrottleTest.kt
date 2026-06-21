package tech.kissolutions.ricardo.focusmode

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tech.kissolutions.ricardo.focusmode.domain.NotificationThrottle

class NotificationThrottleTest {
    @Test
    fun `allows first notification and throttles close follow up`() {
        val throttle = NotificationThrottle(minimumIntervalMillis = 30_000L)

        assertTrue(throttle.shouldNotify(100_000L))
        assertFalse(throttle.shouldNotify(110_000L))
        assertTrue(throttle.shouldNotify(131_000L))
    }
}
