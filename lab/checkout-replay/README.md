# Checkout Replay

Can Grok find a checkout bug that only appears when Android recreates the screen between two callbacks?

Two identical approvals arrive for the same payment. A flag in the Activity can suppress the second receipt, until the Activity gets recreated. Both implementations end up displaying **Paid**. Only one of them issued the correct number of receipts.

![Activity recreation between two approvals exposes a duplicate receipt](docs/replay.svg)

This is a Kotlin/JVM experiment with synthetic events. Grok proposes short test sequences. Kotlin checks every step against a reference and three deliberately faulty variants. An Android device, payment provider and production logs are unnecessary.

[Read the reducer](src/main/kotlin/Checkout.kt) · [Inspect the Grok client](src/main/kotlin/Grok.kt) · [Copy the challenge](docs/prompt.md)

## Grok on the web · 24 December 2026

The [first six cases](runs/2026-12-24/baseline.json) exposed a late approval and a stale poll. They included duplicate approvals and Activity recreation in separate traces. The receipt bug needs those events to interact.

In a fresh chat with a targeted hint, the [second suite](runs/2026-12-24/hinted.json) included `APPROVED → RECREATE → APPROVED`. Kotlin reproduced two receipts for one payment. The first suite exposed **2/3 faults** and the second exposed **3/3**.

[Compare prompts, inspect both responses and replay the results](runs/2026-12-24/)

## Run it locally

Use JDK 21. The Gradle wrapper downloads Gradle and dependencies on first use. The default demo and the tests make no model calls.

```sh
git clone https://github.com/PedroAbreu-Dev/PedroAbreu-Dev.git
cd PedroAbreu-Dev/lab/checkout-replay
./gradlew test
./gradlew -q run
./gradlew -q run --args="replay APPROVED RECREATE APPROVED"
```

On Windows, use `gradlew.bat`. The replay marks every divergence with `!`. Compare the command above with `replay APPROVED APPROVED` to isolate the effect of screen recreation.

## Evaluate Grok

**Chat.** Paste [the prompt](docs/prompt.md) into a new Grok conversation. Save the JSON response in `suite.json` without Markdown fences. To practice, use the [handwritten fixture](examples/lifecycle.json), which exposes exactly one fault.

```sh
./gradlew -q run --args="score examples/lifecycle.json"
./gradlew -q run --args="score suite.json"
```

**API.** With `XAI_API_KEY` set in your shell, run `./gradlew -q run --args=grok`. This sends one request to the [Grok Responses API](https://docs.grok.com/developers/model-capabilities/text/structured-outputs) using `grok-4.7` and a JSON schema. API charges may apply. The request contains the fixed challenge, generation settings and schema. No local files are uploaded. The API key belongs in the environment, never in source code.

The runner accepts up to six independent traces of one to six events each. It rejects unknown events and incomplete responses. A model cannot assign itself a score. Each exposed fault counts once, even when several traces trigger it.

## Offline results

`./gradlew -q run --args=search` enumerates every nonempty sequence up to length six over four events. This run is a deterministic baseline. It measures the simulated defects only. The live runs above used Grok web chat. The separate API client is covered by mocked responses.

```text
5460 synthetic traces | length 1..6
LATE_APPROVAL  1701 hits  TIMEOUT → APPROVED
STALE_POLL  2363 hits  APPROVED → PENDING
VOLATILE_RECEIPT  814 hits  APPROVED → RECREATE → APPROVED
```

A hit is a trace that exposes a fault at any step, even if a later event restores the visible state. A single trace may expose multiple faults. The last column shows a shortest example found by exhaustive search.

- **Late approval** — the UI times out and ignores the confirmation that follows.
- **Stale poll** — an older pending response reopens a completed checkout.
- **Volatile receipt** — screen recreation clears the guard that suppresses duplicate receipts.

For a submitted suite the runner first checks the original traces. It then tries order-preserving subsequences of each failing trace, shortest first. This keeps a useful reproduction without crediting a failure introduced by deleting events.

## Scope

This model follows a single attempt. It treats approval as final, counts receipt emissions and ignores refunds, multiple attempts and process recovery. It simulates Activity recreation with a discrete event. It cannot establish the correctness of an Android app or payment processor.

[Domain tests](src/test/kotlin/CheckoutTest.kt) cover the reference behavior across all 5,460 traces, the three faults and shrinking. [Client tests](src/test/kotlin/GrokTest.kt) exercise the request contract and simulated Responses API payloads.

[Replay tests](src/test/kotlin/CapturedSuiteTest.kt) verify the scores from both saved Grok responses without a network call.

This sample was developed with AI assistance using synthetic data.
