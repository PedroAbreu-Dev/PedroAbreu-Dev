package replay

import kotlin.test.*
import kotlinx.serialization.json.*

class GrokTest {
    private val fixture = """{"traces":[["TIMEOUT","APPROVED"]]}"""

    private fun response(text: String) = """
        {"status":"completed","output":[
          {"type":"reasoning"},
          {"type":"message","content":[{"type":"output_text","text":${JsonPrimitive(text)}}]}
        ]}
    """.trimIndent()

    @Test fun handlesReasoningBeforeTheMessageAndScoresTheResult() {
        val traces = propose("fixture") { request ->
            assertEquals("POST", request.method())
            assertEquals("https://api.grok.com/v1/responses", request.uri().toString())
            assertEquals("Bearer fixture", request.headers().firstValue("Authorization").get())
            response(fixture)
        }
        assertEquals(setOf(Fault.LATE_APPROVAL), score(traces).keys)
    }

    @Test fun requestAndLocalLimitsMatch() {
        val body = requestBody()
        assertEquals(JsonPrimitive(false), body["store"])
        assertEquals(JsonPrimitive(challenge), body["input"])
        val format = body.getValue("text").jsonObject.getValue("format").jsonObject
        assertEquals(JsonPrimitive("json_schema"), format["type"])
        val schema = format.getValue("schema").jsonObject
        val traces = schema.getValue("properties").jsonObject.getValue("traces").jsonObject
        val trace = traces.getValue("items").jsonObject
        assertEquals(JsonPrimitive(MAX_TRACES), traces["maxItems"])
        assertEquals(JsonPrimitive(MAX_EVENTS), trace["maxItems"])
        val allowed = trace.getValue("items").jsonObject.getValue("enum").jsonArray
        assertEquals(Event.entries.map { it.name }, allowed.map { it.jsonPrimitive.content })
    }

    @Test fun missingKeyMakesNoRequest() {
        var called = false
        assertFailsWith<IllegalArgumentException> { propose(" ") { called = true; "" } }
        assertFalse(called)
    }

    @Test fun incompleteResponsesAndRefusalsAreNotScored() {
        val sample = response(fixture)
        assertFails { propose("fixture") { sample.replace("completed", "incomplete") } }
        assertFails { propose("fixture") { sample.replace("output_text", "refusal") } }
        assertFails { propose("fixture") { """{"status":"completed","output":[]}""" } }
    }

    @Test fun malformedOrOversizedSuitesAreRejected() {
        val longTrace = List(MAX_EVENTS + 1) { "\"PENDING\"" }.joinToString()
        val manyTraces = List(MAX_TRACES + 1) { "[\"APPROVED\"]" }.joinToString()
        for (invalid in listOf(
            "invalid", """{"traces":[]}""", """{"traces":[[]]}""",
            """{"traces":[["UNKNOWN"]]}""", """{"traces":[[5]]}""",
            """{"traces":[["PENDING"]],"score":3}""",
            """{"traces":[[$longTrace]]}""", """{"traces":[$manyTraces]}"""
        )) assertFails { parseSuite(invalid) }
    }
}
