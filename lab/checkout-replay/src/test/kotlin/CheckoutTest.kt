package replay

import kotlin.test.*
import replay.Event.*
import replay.Fault.*

class CheckoutTest {
    @Test fun timeoutLeavesThePaymentUnresolved() {
        val checking = Checkout().reduce(TIMEOUT).reduce(PENDING)
        assertEquals(Checkout(Phase.CHECKING, 0), checking)
        assertEquals(Checkout(Phase.PAID, 1), checking.reduce(APPROVED))
    }

    @Test fun referencePreservesApprovalAndEmitsOneReceiptAcrossAllPrefixes() {
        val traces = allTraces(MAX_EVENTS).toList()
        assertEquals(5460, traces.distinct().size)
        for (trace in traces) {
            val state = trace.fold(Checkout(), Checkout::reduce)
            val expected = when {
                APPROVED in trace -> Checkout(Phase.PAID, 1)
                TIMEOUT in trace -> Checkout(Phase.CHECKING)
                else -> Checkout()
            }
            assertEquals(expected, state, trace.toString())
        }
    }

    @Test fun twoApprovalsAloneDoNotExposeTheLifecycleBug() {
        assertTrue(score(listOf(listOf(APPROVED, APPROVED))).isEmpty())
        val frames = replay(listOf(APPROVED, RECREATE, APPROVED), VOLATILE_RECEIPT)
        assertEquals(listOf(1, 1, 1), frames.map { it.expected.receipts })
        assertEquals(listOf(1, 1, 2), frames.map { it.observed.receipts })
    }

    @Test fun transientDivergenceStillCountsWhenTheUiRecovers() {
        val trace = listOf(APPROVED, PENDING, APPROVED)
        assertEquals(Phase.PAID, replay(trace, STALE_POLL).last().observed.phase)
        assertEquals(mapOf(STALE_POLL to listOf(APPROVED, PENDING)), score(listOf(trace)))
    }

    @Test fun shrinkingCannotIntroduceANewFault() {
        // Removing the first approval would create a timeout bug absent in the original.
        assertNull(minimize(listOf(APPROVED, TIMEOUT, APPROVED), LATE_APPROVAL))
    }

    @Test fun multipleFaultsCanBeExposedByOneTrace() {
        val trace = listOf(TIMEOUT, PENDING, APPROVED, RECREATE, APPROVED, PENDING)
        assertEquals(mapOf(
            LATE_APPROVAL to listOf(TIMEOUT, APPROVED),
            STALE_POLL to listOf(APPROVED, PENDING),
            VOLATILE_RECEIPT to listOf(APPROVED, RECREATE, APPROVED)
        ), score(listOf(trace)))
    }

    @Test fun documentedSearchCountsAreReproducible() {
        val counts = Fault.entries.map { fault -> allTraces(MAX_EVENTS).count { exposes(it, fault) } }
        assertEquals(listOf(1701, 2363, 814), counts)
    }

    @Test fun tracesStartIndependently() {
        assertTrue(score(listOf(listOf(TIMEOUT), listOf(APPROVED), listOf(PENDING))).isEmpty())
    }
}
