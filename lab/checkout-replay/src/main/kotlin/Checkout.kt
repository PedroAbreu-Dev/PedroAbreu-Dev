package replay

enum class Event { TIMEOUT, PENDING, APPROVED, RECREATE }
enum class Phase { WAITING, CHECKING, PAID }

data class Checkout(val phase: Phase = Phase.WAITING, val receipts: Int = 0) {
    // One synthetic payment attempt. A receipt is an effect, not a screen render.
    fun reduce(event: Event): Checkout = when {
        phase == Phase.PAID -> this
        event == Event.TIMEOUT -> copy(phase = Phase.CHECKING)
        event == Event.APPROVED -> Checkout(Phase.PAID, receipts + 1)
        else -> this
    }
}

// Each mutant changes just one behavior of the reference implementation.
enum class Fault { LATE_APPROVAL, STALE_POLL, VOLATILE_RECEIPT }

data class Frame(val event: Event, val expected: Checkout, val observed: Checkout)

fun replay(events: List<Event>, fault: Fault): List<Frame> {
    var expected = Checkout()
    var observed = Checkout()
    var receiptRemembered = false
    return events.map { event ->
        expected = expected.reduce(event)
        observed = when (fault) {
            Fault.LATE_APPROVAL ->
                if (observed.phase == Phase.CHECKING && event == Event.APPROVED) observed
                else observed.reduce(event)

            Fault.STALE_POLL ->
                if (observed.phase == Phase.PAID && event == Event.PENDING)
                    observed.copy(phase = Phase.WAITING)
                else observed.reduce(event)

            Fault.VOLATILE_RECEIPT -> {
                // Simulate a guard stored only in the current Activity.
                if (event == Event.RECREATE) receiptRemembered = false
                if (event == Event.APPROVED && !receiptRemembered) {
                    receiptRemembered = true
                    Checkout(Phase.PAID, observed.receipts + 1)
                } else observed.reduce(event)
            }
        }
        Frame(event, expected, observed)
    }
}

const val MAX_EVENTS = 6
const val MAX_TRACES = 6

typealias Trace = List<Event>

fun exposes(trace: Trace, fault: Fault) = replay(trace, fault).any { it.expected != it.observed }

// Check the original first. Deleting events must never earn extra coverage.
fun minimize(trace: Trace, fault: Fault): Trace? {
    require(trace.size in 1..MAX_EVENTS)
    if (!exposes(trace, fault)) return null
    return (1 until (1 shl trace.size))
        .sortedBy { it.countOneBits() }
        .firstNotNullOf { mask ->
            trace.filterIndexed { index, _ -> mask and (1 shl index) != 0 }
                .takeIf { exposes(it, fault) }
        }
}

fun score(traces: List<Trace>): Map<Fault, Trace> {
    require(traces.size in 1..MAX_TRACES && traces.all { it.size in 1..MAX_EVENTS })
    return buildMap {
        for (fault in Fault.entries) {
            val witness = traces.mapNotNull { minimize(it, fault) }.minByOrNull { it.size }
            if (witness != null) put(fault, witness)
        }
    }
}

// Generate in length order so the first counterexample is globally shortest.
fun allTraces(depth: Int): Sequence<Trace> {
    require(depth in 1..MAX_EVENTS)
    fun ofLength(size: Int): Sequence<Trace> =
        if (size == 0) sequenceOf(emptyList())
        else ofLength(size - 1).flatMap { prefix -> Event.entries.asSequence().map { prefix + it } }
    return (1..depth).asSequence().flatMap { ofLength(it) }
}
