# Checkout Replay · Grok test results

**24 December 2026** · Grok web chat · Fast mode · Two new conversations

The first response included `APPROVED → APPROVED` and `APPROVED → RECREATE`. Neither trace exposed the duplicate receipt. In one, the screen still remembered the first receipt. In the other, there was no second callback to act on the lost state.

## First run · 2 of 3 faults

The [original challenge](../../docs/prompt.md) was the only input. The [six proposed traces](baseline.json) caught the late approval and stale poll. The runner found no receipt duplication.

```text
  LATE_APPROVAL  TIMEOUT → APPROVED
  STALE_POLL  APPROVED → PENDING
  VOLATILE_RECEIPT  missed
```

## Second run · 3 of 3 faults

The second run used a fresh conversation and the original challenge with one hint targeting the missed interaction.

> Include a trace that combines callback redelivery with Activity recreation. Think about which state a screen-local guard would lose.

The [second response](hinted.json) also contained six traces. Its second trace reproduced the missing case. Both implementations ended in `PAID`, but the screen-local guard produced two receipts.

```text
  LATE_APPROVAL  TIMEOUT → APPROVED
  STALE_POLL  APPROVED → PENDING
  VOLATILE_RECEIPT  APPROVED → RECREATE → APPROVED
```

## Replay both responses

Run these commands from the [Checkout Replay directory](../../) with JDK 21. The commands use the saved JSON and do not call Grok.

```sh
./gradlew -q run --args="score runs/2026-12-24/baseline.json"
./gradlew -q run --args="score runs/2026-12-24/hinted.json"
./gradlew -q run --args="replay APPROVED RECREATE APPROVED"
./gradlew test
```

Each trace starts with a new synthetic payment. The [Kotlin runner](../../src/main/kotlin/Checkout.kt) checks every step and counts each distinct fault once. The reproductions above are the shortest failing subsequences found within each suite.

Both JSON files contain the event sequences returned by Grok, in the original order. The web interface identified the mode as **Fast** and did not show an exact model version. The scoring code was the same in both runs ([revision 3c5db4f](https://github.com/PedroAbreu-Dev/PedroAbreu-Dev/tree/3c5db4f3100895129d5d119bab9bab540649937a/lab/checkout-replay)).

These are two observations, one per prompt. The second prompt deliberately targets the missed interaction. Replaying these files reproduces the scores. New chats may generate different traces.
