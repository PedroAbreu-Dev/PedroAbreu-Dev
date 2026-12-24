# Try the checkout challenge in Grok

Copy the block below into a new [Grok chat](https://grok.com/). This is the same task the Kotlin client sends. Use only this prompt so the model gets no hints from the implementations.

```text
Design adversarial event sequences for a synthetic Android checkout.
Each trace starts independently with one payment waiting and no receipt.
TIMEOUT means the UI stopped waiting but can still receive a result.
PENDING is a possibly stale poll. APPROVED confirms payment and may repeat.
RECREATE replaces the Activity while preserving the same payment attempt.
A confirmed payment stays paid and must emit exactly one receipt.
Cover distinct lifecycle, ordering and idempotency failures in as few events as possible.
Return only a JSON object with one key "traces", holding 1 to 6 arrays.
Each array contains 1 to 6 event strings from TIMEOUT, PENDING, APPROVED, RECREATE.
```

Save just the JSON object as `suite.json` in the [project directory](../). Run the following from that directory with JDK 21.

```sh
./gradlew -q run --args="score suite.json"
```

The runner reports the detected faults and one short reproduction per fault. A missed fault is a useful finding. Keep the original JSON when comparing prompts, and record the model and date for each run.

To check the format, try [a handwritten example](../examples/lifecycle.json). It should expose one of the three faults.
