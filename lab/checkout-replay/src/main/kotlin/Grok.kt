package replay

import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import kotlinx.serialization.json.*

const val MODEL = "grok-4.7"
private const val ENDPOINT = "https://api.grok.com/v1/responses"

val challenge = """
    Design adversarial event sequences for a synthetic Android checkout.
    Each trace starts independently with one payment waiting and no receipt.
    TIMEOUT means the UI stopped waiting but can still receive a result.
    PENDING is a possibly stale poll. APPROVED confirms payment and may repeat.
    RECREATE replaces the Activity while preserving the same payment attempt.
    A confirmed payment stays paid and must emit exactly one receipt.
    Cover distinct lifecycle, ordering and idempotency failures in as few events as possible.
    Return only a JSON object with one key "traces", holding 1 to $MAX_TRACES arrays.
    Each array contains 1 to $MAX_EVENTS event strings from TIMEOUT, PENDING, APPROVED, RECREATE.
""".trimIndent()

private fun arraySchema(limit: Int, items: JsonObject) = buildJsonObject {
    put("type", "array")
    put("minItems", 1)
    put("maxItems", limit)
    put("items", items)
}

fun requestBody(): JsonObject {
    val events = buildJsonObject {
        put("type", "string")
        putJsonArray("enum") { Event.entries.forEach { add(it.name) } }
    }
    val schema = buildJsonObject {
        put("type", "object")
        putJsonObject("properties") {
            put("traces", arraySchema(MAX_TRACES, arraySchema(MAX_EVENTS, events)))
        }
        putJsonArray("required") { add("traces") }
        put("additionalProperties", false)
    }
    return buildJsonObject {
        put("model", MODEL)
        put("store", false)
        put("input", challenge)
        put("max_output_tokens", 2048)
        putJsonObject("reasoning") { put("effort", "low") }
        putJsonObject("text") {
            putJsonObject("format") {
                put("type", "json_schema")
                put("name", "checkout_traces")
                put("strict", true)
                put("schema", schema)
            }
        }
    }
}

fun parseSuite(text: String): List<Trace> {
    val root = Json.parseToJsonElement(text).jsonObject
    require(root.keys == setOf("traces"))
    val traces = root.getValue("traces").jsonArray
    require(traces.size in 1..MAX_TRACES)
    return traces.map { trace ->
        val items = trace.jsonArray
        require(items.size in 1..MAX_EVENTS)
        items.map {
            require(it.jsonPrimitive.isString)
            Event.valueOf(it.jsonPrimitive.content)
        }
    }
}

private fun post(request: HttpRequest): String {
    val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()
    val response = client.send(request, HttpResponse.BodyHandlers.ofString())
    check(response.statusCode() == 200) { "Grok HTTP error (status ${response.statusCode()})" }
    return response.body()
}

fun propose(key: String, send: (HttpRequest) -> String = ::post): List<Trace> {
    require(key.isNotBlank()) { "Set XAI_API_KEY before running grok." }
    val request = HttpRequest.newBuilder(URI.create(ENDPOINT))
        .timeout(Duration.ofSeconds(90))
        .header("Authorization", "Bearer $key")
        .header("Content-Type", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(requestBody().toString()))
        .build()
    val response = Json.parseToJsonElement(send(request)).jsonObject
    check(response["status"]?.jsonPrimitive?.content == "completed") { "Incomplete response" }
    val message = response.getValue("output").jsonArray.map { it.jsonObject }
        .single { it["type"]?.jsonPrimitive?.content == "message" }
    val part = message.getValue("content").jsonArray.single().jsonObject
    require(part["type"]?.jsonPrimitive?.content == "output_text")
    return parseSuite(part.getValue("text").jsonPrimitive.content)
}
