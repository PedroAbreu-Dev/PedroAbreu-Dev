package replay

import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import replay.Event.*
import replay.Fault.*

class CapturedSuiteTest {
    private fun replayCapture(name: String): Map<Fault, Trace> {
        val file = Path.of("runs", "2026-12-24", "$name.json")
        val traces = parseSuite(Files.readString(file))
        assertEquals(6, traces.size)
        return score(traces)
    }

    private val baseline = mapOf(
        LATE_APPROVAL to listOf(TIMEOUT, APPROVED),
        STALE_POLL to listOf(APPROVED, PENDING)
    )

    @Test fun separateTracesMissTheLostReceiptGuard() {
        assertEquals(baseline, replayCapture("baseline"))
    }

    @Test fun redeliveryAfterRecreationExposesTheThirdFault() {
        val expected = baseline + (VOLATILE_RECEIPT to listOf(APPROVED, RECREATE, APPROVED))
        assertEquals(expected, replayCapture("hinted"))
    }
}
