package replay

import java.nio.file.Files
import java.nio.file.Path
import kotlin.system.exitProcess
import replay.Event.*

private fun display(trace: Trace) = trace.joinToString(" → ")

private fun report(source: String, traces: List<Trace>) {
    val found = score(traces)
    println("$source | ${traces.size} traces | ${found.size}/${Fault.entries.size} faults exposed")
    traces.forEachIndexed { i, trace -> println("  ${i + 1}. ${display(trace)}") }
    println("\nShortest reproductions within failing traces")
    for (fault in Fault.entries) {
        val trace = found[fault]
        println("  $fault  ${trace?.let(::display) ?: "missed"}")
    }
}

private fun search() {
    val counts = Fault.entries.associateWith { 0 }.toMutableMap()
    val first = mutableMapOf<Fault, Trace>()
    var total = 0
    for (trace in allTraces(MAX_EVENTS)) {
        total++
        for (fault in Fault.entries) {
            if (exposes(trace, fault)) {
                counts[fault] = counts.getValue(fault) + 1
                first.putIfAbsent(fault, trace)
            }
        }
    }
    println("$total synthetic traces | length 1..$MAX_EVENTS")
    for ((fault, count) in counts) {
        println("$fault  $count hits  ${first[fault]?.let(::display) ?: "missed"}")
    }
}

private fun inspect(trace: Trace) {
    require(trace.size in 1..MAX_EVENTS)
    for (fault in Fault.entries) {
        val frames = replay(trace, fault)
        println("$fault")
        for (frame in frames) {
            val flag = if (frame.expected == frame.observed) " " else "!"
            println("$flag ${frame.event}  expected=${frame.expected}  actual=${frame.observed}")
        }
    }
}

fun main(args: Array<String>) {
    val command = args.firstOrNull() ?: "demo"
    try {
        require(args.size <= 1 || command in setOf("score", "replay"))
        when (command) {
            "demo" -> report("Handwritten fixtures", listOf(
                listOf(TIMEOUT, PENDING, APPROVED),
                listOf(APPROVED, PENDING),
                listOf(APPROVED, RECREATE, APPROVED)
            ))
            "search" -> search()
            "prompt" -> println(challenge)
            "replay" -> inspect(args.drop(1).map(Event::valueOf))
            "score" -> {
                val path = Path.of(args.drop(1).single())
                require(Files.isRegularFile(path) && Files.size(path) in 1..16384)
                report("Local JSON", parseSuite(Files.readString(path)))
            }
            "grok" -> {
                val key = System.getenv("XAI_API_KEY")
                if (key.isNullOrBlank()) {
                    System.err.println("Set XAI_API_KEY or use the offline demo.")
                    exitProcess(2)
                }
                report(MODEL, propose(key))
            }
            else -> error("Unknown command")
        }
    } catch (error: Exception) {
        // Don't echo malformed model output, headers or file contents.
        val message = when {
            command != "grok" -> "Check arguments or input. Commands: demo, search, replay, prompt, score, grok."
            error is IllegalStateException && error.message?.startsWith("Grok HTTP error") == true -> error.message
            else -> "Grok request failed or returned an invalid suite. No score recorded."
        }
        System.err.println(message)
        exitProcess(1)
    }
}
