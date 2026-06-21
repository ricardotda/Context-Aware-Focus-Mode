package tech.kissolutions.ricardo.focusmode

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ThresholdDistractionDetectorTest {
    private val detector = ThresholdDistractionDetector(
        noiseThreshold = 0.5f,
        movementThreshold = 3.0f,
    )

    @Test
    fun `detect returns null when noise is below threshold`() {
        val event = detector.detect(
            signal = SensorSignal(DistractionReason.Noise, 0.3f, 1L),
            activeSessionId = "session",
        )

        assertNull(event)
    }

    @Test
    fun `detect returns noise event when threshold is reached`() {
        val event = detector.detect(
            signal = SensorSignal(DistractionReason.Noise, 0.7f, 1L),
            activeSessionId = "session",
        )

        assertNotNull(event)
        assertEquals(DistractionReason.Noise, event?.reason)
        assertEquals("session", event?.sessionId)
    }

    @Test
    fun `detect returns movement event when threshold is reached`() {
        val event = detector.detect(
            signal = SensorSignal(DistractionReason.Movement, 4.1f, 1L),
            activeSessionId = "session",
        )

        assertNotNull(event)
        assertEquals(DistractionReason.Movement, event?.reason)
    }

    @Test
    fun `detect uses calibrated noise threshold when supplied by monitor`() {
        val event = detector.detect(
            signal = SensorSignal(
                reason = DistractionReason.Noise,
                value = 0.03f,
                timestampMillis = 1L,
                thresholdOverride = 0.02f,
            ),
            activeSessionId = "session",
        )

        assertNotNull(event)
        assertEquals(0.02f, event?.threshold ?: 0f, 0.0001f)
    }

    @Test
    fun `adaptive threshold respects its minimum`() {
        val threshold = AdaptiveNoiseThreshold(
            minimumThreshold = 0.015f,
            ambientMultiplier = 3.5f,
        ).fromAmbientRms(0.002f)

        assertEquals(0.015f, threshold, 0.0001f)
    }
}
